package com.ouo.stickerbox.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ouo.stickerbox.data.FILTER_UNCATEGORIZED
import com.ouo.stickerbox.data.Sticker
import com.ouo.stickerbox.ui.components.ActiveTagChip
import com.ouo.stickerbox.ui.components.CategoryFilterChip
import com.ouo.stickerbox.ui.components.EmptyLibrary
import com.ouo.stickerbox.ui.components.FilterButton
import com.ouo.stickerbox.ui.components.FilterSheet
import com.ouo.stickerbox.ui.components.MemeLogo
import com.ouo.stickerbox.ui.components.SearchBar
import com.ouo.stickerbox.ui.components.StickerCard
import com.ouo.stickerbox.ui.theme.Coral
import com.ouo.stickerbox.ui.theme.CoralDeep
import com.ouo.stickerbox.ui.theme.Cream
import com.ouo.stickerbox.ui.theme.Ink
import com.ouo.stickerbox.ui.theme.InkSoft
import com.ouo.stickerbox.ui.theme.Line
import com.ouo.stickerbox.ui.theme.Muted
import com.ouo.stickerbox.ui.theme.Paper
import com.ouo.stickerbox.ui.theme.Sand
import com.ouo.stickerbox.ui.theme.White
import com.ouo.stickerbox.ui.theme.paletteColor
import com.ouo.stickerbox.util.formatSize

