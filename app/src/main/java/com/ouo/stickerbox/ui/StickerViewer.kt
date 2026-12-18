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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.request.ImageRequest
import com.ouo.stickerbox.data.Category
import com.ouo.stickerbox.data.Sticker
import com.ouo.stickerbox.data.Tag
import com.ouo.stickerbox.ui.components.CategoryPickerSheet
import com.ouo.stickerbox.ui.components.ConfirmDeleteDialog
import com.ouo.stickerbox.ui.components.PausableGifImage
import com.ouo.stickerbox.ui.components.TagPickerSheet
import com.ouo.stickerbox.ui.theme.DarkOnSecondaryContainer
import com.ouo.stickerbox.ui.theme.DarkPrimary
import com.ouo.stickerbox.ui.theme.DarkSecondaryContainer
import com.ouo.stickerbox.ui.theme.ViewerBackground
import com.ouo.stickerbox.ui.theme.ViewerMuted
import com.ouo.stickerbox.ui.theme.ViewerPanel
import com.ouo.stickerbox.ui.theme.paletteColor
import com.ouo.stickerbox.util.formatDate
import com.ouo.stickerbox.util.formatMimeLabel
import com.ouo.stickerbox.util.formatSize
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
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
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "表情预览",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            if (sticker.isGif) "GIF 动图 · 双指缩放" else "静态图片 · 双指缩放",
                            style = MaterialTheme.typography.bodySmall,
                            color = ViewerMuted,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSaveToGallery, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.SaveAlt,
                            contentDescription = "保存到相册",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "删除",
                            tint = Color(0xFFFF8C7A),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ViewerBackground,
                    scrolledContainerColor = ViewerBackground,
                ),
            )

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
                            .padding(start = 16.dp, top = 6.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color.White.copy(alpha = 0.12f),
                    ) {
                        Text(
                            "GIF",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                if (scale > 1.05f) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.10f),
                    ) {
                        Text(
                            "双击还原",
                            color = ViewerMuted,
                            style = MaterialTheme.typography.labelSmall,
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
                .padding(horizontal = 24.dp)
                .padding(top = 20.dp, bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("分类", color = ViewerMuted, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    FilledTonalButton(
                        onClick = onCategoryClick,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = DarkSecondaryContainer,
                            contentColor = DarkOnSecondaryContainer,
                        ),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(categoryColor ?: ViewerMuted),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            sticker.categoryName ?: "未分类",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text("添加于", color = ViewerMuted, style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        formatDate(sticker.createdAt),
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("标签", color = ViewerMuted, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = onTagsClick,
                    colors = ButtonDefaults.textButtonColors(contentColor = DarkPrimary),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("编辑", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (sticker.tags.isEmpty()) {
                Text(
                    "还没有标签，点「编辑」添加",
                    color = ViewerMuted,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    sticker.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tag.color.paletteColor().copy(alpha = 0.20f),
                            border = BorderStroke(1.dp, tag.color.paletteColor().copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(tag.color.paletteColor()),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    tag.name,
                                    color = Color.White.copy(alpha = 0.9f),
                                    style = MaterialTheme.typography.labelLarge,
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
                    .background(Color.White.copy(alpha = 0.08f)),
            )
            Spacer(Modifier.height(13.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = ViewerMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    listOf(
                        formatMimeLabel(sticker.mimeType),
                        "${sticker.width} × ${sticker.height}",
                        formatSize(context, sticker.sizeBytes),
                    ).joinToString("  ·  "),
                    color = ViewerMuted,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
