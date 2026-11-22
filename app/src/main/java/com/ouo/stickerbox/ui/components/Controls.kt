package com.ouo.stickerbox.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ouo.stickerbox.ui.AppTab
import com.ouo.stickerbox.ui.ArchiveProgress
import com.ouo.stickerbox.ui.ImportProgress
import com.ouo.stickerbox.ui.theme.Coral
import com.ouo.stickerbox.ui.theme.CoralDeep
import com.ouo.stickerbox.ui.theme.CoralSoft
import com.ouo.stickerbox.ui.theme.Ink
import com.ouo.stickerbox.ui.theme.Line
import com.ouo.stickerbox.ui.theme.MintSoft
import com.ouo.stickerbox.ui.theme.Muted
import com.ouo.stickerbox.ui.theme.Paper
import com.ouo.stickerbox.ui.theme.Sand
import com.ouo.stickerbox.ui.theme.White

@Composable
fun MemeLogo(modifier: Modifier = Modifier, size: Int = 44) {
    Box(
        modifier = modifier
            .size(size.dp)
            .shadow(7.dp, RoundedCornerShape((size * 0.33f).dp), clip = false)
            .clip(RoundedCornerShape((size * 0.33f).dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFF8B5E), Coral, CoralDeep),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.SentimentSatisfiedAlt,
            contentDescription = null,
            tint = White,
            modifier = Modifier.size((size * 0.62f).dp),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 7.dp, end = 8.dp)
                .size(7.dp)
                .background(Color(0xFFFFE39A), CircleShape),
        )
    }
}

@Composable
fun AppBottomBar(
    selectedTab: AppTab,
    onTabSelected: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp),
        shape = RoundedCornerShape(26.dp),
        color = Paper.copy(alpha = 0.98f),
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, Line.copy(alpha = 0.75f)),
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BottomBarItem(
                label = "表情",
                icon = Icons.Rounded.GridView,
                selected = selectedTab == AppTab.LIBRARY,
                onClick = { onTabSelected(AppTab.LIBRARY) },
                modifier = Modifier.weight(1f),
            )
            BottomBarItem(
                label = "分类",
                icon = Icons.Rounded.Folder,
                selected = selectedTab == AppTab.CATEGORIES,
                onClick = { onTabSelected(AppTab.CATEGORIES) },
                modifier = Modifier.weight(1f),
            )
            BottomBarItem(
                label = "标签",
                icon = Icons.Rounded.Sell,
                selected = selectedTab == AppTab.TAGS,
                onClick = { onTabSelected(AppTab.TAGS) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomBarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background by animateColorAsState(
        if (selected) CoralSoft else Color.Transparent,
        label = "bottomItemBackground",
    )
    val contentColor by animateColorAsState(
        if (selected) CoralDeep else Muted,
        label = "bottomItemContent",
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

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
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(26.dp),
        color = Paper,
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, Line.copy(alpha = 0.8f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            SelectionAction(
                icon = Icons.Rounded.DoneAll,
                label = if (allSelected) "取消全选" else "全选",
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
                icon = Icons.Rounded.DriveFileMove,
                label = "分类",
                onClick = onAssignCategory,
                modifier = Modifier.weight(1f),
            )
            SelectionAction(
                icon = Icons.Rounded.Label,
                label = "加标签",
                onClick = onAddTags,
                modifier = Modifier.weight(1f),
            )
            SelectionAction(
                icon = Icons.Rounded.DeleteOutline,
                label = "删除",
                onClick = onDelete,
                tint = MaterialTheme.colorScheme.error,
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
    tint: Color = Ink,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ImportProgressCard(progress: ImportProgress, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .shadow(18.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Ink,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                color = Color(0xFFFFB69F),
                trackColor = White.copy(alpha = 0.13f),
                strokeWidth = 3.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (progress.done >= progress.total) "正在整理表情…" else "正在导入表情",
                    style = MaterialTheme.typography.titleSmall,
                    color = White,
                )
                Spacer(Modifier.height(7.dp))
                LinearProgressIndicator(
                    progress = { progress.fraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape),
                    color = Coral,
                    trackColor = White.copy(alpha = 0.14f),
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = "${progress.done}/${progress.total}",
                color = White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun ArchiveProgressCard(progress: ArchiveProgress, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .shadow(18.dp, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = Ink,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                color = Color(0xFFFFB69F),
                trackColor = White.copy(alpha = 0.13f),
                strokeWidth = 3.dp,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = progress.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = White,
                )
                Spacer(Modifier.height(7.dp))
                val fraction = progress.fraction
                if (fraction != null) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = Coral,
                        trackColor = White.copy(alpha = 0.14f),
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = Coral,
                        trackColor = White.copy(alpha = 0.14f),
                    )
                }
            }
            progress.counter?.let { counter ->
                Spacer(Modifier.width(14.dp))
                Text(
                    text = counter,
                    color = White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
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
            .padding(horizontal = 38.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp),
            contentAlignment = Alignment.Center,
        ) {
            MiniStickerCard(
                background = Sand,
                modifier = Modifier
                    .size(78.dp)
                    .align(Alignment.Center)
                    .padding(end = 84.dp, bottom = 28.dp)
                    .rotate(-13f),
                iconTint = Color(0xFFC8B6A7),
            )
            MiniStickerCard(
                background = MintSoft,
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.Center)
                    .padding(start = 88.dp, top = 34.dp)
                    .rotate(11f),
                iconTint = Color(0xFF76B8A9),
            )
            MiniStickerCard(
                background = Paper,
                modifier = Modifier
                    .size(104.dp)
                    .align(Alignment.Center)
                    .shadow(12.dp, RoundedCornerShape(28.dp)),
                iconTint = Coral,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = 116.dp, top = 18.dp)
                    .size(11.dp)
                    .background(Color(0xFFFFD66B), CircleShape),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 90.dp, bottom = 18.dp)
                    .size(7.dp)
                    .background(Coral.copy(alpha = 0.5f), CircleShape),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "把喜欢的表情收进来",
            style = MaterialTheme.typography.titleLarge,
            color = Ink,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "支持 JPEG、PNG、GIF，默认只存应用私有目录，\n需要时再一键保存到系统相册。",
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onImport,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = White),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 22.dp, vertical = 13.dp),
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
            Text("从相册导入", fontWeight = FontWeight.SemiBold)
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
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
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
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(CoralSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Coral, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = Ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            description,
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onAction,
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CoralSoft, contentColor = CoralDeep),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
            Text(actionLabel, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun SelectionCheck(selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) Coral else White.copy(alpha = 0.92f))
            .then(
                if (selected) Modifier else Modifier.border(1.2.dp, Line, CircleShape),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = White,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Muted.copy(alpha = 0.25f)),
            )
        }
    }
}
