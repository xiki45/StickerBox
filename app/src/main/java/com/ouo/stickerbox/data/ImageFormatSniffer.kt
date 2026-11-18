package com.ouo.stickerbox.data

internal data class ImageFormat(val mimeType: String, val extension: String)

/**
 * 只根据文件头魔数判断格式，不信任扩展名 / MIME。
 * 纯函数实现，便于 JVM 单测覆盖 JPEG / PNG / GIF 与未知数据。
 */
internal object ImageFormatSniffer {

    const val HEADER_SIZE = 12

    private const val MIN_FILE_BYTES = 10L

    private val JPEG = ImageFormat("image/jpeg", "jpg")
    private val PNG = ImageFormat("image/png", "png")
    private val GIF = ImageFormat("image/gif", "gif")

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    )

    /**
     * @param header 从文件开头读到的字节（最多 [HEADER_SIZE] 字节，可能少于该长度）
     * @param totalBytes 文件总长度
     */
    fun sniff(header: ByteArray, totalBytes: Long): ImageFormat? {
        if (totalBytes < MIN_FILE_BYTES) return null
        if (header.size >= 3 &&
            header[0] == 0xFF.toByte() &&
            header[1] == 0xD8.toByte() &&
            header[2] == 0xFF.toByte()
        ) {
            return JPEG
        }
        if (header.size >= PNG_SIGNATURE.size && PNG_SIGNATURE.indices.all { header[it] == PNG_SIGNATURE[it] }) {
            return PNG
        }
        if (header.size >= 6) {
            val gifHeader = String(header, 0, 6, Charsets.US_ASCII)
            if (gifHeader == "GIF87a" || gifHeader == "GIF89a") return GIF
        }
        return null
    }
}
