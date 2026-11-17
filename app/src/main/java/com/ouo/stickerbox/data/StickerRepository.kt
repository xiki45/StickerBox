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
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class StickerRepository(context: Context) {

    private val appContext = context.applicationContext
    private val database = StickerDatabase(appContext)
    private val stickersDir = File(appContext.filesDir, "stickers").apply { mkdirs() }

    suspend fun loadSnapshot(): LibrarySnapshot = withContext(Dispatchers.IO) {
        database.readSnapshot(stickersDir)
    }

    suspend fun importUris(
        uris: List<Uri>,
        categoryId: Long?,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): ImportResult = withContext(Dispatchers.IO) {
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

    suspend fun exportArchive(
        uri: Uri,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): BackupExportResult = withContext(Dispatchers.IO) {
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
        try {
            ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                zip.putNextEntry(ZipEntry(MANIFEST_NAME))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                entries.forEachIndexed { index, entry ->
                    zip.putNextEntry(ZipEntry(entry.archiveName))
                    entry.file.inputStream().use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                    onProgress(index + 1, entries.size)
                }
            }
        } catch (e: Exception) {
            throw e
        }
        BackupExportResult(
            stickers = entries.size,
            categories = snapshot.categories.size,
            tags = snapshot.tags.size,
            skipped = snapshot.stickers.size - entries.size,
        )
    }

    suspend fun importArchive(
        uri: Uri,
        defaultCategoryId: Long?,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): BackupImportResult = withContext(Dispatchers.IO) {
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
        var manifest: ParsedManifest? = null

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
                    val entryName = normalizeEntryName(entry.name)
                    if (entryName.isBlank() || isIgnoredEntry(entryName)) {
                        zip.closeEntry()
                        continue
                    }

                    if (entryName.substringAfterLast('/') == MANIFEST_NAME) {
                        val raw = readEntryBytes(zip, MAX_MANIFEST_BYTES)
                        val parsed = parseManifest(String(raw, Charsets.UTF_8))
                        manifest = parsed
                        categoriesCreated += parsed.categoriesCreated
                        tagsCreated += parsed.tagsCreated
                        totalHint = parsed.stickers.size
                        onProgress(0, totalHint)
                        zip.closeEntry()
                        continue
                    }

                    val metadata = manifest?.stickers?.get(entryName)
                    val outcome = importEntry(zip, defaultCategoryId, metadata)
                    when (outcome.outcome) {
                        ImportOutcome.ADDED -> imported++
                        ImportOutcome.DUPLICATE -> duplicates++
                        ImportOutcome.UNSUPPORTED -> unsupported++
                        ImportOutcome.FAILED -> failed++
                    }
                    if (outcome.metadataRestored) metadataRestored++
                    processedImages++
                    onProgress(processedImages, totalHint)
                    zip.closeEntry()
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

    suspend fun deleteStickers(stickerIds: Set<Long>) = withContext(Dispatchers.IO) {
        val fileNames = database.deleteStickers(stickerIds)
        fileNames.forEach { name ->
            runCatching { File(stickersDir, name).delete() }
        }
        fileNames.size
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
    ): EntryResult {
        val tempFile = File(stickersDir, ".import-${UUID.randomUUID()}.tmp")
        var finalFile: File? = null
        return try {
            val result = copyWithLimit(source, tempFile) ?: return EntryResult(ImportOutcome.UNSUPPORTED)
            if (result.byteCount == 0L) return EntryResult(ImportOutcome.UNSUPPORTED)

            val existingId = database.findStickerIdByHash(result.hash)
            if (existingId != null) {
                tempFile.delete()
                val merged = mergeMetadata(existingId, metadata)
                return EntryResult(ImportOutcome.DUPLICATE, merged)
            }

            val format = sniffFormat(tempFile) ?: return EntryResult(ImportOutcome.UNSUPPORTED)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return EntryResult(ImportOutcome.UNSUPPORTED)
            }

            val destination = File(stickersDir, "${UUID.randomUUID()}.${format.extension}")
            if (!tempFile.renameTo(destination)) {
                tempFile.copyTo(destination, overwrite = false)
                tempFile.delete()
            }
            finalFile = destination
            val stickerId = database.insertSticker(
                fileName = destination.name,
                contentHash = result.hash,
                mimeType = format.mimeType,
                width = bounds.outWidth,
                height = bounds.outHeight,
                sizeBytes = result.byteCount,
                categoryId = if (metadata != null) metadata.categoryId else defaultCategoryId,
                createdAt = metadata?.createdAt ?: System.currentTimeMillis(),
            )
            val applied = applyMetadata(stickerId, metadata)
            EntryResult(ImportOutcome.ADDED, applied)
        } catch (e: TooLargeFileException) {
            EntryResult(ImportOutcome.UNSUPPORTED)
        } catch (e: Exception) {
            finalFile?.delete()
            EntryResult(ImportOutcome.FAILED)
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    private fun mergeMetadata(stickerId: Long, metadata: ImportMetadata?): Boolean {
        if (metadata == null) return false
        var changed = false
        if (metadata.categoryId != null && database.categoryIdForSticker(stickerId) == null) {
            database.updateStickerCategory(stickerId, metadata.categoryId)
            changed = true
        }
        if (metadata.tagIds.isNotEmpty()) {
            database.addTags(listOf(stickerId), metadata.tagIds)
            changed = true
        }
        return changed
    }

    private fun applyMetadata(stickerId: Long, metadata: ImportMetadata?): Boolean {
        if (metadata == null) return false
        if (metadata.categoryId != null) {
            database.updateStickerCategory(stickerId, metadata.categoryId)
        }
        if (metadata.tagIds.isNotEmpty()) {
            database.addTags(listOf(stickerId), metadata.tagIds)
        }
        return metadata.categoryId != null || metadata.tagIds.isNotEmpty()
    }

    private fun copyWithLimit(source: InputStream, destination: File): CopyResult? {
        val digest = MessageDigest.getInstance("SHA-256")
        var total = 0L
        destination.outputStream().use { target ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = source.read(buffer)
                if (read < 0) break
                total += read
                if (total > MAX_FILE_BYTES) throw TooLargeFileException()
                digest.update(buffer, 0, read)
                target.write(buffer, 0, read)
            }
        }
        return CopyResult(total, digest.digest().toHex())
    }

    private fun sniffFormat(file: File): ImageFormat? {
        if (file.length() < 10L) return null
        val header = ByteArray(12)
        val read = file.inputStream().use { it.read(header) }
        if (read >= 3 && header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) {
            return ImageFormat("image/jpeg", "jpg")
        }
        val pngSignature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        )
        if (read >= 8 && pngSignature.indices.all { header[it] == pngSignature[it] }) {
            return ImageFormat("image/png", "png")
        }
        if (read >= 6) {
            val gifHeader = String(header, 0, 6, Charsets.US_ASCII)
            if (gifHeader == "GIF87a" || gifHeader == "GIF89a") {
                return ImageFormat("image/gif", "gif")
            }
        }
        return null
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
            .put("format", MANIFEST_FORMAT)
            .put("version", MANIFEST_VERSION)
            .put("app", "表情坞")
            .put("exportedAt", System.currentTimeMillis())
            .put("categories", categories)
            .put("tags", tags)
            .put("stickers", stickers)
    }

    private fun parseManifest(raw: String): ParsedManifest {
        val root = try {
            JSONObject(raw)
        } catch (e: JSONException) {
            throw StickerArchiveException("备份清单已损坏")
        }
        if (root.optString("format") != MANIFEST_FORMAT) {
            throw StickerArchiveException("不是表情坞备份清单")
        }
        if (root.optInt("version", 0) > MANIFEST_VERSION) {
            throw StickerArchiveException("备份版本过新，请先升级表情坞")
        }

        val categoryIds = mutableMapOf<String, Long>()
        var categoriesCreated = 0
        val categoryArray = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until categoryArray.length()) {
            val item = categoryArray.optJSONObject(i) ?: continue
            val name = cleanCategoryName(item.optString("name")) ?: continue
            val (id, created) = database.findOrCreateCategory(
                name = name,
                color = item.optLong("color", DEFAULT_ACCENT),
                createdAt = item.optLong("createdAt", System.currentTimeMillis()),
            )
            categoryIds[name.lowercase(Locale.ROOT)] = id
            if (created) categoriesCreated++
        }

        val tagIds = mutableMapOf<String, Long>()
        var tagsCreated = 0
        val tagArray = root.optJSONArray("tags") ?: JSONArray()
        for (i in 0 until tagArray.length()) {
            val item = tagArray.optJSONObject(i) ?: continue
            val name = cleanTagName(item.optString("name")) ?: continue
            val (id, created) = database.findOrCreateTag(
                name = name,
                color = item.optLong("color", DEFAULT_ACCENT),
                createdAt = item.optLong("createdAt", System.currentTimeMillis()),
            )
            tagIds[name.lowercase(Locale.ROOT)] = id
            if (created) tagsCreated++
        }

        val stickerMetadata = mutableMapOf<String, ImportMetadata>()
        val stickerArray = root.optJSONArray("stickers") ?: JSONArray()
        for (i in 0 until stickerArray.length()) {
            val item = stickerArray.optJSONObject(i) ?: continue
            val file = normalizeEntryName(item.optString("file"))
            if (file.isBlank()) continue

            val categoryName = cleanCategoryName(item.optString("category"))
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
            val itemTags = item.optJSONArray("tags") ?: JSONArray()
            for (j in 0 until itemTags.length()) {
                val tagName = cleanTagName(itemTags.optString(j)) ?: continue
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
                createdAt = item.optLong("createdAt", System.currentTimeMillis()),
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

    private fun normalizeEntryName(name: String): String =
        name.replace('\\', '/').removePrefix("./").trimStart('/')

    private fun isIgnoredEntry(name: String): Boolean {
        val base = name.substringAfterLast('/')
        return name.startsWith("__MACOSX/") ||
            base.startsWith("._") ||
            base in IGNORED_FILE_NAMES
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
            file.name.startsWith(".import-") && file.lastModified() < cutoff
        }?.forEach { runCatching { it.delete() } }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private data class CopyResult(val byteCount: Long, val hash: String)
    private data class ImageFormat(val mimeType: String, val extension: String)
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
    private data class EntryResult(
        val outcome: ImportOutcome,
        val metadataRestored: Boolean = false,
    )
    private enum class ImportOutcome { ADDED, DUPLICATE, UNSUPPORTED, FAILED }
    private class TooLargeFileException : IOException()

    companion object {
        private const val MAX_FILE_BYTES = 80L * 1024L * 1024L
        private const val TEMP_MAX_AGE_MS = 60L * 60L * 1000L
        private const val MAX_ARCHIVE_ENTRIES = 5000
        private const val MAX_MANIFEST_BYTES = 8 * 1024 * 1024
        private const val MANIFEST_NAME = "stickerbox-backup.json"
        private const val MANIFEST_FORMAT = "stickerbox-backup"
        private const val MANIFEST_VERSION = 1
        private const val DEFAULT_ACCENT = 0xFFFF6B4AL
        private val IGNORED_FILE_NAMES = setOf(
            ".DS_Store",
            "Thumbs.db",
            "desktop.ini",
            "README.txt",
            "readme.txt",
        )
    }
}

class StickerArchiveException(message: String, cause: Throwable? = null) : IOException(message, cause)
