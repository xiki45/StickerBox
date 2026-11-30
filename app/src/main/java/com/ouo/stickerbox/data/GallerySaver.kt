package com.ouo.stickerbox.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import java.io.File

/**
 * 把私有目录里的表情写进系统相册。
 *
 * - **Android 10+**：MediaStore + `RELATIVE_PATH`，直接写 `Pictures/StickerBox`，
 *   全程不需要任何权限（分区存储），过程中用 `IS_PENDING` 占位，写完再发布，
 *   相册不会看到半截文件。
 * - **Android 8/9**：没有分区存储，只能先落到公共 Pictures 目录再通知
 *   MediaScanner 收录。这条路径需要 `WRITE_EXTERNAL_STORAGE`，Manifest 里用
 *   `maxSdkVersion="28"` 把权限限制在老系统上。
 *
 * 全程只做字节复制，不重新编码：GIF 的动画帧、PNG 的透明通道原样保留。
 */
class GallerySaver(context: Context) {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    /** 成功与否只影响计数和提示，异常一律吞掉当失败，不让单张图片打断整批保存。 */
    fun save(source: File, mimeType: String, displayName: String): Boolean {
        if (!source.isFile) return false
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStore(source, mimeType, displayName)
            } else {
                saveToPublicPictures(source, mimeType, displayName)
            }
        } catch (e: Exception) {
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToMediaStore(source: File, mimeType: String, displayName: String): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType.ifBlank { DEFAULT_MIME })
            put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000L)
            put(MediaStore.Images.Media.RELATIVE_PATH, RELATIVE_PATH)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return false

        var written = false
        try {
            resolver.openOutputStream(uri)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output, DEFAULT_BUFFER_SIZE) }
                written = true
            }
        } catch (e: Exception) {
            written = false
        }
        if (!written) {
            runCatching { resolver.delete(uri, null, null) }
            return false
        }

        // 发布这条记录，相册才会真正显示它；若更新失败需清理残留的 pending 记录。
        val published = runCatching {
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                null,
                null,
            ) > 0
        }.getOrDefault(false)
        if (!published) {
            runCatching { resolver.delete(uri, null, null) }
            return false
        }
        return true
    }

    @Suppress("DEPRECATION")
    private fun saveToPublicPictures(source: File, mimeType: String, displayName: String): Boolean {
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            ALBUM,
        )
        if (!directory.isDirectory && !directory.mkdirs()) return false

        var target = File(directory, displayName)
        var suffix = 1
        while (target.exists()) {
            target = File(directory, GalleryNaming.withSuffix(displayName, suffix))
            suffix++
        }

        return try {
            source.inputStream().use { input ->
                target.outputStream().use { output -> input.copyTo(output, DEFAULT_BUFFER_SIZE) }
            }
            // 老系统必须显式通知扫描，否则文件在磁盘上但相册里看不到。
            MediaScannerConnection.scanFile(
                appContext,
                arrayOf(target.absolutePath),
                arrayOf(mimeType.ifBlank { DEFAULT_MIME }),
                null,
            )
            true
        } catch (e: Exception) {
            runCatching { target.delete() }
            false
        }
    }

    companion object {
        const val ALBUM = "StickerBox"

        /** 提示文案里给用户看的路径。 */
        const val ALBUM_DISPLAY = "Pictures/$ALBUM"

        // android.jar 里的字段是桩，拿不到编译期常量值，只能用 val。
        private val RELATIVE_PATH = "${Environment.DIRECTORY_PICTURES}/$ALBUM"
        private const val DEFAULT_MIME = "image/jpeg"
    }
}
