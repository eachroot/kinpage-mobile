package org.eachroot.kinpage.mobile

import android.graphics.BitmapFactory
import android.text.format.DateUtils
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun TrophyCabinetScreen(
    model: WorkspaceModel,
    back: () -> Unit,
    compose: () -> Unit,
) {
    val wording = language()
    val colors = MaterialTheme.colorScheme
    val dark = isKinPageDark()
    val stats = remember(model.drafts, model.workspace?.writingStats) {
        model.workspace?.writingStats ?: computeWritingStats(model.drafts)
    }
    val defaultBadgeId = remember(stats.badges) {
        stats.badges.maxByOrNull { it.tier }?.id ?: stats.badges.firstOrNull()?.id ?: BadgeId.ActiveDays
    }
    var selectedId by rememberSaveable { mutableStateOf(defaultBadgeId.name) }
    var flipTrigger by remember { mutableIntStateOf(0) }
    val selectedBadge = stats.badges.find { it.id.name == selectedId } ?: stats.badges.first()
    val selectedAccent = badgeAccentColor(selectedBadge.id)
    val selectedTierStyle = badgeTierStyle(if (selectedBadge.unlocked) selectedBadge.tier else 0)

    val cabinetBg = Color(0xff0b0c10)
    val vitrineBg = Color(0xff14161c)
    val shelfBg = Color(0xff161820)
    val chipBg = Color.White.copy(alpha = 0.12f)
    val shelfInk = Color(0xfff4f6f9)
    val shelfMuted = Color(0xff9aa0ae)
    val shelfBorder = Color.White.copy(alpha = 0.10f)

    Column(
        Modifier
            .fillMaxSize()
            .background(cabinetBg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Floating Cabinet Top Bar (full-bleed museum dark hall, centered on widescreen)
        Row(
            Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = back),
                shape = CircleShape,
                color = chipBg,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        wording("返回", "Back"),
                        Modifier.size(22.dp),
                        tint = shelfInk,
                    )
                }
            }
            Text(
                wording("荣誉展柜", "Trophy Cabinet"),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                ),
                color = shelfInk,
            )
            Surface(
                shape = CircleShape,
                color = chipBg,
            ) {
                Text(
                    "${stats.unlockedCount}/${stats.badges.size}",
                    Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = shelfInk,
                )
            }
        }

        Column(
            Modifier
                .weight(1f)
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 3D Interactive Museum Display Vitrine
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(28.dp), clip = false),
                shape = RoundedCornerShape(28.dp),
                color = vitrineBg,
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.10f)),
            ) {
                Box(Modifier.fillMaxWidth()) {
                    // Overhead museum spotlight cone
                    Canvas(Modifier.matchParentSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    selectedAccent.copy(alpha = if (selectedBadge.unlocked) 0.28f else 0.10f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width / 2f, size.height * 0.34f),
                                radius = size.width * 0.56f,
                            ),
                            radius = size.width * 0.56f,
                            center = Offset(size.width / 2f, size.height * 0.34f),
                        )
                    }

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (selectedBadge.unlocked) selectedAccent.copy(alpha = 0.24f)
                                else Color.White.copy(alpha = 0.10f),
                            ) {
                                Text(
                                    if (selectedBadge.unlocked) "Lv.${selectedBadge.tier} · ${wording(selectedTierStyle.labelZh, selectedTierStyle.labelEn)}"
                                    else wording("未解锁", "Locked"),
                                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selectedBadge.unlocked) selectedTierStyle.rimLight else Color.White.copy(alpha = 0.7f),
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) { flipTrigger++ },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Refresh, null, Modifier.size(13.dp), tint = Color.White.copy(alpha = 0.85f))
                                    Text(
                                        wording("翻转背面", "Flip"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                }
                            }
                        }

                        // Interactive 360° rotatable & tiltable 3D Windows PNG medal with 7-layer metallic thickness
                        InteractiveMedal3D(
                            badge = selectedBadge,
                            size = 180.dp,
                            flipTrigger = flipTrigger,
                        )

                        Text(
                            wording(
                                "拖动 360° 旋转 · 点按翻面 · ${badgeAchievementCode(selectedBadge)}",
                                "Drag 360° · Tap to flip · ${badgeAchievementCode(selectedBadge)}",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.56f),
                        )

                        // Title & description
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                wording(selectedBadge.titleZh, selectedBadge.titleEn),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                            Text(
                                "${wording(selectedBadge.descZh, selectedBadge.descEn)} · ${wording(selectedBadge.progressTextZh, selectedBadge.progressTextEn)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        }

                        // Milestone Tier Stepper Track inside the vitrine
                        Row(
                            Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            selectedBadge.id.goals.forEachIndexed { idx, goal ->
                                val reached = selectedBadge.value >= goal
                                val isNext = !reached && (idx == 0 || selectedBadge.value >= selectedBadge.id.goals[idx - 1])
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(if (isNext) 22.dp else 18.dp)
                                            .background(
                                                when {
                                                    reached -> selectedAccent
                                                    isNext -> selectedAccent.copy(alpha = 0.28f)
                                                    else -> Color.White.copy(alpha = 0.12f)
                                                },
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (reached) {
                                            Icon(Icons.Default.Check, null, Modifier.size(11.dp), tint = Color.White)
                                        } else {
                                            Box(
                                                Modifier
                                                    .size(5.dp)
                                                    .background(
                                                        if (isNext) Color.White else Color.White.copy(alpha = 0.35f),
                                                        CircleShape,
                                                    ),
                                            )
                                        }
                                    }
                                    Text(
                                        goal.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = if (reached || isNext) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (reached) selectedTierStyle.rimLight
                                        else if (isNext) Color.White
                                        else Color.White.copy(alpha = 0.45f),
                                    )
                                }
                                if (idx < selectedBadge.id.goals.lastIndex) {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .padding(bottom = 16.dp, start = 4.dp, end = 4.dp)
                                            .height(2.dp)
                                            .background(
                                                if (selectedBadge.value >= selectedBadge.id.goals[idx + 1]) selectedAccent
                                                else Color.White.copy(alpha = 0.14f),
                                                CircleShape,
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Glass-Shelf Collectible Display Case (2x2 illuminated dark museum pedestals)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = shelfBg,
                border = BorderStroke(0.5.dp, shelfBorder),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val trophy = remember(stats.badges) { writingTrophyRank(stats.badges) }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(trophy.drawableRes),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(32.dp)
                                    .graphicsLayer { alpha = if (trophy.unlocked) 1f else 0.45f },
                            )
                            Column {
                                Text(
                                    wording(trophy.titleZh, trophy.titleEn),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = shelfInk,
                                )
                                Text(
                                    wording(
                                        "活跃 ${stats.activeDaysCount} 天 · 累计 ${formatCompactNumber(stats.totalChars)} 字",
                                        "${stats.activeDaysCount}d · ${formatCompactNumber(stats.totalChars)} chars",
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = shelfMuted,
                                )
                            }
                        }
                        Text(
                            wording("总段位 ${trophy.totalTier}", "Rank ${trophy.totalTier}"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xffffd166),
                        )
                    }

                    stats.badges.chunked(2).forEachIndexed { shelfIndex, shelfBadges ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                shelfBadges.forEach { badge ->
                                    val active = badge.id == selectedBadge.id
                                    val accent = badgeAccentColor(badge.id)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable(role = Role.Tab) {
                                                selectedId = badge.id.name
                                                flipTrigger = 0
                                            },
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (active) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
                                        border = BorderStroke(
                                            if (active) 1.4.dp else 0.5.dp,
                                            if (active) accent else shelfBorder,
                                        ),
                                    ) {
                                        Column(
                                            Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            BadgeMedalGraphic(
                                                id = badge.id,
                                                unlocked = badge.unlocked,
                                                size = 64.dp,
                                                tier = badge.tier,
                                                progress = badge.progress,
                                                showRing = false,
                                                valueCount = if (badge.unlocked) badge.value else null,
                                            )
                                            Text(
                                                wording(badge.titleZh, badge.titleEn),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (active) Color.White else shelfInk.copy(alpha = 0.90f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                (if (badge.unlocked) "Lv.${badge.tier} · " else "") +
                                                    wording(badge.progressTextZh, badge.progressTextEn),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = shelfMuted,
                                            )
                                        }
                                    }
                                }
                            }
                            // Subtle glass shelf ledge highlight
                            if (shelfIndex == 0) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.16f),
                                                    Color.White.copy(alpha = 0.16f),
                                                    Color.Transparent,
                                                ),
                                            ),
                                        ),
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = compose,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = CircleShape,
            ) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                Text(wording("继续写作，解锁下一段位", "Write to unlock next tier"), Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
internal fun ScrimlessAchievementsSheet(
    stats: WritingStats,
    onDismiss: () -> Unit,
    onCompose: () -> Unit,
) {
    val wording = language()
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissThreshold = with(density) { 40.dp.toPx() }
    val dragY = remember { Animatable(0f) }

    Surface(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth()
            .offset { IntOffset(0, dragY.value.roundToInt().coerceAtLeast(0)) }
            .shadow(24.dp, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp), clip = false),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(0.5.dp, colors.outlineVariant),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                )
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, delta ->
                            scope.launch { dragY.snapTo((dragY.value + delta).coerceAtLeast(0f)) }
                        },
                        onDragEnd = {
                            if (dragY.value > dismissThreshold) {
                                onDismiss()
                                scope.launch { dragY.snapTo(0f) }
                            } else {
                                scope.launch {
                                    dragY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { dragY.animateTo(0f, spring()) }
                        },
                    )
                }
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .background(colors.outline.copy(alpha = 0.4f), CircleShape),
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        wording("写作记录与徽章成就", "Writing Stats & Badges"),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface,
                    )
                    Text(
                        wording(
                            "活跃 ${stats.activeDaysCount} 天 · 累计 ${stats.totalChars} 字 · 已发布 ${stats.publishedCount} 篇",
                            "${stats.activeDaysCount} active days · ${stats.totalChars} chars · ${stats.publishedCount} published",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, wording("关闭", "Close"), tint = colors.onSurfaceVariant)
                }
            }

            val defaultBadgeId = remember(stats.badges) {
                stats.badges.maxByOrNull { it.tier }?.id ?: stats.badges.firstOrNull()?.id ?: BadgeId.ActiveDays
            }
            var selectedId by rememberSaveable { mutableStateOf(defaultBadgeId.name) }
            val selectedBadge = stats.badges.find { it.id.name == selectedId } ?: stats.badges.first()
            val selectedAccent = badgeAccentColor(selectedBadge.id)
            val selectedTierStyle = badgeTierStyle(if (selectedBadge.unlocked) selectedBadge.tier else 0)

            // Interactive Featured Collectible Spotlight
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = if (selectedBadge.unlocked) selectedAccent.copy(alpha = 0.08f) else colors.background,
                border = BorderStroke(
                    0.5.dp,
                    if (selectedBadge.unlocked) selectedAccent.copy(alpha = 0.26f) else colors.outlineVariant,
                ),
            ) {
                AnimatedContent(
                    targetState = selectedBadge,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "badge spotlight",
                ) { badge ->
                    val accent = badgeAccentColor(badge.id)
                    val tierStyle = badgeTierStyle(if (badge.unlocked) badge.tier else 0)
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BadgeMedalGraphic(
                                id = badge.id,
                                unlocked = badge.unlocked,
                                size = 82.dp,
                                tier = badge.tier,
                                progress = badge.progress,
                                showRing = true,
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (badge.unlocked) accent.copy(alpha = 0.16f) else colors.surfaceContainer,
                                    ) {
                                        Text(
                                            if (badge.unlocked) "Lv.${badge.tier} · ${wording(tierStyle.labelZh, tierStyle.labelEn)}"
                                            else wording("未解锁", "Locked"),
                                            Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (badge.unlocked) accent else colors.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        wording(badge.progressTextZh, badge.progressTextEn),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    wording(badge.titleZh, badge.titleEn),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = colors.onSurface,
                                )
                                Text(
                                    wording(badge.descZh, badge.descEn),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }

                        // Milestone Tier Stepper Track (shows all tier goals e.g. 1 · 5 · 20 · 50 · 100)
                        Row(
                            Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            badge.id.goals.forEachIndexed { idx, goal ->
                                val reached = badge.value >= goal
                                val isNext = !reached && (idx == 0 || badge.value >= badge.id.goals[idx - 1])
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(if (isNext) 22.dp else 18.dp)
                                            .background(
                                                when {
                                                    reached -> accent
                                                    isNext -> accent.copy(alpha = 0.18f)
                                                    else -> colors.surfaceContainer
                                                },
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (reached) {
                                            Icon(Icons.Default.Check, null, Modifier.size(11.dp), tint = Color.White)
                                        } else {
                                            Box(
                                                Modifier
                                                    .size(5.dp)
                                                    .background(
                                                        if (isNext) accent else colors.outline.copy(alpha = 0.5f),
                                                        CircleShape,
                                                    ),
                                            )
                                        }
                                    }
                                    Text(
                                        goal.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = if (reached || isNext) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (reached) accent else if (isNext) colors.onSurface else colors.onSurfaceVariant,
                                    )
                                }
                                if (idx < badge.id.goals.lastIndex) {
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .padding(bottom = 14.dp, start = 4.dp, end = 4.dp)
                                            .height(2.dp)
                                            .background(
                                                if (badge.value >= badge.id.goals[idx + 1]) accent
                                                else colors.surfaceContainer,
                                                CircleShape,
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4-Medal Collectible Shelf (tap any medal to inspect)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                stats.badges.forEach { badge ->
                    val active = badge.id == selectedBadge.id
                    val accent = badgeAccentColor(badge.id)
                    val shortTitle = when (badge.id) {
                        BadgeId.ActiveDays -> wording("写作天数", "Days")
                        BadgeId.Streak -> wording("连续写作", "Streak")
                        BadgeId.Published -> wording("文章里程", "Posts")
                        BadgeId.Planet -> wording("星球上线", "Planets")
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Tab) { selectedId = badge.id.name },
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) accent.copy(alpha = 0.12f) else colors.background,
                        border = BorderStroke(
                            if (active) 1.2.dp else 0.5.dp,
                            if (active) accent else colors.outlineVariant,
                        ),
                    ) {
                        Column(
                            Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            BadgeMedalGraphic(
                                id = badge.id,
                                unlocked = badge.unlocked,
                                size = 44.dp,
                                tier = badge.tier,
                                progress = badge.progress,
                                showRing = true,
                            )
                            Text(
                                shortTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) accent else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (badge.unlocked) "Lv.${badge.tier}" else wording(badge.progressTextZh, badge.progressTextEn),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onCompose,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                Text(wording("继续写作，解锁下一枚徽章", "Write to unlock next badge"), Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
internal fun BadgeTile(badge: WritingBadge, modifier: Modifier = Modifier) {
    val wording = language()
    val colors = MaterialTheme.colorScheme
    val accent = badgeAccentColor(badge.id)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (badge.unlocked) accent.copy(alpha = 0.09f) else colors.background,
        border = BorderStroke(
            0.5.dp,
            if (badge.unlocked) accent.copy(alpha = 0.25f) else colors.outlineVariant,
        ),
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BadgeMedalGraphic(badge.id, badge.unlocked, size = 40.dp)
                Text(
                    (if (badge.unlocked) "Lv.${badge.tier} · " else "") +
                        wording(badge.progressTextZh, badge.progressTextEn),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (badge.unlocked) accent else colors.onSurfaceVariant,
                )
            }
            Text(
                if (wording.chinese) badge.titleZh else badge.titleEn,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (wording.chinese) badge.descZh else badge.descEn,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            LinearProgressIndicator(
                progress = { badge.progress },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = if (badge.unlocked) accent else colors.primary.copy(alpha = 0.55f),
                trackColor = colors.surfaceContainer,
            )
        }
    }
}

