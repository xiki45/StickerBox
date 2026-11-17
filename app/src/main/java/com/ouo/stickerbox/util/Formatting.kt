package com.ouo.stickerbox.util

import android.content.Context
import android.text.format.Formatter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatSize(context: Context, bytes: Long): String =
    Formatter.formatShortFileSize(context, bytes)

fun formatDate(timestamp: Long): String =
    SimpleDateFormat("yyyy年M月d日", Locale.CHINA).format(Date(timestamp))

fun formatMimeLabel(mimeType: String): String = when (mimeType.lowercase()) {
    "image/jpeg" -> "JPEG"
    "image/png" -> "PNG"
    "image/gif" -> "GIF"
    else -> mimeType.substringAfter('/').uppercase(Locale.ROOT)
}
