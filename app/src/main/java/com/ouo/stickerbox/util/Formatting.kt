package com.ouo.stickerbox.util

import android.content.Context
import android.text.format.Formatter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)

fun formatSize(context: Context, bytes: Long): String =
    Formatter.formatShortFileSize(context, bytes)

fun formatDate(timestamp: Long): String =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(DATE_FORMATTER)

fun formatMimeLabel(mimeType: String): String = when (mimeType.lowercase(Locale.ROOT)) {
    "image/jpeg" -> "JPEG"
    "image/png" -> "PNG"
    "image/gif" -> "GIF"
    else -> mimeType.substringAfter('/').uppercase(Locale.ROOT)
}
