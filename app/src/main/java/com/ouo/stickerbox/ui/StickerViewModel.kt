package com.ouo.stickerbox.ui

import android.app.Application
import android.database.sqlite.SQLiteConstraintException
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ouo.stickerbox.data.BackupImportResult
import com.ouo.stickerbox.data.Category
import com.ouo.stickerbox.data.FILTER_UNCATEGORIZED
import com.ouo.stickerbox.data.GallerySaveResult
import com.ouo.stickerbox.data.GallerySaver
import com.ouo.stickerbox.data.ImportResult
import com.ouo.stickerbox.data.LibrarySnapshot
import com.ouo.stickerbox.data.Sticker
import com.ouo.stickerbox.data.StickerArchiveException
import com.ouo.stickerbox.data.StickerRepository
import com.ouo.stickerbox.data.Tag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class AppTab { LIBRARY, CATEGORIES, TAGS }

data class ImportProgress(val done: Int, val total: Int) {
    val fraction: Float get() = if (total <= 0) 0f else done.toFloat() / total
}

data class ArchiveProgress(
    val title: String,
    val done: Int = 0,
    val total: Int = 0,
) {
    val fraction: Float? get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else null
    val counter: String? get() = if (total > 0) "$done/$total" else null
}

data class UserMessage(val id: Long, val text: String, val isError: Boolean = false)

data class UiState(
    val loading: Boolean = true,
    val stickers: List<Sticker> = emptyList(),
    val categories: List<Category> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val tab: AppTab = AppTab.LIBRARY,
    val query: String = "",
    val categoryFilter: Long? = null,
    val tagFilters: Set<Long> = emptySet(),
    val gifOnly: Boolean = false,
    val selectionMode: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val viewerStickerId: Long? = null,
    val importing: Boolean = false,
    val importProgress: ImportProgress? = null,
    val archiveProgress: ArchiveProgress? = null,
    val message: UserMessage? = null,
    val scrollToTopSignal: Long = 0L,
) {
    /**
     * UiState 是不可变的；用 lazy 按状态实例缓存过滤结果。
     * 同一个 state 在一次重组里被 LibraryScreen / SelectionActionBar 多次读取时，
     * 只做一次全量过滤，而不是每次访问都重新 filter 一遍。
     */
    val visibleStickers: List<Sticker> by lazy {
        val normalizedQuery = query.trim()
        stickers.filter { sticker ->
            val categoryMatches = when (categoryFilter) {
                null -> true
                FILTER_UNCATEGORIZED -> sticker.categoryId == null
                else -> sticker.categoryId == categoryFilter
            }
            val tagsMatch = tagFilters.isEmpty() || tagFilters.all { id ->
                sticker.tags.any { it.id == id }
            }
            val queryMatches = normalizedQuery.isBlank() ||
                sticker.tags.any { it.name.contains(normalizedQuery, ignoreCase = true) } ||
                sticker.categoryName?.contains(normalizedQuery, ignoreCase = true) == true
            categoryMatches && tagsMatch && (!gifOnly || sticker.isGif) && queryMatches
        }
    }

    val visibleStickerIds: Set<Long> by lazy {
        visibleStickers.mapTo(LinkedHashSet(visibleStickers.size)) { it.id }
    }

    val allVisibleSelected: Boolean by lazy {
        visibleStickerIds.isNotEmpty() && selectedIds.containsAll(visibleStickerIds)
    }

    val viewerSticker: Sticker? by lazy {
        viewerStickerId?.let { id -> stickers.firstOrNull { it.id == id } }
    }

    val activeFilterCount: Int
        get() = (if (categoryFilter != null) 1 else 0) +
            tagFilters.size + (if (gifOnly) 1 else 0)

    val totalBytes: Long by lazy { stickers.sumOf { it.sizeBytes } }

    val uncategorizedCount: Int by lazy { stickers.count { it.categoryId == null } }

    val archiveBusy: Boolean get() = archiveProgress != null
}

class StickerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StickerRepository(application)
    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    /** 串行化「读快照 + 写 UI」，避免两个并发刷新后完成的旧快照覆盖新状态。 */
    private val snapshotMutex = Mutex()

    init {
        viewModelScope.launch {
            runCatching { repository.cleanOrphanFiles() }
            runCatching { refreshNow() }
                .onFailure {
                    _ui.update {
                        it.copy(
                            loading = false,
                            message = UserMessage(System.nanoTime(), "读取表情库失败", isError = true),
                        )
                    }
                }
        }
    }

    fun setTab(tab: AppTab) {
        _ui.update {
            it.copy(tab = tab, selectionMode = false, selectedIds = emptySet(), viewerStickerId = null)
        }
    }

    fun updateQuery(query: String) {
        _ui.update { it.copy(query = query) }
    }

    fun filterCategory(categoryId: Long?) {
        _ui.update {
            it.copy(
                tab = AppTab.LIBRARY,
                categoryFilter = categoryId,
                selectionMode = false,
                selectedIds = emptySet(),
                viewerStickerId = null,
            )
        }
    }

    fun filterTag(tagId: Long) {
        _ui.update {
            it.copy(
                tab = AppTab.LIBRARY,
                tagFilters = setOf(tagId),
                selectionMode = false,
                selectedIds = emptySet(),
                viewerStickerId = null,
            )
        }
    }

    fun toggleTagFilter(tagId: Long) {
        _ui.update {
            val next = if (tagId in it.tagFilters) it.tagFilters - tagId else it.tagFilters + tagId
            it.copy(tagFilters = next, selectionMode = false, selectedIds = emptySet())
        }
    }

    fun clearTagFilters() {
        _ui.update { it.copy(tagFilters = emptySet()) }
    }

    fun setGifOnly(enabled: Boolean) {
        _ui.update { it.copy(gifOnly = enabled) }
    }

    fun resetFilters() {
        _ui.update {
            it.copy(
                query = "",
                categoryFilter = null,
                tagFilters = emptySet(),
                gifOnly = false,
                selectionMode = false,
                selectedIds = emptySet(),
            )
        }
    }

    fun openViewer(stickerId: Long) {
        _ui.update { it.copy(viewerStickerId = stickerId) }
    }

    fun closeViewer() {
        _ui.update { it.copy(viewerStickerId = null) }
    }

    fun toggleSelection(stickerId: Long) {
        _ui.update { state ->
            val next = if (stickerId in state.selectedIds) {
                state.selectedIds - stickerId
            } else {
                state.selectedIds + stickerId
            }
            state.copy(
                selectionMode = next.isNotEmpty(),
                selectedIds = next,
            )
        }
    }

    fun startSelection(stickerId: Long) {
        _ui.update {
            it.copy(selectionMode = true, selectedIds = it.selectedIds + stickerId)
        }
    }

    fun toggleSelectAllVisible() {
        _ui.update { state ->
            val visibleIds = state.visibleStickerIds
            val next = if (state.allVisibleSelected) {
                state.selectedIds - visibleIds
            } else {
                state.selectedIds + visibleIds
            }
            state.copy(selectionMode = next.isNotEmpty(), selectedIds = next)
        }
    }

    fun clearSelection() {
        _ui.update { it.copy(selectionMode = false, selectedIds = emptySet()) }
    }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty() || _ui.value.importing || _ui.value.archiveBusy) return
        val targetCategory = _ui.value.categoryFilter?.takeIf { it != FILTER_UNCATEGORIZED }
        _ui.update {
            it.copy(
                importing = true,
                importProgress = ImportProgress(0, uris.size),
                selectionMode = false,
                selectedIds = emptySet(),
            )
        }
        viewModelScope.launch {
            try {
                val result = repository.importUris(uris, targetCategory) { done, total ->
                    _ui.update { it.copy(importProgress = ImportProgress(done, total)) }
                }
                refreshNow()
                val categoryName = targetCategory?.let { id ->
                    _ui.value.categories.firstOrNull { it.id == id }?.name
                }
                val text = importSummary(result, categoryName)
                _ui.update {
                    it.copy(
                        importing = false,
                        importProgress = null,
                        query = "",
                        tagFilters = emptySet(),
                        gifOnly = false,
                        scrollToTopSignal = if (result.imported > 0) it.scrollToTopSignal + 1 else it.scrollToTopSignal,
                        message = UserMessage(
                            id = System.nanoTime(),
                            text = text,
                            isError = result.imported == 0 && (result.failed > 0 || result.unsupported > 0),
                        ),
                    )
                }
            } catch (e: Exception) {
                _ui.update {
                    it.copy(
                        importing = false,
                        importProgress = null,
                        message = UserMessage(
                            id = System.nanoTime(),
                            text = "导入失败，请重试",
                            isError = true,
                        ),
                    )
                }
            }
        }
    }

    fun exportArchive(uri: Uri) {
        if (_ui.value.importing || _ui.value.archiveBusy) return
        val stickerCount = _ui.value.stickers.size
        _ui.update {
            it.copy(
                archiveProgress = ArchiveProgress("正在导出备份", 0, stickerCount),
                selectionMode = false,
                selectedIds = emptySet(),
            )
        }
        viewModelScope.launch {
            try {
                val result = repository.exportArchive(uri) { done, total ->
                    _ui.update { state ->
                        state.copy(
                            archiveProgress = ArchiveProgress("正在导出备份", done, total),
                        )
                    }
                }
                val details = buildList {
                    if (result.categories > 0) add("${result.categories} 个分类")
                    if (result.tags > 0) add("${result.tags} 个标签")
                    if (result.skipped > 0) add("跳过 ${result.skipped} 张缺失图片")
                }
                val suffix = if (details.isEmpty()) "" else "，含${details.joinToString("、")}"
                showMessage("已导出 ${result.stickers} 张表情$suffix")
            } catch (e: Exception) {
                showMessage(
                    (e as? StickerArchiveException)?.message ?: "导出失败，请检查存储空间后重试",
                    isError = true,
                )
            } finally {
                _ui.update { it.copy(archiveProgress = null) }
            }
        }
    }

    fun importArchive(uri: Uri) {
        if (_ui.value.importing || _ui.value.archiveBusy) return
        val targetCategory = _ui.value.categoryFilter?.takeIf { it != FILTER_UNCATEGORIZED }
        _ui.update {
            it.copy(
                archiveProgress = ArchiveProgress("正在读取备份…"),
                selectionMode = false,
                selectedIds = emptySet(),
                viewerStickerId = null,
            )
        }
        viewModelScope.launch {
            try {
                val result = repository.importArchive(uri, targetCategory) { done, total ->
                    _ui.update { state ->
                        state.copy(
                            archiveProgress = ArchiveProgress(
                                title = if (total > 0) "正在导入备份" else "正在导入备份…",
                                done = done,
                                total = total,
                            ),
                        )
                    }
                }
                refreshNow()
                _ui.update {
                    it.copy(
                        query = "",
                        categoryFilter = null,
                        tagFilters = emptySet(),
                        gifOnly = false,
                        selectionMode = false,
                        selectedIds = emptySet(),
                        viewerStickerId = null,
                        archiveProgress = null,
                        scrollToTopSignal = if (result.imported > 0) it.scrollToTopSignal + 1 else it.scrollToTopSignal,
                        message = UserMessage(
                            id = System.nanoTime(),
                            text = archiveImportSummary(result),
                            isError = result.imported == 0 && result.duplicates == 0,
                        ),
                    )
                }
            } catch (e: Exception) {
                runCatching { refreshNow() }
                _ui.update { it.copy(archiveProgress = null) }
                showMessage(
                    (e as? StickerArchiveException)?.message ?: "导入失败，请确认文件是有效的 ZIP 备份",
                    isError = true,
                )
            }
        }
    }

    fun addCategory(name: String, color: Long) {
        val clean = validateName(name, 24) ?: return
        viewModelScope.launch {
            try {
                repository.addCategory(clean, color)
                refreshNow()
                showMessage("已创建分类「$clean」")
            } catch (e: SQLiteConstraintException) {
                showMessage("已有同名分类", isError = true)
            } catch (e: Exception) {
                showMessage("创建分类失败", isError = true)
            }
        }
    }

    fun updateCategory(id: Long, name: String, color: Long) {
        val clean = validateName(name, 24) ?: return
        viewModelScope.launch {
            try {
                repository.updateCategory(id, clean, color)
                refreshNow()
                showMessage("分类已更新")
            } catch (e: SQLiteConstraintException) {
                showMessage("已有同名分类", isError = true)
            } catch (e: Exception) {
                showMessage("更新分类失败", isError = true)
            }
        }
    }

    fun deleteCategory(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteCategory(id)
                _ui.update { state ->
                    state.copy(categoryFilter = state.categoryFilter.takeUnless { it == id })
                }
                refreshNow()
                showMessage("分类已删除，原表情已移至未分类")
            } catch (e: Exception) {
                showMessage("删除分类失败", isError = true)
            }
        }
    }

    fun addTag(name: String, color: Long) {
        val clean = validateName(name, 16) ?: return
        viewModelScope.launch {
            try {
                repository.addTag(clean, color)
                refreshNow()
                showMessage("已创建标签「$clean」")
            } catch (e: SQLiteConstraintException) {
                showMessage("已有同名标签", isError = true)
            } catch (e: Exception) {
                showMessage("创建标签失败", isError = true)
            }
        }
    }

    fun updateTag(id: Long, name: String, color: Long) {
        val clean = validateName(name, 16) ?: return
        viewModelScope.launch {
            try {
                repository.updateTag(id, clean, color)
                refreshNow()
                showMessage("标签已更新")
            } catch (e: SQLiteConstraintException) {
                showMessage("已有同名标签", isError = true)
            } catch (e: Exception) {
                showMessage("更新标签失败", isError = true)
            }
        }
    }

    fun deleteTag(id: Long) {
        viewModelScope.launch {
            try {
                repository.deleteTag(id)
                _ui.update { it.copy(tagFilters = it.tagFilters - id) }
                refreshNow()
                showMessage("标签已删除")
            } catch (e: Exception) {
                showMessage("删除标签失败", isError = true)
            }
        }
    }

    fun setViewerCategory(categoryId: Long?) {
        val stickerId = _ui.value.viewerStickerId ?: return
        viewModelScope.launch {
            try {
                repository.setStickerCategory(stickerId, categoryId)
                refreshNow()
                showMessage("分类已更新")
            } catch (e: Exception) {
                showMessage("更新分类失败", isError = true)
            }
        }
    }

    fun setViewerTags(tagIds: Set<Long>) {
        val stickerId = _ui.value.viewerStickerId ?: return
        viewModelScope.launch {
            try {
                repository.setStickerTags(stickerId, tagIds)
                refreshNow()
                showMessage("标签已更新")
            } catch (e: Exception) {
                showMessage("更新标签失败", isError = true)
            }
        }
    }

    fun assignSelectionCategory(categoryId: Long?) {
        val ids = _ui.value.selectedIds
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.assignCategory(ids, categoryId)
                refreshNow()
                _ui.update { it.copy(selectionMode = false, selectedIds = emptySet()) }
                showMessage("已移动 ${ids.size} 张表情")
            } catch (e: Exception) {
                showMessage("移动失败", isError = true)
            }
        }
    }

    fun addTagsToSelection(tagIds: Set<Long>) {
        val ids = _ui.value.selectedIds
        if (ids.isEmpty() || tagIds.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.addTags(ids, tagIds)
                refreshNow()
                _ui.update { it.copy(selectionMode = false, selectedIds = emptySet()) }
                showMessage("已为 ${ids.size} 张表情添加标签")
            } catch (e: Exception) {
                showMessage("添加标签失败", isError = true)
            }
        }
    }

    fun deleteSelection() {
        val ids = _ui.value.selectedIds
        if (ids.isEmpty()) return
        _ui.update { it.copy(selectionMode = false, selectedIds = emptySet()) }
        viewModelScope.launch {
            try {
                val result = repository.deleteStickers(ids)
                refreshNow()
                val suffix = if (result.fileFailures > 0) {
                    "，${result.fileFailures} 个文件未能清理"
                } else {
                    ""
                }
                showMessage(
                    "已删除 ${result.deleted} 张表情$suffix",
                    isError = result.fileFailures > 0,
                )
            } catch (e: Exception) {
                showMessage("删除失败", isError = true)
            }
        }
    }

    fun deleteViewerSticker() {
        val stickerId = _ui.value.viewerStickerId ?: return
        _ui.update { it.copy(viewerStickerId = null) }
        viewModelScope.launch {
            try {
                val result = repository.deleteStickers(setOf(stickerId))
                refreshNow()
                val suffix = if (result.fileFailures > 0) {
                    "，${result.fileFailures} 个文件未能清理"
                } else {
                    ""
                }
                showMessage(
                    "已删除 ${result.deleted} 张表情$suffix",
                    isError = result.fileFailures > 0,
                )
            } catch (e: Exception) {
                showMessage("删除失败", isError = true)
            }
        }
    }

    /**
     * 保存到系统相册。界面沿用 [ArchiveProgress] 的进度卡：它本身就是「长时间文件操作」
     * 的通用遮罩，保存期间也会挡住返回键，避免复制到一半退出。
     */
    fun saveToGallery(stickerIds: Set<Long>) {
        if (stickerIds.isEmpty()) return
        if (_ui.value.importing || _ui.value.archiveBusy) return
        _ui.update {
            it.copy(
                archiveProgress = ArchiveProgress("正在保存到相册", 0, stickerIds.size),
                selectionMode = false,
                selectedIds = emptySet(),
            )
        }
        viewModelScope.launch {
            try {
                val result = repository.saveToGallery(stickerIds) { done, total ->
                    _ui.update { state ->
                        state.copy(archiveProgress = ArchiveProgress("正在保存到相册", done, total))
                    }
                }
                _ui.update { it.copy(archiveProgress = null) }
                showMessage(
                    text = gallerySummary(result),
                    isError = result.saved == 0 && result.failed > 0,
                )
            } catch (e: Exception) {
                _ui.update { it.copy(archiveProgress = null) }
                showMessage("保存到相册失败，请检查存储空间后重试", isError = true)
            }
        }
    }

    fun saveSelectionToGallery() {
        saveToGallery(_ui.value.selectedIds)
    }

    fun notifyGalleryPermissionMissing() {
        showMessage("没有存储权限，无法写入相册", isError = true)
    }

    fun consumeMessage(id: Long) {
        _ui.update { state ->
            if (state.message?.id == id) state.copy(message = null) else state
        }
    }

    private fun validateName(raw: String, maxLength: Int): String? {
        val name = raw.trim()
        when {
            name.isEmpty() -> showMessage("名称不能为空", isError = true)
            name.length > maxLength -> showMessage("名称不能超过 $maxLength 个字", isError = true)
            else -> return name
        }
        return null
    }

    private suspend fun refreshNow() {
        snapshotMutex.withLock {
            val snapshot = repository.loadSnapshot()
            applySnapshot(snapshot)
            _ui.update { state ->
                val validStickerIds = state.stickers.mapTo(HashSet(state.stickers.size)) { it.id }
                val validTagIds = state.tags.mapTo(HashSet(state.tags.size)) { it.id }
                val validSelected = state.selectedIds.intersect(validStickerIds)
                state.copy(
                    selectionMode = state.selectionMode && validSelected.isNotEmpty(),
                    selectedIds = validSelected,
                    tagFilters = state.tagFilters.intersect(validTagIds),
                    categoryFilter = state.categoryFilter?.takeIf { filter ->
                        filter == FILTER_UNCATEGORIZED || state.categories.any { it.id == filter }
                    },
                    viewerStickerId = state.viewerStickerId?.takeIf { it in validStickerIds },
                )
            }
        }
    }

    private fun applySnapshot(snapshot: LibrarySnapshot) {
        _ui.update {
            it.copy(
                loading = false,
                stickers = snapshot.stickers,
                categories = snapshot.categories,
                tags = snapshot.tags,
            )
        }
    }

    private fun showMessage(text: String, isError: Boolean = false) {
        _ui.update {
            it.copy(message = UserMessage(System.nanoTime(), text, isError))
        }
    }

    private fun gallerySummary(result: GallerySaveResult): String = when {
        result.saved == 0 -> "保存失败，请检查存储空间后重试"
        result.failed == 0 -> "已保存 ${result.saved} 张到相册 ${GallerySaver.ALBUM_DISPLAY}"
        else -> "已保存 ${result.saved} 张到相册，${result.failed} 张失败"
    }

    private fun archiveImportSummary(result: BackupImportResult): String {
        val parts = mutableListOf<String>()
        if (result.imported > 0) {
            parts += "已导入 ${result.imported} 张表情"
        } else if (result.duplicates > 0) {
            parts += "没有新增图片"
        }
        if (result.duplicates > 0) parts += "跳过 ${result.duplicates} 张重复"
        if (result.categoriesCreated > 0) parts += "恢复 ${result.categoriesCreated} 个分类"
        if (result.tagsCreated > 0) parts += "恢复 ${result.tagsCreated} 个标签"
        if (result.metadataRestored > 0) parts += "补全 ${result.metadataRestored} 张的分类标签"
        if (result.unsupported > 0) parts += "跳过 ${result.unsupported} 个不支持的文件"
        if (result.failed > 0) parts += "失败 ${result.failed} 张"
        if (!result.hadManifest) parts += "未发现备份清单，按普通图片导入"
        return if (parts.isEmpty()) "导入完成" else parts.joinToString("，")
    }

    private fun importSummary(result: ImportResult, categoryName: String?): String {
        if (result.imported == 0 && result.duplicates == 0 && result.unsupported == 0 && result.failed == 0) {
            return "没有可导入的文件"
        }
        val parts = mutableListOf<String>()
        if (result.imported > 0) {
            parts += "已导入 ${result.imported} 张" + (categoryName?.let { "到「$it」" } ?: "")
        }
        if (result.duplicates > 0) parts += "跳过 ${result.duplicates} 张重复"
        if (result.unsupported > 0) parts += "跳过 ${result.unsupported} 张不支持的文件"
        if (result.failed > 0) parts += "失败 ${result.failed} 张"
        return parts.joinToString("，")
    }
}
