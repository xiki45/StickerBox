package com.ouo.stickerbox.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ouo.stickerbox.data.GalleryNaming
import com.ouo.stickerbox.ui.components.AppBottomBar
import com.ouo.stickerbox.ui.components.ArchiveProgressCard
import com.ouo.stickerbox.ui.components.CategoryPickerSheet
import com.ouo.stickerbox.ui.components.ConfirmDeleteDialog
import com.ouo.stickerbox.ui.components.ImportProgressCard
import com.ouo.stickerbox.ui.components.SelectionActionBar
import com.ouo.stickerbox.ui.components.TagPickerSheet
import com.ouo.stickerbox.ui.theme.LocalStickerBoxDarkTheme

@Composable
fun StickerBoxRoot(viewModel: StickerViewModel = viewModel()) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val rootView = LocalView.current
    val context = LocalContext.current
    val viewerVisible = state.viewerSticker != null
    val darkTheme = LocalStickerBoxDarkTheme.current
    var showBatchCategorySheet by remember { mutableStateOf(false) }
    var showBatchTagSheet by remember { mutableStateOf(false) }
    var showBatchDeleteDialog by remember { mutableStateOf(false) }

    // Android 8/9 写公共相册要 WRITE_EXTERNAL_STORAGE，10 起走 MediaStore 不需要。
    // 用 rememberSaveable 保存待授权 id，避免权限弹窗期间配置变更导致回调丢失。
    var pendingGalleryIds by rememberSaveable { mutableStateOf<LongArray?>(null) }
    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val ids = pendingGalleryIds?.toSet()
        pendingGalleryIds = null
        if (ids == null) return@rememberLauncherForActivityResult
        if (granted) viewModel.saveToGallery(ids) else viewModel.notifyGalleryPermissionMissing()
    }

    fun saveToGallery(ids: Set<Long>) {
        if (ids.isEmpty() || state.importing || state.archiveBusy) return
        val missingPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (missingPermission) {
            pendingGalleryIds = ids.toLongArray()
            galleryPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            viewModel.saveToGallery(ids)
        }
    }

    // 系统栏图标外观只在此处计算：预览页固定深色背景使用浅色图标，
    // 其余页面跟随主题明暗，避免与 Theme 的 SideEffect 互相覆盖。
    DisposableEffect(viewerVisible, darkTheme, rootView) {
        val window = (rootView.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, rootView) }
        val previousStatusBarsLight = controller?.isAppearanceLightStatusBars
        val previousNavBarsLight = controller?.isAppearanceLightNavigationBars
        val useDarkIcons = !viewerVisible && !darkTheme
        controller?.isAppearanceLightStatusBars = useDarkIcons
        controller?.isAppearanceLightNavigationBars = useDarkIcons
        onDispose {
            if (controller != null) {
                controller.isAppearanceLightStatusBars = previousStatusBarsLight ?: useDarkIcons
                controller.isAppearanceLightNavigationBars = previousNavBarsLight ?: useDarkIcons
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(50),
    ) { uris -> viewModel.importUris(uris) }
    val fallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents(),
    ) { uris -> viewModel.importUris(uris) }
    val exportArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> if (uri != null) viewModel.exportArchive(uri) }
    val importArchiveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.importArchive(uri) }

    val openPicker: () -> Unit = {
        if (!state.archiveBusy) {
            try {
                importLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            } catch (e: ActivityNotFoundException) {
                fallbackLauncher.launch("image/*")
            }
        }
    }

    LaunchedEffect(state.message?.id) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = message.text,
            withDismissAction = true,
        )
        viewModel.consumeMessage(message.id)
    }

    BackHandler(
        enabled = state.viewerSticker == null && (state.selectionMode || state.tab != AppTab.LIBRARY),
    ) {
        if (state.selectionMode) {
            viewModel.clearSelection()
        } else {
            viewModel.setTab(AppTab.LIBRARY)
        }
    }

    BackHandler(enabled = state.archiveBusy) {
        // 备份读写、保存相册期间避免误退出页面。
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (state.viewerSticker == null) {
                    if (state.tab == AppTab.LIBRARY && state.selectionMode) {
                        SelectionActionBar(
                            allSelected = state.allVisibleSelected,
                            onToggleAll = viewModel::toggleSelectAllVisible,
                            onSaveToGallery = { saveToGallery(state.selectedIds) },
                            onAssignCategory = { showBatchCategorySheet = true },
                            onAddTags = { showBatchTagSheet = true },
                            onDelete = { showBatchDeleteDialog = true },
                        )
                    } else {
                        AppBottomBar(
                            selectedTab = state.tab,
                            onTabSelected = viewModel::setTab,
                        )
                    }
                }
            },
            floatingActionButton = {
                if (state.tab == AppTab.LIBRARY &&
                    !state.selectionMode &&
                    state.viewerSticker == null &&
                    !state.importing &&
                    !state.archiveBusy &&
                    state.stickers.isNotEmpty()
                ) {
                    ExtendedFloatingActionButton(
                        onClick = openPicker,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Text(
                            "导入",
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
            ) {
                when (state.tab) {
                    AppTab.LIBRARY -> LibraryScreen(
                        state = state,
                        onImport = openPicker,
                        onOpenViewer = viewModel::openViewer,
                        onToggleSelection = viewModel::toggleSelection,
                        onLongPress = viewModel::startSelection,
                        onClearSelection = viewModel::clearSelection,
                        onToggleSelectAll = viewModel::toggleSelectAllVisible,
                        onQueryChange = viewModel::updateQuery,
                        onFilterCategory = viewModel::filterCategory,
                        onManageCategories = { viewModel.setTab(AppTab.CATEGORIES) },
                        onToggleTagFilter = viewModel::toggleTagFilter,
                        onClearTagFilters = viewModel::clearTagFilters,
                        onGifOnlyChange = viewModel::setGifOnly,
                        onResetFilters = viewModel::resetFilters,
                        onExportArchive = {
                            val stamp = GalleryNaming.timestamp()
                            exportArchiveLauncher.launch("表情坞备份_$stamp.zip")
                        },
                        onImportArchive = {
                            importArchiveLauncher.launch(
                                arrayOf(
                                    "application/zip",
                                    "application/x-zip-compressed",
                                    "application/octet-stream",
                                    "*/*",
                                ),
                            )
                        },
                    )

                    AppTab.CATEGORIES -> CategoriesScreen(
                        state = state,
                        onOpenCategory = viewModel::filterCategory,
                        onAddCategory = viewModel::addCategory,
                        onUpdateCategory = viewModel::updateCategory,
                        onDeleteCategory = viewModel::deleteCategory,
                    )

                    AppTab.TAGS -> TagsScreen(
                        state = state,
                        onOpenTag = viewModel::filterTag,
                        onAddTag = viewModel::addTag,
                        onUpdateTag = viewModel::updateTag,
                        onDeleteTag = viewModel::deleteTag,
                    )
                }
            }
        }

        state.viewerSticker?.let { sticker ->
            StickerViewer(
                sticker = sticker,
                categories = state.categories,
                tags = state.tags,
                onClose = viewModel::closeViewer,
                onSetCategory = viewModel::setViewerCategory,
                onSetTags = viewModel::setViewerTags,
                onSaveToGallery = { saveToGallery(setOf(sticker.id)) },
                onDelete = viewModel::deleteViewerSticker,
            )
        }

        if (state.importing && state.importProgress != null) {
            ImportProgressCard(
                progress = state.importProgress!!,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 104.dp),
            )
        }

        // 进度遮罩画在预览页之上：从预览页保存时也能看到进度，并且挡住返回键以外的操作。
        if (state.archiveProgress != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.16f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            )
            ArchiveProgressCard(
                progress = state.archiveProgress!!,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 104.dp),
            )
        }

        // 提示条放在最上层：预览页、进度遮罩都是全屏 Surface，
        // 挂在 Scaffold 里的 Snackbar 会被它们盖住。
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 104.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = if (state.message?.isError == true) MaterialTheme.colorScheme.error
                else SnackbarDefaults.color,
                contentColor = if (state.message?.isError == true) MaterialTheme.colorScheme.onError
                else SnackbarDefaults.contentColor,
                actionColor = if (state.message?.isError == true) MaterialTheme.colorScheme.onError
                else SnackbarDefaults.actionContentColor,
                shape = RoundedCornerShape(4.dp),
            )
        }
    }

    if (showBatchCategorySheet) {
        CategoryPickerSheet(
            categories = state.categories,
            selectedCategoryId = null,
            showCurrentSelection = false,
            onPick = { categoryId ->
                showBatchCategorySheet = false
                viewModel.assignSelectionCategory(categoryId)
            },
            onDismiss = { showBatchCategorySheet = false },
        )
    }

    if (showBatchTagSheet) {
        TagPickerSheet(
            tags = state.tags,
            initialSelected = emptySet(),
            title = "批量添加标签",
            subtitle = "标签会追加到已选表情，不会移除原有标签",
            confirmLabel = "添加标签",
            allowEmpty = false,
            onConfirm = viewModel::addTagsToSelection,
            onDismiss = { showBatchTagSheet = false },
        )
    }

    if (showBatchDeleteDialog && state.selectedIds.isNotEmpty()) {
        val count = state.selectedIds.size
        ConfirmDeleteDialog(
            title = "删除 $count 张表情？",
            message = "这些图片会从应用私有目录中永久删除，无法恢复。",
            onDismiss = { showBatchDeleteDialog = false },
            onConfirm = viewModel::deleteSelection,
        )
    }
}
