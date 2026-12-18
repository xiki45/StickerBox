package com.ouo.stickerbox.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Material 3 基准色（种子色为珊瑚橙）。
 *
 * 浅色与深色色板按 M3 色调映射规则定义。运行时在支持动态取色的设备上，
 * [StickerBoxTheme] 会优先使用系统壁纸取色的 dynamicLightColorScheme /
 * dynamicDarkColorScheme，本文件中的静态色板作为回退方案。
 */

// ── 静态回退色板：浅色 ──
val LightPrimary = Color(0xFFA23A20)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFFDBC9)
val LightOnPrimaryContainer = Color(0xFF7A2A12)
val LightSecondary = Color(0xFF5A5F5B)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFDEE3DE)
val LightOnSecondaryContainer = Color(0xFF424844)
val LightTertiary = Color(0xFF3F6B74)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFC2EAF3)
val LightOnTertiaryContainer = Color(0xFF1A4B53)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF93000A)
val LightBackground = Color(0xFFFFF8F5)
val LightOnBackground = Color(0xFF251915)
val LightSurface = Color(0xFFFFF8F5)
val LightOnSurface = Color(0xFF251915)
val LightSurfaceVariant = Color(0xFFF0DED4)
val LightOnSurfaceVariant = Color(0xFF52443C)
val LightOutline = Color(0xFF85736A)
val LightOutlineVariant = Color(0xFFD8C3B6)
val LightScrim = Color(0xFF000000)
val LightSurfaceBright = Color(0xFFFFF8F5)
val LightSurfaceContainer = Color(0xFFFDEEE5)
val LightSurfaceContainerHigh = Color(0xFFF7E8DF)
val LightSurfaceContainerHighest = Color(0xFFF1E2D8)
val LightSurfaceContainerLow = Color(0xFFFFF3ED)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceDim = Color(0xFFE8D8CD)
val LightInverseSurface = Color(0xFF382E29)
val LightInverseOnSurface = Color(0xFFFFEEE6)
val LightInversePrimary = Color(0xFFFFB59D)

// ── 静态回退色板：深色 ──
val DarkPrimary = Color(0xFFFFB59D)
val DarkOnPrimary = Color(0xFF5F1903)
val DarkPrimaryContainer = Color(0xFF82280E)
val DarkOnPrimaryContainer = Color(0xFFFFDBC9)
val DarkSecondary = Color(0xFFC2C8C2)
val DarkOnSecondary = Color(0xFF2C322D)
val DarkSecondaryContainer = Color(0xFF424844)
val DarkOnSecondaryContainer = Color(0xFFDEE3DE)
val DarkTertiary = Color(0xFFA6CDE0)
val DarkOnTertiary = Color(0xFF0D3A42)
val DarkTertiaryContainer = Color(0xFF1F4E58)
val DarkOnTertiaryContainer = Color(0xFFC2EAF3)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)
val DarkBackground = Color(0xFF1D1713)
val DarkOnBackground = Color(0xFFF0DFD7)
val DarkSurface = Color(0xFF1D1713)
val DarkOnSurface = Color(0xFFF0DFD7)
val DarkSurfaceVariant = Color(0xFF52443C)
val DarkOnSurfaceVariant = Color(0xFFD7C3B8)
val DarkOutline = Color(0xFF9E8C82)
val DarkOutlineVariant = Color(0xFF52443C)
val DarkScrim = Color(0xFF000000)
val DarkSurfaceBright = Color(0xFF453A35)
val DarkSurfaceContainer = Color(0xFF2A211C)
val DarkSurfaceContainerHigh = Color(0xFF352A25)
val DarkSurfaceContainerHighest = Color(0xFF40342E)
val DarkSurfaceContainerLow = Color(0xFF241C18)
val DarkSurfaceContainerLowest = Color(0xFF120D0A)
val DarkSurfaceDim = Color(0xFF1D1713)
val DarkInverseSurface = Color(0xFFF0DFD7)
val DarkInverseOnSurface = Color(0xFF382E29)
val DarkInversePrimary = Color(0xFFA64022)

// 预览页保持近黑背景，深浅模式下均可读。
val ViewerBackground = Color(0xFF141110)
val ViewerPanel = Color(0xFF201C19)
val ViewerMuted = Color(0xFFB9ADA5)

// 用户自定义分类 / 标签颜色（业务数据，非主题角色）。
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
