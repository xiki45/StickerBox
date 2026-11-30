package com.ouo.stickerbox.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreHoriz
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
import com.ouo.stickerbox.data.Category
import com.ouo.stickerbox.data.Sticker
import com.ouo.stickerbox.ui.components.CategoryMosaic
import com.ouo.stickerbox.ui.components.ConfirmDeleteDialog
import com.ouo.stickerbox.ui.components.EmptyCollection
import com.ouo.stickerbox.ui.components.NameColorDialog
import com.ouo.stickerbox.ui.theme.Coral
import com.ouo.stickerbox.ui.theme.CoralSoft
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
fun CategoriesScreen(
    state: UiState,
    onOpenCategory: (Long) -> Unit,
    onAddCategory: (String, Long) -> Unit,
    onUpdateCategory: (Long, String, Long) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deletingCategory by remember { mutableStateOf<Category?>(null) }
    val stickersByCategory = remember(state.stickers) { state.stickers.groupBy { it.categoryId } }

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
            title = "分类",
            subtitle = "把表情收进不同的小抽屉",
            countText = "${state.categories.size} 个分类",
            icon = Icons.Rounded.Folder,
            onAdd = { showAddDialog = true },
        )

        if (state.categories.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 90.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyCollection(
                    title = "还没有分类",
                    description = "创建「日常」「动物」或任何你喜欢的分类，\n让找表情这件事更轻松。",
                    actionLabel = "新建分类",
                    onAction = { showAddDialog = true },
                    icon = Icons.Rounded.Folder,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 98.dp),
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                items(state.categories, key = { it.id }) { category ->
                    CategoryCard(
                        category = category,
                        stickers = stickersByCategory[category.id].orEmpty(),
                        onOpen = { onOpenCategory(category.id) },
                        onEdit = { editingCategory = category },
                        onDelete = { deletingCategory = category },
                    )
                }
                item {
                    AddCategoryCard(onClick = { showAddDialog = true })
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = Muted.copy(alpha = 0.7f),
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            "点击卡片查看该分类下的表情 · 删除分类不会删除表情",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        NameColorDialog(
            title = "新建分类",
            label = "分类名称",
            placeholder = "例如：日常表情",
            maxLength = 24,
            existingNames = state.categories.map { it.name }.toSet(),
            confirmLabel = "创建",
            onDismiss = { showAddDialog = false },
            onConfirm = { name, color ->
                onAddCategory(name, color)
                showAddDialog = false
            },
        )
    }

    editingCategory?.let { category ->
        NameColorDialog(
            title = "编辑分类",
            label = "分类名称",
            placeholder = "分类名称",
            maxLength = 24,
            initialName = category.name,
            initialColor = category.color,
            existingNames = state.categories.filter { it.id != category.id }.map { it.name }.toSet(),
            onDismiss = { editingCategory = null },
            onConfirm = { name, color ->
                onUpdateCategory(category.id, name, color)
                editingCategory = null
            },
        )
    }

    deletingCategory?.let { category ->
        val count = stickersByCategory[category.id]?.size ?: 0
        ConfirmDeleteDialog(
            title = "删除分类「${category.name}」？",
            message = if (count > 0) {
                "分类中的 $count 张表情不会被删除，它们将移动到「未分类」。"
            } else {
                "这个分类将被永久删除。"
            },
            onDismiss = { deletingCategory = null },
            onConfirm = { onDeleteCategory(category.id) },
        )
    }
}

@Composable
fun CollectionHeader(
    title: String,
    subtitle: String,
    countText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(CoralSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Coral, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                color = Ink,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.4).sp,
            )
            Text(
                "$subtitle · $countText",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            onClick = onAdd,
            shape = RoundedCornerShape(15.dp),
            color = Ink,
            modifier = Modifier.size(46.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = "新建", tint = White, modifier = Modifier.size(23.dp))
            }
        }
    }
}

@Composable
private fun CategoryCard(
    category: Category,
    stickers: List<Sticker>,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(24.dp),
        color = Paper,
        border = BorderStroke(1.dp, Line.copy(alpha = 0.8f)),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            CategoryMosaic(
                stickers = stickers.take(3),
                category = category,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.22f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 7.dp, end = 2.dp, top = 7.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(category.color.paletteColor()),
                )
                Spacer(Modifier.width(7.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        category.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "${stickers.size} 张",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted,
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.MoreHoriz,
                            contentDescription = "分类菜单",
                            tint = Muted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = Paper,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text("编辑分类", color = Ink) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = InkSoft) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("删除分类", color = MaterialTheme.colorScheme.error) },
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
}

@Composable
private fun AddCategoryCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = Sand.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, Line),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.79f),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = Coral, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(11.dp))
            Text("新建分类", style = MaterialTheme.typography.titleSmall, color = InkSoft, fontWeight = FontWeight.SemiBold)
        }
    }
}
