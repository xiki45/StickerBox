package com.ouo.stickerbox.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.vectordrawable.graphics.drawable.Animatable2Compat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ouo.stickerbox.data.Category
import com.ouo.stickerbox.data.Sticker
import com.ouo.stickerbox.ui.theme.paletteColor
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StickerCard(
    sticker: Sticker,
    selecting: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    animateGif: Boolean = true,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val borderColor by animateColorAsState(
        targetValue = if (selected) scheme.primary else scheme.outlineVariant,
        label = "stickerBorder",
    )
    val overlayColor by animateColorAsState(
        targetValue = if (selected) scheme.primary.copy(alpha = 0.08f) else Color.Transparent,
        label = "stickerOverlay",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 3.dp else 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    },
                ),
        ) {
            CheckerPattern(Modifier.fillMaxSize())
            val imageRequest = remember(context, sticker.filePath) {
                ImageRequest.Builder(context)
                    .data(File(sticker.filePath))
                    .crossfade(160)
                    .build()
            }
            PausableGifImage(
                model = imageRequest,
                contentDescription = if (sticker.isGif) "GIF 表情" else "表情图片",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(5.dp),
                play = animateGif,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(overlayColor),
            )
            if (sticker.isGif) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(7.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = scheme.inverseSurface.copy(alpha = 0.82f),
                ) {
                    Text(
                        text = "GIF",
                        color = scheme.inverseOnSurface,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }
            if (selecting) {
                SelectionCheck(
                    selected = selected,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp),
                )
            }
        }
    }
}

/**
 * Coil 2 没有“暂停 GIF”的请求参数，只能在拿到 drawable 后手动 start/stop。
 * 这里同时处理 API 28+ 的 AnimatedImageDrawable（被 ScaleDrawable 包一层）
 * 和旧版的 MovieDrawable（Animatable2Compat）。
 *
 * [play] 为 false，或 App 不在前台时暂停动画；滚动时由调用方传 false。
 */
@Composable
fun PausableGifImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    filterQuality: FilterQuality = FilterQuality.Low,
    play: Boolean = true,
) {
    var drawable by remember(model) { mutableStateOf<Drawable?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateAsState()
    val shouldPlay = play && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        contentScale = contentScale,
        filterQuality = filterQuality,
        modifier = modifier,
        onSuccess = { state -> drawable = state.result.drawable },
    )

    LaunchedEffect(drawable, shouldPlay) {
        val target = drawable ?: return@LaunchedEffect
        when (target) {
            is android.graphics.drawable.Animatable -> {
                if (shouldPlay) target.start() else target.stop()
            }
            is Animatable2Compat -> {
                if (shouldPlay) target.start() else target.stop()
            }
        }
    }

    DisposableEffect(drawable) {
        onDispose {
            when (val target = drawable) {
                is android.graphics.drawable.Animatable -> target.stop()
                is Animatable2Compat -> target.stop()
            }
        }
    }
}

@Composable
private fun CheckerPattern(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val a = scheme.surfaceContainerLow
    val b = scheme.surfaceContainerLowest
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .drawBehind {
                val tile = 9.dp.toPx()
                drawRect(b)
                var y = 0f
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) 0f else tile
                    while (x < size.width) {
                        drawRect(
                            color = a,
                            topLeft = Offset(x, y),
                            size = androidx.compose.ui.geometry.Size(
                                width = minOf(tile, size.width - x),
                                height = minOf(tile, size.height - y),
                            ),
                        )
                        x += tile * 2
                    }
                    y += tile
                    row++
                }
            },
    )
}

/** M3 搜索栏：surfaceContainerHighest 容器，56dp 高，胶囊圆角。 */
@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.height(56.dp),
        shape = CircleShape,
        color = scheme.surfaceContainerHighest,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                cursorBrush = SolidColor(scheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                decorationBox = { innerTextField ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                "搜索标签或分类",
                                style = MaterialTheme.typography.bodyLarge,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "清空搜索",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** M3 带角标筛选按钮：固定 48dp 触控区，角标不挤压图标。 */
@Composable
fun FilterButton(activeCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
    ) {
        BadgedBox(
            badge = {
                if (activeCount > 0) {
                    Badge(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                    ) {
                        Text("$activeCount")
                    }
                }
            },
        ) {
            Icon(
                Icons.Rounded.Tune,
                contentDescription = "筛选",
                tint = if (activeCount > 0) scheme.primary else scheme.onSurfaceVariant,
            )
        }
    }
}

/** M3 FilterChip：选中状态为 secondaryContainer + 对勾。 */
@Composable
fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    color: Color?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAll: Boolean = false,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = {
            Text(
                label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            if (isAll) {
                Icon(
                    Icons.AutoMirrored.Rounded.List,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            } else if (color != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            } else {
                Icon(
                    Icons.Rounded.Folder,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        },
        trailingIcon = if (selected) {
            {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        } else null,
        shape = RoundedCornerShape(8.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = Color.Transparent,
        ),
    )
}

/** 已生效的标签筛选：M3 InputChip，整枚芯片可点击移除。 */
@Composable
fun ActiveTagChip(name: String, color: Color, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    InputChip(
        selected = true,
        onClick = onRemove,
        modifier = modifier,
        label = {
            Text(
                name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        },
        trailingIcon = {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "移除标签筛选",
                modifier = Modifier.size(FilterChipDefaults.IconSize),
            )
        },
        shape = RoundedCornerShape(8.dp),
    )
}

@Composable
fun CategoryMosaic(
    stickers: List<Sticker>,
    category: Category,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(category.color.paletteColor().copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        if (stickers.isEmpty()) {
            Icon(
                Icons.Rounded.Folder,
                contentDescription = null,
                tint = category.color.paletteColor().copy(alpha = 0.55f),
                modifier = Modifier.size(38.dp),
            )
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                MosaicImage(
                    sticker = stickers[0],
                    modifier = Modifier
                        .weight(if (stickers.size > 1) 1.35f else 1f)
                        .fillMaxSize(),
                )
                if (stickers.size > 1) {
                    Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                        MosaicImage(
                            sticker = stickers[1],
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                        if (stickers.size > 2) {
                            MosaicImage(
                                sticker = stickers[2],
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MosaicImage(sticker: Sticker, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val imageRequest = remember(context, sticker.filePath) {
        ImageRequest.Builder(context)
            .data(File(sticker.filePath))
            .crossfade(120)
            .build()
    }
    PausableGifImage(
        model = imageRequest,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .padding(1.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        play = false,
    )
}

@Composable
fun CountBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Text(
            text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}
