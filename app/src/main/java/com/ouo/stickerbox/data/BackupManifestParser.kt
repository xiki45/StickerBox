package com.ouo.stickerbox.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal data class ManifestCategory(
    val name: String,
    val color: Long,
    val createdAt: Long,
)

internal data class ManifestTag(
    val name: String,
    val color: Long,
    val createdAt: Long,
)

internal data class ManifestSticker(
    val file: String,
    val categoryName: String?,
    val tagNames: List<String>,
    val createdAt: Long,
)

internal data class ParsedBackupManifest(
    val categories: List<ManifestCategory>,
    val tags: List<ManifestTag>,
    /** key 是规范化后的条目名。 */
    val stickers: Map<String, ManifestSticker>,
)

/**
 * 只负责把备份清单 JSON 解析成内存对象，不碰数据库、不碰文件系统。
 * 这样既方便 JVM 单测，也让「解析失败」和「落库失败」的边界清晰。
 */
internal object BackupManifestParser {

    const val FORMAT = "stickerbox-backup"
    const val VERSION = 1

    fun parse(raw: String, now: Long = System.currentTimeMillis()): ParsedBackupManifest {
        val root = try {
            JSONObject(raw)
        } catch (e: JSONException) {
            throw StickerArchiveException("备份清单已损坏", e)
        }
        if (root.optString("format") != FORMAT) {
            throw StickerArchiveException("不是表情坞备份清单")
        }
        if (root.optInt("version", 0) > VERSION) {
            throw StickerArchiveException("备份版本过新，请先升级表情坞")
        }

        val categories = mutableListOf<ManifestCategory>()
        val categoryArray = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until categoryArray.length()) {
            val item = categoryArray.optJSONObject(i) ?: continue
            val name = item.optString("name").trim()
            if (name.isEmpty()) continue
            categories += ManifestCategory(
                name = name,
                color = item.optLong("color", DEFAULT_ACCENT),
                createdAt = item.optLong("createdAt", now),
            )
        }

        val tags = mutableListOf<ManifestTag>()
        val tagArray = root.optJSONArray("tags") ?: JSONArray()
        for (i in 0 until tagArray.length()) {
            val item = tagArray.optJSONObject(i) ?: continue
            val name = item.optString("name").trim()
            if (name.isEmpty()) continue
            tags += ManifestTag(
                name = name,
                color = item.optLong("color", DEFAULT_ACCENT),
                createdAt = item.optLong("createdAt", now),
            )
        }

        val stickers = linkedMapOf<String, ManifestSticker>()
        val stickerArray = root.optJSONArray("stickers") ?: JSONArray()
        for (i in 0 until stickerArray.length()) {
            val item = stickerArray.optJSONObject(i) ?: continue
            val file = ArchiveNames.normalize(item.optString("file"))
            if (file.isBlank()) continue
            val tagNames = mutableListOf<String>()
            val itemTags = item.optJSONArray("tags") ?: JSONArray()
            for (j in 0 until itemTags.length()) {
                val tagName = itemTags.optString(j).trim()
                if (tagName.isNotEmpty()) tagNames += tagName
            }
            stickers[file] = ManifestSticker(
                file = file,
                categoryName = item.optString("category").trim().takeIf { it.isNotEmpty() },
                tagNames = tagNames,
                createdAt = item.optLong("createdAt", now),
            )
        }

        return ParsedBackupManifest(categories, tags, stickers)
    }

    private const val DEFAULT_ACCENT = 0xFFFF6B4AL
}
