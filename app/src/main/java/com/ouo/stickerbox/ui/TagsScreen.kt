package com.ouo.stickerbox.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ouo.stickerbox.data.Tag
import com.ouo.stickerbox.ui.components.ConfirmDeleteDialog
import com.ouo.stickerbox.ui.components.EmptyCollection
import com.ouo.stickerbox.ui.components.NameColorDialog
import com.ouo.stickerbox.ui.theme.Cream
import com.ouo.stickerbox.ui.theme.Ink
import com.ouo.stickerbox.ui.theme.InkSoft
import com.ouo.stickerbox.ui.theme.Line
import com.ouo.stickerbox.ui.theme.Muted
import com.ouo.stickerbox.ui.theme.Paper
import com.ouo.stickerbox.ui.theme.Sand
import com.ouo.stickerbox.ui.theme.White
import com.ouo.stickerbox.ui.theme.paletteColor

@Composable
fun TagsScreen(
    state: UiState,
    onOpenTag: (Long) -> Unit,
    onAddTag: (String, Long) -> Unit,
    onUpdateTag: (Long, String, Long) -> Unit,
    onDeleteTag: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTag by remember { mutableStateOf<Tag?>(null) }
    var deletingTag by remember { mutableStateOf<Tag?>(null) }
    val usageCounts = remember(state.stickers) {
        val counts = mutableMapOf<Long, Int>()
        state.stickers.forEach { sticker ->
            sticker.tags.forEach { tag -> counts[tag.id] = (counts[tag.id] ?: 0) + 1 }
        }
        counts
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFFFFF3EB),
                    0.26f to Cream,
                    1f to Cream,
                ),
            )
            .statusBarsPadding(),
    ) {
        CollectionHeader(
            title = "标签",
            subtitle = "跨分类标记，快速找图",
            countText = "${state.tags.size} 个标签",
            icon = Icons.Rounded.Sell,
            onAdd = { showAddDialog = true },
        )

        if (state.tags.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 90.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyCollection(
                    title = "还没有标签",
                    description = "用「好笑」「猫猫」「工作」这些标签，\n把散落在不同分类里的表情串起来。",
                    actionLabel = "新建标签",
                    onAction = { showAddDialog = true },
                    icon = Icons.Rounded.Label,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 98.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Sand.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Label,
                                contentDescription = null,
                                tint = Muted,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "点击标签即可筛选全部表情",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted,
                            )
                        }
                    }
                }
                items(state.tags, key = { it.id }) { tag ->
                    TagRow(
                        tag = tag,
                        count = usageCounts[tag.id] ?: 0,
                        onClick = { onOpenTag(tag.id) },
                        onEdit = { editingTag = tag },
                        onDelete = { deletingTag = tag },
                    )
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            "标签不会改变图片本身，只会让它们更容易被找到",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        NameColorDialog(
            title = "新建标签",
            label = "标签名称",
            placeholder = "例如：猫猫",
            maxLength = 16,
            existingNames = state.tags.map { it.name }.toSet(),
            confirmLabel = "创建",
            onDismiss = { showAddDialog = false },
            onConfirm = { name, color ->
                onAddTag(name, color)
                showAddDialog = false
            },
        )
    }

    editingTag?.let { tag ->
        NameColorDialog(
            title = "编辑标签",
            label = "标签名称",
            placeholder = "标签名称",
            maxLength = 16,
            initialName = tag.name,
            initialColor = tag.color,
            existingNames = state.tags.filter { it.id != tag.id }.map { it.name }.toSet(),
            onDismiss = { editingTag = null },
            onConfirm = { name, color ->
                onUpdateTag(tag.id, name, color)
                editingTag = null
            },
        )
    }

    deletingTag?.let { tag ->
        val count = usageCounts[tag.id] ?: 0
        ConfirmDeleteDialog(
            title = "删除标签「${tag.name}」？",
            message = if (count > 0) {
                "这个标签会从 $count 张表情上移除，但表情本身会保留。"
            } else {
                "这个标签将被永久删除。"
            },
            onDismiss = { deletingTag = null },
            onConfirm = { onDeleteTag(tag.id) },
        )
    }
}

@Composable
private fun TagRow(
    tag: Tag,
    count: Int,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val color = tag.color.paletteColor()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(21.dp),
        color = Paper,
        border = BorderStroke(1.dp, Line.copy(alpha = 0.8f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 13.dp, end = 5.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    tag.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (count == 0) "还没有表情使用" else "$count 张表情",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.MoreHoriz,
                        contentDescription = "标签菜单",
                        tint = Muted,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = Paper,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text("编辑标签", color = Ink) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = InkSoft) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("删除标签", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}
