package com.ouo.stickerbox.data

/**
 * ZIP 条目名的规范化与过滤规则。
 *
 * 这里的逻辑只做字符串处理，不触碰文件系统，方便在 JVM 单测里直接覆盖：
 * 导入时条目名只用于「清单匹配」和「跳过系统垃圾文件」，永远不会作为落盘路径，
 * 所以天然不存在 zip-slip。
 */
internal object ArchiveNames {

    const val MANIFEST_FILE = "stickerbox-backup.json"

    private const val TEMP_PREFIX = ".import-"

    private val IGNORED_FILE_NAMES = setOf(
        ".DS_Store",
        "Thumbs.db",
        "desktop.ini",
        "README.txt",
        "readme.txt",
    )

    /** 统一分隔符，并去掉打包工具可能加上的 `./`、`/` 前缀。 */
    fun normalize(raw: String): String {
        var name = raw.replace('\\', '/')
        while (true) {
            name = when {
                name.startsWith("./") -> name.substring(2)
                name.startsWith('/') -> name.substring(1)
                else -> return name
            }
        }
    }

    /** 清单文件允许出现在根目录或任意子目录，按文件名匹配。 */
    fun isManifest(name: String): Boolean = name.substringAfterLast('/') == MANIFEST_FILE

    fun isTempFile(name: String): Boolean = name.startsWith(TEMP_PREFIX)

    fun isIgnored(name: String): Boolean {
        val base = name.substringAfterLast('/')
        return name.startsWith("__MACOSX/") ||
            base.startsWith("._") ||
            base in IGNORED_FILE_NAMES
    }
}
