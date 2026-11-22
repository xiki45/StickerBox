package com.ouo.stickerbox.data

const val FILTER_UNCATEGORIZED: Long = -1L

data class Category(
    val id: Long,
    val name: String,
    val color: Long,
    val createdAt: Long,
)

data class Tag(
    val id: Long,
    val name: String,
    val color: Long,
    val createdAt: Long,
)

data class Sticker(
    val id: Long,
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val contentHash: String,
    val categoryId: Long?,
    val categoryName: String?,
    val tags: List<Tag>,
    val createdAt: Long,
) {
    val isGif: Boolean get() = mimeType.equals("image/gif", ignoreCase = true)
}

data class LibrarySnapshot(
    val stickers: List<Sticker> = emptyList(),
    val categories: List<Category> = emptyList(),
    val tags: List<Tag> = emptyList(),
)

data class ImportResult(
    val imported: Int = 0,
    val duplicates: Int = 0,
    val unsupported: Int = 0,
    val failed: Int = 0,
)

data class StickerDeleteResult(
    val deleted: Int = 0,
    val fileFailures: Int = 0,
)

data class StickerDeleteBatch(
    val fileNames: List<String> = emptyList(),
    val deletedRows: Int = 0,
)

data class GallerySaveResult(
    val saved: Int = 0,
    val failed: Int = 0,
) {
    val total: Int get() = saved + failed
}

data class BackupExportResult(
    val stickers: Int = 0,
    val categories: Int = 0,
    val tags: Int = 0,
    val skipped: Int = 0,
)

data class BackupImportResult(
    val imported: Int = 0,
    val duplicates: Int = 0,
    val unsupported: Int = 0,
    val failed: Int = 0,
    val categoriesCreated: Int = 0,
    val tagsCreated: Int = 0,
    val metadataRestored: Int = 0,
    val hadManifest: Boolean = false,
) {
    val processed: Int get() = imported + duplicates + unsupported + failed
}
