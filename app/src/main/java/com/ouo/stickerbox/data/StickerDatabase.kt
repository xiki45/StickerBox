package com.ouo.stickerbox.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

class StickerDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION,
) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE categories (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL COLLATE NOCASE UNIQUE,
                color INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE tags (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL COLLATE NOCASE UNIQUE,
                color INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE stickers (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                file_name TEXT NOT NULL UNIQUE,
                content_hash TEXT NOT NULL UNIQUE,
                mime_type TEXT NOT NULL,
                width INTEGER NOT NULL,
                height INTEGER NOT NULL,
                size_bytes INTEGER NOT NULL,
                category_id INTEGER REFERENCES categories(id) ON DELETE SET NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE sticker_tags (
                sticker_id INTEGER NOT NULL REFERENCES stickers(id) ON DELETE CASCADE,
                tag_id INTEGER NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
                PRIMARY KEY (sticker_id, tag_id)
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_stickers_category ON stickers(category_id)")
        db.execSQL("CREATE INDEX idx_stickers_created ON stickers(created_at)")
        db.execSQL("CREATE INDEX idx_sticker_tags_tag ON sticker_tags(tag_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun readSnapshot(stickersDir: File): LibrarySnapshot {
        val tagsBySticker = mutableMapOf<Long, MutableList<Tag>>()
        readableDatabase.rawQuery(
            """
            SELECT st.sticker_id, t.id, t.name, t.color, t.created_at
            FROM sticker_tags st
            INNER JOIN tags t ON t.id = st.tag_id
            ORDER BY t.created_at ASC, t.id ASC
            """.trimIndent(),
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val stickerId = cursor.getLong(0)
                val tag = Tag(
                    id = cursor.getLong(1),
                    name = cursor.getString(2),
                    color = cursor.getLong(3),
                    createdAt = cursor.getLong(4),
                )
                tagsBySticker.getOrPut(stickerId) { mutableListOf() }.add(tag)
            }
        }

        val stickers = mutableListOf<Sticker>()
        readableDatabase.rawQuery(
            """
            SELECT s.id, s.file_name, s.content_hash, s.mime_type, s.width, s.height,
                   s.size_bytes, s.category_id, c.name, s.created_at
            FROM stickers s
            LEFT JOIN categories c ON c.id = s.category_id
            ORDER BY s.created_at DESC, s.id DESC
            """.trimIndent(),
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val fileName = cursor.getString(1)
                stickers += Sticker(
                    id = cursor.getLong(0),
                    fileName = fileName,
                    filePath = File(stickersDir, fileName).absolutePath,
                    mimeType = cursor.getString(3),
                    width = cursor.getInt(4),
                    height = cursor.getInt(5),
                    sizeBytes = cursor.getLong(6),
                    contentHash = cursor.getString(2),
                    categoryId = if (cursor.isNull(7)) null else cursor.getLong(7),
                    categoryName = if (cursor.isNull(8)) null else cursor.getString(8),
                    tags = tagsBySticker[cursor.getLong(0)]?.toList() ?: emptyList(),
                    createdAt = cursor.getLong(9),
                )
            }
        }

        return LibrarySnapshot(
            stickers = stickers,
            categories = readCategories(),
            tags = readTags(),
        )
    }

    fun readCategories(): List<Category> {
        val result = mutableListOf<Category>()
        readableDatabase.rawQuery(
            "SELECT id, name, color, created_at FROM categories ORDER BY created_at ASC, id ASC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Category(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    color = cursor.getLong(2),
                    createdAt = cursor.getLong(3),
                )
            }
        }
        return result
    }

    fun readTags(): List<Tag> {
        val result = mutableListOf<Tag>()
        readableDatabase.rawQuery(
            "SELECT id, name, color, created_at FROM tags ORDER BY created_at ASC, id ASC",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += Tag(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    color = cursor.getLong(2),
                    createdAt = cursor.getLong(3),
                )
            }
        }
        return result
    }

    fun findCategoryByName(name: String): Category? {
        readableDatabase.rawQuery(
            "SELECT id, name, color, created_at FROM categories WHERE name = ? COLLATE NOCASE LIMIT 1",
            arrayOf(name),
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return Category(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    color = cursor.getLong(2),
                    createdAt = cursor.getLong(3),
                )
            }
        }
        return null
    }

    fun findOrCreateCategory(name: String, color: Long, createdAt: Long): Pair<Long, Boolean> {
        findCategoryByName(name)?.let { return it.id to false }
        val values = ContentValues().apply {
            put("name", name)
            put("color", color)
            put("created_at", createdAt)
        }
        return try {
            writableDatabase.insertOrThrow("categories", null, values) to true
        } catch (e: SQLiteConstraintException) {
            val existing = findCategoryByName(name) ?: throw e
            existing.id to false
        }
    }

    fun createCategory(name: String, color: Long): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("color", color)
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insertOrThrow("categories", null, values)
    }

    fun updateCategory(id: Long, name: String, color: Long) {
        val values = ContentValues().apply {
            put("name", name)
            put("color", color)
        }
        writableDatabase.update("categories", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteCategory(id: Long) {
        writableDatabase.delete("categories", "id = ?", arrayOf(id.toString()))
    }

    fun findTagByName(name: String): Tag? {
        readableDatabase.rawQuery(
            "SELECT id, name, color, created_at FROM tags WHERE name = ? COLLATE NOCASE LIMIT 1",
            arrayOf(name),
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return Tag(
                    id = cursor.getLong(0),
                    name = cursor.getString(1),
                    color = cursor.getLong(2),
                    createdAt = cursor.getLong(3),
                )
            }
        }
        return null
    }

    fun findOrCreateTag(name: String, color: Long, createdAt: Long): Pair<Long, Boolean> {
        findTagByName(name)?.let { return it.id to false }
        val values = ContentValues().apply {
            put("name", name)
            put("color", color)
            put("created_at", createdAt)
        }
        return try {
            writableDatabase.insertOrThrow("tags", null, values) to true
        } catch (e: SQLiteConstraintException) {
            val existing = findTagByName(name) ?: throw e
            existing.id to false
        }
    }

    fun createTag(name: String, color: Long): Long {
        val values = ContentValues().apply {
            put("name", name)
            put("color", color)
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insertOrThrow("tags", null, values)
    }

    fun updateTag(id: Long, name: String, color: Long) {
        val values = ContentValues().apply {
            put("name", name)
            put("color", color)
        }
        writableDatabase.update("tags", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteTag(id: Long) {
        writableDatabase.delete("tags", "id = ?", arrayOf(id.toString()))
    }

    fun findByHash(hash: String): Boolean = findStickerIdByHash(hash) != null

    fun findStickerIdByHash(hash: String): Long? {
        readableDatabase.rawQuery(
            "SELECT id FROM stickers WHERE content_hash = ? LIMIT 1",
            arrayOf(hash),
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getLong(0) else null
        }
    }

    fun categoryIdForSticker(stickerId: Long): Long? {
        readableDatabase.rawQuery(
            "SELECT category_id FROM stickers WHERE id = ? LIMIT 1",
            arrayOf(stickerId.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst() || cursor.isNull(0)) return null
            return cursor.getLong(0)
        }
    }

    fun insertSticker(
        fileName: String,
        contentHash: String,
        mimeType: String,
        width: Int,
        height: Int,
        sizeBytes: Long,
        categoryId: Long?,
        createdAt: Long,
    ): Long {
        val values = ContentValues().apply {
            put("file_name", fileName)
            put("content_hash", contentHash)
            put("mime_type", mimeType)
            put("width", width)
            put("height", height)
            put("size_bytes", sizeBytes)
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
            put("created_at", createdAt)
        }
        return writableDatabase.insertOrThrow("stickers", null, values)
    }

    fun setCategory(stickerIds: Collection<Long>, categoryId: Long?) {
        if (stickerIds.isEmpty()) return
        val values = ContentValues().apply {
            if (categoryId == null) putNull("category_id") else put("category_id", categoryId)
        }
        writableDatabase.update(
            "stickers",
            values,
            "id IN (${placeholders(stickerIds.size)})",
            stickerIds.map(Long::toString).toTypedArray(),
        )
    }

    fun updateStickerCategory(stickerId: Long, categoryId: Long?) {
        setCategory(listOf(stickerId), categoryId)
    }

    fun addTags(stickerIds: Collection<Long>, tagIds: Collection<Long>) {
        if (stickerIds.isEmpty() || tagIds.isEmpty()) return
        writableDatabase.beginTransaction()
        try {
            stickerIds.forEach { stickerId ->
                tagIds.forEach { tagId ->
                    val values = ContentValues().apply {
                        put("sticker_id", stickerId)
                        put("tag_id", tagId)
                    }
                    writableDatabase.insertWithOnConflict(
                        "sticker_tags",
                        null,
                        values,
                        SQLiteDatabase.CONFLICT_IGNORE,
                    )
                }
            }
            writableDatabase.setTransactionSuccessful()
        } finally {
            writableDatabase.endTransaction()
        }
    }

    fun setTags(stickerId: Long, tagIds: Collection<Long>) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("sticker_tags", "sticker_id = ?", arrayOf(stickerId.toString()))
            tagIds.forEach { tagId ->
                val values = ContentValues().apply {
                    put("sticker_id", stickerId)
                    put("tag_id", tagId)
                }
                writableDatabase.insertOrThrow("sticker_tags", null, values)
            }
            writableDatabase.setTransactionSuccessful()
        } finally {
            writableDatabase.endTransaction()
        }
    }

    fun deleteStickers(stickerIds: Collection<Long>): List<String> {
        if (stickerIds.isEmpty()) return emptyList()
        val args = stickerIds.map(Long::toString).toTypedArray()
        val files = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT file_name FROM stickers WHERE id IN (${placeholders(stickerIds.size)})",
            args,
        ).use { cursor ->
            while (cursor.moveToNext()) files += cursor.getString(0)
        }
        writableDatabase.delete(
            "stickers",
            "id IN (${placeholders(stickerIds.size)})",
            args,
        )
        return files
    }

    private fun placeholders(count: Int): String = List(count) { "?" }.joinToString(",")

    companion object {
        private const val DATABASE_NAME = "sticker_box.db"
        private const val DATABASE_VERSION = 1
    }
}
