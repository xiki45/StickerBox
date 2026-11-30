@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.ouo.stickerbox.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.request.ImageRequest
import com.ouo.stickerbox.data.Category
import com.ouo.stickerbox.data.Sticker
import com.ouo.stickerbox.data.Tag
import com.ouo.stickerbox.ui.components.CategoryPickerSheet
import com.ouo.stickerbox.ui.components.ConfirmDeleteDialog
import com.ouo.stickerbox.ui.components.PausableGifImage
import com.ouo.stickerbox.ui.components.TagPickerSheet
import com.ouo.stickerbox.ui.theme.ViewerBackground
import com.ouo.stickerbox.ui.theme.ViewerMuted
import com.ouo.stickerbox.ui.theme.ViewerPanel
import com.ouo.stickerbox.ui.theme.White
import com.ouo.stickerbox.ui.theme.paletteColor
import com.ouo.stickerbox.util.formatDate
import com.ouo.stickerbox.util.formatMimeLabel
import com.ouo.stickerbox.util.formatSize
import java.io.File

@Composable
fun StickerViewer(
    sticker: Sticker,
    categories: List<Category>,
    tags: List<Tag>,
    onClose: () -> Unit,
    onSetCategory: (Long?) -> Unit,
    onSetTags: (Set<Long>) -> Unit,
    onSaveToGallery: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showTagPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val categoryColor = categories.firstOrNull { it.id == sticker.categoryId }?.color?.paletteColor()
    var scale by remember(sticker.id) { mutableFloatStateOf(1f) }
    var offset by remember(sticker.id) { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    fun clampOffset(candidate: Offset, currentScale: Float): Offset {
        val maxX = ((currentScale - 1f) * containerSize.width / 2f).coerceAtLeast(0f)
        val maxY = ((currentScale - 1f) * containerSize.height / 2f).coerceAtLeast(0f)
        return Offset(
            candidate.x.coerceIn(-maxX, maxX),
            candidate.y.coerceIn(-maxY, maxY),
        )
    }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val newScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = newScale
        offset = if (newScale <= 1.001f) Offset.Zero else clampOffset(offset + panChange, newScale)
    }

    BackHandler(onBack = onClose)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ViewerBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = White.copy(alpha = 0.10f),
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Spacer(Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "表情预览",
                        style = MaterialTheme.typography.titleMedium,
                        color = White,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (sticker.isGif) "GIF 动图 · 双指缩放" else "静态图片 · 双指缩放",
                        style = MaterialTheme.typography.bodySmall,
                        color = ViewerMuted,
                    )
                }
                Surface(
                    onClick = onSaveToGallery,
                    shape = CircleShape,
                    color = White.copy(alpha = 0.10f),
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.SaveAlt,
                            contentDescription = "保存到相册",
                            tint = White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Spacer(Modifier.width(9.dp))
                Surface(
                    onClick = { showDeleteConfirm = true },
                    shape = CircleShape,
                    color = Color(0xFF351D1B),
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "删除",
                            tint = Color(0xFFFF8C7A),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clipToBounds()
                    .onSizeChanged { containerSize = it },
                contentAlignment = Alignment.Center,
            ) {
                val imageRequest = remember(context, sticker.filePath) {
                    ImageRequest.Builder(context)
                        .data(File(sticker.filePath))
                        .crossfade(150)
                        .build()
                }
                PausableGifImage(
                    model = imageRequest,
                    contentDescription = if (sticker.isGif) "GIF 表情预览" else "表情预览",
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y,
                        )
                        .pointerInput(sticker.id) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.05f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.4f
                                    }
                                },
                            )
                        }
                        .transformable(transformState),
                )
                if (sticker.isGif) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 18.dp, top = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = White.copy(alpha = 0.12f),
                    ) {
                        Text(
                            "GIF",
                            color = White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                if (scale > 1.05f) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = White.copy(alpha = 0.10f),
                    ) {
                        Text(
                            "双击还原",
                            color = ViewerMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            DetailPanel(
                sticker = sticker,
                categoryColor = categoryColor,
                onCategoryClick = { showCategoryPicker = true },
                onTagsClick = { showTagPicker = true },
            )
        }
    }

    if (showCategoryPicker) {
        CategoryPickerSheet(
            categories = categories,
            selectedCategoryId = sticker.categoryId,
            onPick = { categoryId ->
                onSetCategory(categoryId)
                showCategoryPicker = false
            },
            onDismiss = { showCategoryPicker = false },
        )
    }

    if (showTagPicker) {
        TagPickerSheet(
            tags = tags,
            initialSelected = sticker.tags.map { it.id }.toSet(),
            title = "编辑标签",
            subtitle = "选择要贴在表情上的标签",
            confirmLabel = "保存标签",
            onConfirm = onSetTags,
            onDismiss = { showTagPicker = false },
        )
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "删除这张表情？",
            message = "图片将从应用私有目录中永久删除，无法恢复。",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = onDelete,
        )
    }
}

@Composable
private fun DetailPanel(
    sticker: Sticker,
    categoryColor: Color?,
    onCategoryClick: () -> Unit,
    onTagsClick: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = ViewerPanel,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 18.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("分类", color = ViewerMuted, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(5.dp))
                    Surface(
                        onClick = onCategoryClick,
                        shape = RoundedCornerShape(11.dp),
                        color = White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, White.copy(alpha = 0.10f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        categoryColor ?: ViewerMuted,
                                    ),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                sticker.categoryName ?: "未分类",
                                color = White,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = ViewerMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text("添加于", color = ViewerMuted, style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.height(7.dp))
                    Text(
                        formatDate(sticker.createdAt),
                        color = White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("标签", color = ViewerMuted, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onTagsClick,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = Color(0xFFFFA88F), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("编辑", color = Color(0xFFFFA88F), style = MaterialTheme.typography.labelMedium)
                }
            }
            if (sticker.tags.isEmpty()) {
                Text(
                    "还没有标签，点「编辑」添加",
                    color = ViewerMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    sticker.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = tag.color.paletteColor().copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, tag.color.paletteColor().copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(tag.color.paletteColor()),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    tag.name,
                                    color = White.copy(alpha = 0.9f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(White.copy(alpha = 0.07f)),
            )
            Spacer(Modifier.height(13.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = ViewerMuted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    listOf(
                        formatMimeLabel(sticker.mimeType),
                        "${sticker.width} × ${sticker.height}",
                        formatSize(context, sticker.sizeBytes),
                    ).joinToString("  ·  "),
                    color = ViewerMuted,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}
