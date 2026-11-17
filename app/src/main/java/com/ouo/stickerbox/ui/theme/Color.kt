package com.ouo.stickerbox.ui.theme

import androidx.compose.ui.graphics.Color

val Coral = Color(0xFFFF6B4A)
val CoralDeep = Color(0xFFE95535)
val CoralSoft = Color(0xFFFFE8E0)
val Apricot = Color(0xFFFFD8C4)
val Cream = Color(0xFFFFF9F4)
val Paper = Color(0xFFFFFDFB)
val White = Color(0xFFFFFFFF)
val Ink = Color(0xFF251D19)
val InkSoft = Color(0xFF5F514A)
val Muted = Color(0xFF988A81)
val Line = Color(0xFFEFE4DC)
val Sand = Color(0xFFF7EEE7)
val Mint = Color(0xFF3F9C89)
val MintSoft = Color(0xFFE4F4EF)
val Lemon = Color(0xFFFFD66B)
val Danger = Color(0xFFD84B4B)
val DangerSoft = Color(0xFFFFE8E8)
val ViewerBackground = Color(0xFF141110)
val ViewerPanel = Color(0xFF201C19)
val ViewerMuted = Color(0xFFB9ADA5)

val StickerPalette: List<Long> = listOf(
    0xFFFF6B4A,
    0xFFF1A13A,
    0xFF3F9C89,
    0xFF5B84D7,
    0xFF9B6CD6,
    0xFFDF6A8D,
    0xFF5A9C5F,
    0xFF8C7A69,
)

fun Long.paletteColor(): Color = Color(this)
