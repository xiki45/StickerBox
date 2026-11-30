package com.ouo.stickerbox.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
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
import com.ouo.stickerbox.ui.theme.Coral
import com.ouo.stickerbox.ui.theme.CoralDeep
import com.ouo.stickerbox.ui.theme.CoralSoft
import com.ouo.stickerbox.ui.theme.Ink
import com.ouo.stickerbox.ui.theme.InkSoft
import com.ouo.stickerbox.ui.theme.Line
import com.ouo.stickerbox.ui.theme.Muted
import com.ouo.stickerbox.ui.theme.Paper
import com.ouo.stickerbox.ui.theme.Sand
import com.ouo.stickerbox.ui.theme.White
import com.ouo.stickerbox.ui.theme.paletteColor
import java.io.File
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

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
    val borderColor by animateColorAsState(
        targetValue = if (selected) Coral else Line,
        label = "stickerBorder",
    )
    val overlayColor by animateColorAsState(
        targetValue = if (selected) Coral.copy(alpha = 0.08f) else Color.Transparent,
        label = "stickerOverlay",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        shape = RoundedCornerShape(20.dp),
        color = Paper,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 4.dp else 1.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(RoundedCornerShape(16.dp))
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
                    shape = RoundedCornerShape(7.dp),
                    color = Ink.copy(alpha = 0.78f),
                ) {
                    Text(
                        text = "GIF",
                        color = White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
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
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .drawBehind {
                val tile = 9.dp.toPx()
                val a = Color(0xFFFCF6F1)
                val b = Color(0xFFFFFDFB)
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

@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(17.dp),
        color = White,
        border = BorderStroke(1.dp, Line),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(9.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
                cursorBrush = SolidColor(Coral),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                decorationBox = { innerTextField ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                "搜索标签或分类",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Muted,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Sand)
                        .clickableNoRipple { onQueryChange("") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "清空搜索",
                        tint = Muted,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun FilterButton(activeCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(17.dp),
        color = if (activeCount > 0) CoralSoft else White,
        border = BorderStroke(1.dp, if (activeCount > 0) Coral.copy(alpha = 0.4f) else Line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.Tune,
                contentDescription = "筛选",
                tint = if (activeCount > 0) CoralDeep else InkSoft,
                modifier = Modifier.size(20.dp),
            )
            if (activeCount > 0) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .clip(CircleShape)
                        .background(Coral),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("$activeCount", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    color: Color?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAll: Boolean = false,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(13.dp),
        color = if (selected) Ink else White,
        border = BorderStroke(1.dp, if (selected) Ink else Line),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isAll) {
                Icon(
                    Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = if (selected) White else Coral,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(6.dp))
            } else if (color != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (selected) White else color),
                )
                Spacer(Modifier.width(7.dp))
            } else {
                Icon(
                    Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = if (selected) White else Muted,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                label,
                color = if (selected) White else InkSoft,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ActiveTagChip(name: String, color: Color, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(11.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 9.dp, end = 5.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(5.dp))
            Text(name, color = InkSoft, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(2.dp))
            Icon(
                Icons.Rounded.Close,
                contentDescription = "移除标签筛选",
                tint = Muted,
                modifier = Modifier
                    .size(15.dp)
                    .clickableNoRipple(onClick = onRemove)
                    .padding(1.dp),
            )
        }
    }
}

@Composable
fun CategoryMosaic(
    stickers: List<Sticker>,
    category: Category,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(17.dp))
            .background(category.color.paletteColor().copy(alpha = 0.10f)),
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
            .background(Sand),
        play = false,
    )
}

@Composable
fun CountBadge(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(9.dp),
        color = Sand,
    ) {
        Text(
            text,
            color = InkSoft,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick,
    )
}