@Composable
fun LibraryScreen(
    state: UiState,
    onImport: () -> Unit,
    onOpenViewer: (Long) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onLongPress: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterCategory: (Long?) -> Unit,
    onManageCategories: () -> Unit,
    onToggleTagFilter: (Long) -> Unit,
    onClearTagFilters: () -> Unit,
    onGifOnlyChange: (Boolean) -> Unit,
    onResetFilters: () -> Unit,
    onExportArchive: () -> Unit,
    onImportArchive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val visibleIds = remember(state.visibleStickers) { state.visibleStickers.map { it.id }.toSet() }
    val allSelected = visibleIds.isNotEmpty() && state.selectedIds.containsAll(visibleIds)
    val selectedTags = state.tags.filter { it.id in state.tagFilters }
    val uncategorizedCount = remember(state.stickers) { state.stickers.count { it.categoryId == null } }

    LaunchedEffect(state.stickers.firstOrNull()?.id) {
        if (state.stickers.isNotEmpty()) gridState.scrollToItem(0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFFFFF1E8),
                    0.30f to Cream,
                    1f to Cream,
                ),
            )
            .statusBarsPadding(),
    ) {
        if (state.selectionMode) {
            SelectionHeader(
                selectedCount = state.selectedIds.size,
                allSelected = allSelected,
                onClose = onClearSelection,
                onToggleSelectAll = onToggleSelectAll,
            )
        } else {
            LibraryHeader(
                state = state,
                onManageCategories = onManageCategories,
                onExportArchive = onExportArchive,
                onImportArchive = onImportArchive,
            )
            if (state.stickers.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchBar(
                        query = state.query,
                        onQueryChange = onQueryChange,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(9.dp))
                    FilterButton(
                        activeCount = state.tagFilters.size + if (state.gifOnly) 1 else 0,
                        onClick = { showFilterSheet = true },
                    )
                }
                Spacer(Modifier.height(13.dp))
                CategoryFilterRow(
                    state = state,
                    uncategorizedCount = uncategorizedCount,
                    onFilterCategory = onFilterCategory,
                    onManageCategories = onManageCategories,
                )
                AnimatedVisibility(visible = selectedTags.isNotEmpty()) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            item {
                                Text(
                                    "筛选",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Muted,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            items(selectedTags, key = { it.id }) { tag ->
                                ActiveTagChip(
                                    name = tag.name,
                                    color = tag.color.paletteColor(),
                                    onRemove = { onToggleTagFilter(tag.id) },
                                )
                            }
                            item {
                                Text(
                                    "清除",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoralDeep,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onClearTagFilters)
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        when {
            state.loading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = Coral,
                    trackColor = Sand,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(34.dp),
                )
            }

            state.stickers.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                EmptyLibrary(onImport = onImport)
            }

            state.visibleStickers.isEmpty() -> NoMatchingStickers(
                onReset = onResetFilters,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            else -> {
                Spacer(Modifier.height(12.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 105.dp),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 106.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.visibleStickers, key = { it.id }) { sticker ->
                        StickerCard(
                            sticker = sticker,
                            selecting = state.selectionMode,
                            selected = sticker.id in state.selectedIds,
                            onClick = {
                                if (state.selectionMode) {
                                    onToggleSelection(sticker.id)
                                } else {
                                    onOpenViewer(sticker.id)
                                }
                            },
                            onLongClick = {
                                if (!state.selectionMode) onLongPress(sticker.id)
                            },
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        StorageFooter(
                            count = state.visibleStickers.size,
                            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterSheet(
            tags = state.tags,
            selectedTagIds = state.tagFilters,
            gifOnly = state.gifOnly,
            onToggleTag = onToggleTagFilter,
            onGifOnlyChange = onGifOnlyChange,
            onReset = {
                onClearTagFilters()
                onGifOnlyChange(false)
            },
            onDismiss = { showFilterSheet = false },
        )
    }
}

@Composable
private fun LibraryHeader(
    state: UiState,
    onManageCategories: () -> Unit,
    onExportArchive: () -> Unit,
    onImportArchive: () -> Unit,
) {
    var showBackupMenu by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MemeLogo(size = 48)
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "表情坞",
                style = MaterialTheme.typography.headlineMedium,
                color = Ink,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = Muted,
                    modifier = Modifier.size(11.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${state.stickers.size} 张 · 仅存本机",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
        }
        if (state.stickers.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = White.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, Line.copy(alpha = 0.9f)),
            ) {
                Text(
                    text = formatSize(androidx.compose.ui.platform.LocalContext.current, state.totalBytes),
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSoft,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
        }
        Box {
            IconButton(
                onClick = { showBackupMenu = true },
                enabled = !state.archiveBusy,
                modifier = Modifier.size(42.dp),
            ) {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = "备份与恢复",
                    tint = Muted,
                    modifier = Modifier.size(22.dp),
                )
            }
            DropdownMenu(
                expanded = showBackupMenu,
                onDismissRequest = { showBackupMenu = false },
                shape = RoundedCornerShape(18.dp),
                containerColor = Paper,
            ) {
                DropdownMenuItem(
                    text = { Text("导出 ZIP 备份", fontWeight = FontWeight.SemiBold, color = Ink) },
                    leadingIcon = {
                        Icon(Icons.Rounded.IosShare, contentDescription = null, tint = Coral)
                    },
                    onClick = {
                        showBackupMenu = false
                        onExportArchive()
                    },
                )
                DropdownMenuItem(
                    text = { Text("从 ZIP 导入", fontWeight = FontWeight.SemiBold, color = Ink) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Unarchive, contentDescription = null, tint = Coral)
                    },
                    onClick = {
                        showBackupMenu = false
                        onImportArchive()
                    },
                )
            }
        }
    }
}

@Composable
private fun SelectionHeader(
    selectedCount: Int,
    allSelected: Boolean,
    onClose: () -> Unit,
    onToggleSelectAll: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onClose,
            shape = CircleShape,
            color = Sand,
            modifier = Modifier.size(42.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, contentDescription = "退出多选", tint = Ink, modifier = Modifier.size(21.dp))
            }
        }
        Spacer(Modifier.width(13.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "已选 $selectedCount 张",
                style = MaterialTheme.typography.titleLarge,
                color = Ink,
            )
            Text(
                "选择操作以批量整理",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
        TextButton(onClick = onToggleSelectAll) {
            Text(
                if (allSelected) "取消全选" else "全选",
                color = CoralDeep,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun CategoryFilterRow(
    state: UiState,
    uncategorizedCount: Int,
    onFilterCategory: (Long?) -> Unit,
    onManageCategories: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item {
            CategoryFilterChip(
                label = "全部",
                selected = state.categoryFilter == null,
                color = null,
                isAll = true,
                onClick = { onFilterCategory(null) },
            )
        }
        items(state.categories, key = { it.id }) { category ->
            CategoryFilterChip(
                label = category.name,
                selected = state.categoryFilter == category.id,
                color = category.color.paletteColor(),
                onClick = { onFilterCategory(category.id) },
            )
        }
        if (uncategorizedCount > 0) {
            item {
                CategoryFilterChip(
                    label = "未分类",
                    selected = state.categoryFilter == FILTER_UNCATEGORIZED,
                    color = null,
                    onClick = { onFilterCategory(FILTER_UNCATEGORIZED) },
                )
            }
        }
        item {
            Surface(
                onClick = onManageCategories,
                shape = RoundedCornerShape(13.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Line),
                modifier = Modifier.size(width = 38.dp, height = 38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = "管理分类",
                        tint = Muted,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoMatchingStickers(onReset: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(CircleShape)
                .background(Sand),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = Muted, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("没有找到匹配的表情", style = MaterialTheme.typography.titleLarge, color = Ink)
        Spacer(Modifier.height(7.dp))
        Text(
            "换个关键词，或清除当前筛选条件",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onReset) {
            Text("清除筛选", color = CoralDeep, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StorageFooter(count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Muted.copy(alpha = 0.7f), modifier = Modifier.size(11.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            "$count 张表情 · 图片仅保存在应用私有目录",
            style = MaterialTheme.typography.labelSmall,
            color = Muted.copy(alpha = 0.8f),
        )
    }
}
