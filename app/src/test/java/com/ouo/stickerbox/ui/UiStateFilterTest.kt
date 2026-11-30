package com.ouo.stickerbox.ui

import com.ouo.stickerbox.data.FILTER_UNCATEGORIZED
import com.ouo.stickerbox.data.Sticker
import com.ouo.stickerbox.data.Tag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiStateFilterTest {

    private val tagCat = Tag(id = 1L, name = "猫猫", color = 1L, createdAt = 1L)
    private val tagWork = Tag(id = 2L, name = "工作", color = 2L, createdAt = 2L)

    private fun sticker(
        id: Long,
        mimeType: String = "image/png",
        categoryId: Long? = null,
        categoryName: String? = null,
        tags: List<Tag> = emptyList(),
        sizeBytes: Long = 100L,
    ) = Sticker(
        id = id,
        fileName = "$id.png",
        filePath = "/tmp/$id.png",
        mimeType = mimeType,
        width = 100,
        height = 100,
        sizeBytes = sizeBytes,
        contentHash = "hash-$id",
        categoryId = categoryId,
        categoryName = categoryName,
        tags = tags,
        createdAt = id,
    )

    @Test
    fun `filters by category uncategorized tags gifOnly and query`() {
        val s1 = sticker(1, mimeType = "image/gif", categoryId = 10L, categoryName = "日常", tags = listOf(tagCat, tagWork))
        val s2 = sticker(2, mimeType = "image/png", categoryId = 10L, categoryName = "日常", tags = listOf(tagCat))
        val s3 = sticker(3, mimeType = "image/gif", categoryId = null, categoryName = null, tags = listOf(tagWork))

        val base = UiState(stickers = listOf(s1, s2, s3))

        assertEquals(listOf(1L, 2L, 3L), base.visibleStickers.map { it.id })
        assertEquals(1, base.uncategorizedCount)
        assertEquals(300L, base.totalBytes)

        assertEquals(listOf(3L), base.copy(categoryFilter = FILTER_UNCATEGORIZED).visibleStickers.map { it.id })
        assertEquals(listOf(1L, 2L), base.copy(categoryFilter = 10L).visibleStickers.map { it.id })
        assertEquals(listOf(1L), base.copy(tagFilters = setOf(1L, 2L)).visibleStickers.map { it.id })
        assertEquals(listOf(1L, 3L), base.copy(gifOnly = true).visibleStickers.map { it.id })
        assertEquals(listOf(1L, 2L), base.copy(query = " 日常 ").visibleStickers.map { it.id })
        assertEquals(listOf(1L, 3L), base.copy(query = "工作").visibleStickers.map { it.id })
    }

    @Test
    fun `allVisibleSelected tracks current visible subset`() {
        val s1 = sticker(1, categoryId = 10L, categoryName = "日常")
        val s2 = sticker(2, categoryId = 20L, categoryName = "动物")
        val state = UiState(
            stickers = listOf(s1, s2),
            categoryFilter = 10L,
            selectionMode = true,
            selectedIds = setOf(1L),
        )
        assertTrue(state.allVisibleSelected)
        assertFalse(state.copy(selectedIds = emptySet()).allVisibleSelected)
        assertFalse(state.copy(categoryFilter = null).allVisibleSelected)
    }
}
