package com.ouo.stickerbox.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ouo.stickerbox.data.FILTER_UNCATEGORIZED
import com.ouo.stickerbox.ui.components.ActiveTagChip
import com.ouo.stickerbox.ui.components.CategoryFilterChip
import com.ouo.stickerbox.ui.components.EmptyLibrary
import com.ouo.stickerbox.ui.components.FilterButton
import com.ouo.stickerbox.ui.components.FilterSheet
import com.ouo.stickerbox.ui.components.MemeLogo
import com.ouo.stickerbox.ui.components.SearchBar
import com.ouo.stickerbox.ui.components.StickerCard
import com.ouo.stickerbox.ui.theme.paletteColor
import com.ouo.stickerbox.util.formatSize

@OptIn(ExperimentalMaterial3Api::class)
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
    val selectedTags = state.tags.filter { it.id in state.tagFilters }
    val uncategorizedCount = state.uncategorizedCount

    LaunchedEffect(state.scrollToTopSignal) {
        if (state.scrollToTopSignal > 0L && state.stickers.isNotEmpty()) {
            gridState.scrollToItem(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (state.selectionMode) {
            SelectionHeader(
                selectedCount = state.selectedIds.size,
                allSelected = state.allVisibleSelected,
                onClose = onClearSelection,
                onToggleSelectAll = onToggleSelectAll,
            )
        } else {
            LibraryHeader(
                state = state,
                onExportArchive = onExportArchive,
                onImportArchive = onImportArchive,
            )
            if (state.stickers.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchBar(
                        query = state.query,
                        onQueryChange = onQueryChange,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(4.dp))
                    FilterButton(
                        activeCount = state.tagFilters.size + if (state.gifOnly) 1 else 0,
                        onClick = { showFilterSheet = true },
                    )
                }
                Spacer(Modifier.height(12.dp))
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
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            item {
                                Text(
                                    "筛选",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                TextButton(onClick = onClearTagFilters) {
                                    Text("清除")
                                }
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
                CircularProgressIndicator(modifier = Modifier.size(40.dp))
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
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.visibleStickers, key = { it.id }) { sticker ->
                        StickerCard(
                            sticker = sticker,
                            selecting = state.selectionMode,
                            selected = sticker.id in state.selectedIds,
                            animateGif = !gridState.isScrollInProgress,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryHeader(
    state: UiState,
    onExportArchive: () -> Unit,
    onImportArchive: () -> Unit,
) {
    var showBackupMenu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MemeLogo(size = 40)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "表情坞",
                        style = MaterialTheme.typography.titleLarge,
                        color = scheme.onSurface,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${state.stickers.size} 张 · 仅存本机",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        actions = {
            if (state.stickers.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = scheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = formatSize(context, state.totalBytes),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
            }
            Box {
                IconButton(
                    onClick = { showBackupMenu = true },
                    enabled = !state.importing && !state.archiveBusy,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = "备份与恢复",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
                DropdownMenu(
                    expanded = showBackupMenu,
                    onDismissRequest = { showBackupMenu = false },
                    shape = RoundedCornerShape(4.dp),
                    containerColor = scheme.surfaceContainer,
                ) {
                    DropdownMenuItem(
                        text = { Text("导出 ZIP 备份") },
                        leadingIcon = {
                            Icon(Icons.Rounded.IosShare, contentDescription = null)
                        },
                        onClick = {
                            showBackupMenu = false
                            onExportArchive()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("从 ZIP 导入") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Unarchive, contentDescription = null)
                        },
                        onClick = {
                            showBackupMenu = false
                            onImportArchive()
                        },
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = scheme.background,
            scrolledContainerColor = scheme.surfaceContainer,
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionHeader(
    selectedCount: Int,
    allSelected: Boolean,
    onClose: () -> Unit,
    onToggleSelectAll: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    TopAppBar(
        title = {
            Column {
                Text(
                    "已选 $selectedCount 张",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface,
                )
                Text(
                    "选择操作以批量整理",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "退出多选",
                    tint = scheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        actions = {
            TextButton(onClick = onToggleSelectAll) {
                Text(if (allSelected) "取消全选" else "全选")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = scheme.surfaceContainer,
            scrolledContainerColor = scheme.surfaceContainer,
        ),
    )
}

@Composable
private fun CategoryFilterRow(
    state: UiState,
    uncategorizedCount: Int,
    onFilterCategory: (Long?) -> Unit,
    onManageCategories: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                shape = RoundedCornerShape(8.dp),
                color = scheme.surface,
                border = BorderStroke(1.dp, scheme.outlineVariant),
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = "管理分类",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoMatchingStickers(onReset: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("没有找到匹配的表情", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
        Spacer(Modifier.height(8.dp))
        Text(
            "换个关键词，或清除当前筛选条件",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onReset) {
            Text("清除筛选")
        }
    }
}

@Composable
private fun StorageFooter(count: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = scheme.onSurfaceVariant.copy(alpha = 0.7f), modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(5.dp))
        Text(
            "$count 张表情 · 图片仅保存在应用私有目录",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.onSurfaceVariant.copy(alpha = 0.8f),
        )
    }
}
