package com.ouo.stickerbox.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ouo.stickerbox.ui.AppTab
import com.ouo.stickerbox.ui.ArchiveProgress
import com.ouo.stickerbox.ui.ImportProgress

/** M3 品牌标识：主色容器中的图标，不使用自定义渐变与投影。 */
@Composable
fun MemeLogo(modifier: Modifier = Modifier, size: Int = 44) {
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.SentimentSatisfiedAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size((size * 0.62f).dp),
        )
    }
}

/** M3 标准导航栏：surfaceContainer 容器 + 选中胶囊指示器。 */
@Composable
fun AppBottomBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
    ) {
        NavigationBarItem(
            selected = selectedTab == AppTab.LIBRARY,
            onClick = { onTabSelected(AppTab.LIBRARY) },
            icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
            label = { Text("表情") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        NavigationBarItem(
            selected = selectedTab == AppTab.CATEGORIES,
            onClick = { onTabSelected(AppTab.CATEGORIES) },
            icon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
            label = { Text("分类") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        NavigationBarItem(
            selected = selectedTab == AppTab.TAGS,
            onClick = { onTabSelected(AppTab.TAGS) },
            icon = { Icon(Icons.Rounded.Sell, contentDescription = null) },
            label = { Text("标签") },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

/** M3 多选操作栏：底部应用栏容器（inverseSurface），操作为图标按钮。 */
@Composable
fun SelectionActionBar(
    allSelected: Boolean,
    onToggleAll: () -> Unit,
    onSaveToGallery: () -> Unit,
    onAssignCategory: () -> Unit,
    onAddTags: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BottomAppBar(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectionAction(
                icon = Icons.Rounded.DoneAll,
                label = if (allSelected) "取消全选" else "全选",
                selected = allSelected,
                onClick = onToggleAll,
                modifier = Modifier.weight(1f),
            )
            SelectionAction(
                icon = Icons.Rounded.SaveAlt,
                label = "存相册",
                onClick = onSaveToGallery,
                modifier = Modifier.weight(1f),
            )
            SelectionAction(
                icon = Icons.Rounded.Folder,
                label = "分类",
                onClick = onAssignCategory,
                modifier = Modifier.weight(1f),
            )
            SelectionAction(
                icon = Icons.AutoMirrored.Rounded.Label,
                label = "加标签",
                onClick = onAddTags,
                modifier = Modifier.weight(1f),
            )
            SelectionAction(
                icon = Icons.Rounded.DeleteOutline,
                label = "删除",
                onClick = onDelete,
                isDestructive = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SelectionAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    isDestructive: Boolean = false,
) {
    val contentColor = when {
        isDestructive -> MaterialTheme.colorScheme.errorContainer
        selected -> MaterialTheme.colorScheme.inversePrimary
        else -> MaterialTheme.colorScheme.inverseOnSurface
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .then(
                    if (selected) Modifier.background(MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.16f))
                    else Modifier
                )
                .padding(6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
        }
        Text(
            label,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
fun ImportProgressCard(progress: ImportProgress, modifier: Modifier = Modifier) {
    ProgressCard(
        title = if (progress.done >= progress.total) "正在整理表情…" else "正在导入表情",
        fraction = progress.fraction,
        counter = "${progress.done}/${progress.total}",
        modifier = modifier,
    )
}

@Composable
fun ArchiveProgressCard(progress: ArchiveProgress, modifier: Modifier = Modifier) {
    ProgressCard(
        title = progress.title,
        fraction = progress.fraction,
        counter = progress.counter,
        modifier = modifier,
    )
}

/** M3 模态进度卡：inverseSurface 容器，最小高度 56dp，线性进度条高度 4dp。 */
@Composable
private fun ProgressCard(
    title: String,
    fraction: Float?,
    counter: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(6.dp, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.inversePrimary,
                trackColor = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.16f),
                strokeWidth = 3.dp,
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                )
                Spacer(Modifier.height(8.dp))
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { fraction.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.inversePrimary,
                        trackColor = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.16f),
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.inversePrimary,
                        trackColor = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.16f),
                    )
                }
            }
            if (counter != null) {
                Spacer(Modifier.width(12.dp))
                Text(
                    text = counter,
                    color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
fun EmptyLibrary(onImport: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp),
            contentAlignment = Alignment.Center,
        ) {
            MiniStickerCard(
                background = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .size(78.dp)
                    .align(Alignment.Center)
                    .padding(end = 84.dp, bottom = 28.dp)
                    .rotate(-8f),
                iconTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            )
            MiniStickerCard(
                background = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.Center)
                    .padding(start = 88.dp, top = 34.dp)
                    .rotate(7f),
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            MiniStickerCard(
                background = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .size(104.dp)
                    .align(Alignment.Center)
                    .shadow(3.dp, RoundedCornerShape(28.dp)),
                iconTint = MaterialTheme.colorScheme.primary,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = 116.dp, top = 18.dp)
                    .size(11.dp)
                    .background(MaterialTheme.colorScheme.tertiary, CircleShape),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 90.dp, bottom = 18.dp)
                    .size(7.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "把喜欢的表情收进来",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "支持 JPEG、PNG、GIF，默认只存应用私有目录，\n需要时再一键保存到系统相册。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onImport) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("从相册导入")
        }
    }
}

@Composable
private fun MiniStickerCard(
    background: Color,
    modifier: Modifier = Modifier,
    iconTint: Color,
) {
    Box(
        modifier = modifier
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.SentimentSatisfiedAlt,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(48.dp),
        )
    }
}

@Composable
fun EmptyCollection(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onAction) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(actionLabel)
        }
    }
}

@Composable
fun SelectionCheck(selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
            )
            .then(
                if (selected) Modifier
                else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)),
            )
        }
    }
}
