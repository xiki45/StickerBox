package com.ouo.stickerbox.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class StickerRepository(context: Context) {

    private val appContext = context.applicationContext
    private val database = StickerDatabase(appContext)
    private val stickersDir = File(appContext.filesDir, "stickers").apply { mkdirs() }
    private val gallerySaver = GallerySaver(appContext)

    /** 导入、删除、导出、孤儿扫描都会改/读文件，必须串行，避免扫描误删刚写入的文件。 */
    private val fileMutex = Mutex()

    suspend fun loadSnapshot(): LibrarySnapshot = withContext(Dispatchers.IO) {
        database.readSnapshot(stickersDir)
    }

    /**
     * 启动时调用一次：清理过期的导入临时文件，以及 DB 中已不存在的孤儿图片。
     * 任何一步失败都只跳过清理，绝不影响正常打开图库。
     */
    suspend fun cleanOrphanFiles() = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            runCatching {
                // 启动时不可能有导入在跑，任何 .import-* 都是上次进程被杀留下的残骸。
                stickersDir.listFiles { file ->
                    file.isFile && ArchiveNames.isTempFile(file.name)
                }?.forEach { runCatching { it.delete() } }
            }
            runCatching { cleanStaleTemps() }
            runCatching {
                val known = database.allFileNames()
                stickersDir.listFiles()?.forEach { file ->
                    if (file.isFile &&
                        !ArchiveNames.isTempFile(file.name) &&
                        file.name !in known
                    ) {
                        runCatching { file.delete() }
                    }
                }
            }
            Unit
        }
    }

    suspend fun importUris(
        uris: List<Uri>,
        categoryId: Long?,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): ImportResult = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            var imported = 0
            var duplicates = 0
            var unsupported = 0
            var failed = 0

            uris.forEachIndexed { index, uri ->
                val outcome = importUri(uri, categoryId)
                when (outcome.outcome) {
                    ImportOutcome.ADDED -> imported++
                    ImportOutcome.DUPLICATE -> duplicates++
                    ImportOutcome.UNSUPPORTED -> unsupported++
                    ImportOutcome.FAILED -> failed++
                }
                onProgress(index + 1, uris.size)
            }
            cleanStaleTemps()
            ImportResult(imported, duplicates, unsupported, failed)
        }
    }

    suspend fun exportArchive(
        uri: Uri,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): BackupExportResult = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val snapshot = database.readSnapshot(stickersDir)
            val exportItems = snapshot.stickers.mapNotNull { sticker ->
                val file = File(sticker.filePath)
                if (file.isFile) sticker to file else null
            }
            val entries = exportItems.mapIndexed { index, (sticker, file) ->
                ExportEntry(
                    sticker = sticker,
                    file = file,
                    archiveName = "%04d.%s".format(Locale.ROOT, index + 1, extensionFor(sticker.mimeType)),
                )
            }
            val manifest = buildManifest(snapshot, entries)
            val output = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: throw StickerArchiveException("无法写入所选位置")
            ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                zip.putNextEntry(ZipEntry(ArchiveNames.MANIFEST_FILE))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                entries.forEachIndexed { index, entry ->
                    zip.putNextEntry(ZipEntry(entry.archiveName))
                    entry.file.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                    onProgress(index + 1, entries.size)
                }
            }
            BackupExportResult(
                stickers = entries.size,
                categories = snapshot.categories.size,
                tags = snapshot.tags.size,
                skipped = snapshot.stickers.size - entries.size,
            )
        }
    }

    suspend fun importArchive(
        uri: Uri,
        defaultCategoryId: Long?,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): BackupImportResult = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw StickerArchiveException("无法读取所选 ZIP 文件")

            var imported = 0
            var duplicates = 0
            var unsupported = 0
            var failed = 0
            var metadataRestored = 0
            var categoriesCreated = 0
            var tagsCreated = 0
            var fileEntries = 0
            var processedImages = 0
            var totalHint = 0
            var totalBytes = 0L
            var manifest: ParsedManifest? = null
            var manifestPrefix = ""
            // 清单如果排在图片后面，先把「条目名 -> 已落库的贴纸」记下来，
            // 等清单解析完再补一次元数据。这样第三方重打包改变条目顺序也不会静默丢标签。
            val pendingMetadata = mutableMapOf<String, MutableList<PendingSticker>>()

            try {
                ZipInputStream(BufferedInputStream(input)).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (entry.isDirectory) {
                            zip.closeEntry()
                            continue
                        }
                        fileEntries++
                        if (fileEntries > MAX_ARCHIVE_ENTRIES) {
                            throw StickerArchiveException("ZIP 内文件过多，已停止导入")
                        }
                        val entryName = ArchiveNames.normalize(entry.name)
                        if (entryName.isBlank() || ArchiveNames.isIgnored(entryName)) {
                            zip.closeEntry()
                            continue
                        }

                        if (ArchiveNames.isManifest(entryName)) {
                            val raw = readEntryBytes(zip, MAX_MANIFEST_BYTES)
                            val parsed = parseManifest(String(raw, Charsets.UTF_8))
                            manifest = parsed
                            manifestPrefix = ArchiveNames.parentPrefix(entryName)
                            categoriesCreated += parsed.categoriesCreated
                            tagsCreated += parsed.tagsCreated
                            totalHint = parsed.stickers.size
                            onProgress(processedImages, totalHint)
                            zip.closeEntry()
                            continue
                        }

                        val metadata = manifest?.let { resolveManifestMetadata(it, entryName, manifestPrefix) }
                        val remainingArchiveBytes = (MAX_ARCHIVE_TOTAL_BYTES - totalBytes).coerceAtLeast(0L)
                        val outcome = importEntry(zip, defaultCategoryId, metadata, remainingArchiveBytes)
                        totalBytes += outcome.byteCount
                        if (totalBytes > MAX_ARCHIVE_TOTAL_BYTES) {
                            throw StickerArchiveException("ZIP 内容过大，已停止导入")
                        }
                        when (outcome.outcome) {
                            ImportOutcome.ADDED -> imported++
                            ImportOutcome.DUPLICATE -> duplicates++
                            ImportOutcome.UNSUPPORTED -> unsupported++
                            ImportOutcome.FAILED -> failed++
                        }
                        if (outcome.metadataRestored) metadataRestored++
                        if (metadata == null && outcome.stickerId != null) {
                            pendingMetadata.getOrPut(entryName) { mutableListOf() }
                                .add(PendingSticker(outcome.stickerId, outcome.outcome == ImportOutcome.DUPLICATE))
                        }
                        processedImages++
                        onProgress(processedImages, totalHint)
                        zip.closeEntry()
                    }
                }

                // 清单在图片之后：把后解析出的分类/标签补到之前导入的贴纸上。
                manifest?.let { parsed ->
                    pendingMetadata.forEach { (entryName, stickers) ->
                        val metadata = resolveManifestMetadata(parsed, entryName, manifestPrefix)
                            ?: return@forEach
                        stickers.forEach { pending ->
                            val changed = if (pending.duplicate) {
                                mergeMetadata(pending.stickerId, metadata)
                            } else {
                                // 后置清单：补分类/标签，同时把导入时用的“当前时间”
                                // 改回清单里的原始创建时间；若清单中未分类，也要清掉临时默认分类。
                                database.updateStickerCreatedAt(pending.stickerId, metadata.createdAt)
                                applyMetadata(pending.stickerId, metadata, updateCategory = true)
                            }
                            if (changed) metadataRestored++
                        }
                    }
                }
            } catch (e: StickerArchiveException) {
                throw e
            } catch (e: Exception) {
                throw StickerArchiveException("ZIP 文件损坏或格式不支持", e)
            } finally {
                input.close()
            }

            cleanStaleTemps()
            if (imported == 0 && duplicates == 0 && unsupported == 0 && failed == 0) {
                throw StickerArchiveException("ZIP 中没有找到 JPEG、PNG 或 GIF 图片")
            }
            BackupImportResult(
                imported = imported,
                duplicates = duplicates,
                unsupported = unsupported,
                failed = failed,
                categoriesCreated = categoriesCreated,
                tagsCreated = tagsCreated,
                metadataRestored = metadataRestored,
                hadManifest = manifest != null,
            )
        }
    }

    /**
     * 把选中的表情复制到系统相册。只读私有文件，不动数据库，因此不刷新快照。
     * 和导入/删除共用 [fileMutex]：保存过程中文件不会被并发删除，读到半截文件。
     */
    suspend fun saveToGallery(
        stickerIds: Set<Long>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): GallerySaveResult = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val snapshot = database.readSnapshot(stickersDir)
            val targets = snapshot.stickers.filter { it.id in stickerIds }
            val stamp = GalleryNaming.timestamp()
            var saved = 0
            var failed = 0
            targets.forEachIndexed { index, sticker ->
                val file = File(sticker.filePath)
                val name = GalleryNaming.fileName(
                    stamp = stamp,
                    index = index + 1,
                    extension = GalleryNaming.extensionFor(sticker.mimeType, sticker.fileName),
                )
                if (gallerySaver.save(file, sticker.mimeType, name)) saved++ else failed++
                onProgress(index + 1, targets.size)
            }
            GallerySaveResult(saved = saved, failed = failed)
        }
    }

    suspend fun addCategory(name: String, color: Long): Long = withContext(Dispatchers.IO) {
        database.createCategory(name, color)
    }

    suspend fun updateCategory(id: Long, name: String, color: Long) = withContext(Dispatchers.IO) {
        database.updateCategory(id, name, color)
    }

    suspend fun deleteCategory(id: Long) = withContext(Dispatchers.IO) {
        database.deleteCategory(id)
    }

    suspend fun addTag(name: String, color: Long): Long = withContext(Dispatchers.IO) {
        database.createTag(name, color)
    }

    suspend fun updateTag(id: Long, name: String, color: Long) = withContext(Dispatchers.IO) {
        database.updateTag(id, name, color)
    }

    suspend fun deleteTag(id: Long) = withContext(Dispatchers.IO) {
        database.deleteTag(id)
    }

    suspend fun setStickerCategory(stickerId: Long, categoryId: Long?) = withContext(Dispatchers.IO) {
        database.updateStickerCategory(stickerId, categoryId)
    }

    suspend fun setStickerTags(stickerId: Long, tagIds: Set<Long>) = withContext(Dispatchers.IO) {
        database.setTags(stickerId, tagIds)
    }

    suspend fun assignCategory(stickerIds: Set<Long>, categoryId: Long?) = withContext(Dispatchers.IO) {
        database.setCategory(stickerIds, categoryId)
    }

    suspend fun addTags(stickerIds: Set<Long>, tagIds: Set<Long>) = withContext(Dispatchers.IO) {
        database.addTags(stickerIds, tagIds)
    }

    suspend fun deleteStickers(stickerIds: Set<Long>): StickerDeleteResult = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            val batch = database.deleteStickers(stickerIds)
            var fileFailures = 0
            batch.fileNames.forEach { name ->
                val file = File(stickersDir, name)
                if (file.exists()) {
                    val deleted = runCatching { file.delete() }.getOrDefault(false)
                    if (!deleted) fileFailures++
                }
            }
            StickerDeleteResult(deleted = batch.deletedRows, fileFailures = fileFailures)
        }
    }

    private fun importUri(uri: Uri, categoryId: Long?): EntryResult {
        return try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: return EntryResult(ImportOutcome.FAILED)
            input.use { importEntry(it, categoryId, null) }
        } catch (e: Exception) {
            EntryResult(ImportOutcome.FAILED)
        }
    }

    private fun importEntry(
        source: InputStream,
        defaultCategoryId: Long?,
        metadata: ImportMetadata?,
        maxArchiveRemainingBytes: Long = Long.MAX_VALUE,
    ): EntryResult {
        val tempFile = File(stickersDir, ".import-${UUID.randomUUID()}.tmp")
        var finalFile: File? = null
        return try {
            val result = copyWithLimit(source, tempFile, maxArchiveRemainingBytes)
                ?: return EntryResult(ImportOutcome.UNSUPPORTED)
            if (result.byteCount == 0L) return EntryResult(ImportOutcome.UNSUPPORTED)

            val existingId = database.findStickerIdByHash(result.hash)
            if (existingId != null) {
                tempFile.delete()
                val merged = mergeMetadata(existingId, metadata)
                return EntryResult(ImportOutcome.DUPLICATE, merged, existingId, result.byteCount)
            }

            val format = sniffFormat(tempFile)
                ?: return EntryResult(ImportOutcome.UNSUPPORTED, byteCount = result.byteCount)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return EntryResult(ImportOutcome.UNSUPPORTED, byteCount = result.byteCount)
            }

            val destination = File(stickersDir, "${UUID.randomUUID()}.${format.extension}")
            if (!tempFile.renameTo(destination)) {
                try {
                    tempFile.copyTo(destination, overwrite = false)
                } catch (e: Exception) {
                    // 复制到一半失败时 finalFile 还没赋值，不能让半截文件留在目录里。
                    destination.delete()
                    throw e
                }
                tempFile.delete()
            }
            finalFile = destination
            val requestedCategoryId = if (metadata != null) metadata.categoryId else defaultCategoryId
            val resolvedCategoryId = requestedCategoryId?.takeIf { database.categoryExists(it) }
            val stickerId = database.insertSticker(
                fileName = destination.name,
                contentHash = result.hash,
                mimeType = format.mimeType,
                width = bounds.outWidth,
                height = bounds.outHeight,
                sizeBytes = result.byteCount,
                categoryId = resolvedCategoryId,
                createdAt = metadata?.createdAt ?: System.currentTimeMillis(),
            )
            val applied = applyMetadata(stickerId, metadata, updateCategory = false)
            EntryResult(ImportOutcome.ADDED, applied, stickerId, result.byteCount)
        } catch (e: ArchiveLimitExceededException) {
            throw StickerArchiveException("ZIP 内容过大，已停止导入", e)
        } catch (e: TooLargeFileException) {
            EntryResult(ImportOutcome.UNSUPPORTED, byteCount = e.byteCount)
        } catch (e: Exception) {
            finalFile?.delete()
            EntryResult(ImportOutcome.FAILED)
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    private fun resolveManifestMetadata(
        manifest: ParsedManifest,
        entryName: String,
        manifestPrefix: String,
    ): ImportMetadata? {
        manifest.stickers[entryName]?.let { return it }
        if (manifestPrefix.isEmpty()) return null
        val relative = ArchiveNames.stripPrefix(entryName, manifestPrefix)
        return if (relative != entryName) manifest.stickers[relative] else null
    }

    private fun mergeMetadata(stickerId: Long, metadata: ImportMetadata?): Boolean {
        if (metadata == null) return false
        var changed = false
        if (metadata.categoryId != null && database.categoryIdForSticker(stickerId) == null) {
            database.updateStickerCategory(stickerId, metadata.categoryId)
            changed = true
        }
        if (metadata.tagIds.isNotEmpty()) {
            val missing = metadata.tagIds - database.tagIdsForSticker(stickerId)
            if (missing.isNotEmpty()) {
                database.addTags(listOf(stickerId), missing)
                changed = true
            }
        }
        return changed
    }

    private fun applyMetadata(
        stickerId: Long,
        metadata: ImportMetadata?,
        updateCategory: Boolean,
    ): Boolean {
        if (metadata == null) return false
        if (updateCategory) {
            database.updateStickerCategory(stickerId, metadata.categoryId)
        }
        if (metadata.tagIds.isNotEmpty()) {
            database.addTags(listOf(stickerId), metadata.tagIds)
        }
        return metadata.categoryId != null || metadata.tagIds.isNotEmpty()
    }

    private fun copyWithLimit(
        source: InputStream,
        destination: File,
        maxArchiveRemainingBytes: Long,
    ): CopyResult? {
        val digest = MessageDigest.getInstance("SHA-256")
        var total = 0L
        destination.outputStream().use { target ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = source.read(buffer)
                if (read < 0) break
                total += read
                if (total > maxArchiveRemainingBytes) throw ArchiveLimitExceededException()
                if (total > MAX_FILE_BYTES) throw TooLargeFileException(total)
                digest.update(buffer, 0, read)
                target.write(buffer, 0, read)
            }
        }
        return CopyResult(total, digest.digest().toHex())
    }

    private fun sniffFormat(file: File): ImageFormat? {
        val totalBytes = file.length()
        if (totalBytes < 10L) return null
        val header = ByteArray(ImageFormatSniffer.HEADER_SIZE)
        val read = file.inputStream().use { it.read(header) }
        if (read <= 0) return null
        return ImageFormatSniffer.sniff(header.copyOf(read), totalBytes)
    }

    private fun buildManifest(snapshot: LibrarySnapshot, entries: List<ExportEntry>): JSONObject {
        val categories = JSONArray()
        snapshot.categories.forEach { category ->
            categories.put(
                JSONObject()
                    .put("name", category.name)
                    .put("color", category.color)
                    .put("createdAt", category.createdAt),
            )
        }
        val tags = JSONArray()
        snapshot.tags.forEach { tag ->
            tags.put(
                JSONObject()
                    .put("name", tag.name)
                    .put("color", tag.color)
                    .put("createdAt", tag.createdAt),
            )
        }
        val stickers = JSONArray()
        entries.forEach { entry ->
            val sticker = entry.sticker
            val item = JSONObject()
                .put("file", entry.archiveName)
                .put("mimeType", sticker.mimeType)
                .put("width", sticker.width)
                .put("height", sticker.height)
                .put("sizeBytes", sticker.sizeBytes)
                .put("createdAt", sticker.createdAt)
            sticker.categoryName?.let { item.put("category", it) }
            if (sticker.tags.isNotEmpty()) {
                item.put("tags", JSONArray(sticker.tags.map { it.name }))
            }
            stickers.put(item)
        }
        return JSONObject()
            .put("format", BackupManifestParser.FORMAT)
            .put("version", BackupManifestParser.VERSION)
            .put("app", "表情坞")
            .put("exportedAt", System.currentTimeMillis())
            .put("categories", categories)
            .put("tags", tags)
            .put("stickers", stickers)
    }

    /**
     * 纯解析交给 [BackupManifestParser]；这里只负责把清单里的名字落成数据库 id，
     * 以及按旧行为统计新建了多少分类/标签。
     */
    private fun parseManifest(raw: String): ParsedManifest {
        val parsed = BackupManifestParser.parse(raw)

        val categoryIds = mutableMapOf<String, Long>()
        var categoriesCreated = 0
        parsed.categories.forEach { category ->
            val name = cleanCategoryName(category.name) ?: return@forEach
            val (id, created) = database.findOrCreateCategory(
                name = name,
                color = category.color,
                createdAt = category.createdAt,
            )
            categoryIds[name.lowercase(Locale.ROOT)] = id
            if (created) categoriesCreated++
        }

        val tagIds = mutableMapOf<String, Long>()
        var tagsCreated = 0
        parsed.tags.forEach { tag ->
            val name = cleanTagName(tag.name) ?: return@forEach
            val (id, created) = database.findOrCreateTag(
                name = name,
                color = tag.color,
                createdAt = tag.createdAt,
            )
            tagIds[name.lowercase(Locale.ROOT)] = id
            if (created) tagsCreated++
        }

        val stickerMetadata = mutableMapOf<String, ImportMetadata>()
        parsed.stickers.forEach { (file, item) ->
            val categoryName = item.categoryName?.let(::cleanCategoryName)
            var categoryId: Long? = null
            if (categoryName != null) {
                categoryId = categoryIds[categoryName.lowercase(Locale.ROOT)]
                if (categoryId == null) {
                    val (id, created) = database.findOrCreateCategory(
                        categoryName,
                        DEFAULT_ACCENT,
                        System.currentTimeMillis(),
                    )
                    categoryIds[categoryName.lowercase(Locale.ROOT)] = id
                    categoryId = id
                    if (created) categoriesCreated++
                }
            }

            val resolvedTags = mutableSetOf<Long>()
            item.tagNames.forEach { rawTagName ->
                val tagName = cleanTagName(rawTagName) ?: return@forEach
                var tagId = tagIds[tagName.lowercase(Locale.ROOT)]
                if (tagId == null) {
                    val (id, created) = database.findOrCreateTag(
                        tagName,
                        DEFAULT_ACCENT,
                        System.currentTimeMillis(),
                    )
                    tagIds[tagName.lowercase(Locale.ROOT)] = id
                    tagId = id
                    if (created) tagsCreated++
                }
                resolvedTags += tagId
            }

            stickerMetadata[file] = ImportMetadata(
                categoryId = categoryId,
                tagIds = resolvedTags,
                createdAt = item.createdAt,
            )
        }

        return ParsedManifest(
            stickers = stickerMetadata,
            categoriesCreated = categoriesCreated,
            tagsCreated = tagsCreated,
        )
    }

    private fun readEntryBytes(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw StickerArchiveException("备份清单过大")
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun cleanCategoryName(raw: String?): String? {
        val name = raw?.trim().orEmpty()
        return name.takeIf { it.isNotEmpty() && it.length <= 24 }
    }

    private fun cleanTagName(raw: String?): String? {
        val name = raw?.trim().orEmpty()
        return name.takeIf { it.isNotEmpty() && it.length <= 16 }
    }

    private fun extensionFor(mimeType: String): String = when (mimeType.lowercase(Locale.ROOT)) {
        "image/png" -> "png"
        "image/gif" -> "gif"
        else -> "jpg"
    }

    private fun cleanStaleTemps() {
        val cutoff = System.currentTimeMillis() - TEMP_MAX_AGE_MS
        stickersDir.listFiles { file ->
            file.isFile && ArchiveNames.isTempFile(file.name) && file.lastModified() < cutoff
        }?.forEach { runCatching { it.delete() } }
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 0xff) }

    private data class CopyResult(val byteCount: Long, val hash: String)
    private data class ExportEntry(val sticker: Sticker, val file: File, val archiveName: String)
    private data class ImportMetadata(
        val categoryId: Long?,
        val tagIds: Set<Long>,
        val createdAt: Long,
    )
    private data class ParsedManifest(
        val stickers: Map<String, ImportMetadata>,
        val categoriesCreated: Int,
        val tagsCreated: Int,
    )
    private data class PendingSticker(val stickerId: Long, val duplicate: Boolean)
    private data class EntryResult(
        val outcome: ImportOutcome,
        val metadataRestored: Boolean = false,
        val stickerId: Long? = null,
        val byteCount: Long = 0L,
    )
    private enum class ImportOutcome { ADDED, DUPLICATE, UNSUPPORTED, FAILED }
    private class TooLargeFileException(val byteCount: Long) : IOException()
    private class ArchiveLimitExceededException : IOException()

    companion object {
        private const val MAX_FILE_BYTES = 80L * 1024L * 1024L
        private const val MAX_ARCHIVE_TOTAL_BYTES = 1024L * 1024L * 1024L
        private const val TEMP_MAX_AGE_MS = 60L * 60L * 1000L
        private const val MAX_ARCHIVE_ENTRIES = 5000
        private const val MAX_MANIFEST_BYTES = 8 * 1024 * 1024
        private const val DEFAULT_ACCENT = 0xFFFF6B4AL
    }
}

class StickerArchiveException(message: String, cause: Throwable? = null) : IOException(message, cause)
