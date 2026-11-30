package com.ouo.stickerbox.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 存进相册时的文件命名规则。纯函数，不碰 android.*，可以直接在 JVM 上跑单测。
 *
 * 相册里的名字是给用户看的，所以用「表情坞_时间_序号」这种可读格式：
 * `表情坞_20261122_230412_007.gif`。同一批序号不同，天然不会互相覆盖；
 * 不同批即使落在同一秒，MediaStore 也会自动加 `(1)` 后缀。
 */
object GalleryNaming {

    const val PREFIX = "表情坞"
    private val TIMESTAMP_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.CHINA)
    private const val INDEX_WIDTH = 3

    /** 批次时间戳，一次保存只取一次，一批文件的文件名能整组对得上。 */
    fun timestamp(now: Long = System.currentTimeMillis()): String =
        Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).format(TIMESTAMP_FORMATTER)

    fun fileName(stamp: String, index: Int, extension: String): String =
        "${PREFIX}_${stamp}_${"%0${INDEX_WIDTH}d".format(Locale.ROOT, index)}.$extension"

    /**
     * 相册只认 MIME 决定扩展名，这里按 MIME 推；遇到未知 MIME 退回原文件后缀，
     * 再不行才用 jpg（MediaStore 会用 MIME 字段重新索引，扩展名只是给人看的）。
     */
    fun extensionFor(mimeType: String, sourceName: String): String {
        when (mimeType.lowercase(Locale.ROOT)) {
            "image/jpeg", "image/jpg" -> return "jpg"
            "image/png" -> return "png"
            "image/gif" -> return "gif"
            "image/webp" -> return "webp"
        }
        val fromName = sourceName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return if (fromName.isNotEmpty() && fromName.length <= 5) fromName else "jpg"
    }

    /** Android 8/9 落公共目录时要自己避重名：`xxx.gif` -> `xxx(1).gif`。 */
    fun withSuffix(fileName: String, suffix: Int): String {
        val dot = fileName.lastIndexOf('.')
        return if (dot <= 0) {
            "$fileName($suffix)"
        } else {
            fileName.substring(0, dot) + "($suffix)" + fileName.substring(dot)
        }
    }
}
