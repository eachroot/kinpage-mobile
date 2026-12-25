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

private val SheetEase = CubicBezierEasing(0.32f, 0.86f, 0.28f, 1f)

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun WritingHome(
    model: WorkspaceModel,
    edit: (String) -> Unit,
    openArticle: (DesktopArticle) -> Unit,
    openCabinet: () -> Unit,
    desktops: () -> Unit,
    settings: () -> Unit,
    sheetOpen: Boolean,
    onSheetChange: (Boolean) -> Unit,
    onDockHiddenChange: (Boolean) -> Unit = {},
) {
    val wording = language()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var published by rememberSaveable { mutableStateOf(true) }
    var selectedSite by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var deletingDraft by remember { mutableStateOf<Draft?>(null) }
    var heroPage by rememberSaveable { mutableIntStateOf(0) }
    var edgeHint by remember { mutableStateOf<String?>(null) }

    val phoneDrafts = model.drafts.filter { it.publishedAt == null }
    val phonePublished = model.drafts.filter { it.publishedAt != null }
    val authoritativeDesktop = model.workspace?.supportsArticles == true
    val desktopLiveArticles = if (authoritativeDesktop) model.desktopArticles else emptyList()
    val desktopPublished = desktopLiveArticles.filter { it.status == DesktopArticleStatus.published }
    val desktopDrafts = desktopLiveArticles.filter { it.status == DesktopArticleStatus.draft }
    val desktopLiveIds = remember(desktopLiveArticles) { desktopLiveArticles.map(DesktopArticle::articleId).toSet() }
    val activePhonePublished = remember(phonePublished, authoritativeDesktop, desktopLiveIds) {
        if (!authoritativeDesktop) phonePublished
        else phonePublished.filter { uuid(it.id) in desktopLiveIds }
    }
    val publishedSites = remember(activePhonePublished, desktopPublished) {
        (activePhonePublished.mapNotNull { it.siteName?.takeIf(String::isNotBlank) } +
            desktopPublished.mapNotNull { it.siteName.takeIf(String::isNotBlank) })
            .distinct()
    }
    val activeSite = selectedSite?.takeIf { it in publishedSites }
    val query = searchQuery.trim()
    val drafts = if (query.isEmpty()) phoneDrafts else phoneDrafts.filter { d ->
        d.title.contains(query, ignoreCase = true) || d.preview.contains(query, ignoreCase = true)
    }
    val visibleDesktopDrafts = remember(desktopDrafts, phoneDrafts, query) {
        val localIds = phoneDrafts.mapNotNull { uuid(it.id) }.toSet()
        desktopDrafts.filter { it.articleId !in localIds }.filter { item ->
            query.isEmpty() ||
                item.title.contains(query, ignoreCase = true) ||
                item.preview.contains(query, ignoreCase = true) ||
                item.siteName.contains(query, ignoreCase = true)
        }
    }
    val publishedItems: List<PublishedFeedItem> = remember(activePhonePublished, desktopPublished, activeSite, query) {
        val localItems = activePhonePublished.map { PublishedFeedItem.PhoneDraft(it) }
        val localIds = activePhonePublished.mapNotNull { uuid(it.id) }.toSet()
        val remoteItems = desktopPublished.filter { it.articleId !in localIds }.map { PublishedFeedItem.DesktopArticleItem(it) }
        (localItems + remoteItems)
            .sortedByDescending { it.updatedAt }
            .filter { item ->
                (activeSite == null || item.siteName == activeSite) &&
                    (query.isEmpty() ||
                        item.title.contains(query, ignoreCase = true) ||
                        item.preview.contains(query, ignoreCase = true) ||
                        item.siteName.contains(query, ignoreCase = true))
            }
    }
    val heroDisplayCount = if (published) publishedItems.size else drafts.size + visibleDesktopDrafts.size
    val stats = model.writingStats

    LaunchedEffect(edgeHint) {
        if (edgeHint != null) {
            delay(1500)
            edgeHint = null
        }
    }

    val dark = isKinPageDark()
    val paperBg = if (dark) Color(0xff000000) else Color(0xffffffff)
    val hairline = colors.outlineVariant
    val todayKicker = remember(wording.chinese, model.workspace?.daily) {
        val base = formatMastheadDate(wording)
        val daily = model.workspace?.daily
        val todayIso = java.time.LocalDate.now().toString()
        if (wording.chinese && daily != null && daily.date == todayIso) {
            val lunar = daily.calendarText.split('·').map(String::trim).firstOrNull { it.contains("农历") }
            if (lunar != null) "$base · $lunar" else base
        } else base
    }
    val desktopOnline = model.presence == Presence.Online
    val desktopAttention = model.presence == Presence.Attention
    val desktopDotColor = when {
        model.activeDevice == null -> colors.primary
        desktopOnline -> colors.tertiary
        desktopAttention -> colors.error
        else -> colors.outline
    }

    val listState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 280f).coerceIn(0f, 1f)
        }
    }

    // Auto-hide bottom dock while scrolling down, reveal on scroll up or near top
    LaunchedEffect(listState) {
        var prevIdx = 0
        var prevOff = 0
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (idx, off) ->
                if (idx == 0 && off < 60) {
                    onDockHiddenChange(false)
                } else {
                    val scrollingDown = idx > prevIdx || (idx == prevIdx && off > prevOff + 18)
                    val scrollingUp = idx < prevIdx || (idx == prevIdx && off < prevOff - 14)
                    if (scrollingDown) onDockHiddenChange(true)
                    else if (scrollingUp) onDockHiddenChange(false)
                }
                prevIdx = idx
                prevOff = off
            }
    }

    Box(Modifier.fillMaxSize().background(paperBg)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = if (sheetOpen) 340.dp else 108.dp),
        ) {
                // Full-bleed Magazine Cover Hero (Edge-to-Edge painting + floating masthead + integrated stats strip)
                item(key = "hero") {
                    SwipeableHeroCard(
                        page = heroPage,
                        published = published,
                        draftsCount = heroDisplayCount,
                        stats = stats,
                        workspace = model.workspace,
                        collapseFraction = collapseFraction,
                        edgeHint = edgeHint,
                        paperBg = paperBg,
                        onPageChange = { heroPage = it },
                        onEdgeBounce = { atStart ->
                            edgeHint = if (atStart) wording("已经是第一张", "Already at first")
                            else wording("已经是最后一张", "Already at last")
                        },
                        onFillGap = { model.createDraft(opened = edit) },
                        onOpenBadges = openCabinet,
                        masthead = {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        todayKicker,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.9.sp,
                                        color = Color.White.copy(alpha = 0.88f),
                                    )
                                    Text(
                                        wording("写作台", "Writing"),
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 29.sp,
                                            lineHeight = 33.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.5).sp,
                                        ),
                                        color = Color.White,
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .height(34.dp)
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button, onClick = desktops),
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.30f),
                                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(Modifier.size(7.dp).background(desktopDotColor, CircleShape))
                                            Text(
                                                model.activeDevice?.name ?: wording("连接桌面", "Connect"),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.widthIn(max = 84.dp),
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button) {
                                                showSearch = !showSearch
                                                if (!showSearch) searchQuery = ""
                                            },
                                        shape = CircleShape,
                                        color = if (showSearch) colors.primary else Color.Black.copy(alpha = 0.30f),
                                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                if (showSearch) Icons.Default.Close else Icons.Outlined.Search,
                                                wording("搜索", "Search"),
                                                Modifier.size(17.dp),
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button, onClick = settings),
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.30f),
                                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Outlined.Settings,
                                                wording("设置", "Settings"),
                                                Modifier.size(17.dp),
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    )
                }

                item(key = "controls") {
                    val draftCount = drafts.size + visibleDesktopDrafts.size
                    val publishedCount = publishedItems.size
                    Column(
                        Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 20.dp).padding(top = 6.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Unified editorial underline tabs + quiet stats shortcut
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(22.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val tabItems = listOf(
                                    true to (if (publishedCount > 0) wording("已发布 $publishedCount", "Published $publishedCount") else wording("已发布", "Published")),
                                    false to (if (draftCount > 0) wording("草稿 $draftCount", "Drafts $draftCount") else wording("草稿", "Drafts")),
                                )
                                tabItems.forEach { (isPub, label) ->
                                    val selected = published == isPub
                                    Column(
                                        Modifier
                                            .clickable(role = Role.Tab) { published = isPub }
                                            .padding(top = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Box(
                                            Modifier
                                                .width(24.dp)
                                                .height(2.5.dp)
                                                .background(if (selected) colors.primary else Color.Transparent, CircleShape),
                                        )
                                    }
                                }
                            }
                            if (published && activeSite != null) {
                                Text(
                                    activeSite,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primary,
                                )
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(0.5.dp).background(hairline))

                        // Only show site filter chips when there are 2+ sites to filter between
                        if (published && publishedSites.size > 1) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SiteFilterChip(
                                    label = wording("全部站点", "All Sites"),
                                    selected = activeSite == null,
                                    onClick = { selectedSite = null },
                                )
                                publishedSites.forEach { site ->
                                    SiteFilterChip(
                                        label = site,
                                        selected = activeSite == site,
                                        onClick = { selectedSite = if (activeSite == site) null else site },
                                    )
                                }
                            }
                        }
                        if (showSearch || searchQuery.isNotEmpty()) {
                            SearchField(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                placeholder = if (published) wording("搜索已发布文章或站点…", "Search published articles…")
                                else wording("搜索标题或正文…", "Search drafts…"),
                            )
                        }
                    }
                }

                val isListEmpty = if (published) publishedItems.isEmpty() else (drafts.isEmpty() && visibleDesktopDrafts.isEmpty())
                if (isListEmpty) {
                    item(key = "empty") {
                        Box(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
                            if (published) EmptyPanel(
                                title = wording("还没有发布记录", "No published articles"),
                                body = wording("从手机或已连接桌面发布的文章都会汇总在这里。", "Articles published from this phone or your paired desktop appear here."),
                                icon = Icons.AutoMirrored.Filled.List,
                            ) else EmptyPanel(
                                title = wording("还没有草稿", "No drafts yet"),
                                body = wording("点按右下角的「+」新建草稿，或点按月历中空白的日期补写。", "Tap + below or any empty calendar day to start writing."),
                                icon = Icons.Outlined.Edit,
                            )
                        }
                    }
                } else if (published) {
                    // Borderless Editorial Publication Stream: Lead Story (index 0) + crisp hairline rows
                    item(key = "published-list") {
                        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
                            publishedItems.forEachIndexed { index, item ->
                                val isLead = index == 0 && query.isEmpty()
                                val dateFlags = if (DateUtils.isToday(item.updatedAt)) DateUtils.FORMAT_SHOW_TIME
                                    else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                                val timeLabel = DateUtils.formatDateTime(context, item.updatedAt, dateFlags)
                                val metaLine = listOfNotNull(
                                    item.siteName.takeIf { it.isNotBlank() },
                                    timeLabel,
                                ).joinToString(" · ")

                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) {
                                            when (item) {
                                                is PublishedFeedItem.PhoneDraft -> edit(item.draft.id)
                                                is PublishedFeedItem.DesktopArticleItem -> openArticle(item.article)
                                            }
                                        }
                                        .padding(vertical = if (isLead) 18.dp else 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(if (isLead) 7.dp else 5.dp),
                                ) {
                                    if (isLead) {
                                        Text(
                                            wording("最新发布 · ${item.siteName.ifBlank { "邻页" }}", "LATEST · ${item.siteName.ifBlank { "KINPAGE" }.uppercase()}"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.8.sp,
                                            color = colors.primary,
                                        )
                                    }
                                    Text(
                                        item.title.ifBlank { wording("无标题文章", "Untitled article") },
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Serif,
                                            fontSize = if (isLead) 21.sp else 17.sp,
                                            lineHeight = if (isLead) 28.sp else 23.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = colors.onSurface,
                                        maxLines = if (isLead) 3 else 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.preview.isNotBlank()) {
                                        Text(
                                            item.preview.replace("\n", " ").trim(),
                                            maxLines = if (isLead) 3 else 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = colors.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = if (isLead) 14.5.sp else 13.5.sp,
                                                lineHeight = if (isLead) 21.sp else 19.sp,
                                            ),
                                        )
                                    }
                                    Text(
                                        metaLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant.copy(alpha = 0.82f),
                                    )
                                }
                                if (index < publishedItems.lastIndex) {
                                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(hairline))
                                }
                            }
                        }
                    }
                } else {
                    item(key = "draft-list") {
                        Column(
                            Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (published) wording("已发布文章", "PUBLISHED") else wording("全部草稿", "DRAFTS"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant,
                                )
                                Text(
                                    wording("${drafts.size} 篇", "${drafts.size}"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                            KinCard(contentPadding = PaddingValues(0.dp)) {
                                drafts.forEachIndexed { index, draft ->
                                    val dateFlags = if (DateUtils.isToday(draft.updatedAt)) DateUtils.FORMAT_SHOW_TIME
                                        else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                                    val timeLabel = DateUtils.formatDateTime(context, draft.updatedAt, dateFlags)
                                    val charCount = draft.charCount
                                    val hasPhoto = draft.hasPhoto || draft.photo != null
                                    val canSwipeDelete = !draft.locked &&
                                        model.task(draft.id)?.let { it.task != null || it.local?.blocked != null } != false
                                    val rowContent: @Composable () -> Unit = {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .background(colors.surfaceContainerLow)
                                                .clickable(role = Role.Button, onClick = { edit(draft.id) })
                                                .padding(horizontal = 16.dp, vertical = 13.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        draft.title.ifBlank { wording("无标题草稿", "Untitled draft") },
                                                        Modifier.weight(1f),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = if (draft.title.isBlank()) colors.onSurfaceVariant else colors.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        timeLabel,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.onSurfaceVariant,
                                                    )
                                                }
                                                if (draft.preview.isNotBlank()) {
                                                    Text(
                                                        draft.preview.replace("\n", " ").trim(),
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        color = colors.onSurfaceVariant,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                    )
                                                }
                                                val metaParts = buildList {
                                                    if (published) draft.siteName?.let(::add)
                                                    if (hasPhoto) add(wording("含配图", "Photo"))
                                                    if (charCount > 0) add(wording("$charCount 字", if (charCount == 1) "1 char" else "$charCount chars"))
                                                }
                                                if (metaParts.isNotEmpty()) {
                                                    Text(
                                                        metaParts.joinToString(" · "),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (published && draft.siteName != null) colors.primary else colors.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            Icon(
                                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                null,
                                                Modifier.size(18.dp),
                                                tint = colors.outline,
                                            )
                                        }
                                    }
                                    if (canSwipeDelete) {
                                        val swipeState = rememberSwipeToDismissBoxState(
                                            confirmValueChange = { value ->
                                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                                    deletingDraft = draft
                                                }
                                                false
                                            },
                                        )
                                        SwipeToDismissBox(
                                            state = swipeState,
                                            enableDismissFromStartToEnd = false,
                                            backgroundContent = {
                                                Box(
                                                    Modifier
                                                        .fillMaxSize()
                                                        .background(colors.error)
                                                        .padding(horizontal = 20.dp),
                                                    contentAlignment = Alignment.CenterEnd,
                                                ) {
                                                    Icon(Icons.Default.Delete, wording("删除", "Delete"), tint = Color.White)
                                                }
                                            },
                                            content = { rowContent() },
                                        )
                                    } else {
                                        rowContent()
                                    }
                                    if (index < drafts.lastIndex) KinDivider(insetStart = 16.dp)
                                }
                            }
                            if (visibleDesktopDrafts.isNotEmpty()) {
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        wording("桌面草稿", "DESKTOP DRAFTS"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                    Text(
                                        wording("${visibleDesktopDrafts.size} 篇", "${visibleDesktopDrafts.size}"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                KinCard(contentPadding = PaddingValues(0.dp)) {
                                    visibleDesktopDrafts.forEachIndexed { index, item ->
                                        val dateFlags = if (DateUtils.isToday(item.updatedAt)) DateUtils.FORMAT_SHOW_TIME
                                            else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                                        val timeLabel = DateUtils.formatDateTime(context, item.updatedAt, dateFlags)
                                        Column(
                                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    item.title.ifBlank { wording("无标题草稿", "Untitled draft") },
                                                    Modifier.weight(1f),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    timeLabel,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            if (item.preview.isNotBlank()) {
                                                Text(
                                                    item.preview.replace("\n", " ").trim(),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = colors.onSurfaceVariant,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (item.siteName.isNotBlank()) StatusMark(item.siteName, positive = true)
                                                StatusMark(wording("桌面草稿", "Desktop draft"))
                                            }
                                        }
                                        if (index < visibleDesktopDrafts.lastIndex) KinDivider(insetStart = 16.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

        // #3 SCRIMLESS SHEET — no dark overlay, background stays bright & scrollable, drag > 40dp to dismiss
        AnimatedVisibility(
            visible = sheetOpen,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(550, easing = SheetEase)) { it },
            exit = slideOutVertically(tween(420, easing = SheetEase)) { it },
        ) {
            ScrimlessAchievementsSheet(
                stats = stats,
                onDismiss = { onSheetChange(false) },
                onCompose = {
                    onSheetChange(false)
                    model.createDraft(opened = edit)
                },
            )
        }
        deletingDraft?.let { target ->
            ConfirmDialog(
                wording("移除这篇草稿？", "Remove this draft?"),
                wording("草稿将从这台手机移除，无法恢复。", "This draft will be removed from this phone."),
                wording("移除", "Remove"),
                { deletingDraft = null },
            ) {
                val targetId = target.id
                deletingDraft = null
                model.deleteDraft(targetId) {}
            }
        }
    }
}

private sealed interface PublishedFeedItem {
    val title: String
    val preview: String
    val siteName: String
    val updatedAt: Long

    data class PhoneDraft(val draft: Draft) : PublishedFeedItem {
        override val title: String get() = draft.title
        override val preview: String get() = draft.preview
        override val siteName: String get() = draft.siteName.orEmpty()
        override val updatedAt: Long get() = draft.publishedAt ?: draft.updatedAt
    }

    data class DesktopArticleItem(val article: DesktopArticle) : PublishedFeedItem {
        override val title: String get() = article.title
        override val preview: String get() = article.preview
        override val siteName: String get() = article.siteName
        override val updatedAt: Long get() = article.publishedAt ?: article.updatedAt
    }
}

@Composable
private fun SiteFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClick = onClick),
        shape = CircleShape,
        color = if (selected) colors.primary else colors.surfaceContainerLow,
        border = if (selected) null else BorderStroke(0.5.dp, colors.outlineVariant),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onPrimary else colors.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun SwipeableHeroCard(
    page: Int,
    published: Boolean,
    draftsCount: Int,
    stats: WritingStats,
    workspace: Workspace?,
    collapseFraction: Float,
    edgeHint: String?,
    paperBg: Color,
    onPageChange: (Int) -> Unit,
    onEdgeBounce: (Boolean) -> Unit,
    onFillGap: () -> Unit,
    onOpenBadges: () -> Unit,
    masthead: @Composable () -> Unit,
) {
    val wording = language()
    val dark = isKinPageDark()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val thresholdPx = with(density) { 44.dp.toPx() }
    val dragX = remember { Animatable(0f) }
    val daily = workspace?.daily
    // Keep the phone's choice across refreshes until the desktop changes its daily artwork.
    var selectedImage by key(workspace?.desktopId, daily?.date, daily?.imageUrl, daily?.images) {
        rememberSaveable { mutableStateOf(daily?.imageUrl) }
    }
    val dailyBitmap by rememberDailyBackdropBitmap(selectedImage)

    Box(
        Modifier
            .fillMaxWidth()
            .clipToBounds()
            .offset { IntOffset(dragX.value.roundToInt(), 0) }
            .pointerInput(page) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onHorizontalDrag = { _, amount ->
                        totalDrag += amount
                        val atBoundary = (page == 0 && totalDrag > 0) || (page == 2 && totalDrag < 0)
                        val damped = if (atBoundary) totalDrag * 0.22f else totalDrag * 0.45f
                        scope.launch { dragX.snapTo(damped) }
                    },
                    onDragEnd = {
                        when {
                            totalDrag < -thresholdPx -> {
                                if (page < 2) onPageChange(page + 1) else onEdgeBounce(false)
                            }
                            totalDrag > thresholdPx -> {
                                if (page > 0) onPageChange(page - 1) else onEdgeBounce(true)
                            }
                        }
                        scope.launch {
                            dragX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                        }
                    },
                    onDragCancel = {
                        scope.launch { dragX.animateTo(0f, spring()) }
                    },
                )
            },
    ) {
        // Full-bleed edge-to-edge magazine cover backdrop
        val photo = if (page == 0) dailyBitmap else null
        if (photo != null) {
            Image(
                bitmap = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        translationY = collapseFraction * 18f
                        scaleX = 1.04f
                        scaleY = 1.04f
                    },
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.44f),
                                Color.Black.copy(alpha = 0.14f),
                                Color.Black.copy(alpha = 0.62f),
                            ),
                        ),
                    ),
            )
        } else {
            HeroSceneArtwork(
                page = page,
                dark = dark,
                parallax = collapseFraction,
                modifier = Modifier.matchParentSize(),
            )
        }

        // Soft bottom melt into the pure white/black editorial paper canvas
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(58.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, paperBg.copy(alpha = 0.72f), paperBg),
                    ),
                ),
        )

        // Full-bleed edge-to-edge cover; center inner masthead & quote at max 720dp on widescreen
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
            masthead()

            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val tabs = listOf(
                        wording("概览", "Overview"),
                        wording("月历", "Calendar"),
                        wording("徽章", "Badges"),
                    )
                    tabs.forEachIndexed { idx, label ->
                        val active = idx == page
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Tab, onClick = { onPageChange(idx) }),
                            shape = CircleShape,
                            color = if (active) Color.Black.copy(alpha = 0.46f)
                            else Color.Black.copy(alpha = 0.22f),
                            border = if (active) BorderStroke(0.6.dp, Color.White.copy(alpha = 0.36f)) else null,
                        ) {
                            Text(
                                label,
                                Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.84f),
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }
                if (edgeHint != null) {
                    Text(
                        edgeHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.34f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                } else if (page == 0 && daily != null && daily.images.size > 1) {
                    val position = daily.images.indexOf(selectedImage) + 1
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f))
                            .clickable(role = Role.Button) { selectedImage = daily.nextImage(selectedImage) }
                            .semantics { stateDescription = "$position / ${daily.images.size}" }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Default.Refresh, null, Modifier.size(14.dp), tint = Color.White)
                        Text(
                            wording("换一版", "Next art"),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                } else {
                    Text(
                        wording("左右滑动切换", "Swipe"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
            }

            AnimatedContent(
                targetState = page,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                label = "hero slide",
            ) { activePage ->
                when (activePage) {
                    0 -> HeroOverviewSlide(published, draftsCount, stats, daily, onOpenBadges)
                    1 -> HeroCalendarSlide(stats, daily, onFillGap)
                    else -> HeroBadgesSlide(stats, onOpenBadges)
                }
            }

            // Sleek integrated stats strip inside the magazine cover (replaces heavy white OverlapStatsBar)
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenBadges),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.34f),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.22f)),
            ) {
                Row(
                    Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        wording("${formatCompactNumber(stats.totalChars)} 字", "${formatCompactNumber(stats.totalChars)} chars"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                    Text("·", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f))
                    Text(
                        wording("${stats.currentStreak}天连续", "${stats.currentStreak}d streak"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.90f),
                    )
                    Text("·", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f))
                    Text(
                        wording("${stats.unlockedCount}/${stats.badges.size} 徽章 ›", "${stats.unlockedCount}/${stats.badges.size} badges ›"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xffffd166),
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun HeroOverviewSlide(
    published: Boolean,
    draftsCount: Int,
    stats: WritingStats,
    daily: DailyDesk?,
    onOpenBadges: () -> Unit,
) {
    val wording = language()
    val dailyQuote = daily?.quote?.takeIf { it.isNotBlank() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (dailyQuote != null) {
            // Pure editorial poster: let the painting breathe, keep only the daily quote at bottom
            Spacer(Modifier.height(52.dp))
            Text(
                dailyQuote,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Text(
                wording("今日写作状态", "TODAY'S STUDIO"),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.88f),
                letterSpacing = 0.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(Modifier.fillMaxWidth().clipToBounds()) {
                AnimatedContent(
                    targetState = Pair(published, draftsCount),
                    transitionSpec = {
                        (slideInVertically(tween(700, easing = SheetEase)) { it } + fadeIn(tween(420))) togetherWith
                            (slideOutVertically(tween(580, easing = SheetEase)) { -it } + fadeOut(tween(280)))
                    },
                    label = "linked headline",
                ) { (isPub, count) ->
                    Text(
                        wording(
                            if (isPub) "已发布 $count 篇作品" else "手头有 $count 篇草稿",
                            englishWritingHeadline(isPub, count),
                        ),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = 26.sp,
                        ),
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCalendarSlide(stats: WritingStats, daily: DailyDesk?, onFillGap: () -> Unit) {
    val wording = language()
    val weekdays = if (wording.chinese) listOf("一", "二", "三", "四", "五", "六", "日")
        else listOf("M", "T", "W", "T", "F", "S", "S")
    val weeks = remember(stats.calendar) { stats.calendar.chunked(7) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                daily?.takeIf { it.date == stats.today.toString() }?.calendarText?.takeIf { it.isNotBlank() }
                    ?: wording("近 5 周写作日历", "5-Week Writing Calendar"),
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Text(
                wording("点按空白日期补写", "Tap empty day to write"),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f),
            )
        }
        Row(Modifier.fillMaxWidth()) {
            weekdays.forEach { day ->
                Text(
                    day,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                week.forEach { cell ->
                    Box(Modifier.weight(1f).height(28.dp), contentAlignment = Alignment.Center) {
                        when {
                            cell.isFuture -> {
                                Box(
                                    Modifier
                                        .size(6.dp)
                                        .background(Color.White.copy(alpha = 0.2f), CircleShape),
                                )
                            }
                            cell.hasEntry -> {
                                CalendarDaySticker(
                                    dayOfMonth = cell.date.dayOfMonth,
                                    seed = cell.date.dayOfYear,
                                    isToday = cell.isToday,
                                )
                            }
                            else -> {
                                // #4 FILL THE GAP — dashed circle + radial fill from center on tap
                                EmptyCalendarSlot(isToday = cell.isToday, onFillGap = onFillGap)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCalendarSlot(isToday: Boolean, onFillGap: () -> Unit) {
    val wording = language()
    val scope = rememberCoroutineScope()
    val fillProgress = remember { Animatable(0f) }

    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button) {
                if (fillProgress.value == 0f) {
                    scope.launch {
                        fillProgress.animateTo(1f, tween(210, easing = SheetEase))
                        onFillGap()
                        fillProgress.snapTo(0f)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = if (isToday) Color.White else Color.White.copy(alpha = 0.52f),
                style = Stroke(
                    width = if (isToday) 1.5.dp.toPx() else 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)),
                ),
            )
            if (fillProgress.value > 0f) {
                drawCircle(
                    color = Color(0xffffd166),
                    radius = (size.minDimension / 2f) * fillProgress.value,
                )
            }
        }
        Icon(
            Icons.Default.Add,
            wording("补写草稿", "Write for this day"),
            Modifier.size(11.dp),
            tint = if (fillProgress.value > 0.4f) Color(0xff14261c)
            else Color.White.copy(alpha = if (isToday) 1f else 0.78f),
        )
    }
}

@Composable
private fun HeroBadgesSlide(stats: WritingStats, onOpenBadges: () -> Unit) {
    val wording = language()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                wording("荣誉展柜 · ${stats.unlockedCount}/${stats.badges.size}", "Trophy Case · ${stats.unlockedCount}/${stats.badges.size}"),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                ),
                color = Color.White,
            )
            Text(
                wording("详情 ›", "Inspect ›"),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .clickable(role = Role.Button, onClick = onOpenBadges)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        // Display ALL 4 sculpted medals on a cohesive trophy shelf
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            stats.badges.forEach { badge ->
                val shortTitle = when (badge.id) {
                    BadgeId.ActiveDays -> wording("写作天数", "Days")
                    BadgeId.Streak -> wording("连续写作", "Streak")
                    BadgeId.Published -> wording("文章里程", "Posts")
                    BadgeId.Planet -> wording("星球上线", "Planets")
                }
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = if (badge.unlocked) 0.24f else 0.14f))
                        .clickable(role = Role.Button, onClick = onOpenBadges)
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BadgeMedalGraphic(
                        id = badge.id,
                        unlocked = badge.unlocked,
                        size = 46.dp,
                        tier = badge.tier,
                        progress = badge.progress,
                        showRing = true,
                    )
                    Text(
                        shortTitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (badge.unlocked) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.18f),
                    ) {
                        Text(
                            if (badge.unlocked) "Lv.${badge.tier}" else wording(badge.progressTextZh, badge.progressTextEn),
                            Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = if (badge.unlocked) 1f else 0.78f),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlapStatsBar(
    stats: WritingStats,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val wording = language()
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f)
            .shadow(5.dp, RoundedCornerShape(16.dp), clip = false)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(0.5.dp, colors.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 13.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatColumn(
                value = formatCompactNumber(stats.totalChars),
                label = wording("累计字数", "Chars"),
                accent = colors.primary,
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(0.5.dp).height(28.dp).background(colors.outlineVariant))
            StatColumn(
                value = wording("${stats.currentStreak}天", "${stats.currentStreak}d"),
                label = wording("连续写作", "Streak"),
                accent = colors.tertiary,
                modifier = Modifier.weight(1f),
            )
            Box(Modifier.width(0.5.dp).height(28.dp).background(colors.outlineVariant))
            StatColumn(
                value = "${stats.unlockedCount}/${stats.badges.size}",
                label = wording("徽章成就", "Badges"),
                accent = colors.secondary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

private fun formatCompactNumber(value: Long): String = when {
    value >= 10_000 -> String.format(java.util.Locale.ROOT, "%.1fw", value / 10_000f)
    value >= 1_000 -> String.format(java.util.Locale.ROOT, "%.1fk", value / 1_000f)
    else -> value.toString()
}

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
private fun ScrimlessAchievementsSheet(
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
private fun BadgeTile(badge: WritingBadge, modifier: Modifier = Modifier) {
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

@Composable
internal fun DesktopConnectionRow(model: WorkspaceModel, open: () -> Unit) {
    val wording = language()
    val active = model.activeDevice
    val colors = MaterialTheme.colorScheme
    val online = model.presence == Presence.Online
    val attention = model.presence == Presence.Attention
    val statusColor = when {
        online -> colors.tertiary
        attention -> colors.error
        else -> colors.outline
    }
    KinCard(
        onClick = open,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(10.dp)
                    .background(if (active == null) colors.primary else statusColor, CircleShape),
            )
            if (active != null) {
                Text(
                    active.name,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    wording.presence(model.presence, model.connectionIssue),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (online || attention) statusColor else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    wording("连接桌面版邻页", "Connect to KinPage"),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.primary,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                null,
                Modifier.size(18.dp),
                tint = colors.outline,
            )
        }
    }
}

@Composable
internal fun ColumnScope.DraftScreen(
    model: WorkspaceModel, id: String, back: () -> Unit, publish: () -> Unit, task: () -> Unit, edit: (String) -> Unit,
) {
    val wording = language()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val dark = isKinPageDark()
    val focus = LocalFocusManager.current
    val bodyFocus = remember(id) { FocusRequester() }
    val draft = model.draft?.takeIf { it.id == id }
    var titleInput by remember(id) { mutableStateOf(TextFieldValue(draft?.title.orEmpty())) }
    var bodyInput by remember(id) { mutableStateOf(TextFieldValue(draft?.content.orEmpty())) }
    val history = remember(id) { TextHistory(draft?.content.orEmpty()) }
    var historyTick by remember(id) { mutableIntStateOf(0) }
    var preview by rememberSaveable(id) { mutableStateOf(false) }
    var showFormatBar by rememberSaveable(id) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var remove by remember { mutableStateOf(false) }
    var typingTick by remember(id) { mutableIntStateOf(0) }
    var focusChromeDimmed by remember(id) { mutableStateOf(false) }
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    // Typewriter focus mode: softly dim top bar chrome while actively typing, restore on pause
    LaunchedEffect(typingTick, preview, menu) {
        if (typingTick > 0 && !preview && !menu) {
            focusChromeDimmed = true
            delay(2_200)
            focusChromeDimmed = false
        } else {
            focusChromeDimmed = false
        }
    }
    val chromeAlpha by animateFloatAsState(
        targetValue = if (focusChromeDimmed) 0.28f else 1f,
        animationSpec = tween(360),
        label = "focus chrome alpha",
    )

    // Crisp neutral KinPage palette (pure white light / true black dark)
    val canvasBg = if (dark) Color(0xff000000) else Color(0xffffffff)
    val inkPrimary = colors.onSurface
    val inkBody = colors.onSurface.copy(alpha = 0.88f)
    val inkMuted = colors.onSurfaceVariant
    val softCircleBg = if (dark) Color(0xff2c2c2e) else Color(0xfff2f2f7)
    val dockCapsuleBg = if (dark) Color(0xff1c1c1e).copy(alpha = 0.95f) else Color(0xfff2f2f7).copy(alpha = 0.96f)
    val dockCapsuleBorder = colors.outlineVariant
    val dockToolBg = if (dark) Color(0xff2c2c2e) else Color(0xffffffff)
    val ctaBg = if (dark) Color(0xffffffff) else Color(0xff111315)
    val ctaContent = if (dark) Color(0xff111315) else Color(0xffffffff)

    val charCount = draft?.content?.trim()?.length ?: 0
    val statusDotColor = when {
        draft == null -> Color.Transparent
        model.draftSaveFailed -> colors.error
        model.savingDraft -> colors.secondary
        else -> colors.tertiary
    }
    val saveStatus = when {
        draft == null -> null
        draft.locked -> draft.siteName ?: wording("已发布", "Published")
        model.savingDraft -> wording("正在保存…", "Saving…")
        model.draftSaveFailed -> wording("保存失败", "Save failed")
        else -> wording("已保存 · $charCount 字", "Saved · $charCount")
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) model.pickPhoto(id, uri)
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(canvasBg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Minimal floating top bar: circular back (<), subtle status pill, circular menu (≡)
        Row(
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .graphicsLayer { alpha = chromeAlpha }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = back),
                shape = CircleShape,
                color = softCircleBg,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        wording("返回", "Back"),
                        Modifier.size(22.dp),
                        tint = inkPrimary,
                    )
                }
            }

            if (saveStatus != null) {
                Surface(
                    shape = CircleShape,
                    color = softCircleBg,
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(6.dp).background(statusDotColor, CircleShape))
                        Text(
                            saveStatus,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (model.draftSaveFailed) colors.error else inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (draft != null) {
                Box {
                    Surface(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = { menu = true }),
                        shape = CircleShape,
                        color = softCircleBg,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Menu,
                                wording("更多", "More"),
                                Modifier.size(19.dp),
                                tint = inkPrimary,
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = menu,
                        onDismissRequest = { menu = false },
                        containerColor = colors.surfaceContainerLow,
                    ) {
                        DropdownMenuItem(text = { Text(wording("分享 Markdown", "Share Markdown")) }, onClick = {
                            menu = false
                            context.shareText("# ${draft.title}\n\n${draft.content}", wording("分享 Markdown", "Share Markdown"))
                        })
                        DropdownMenuItem(text = { Text(wording("复制为新草稿", "Duplicate draft")) }, onClick = {
                            menu = false
                            model.createDraft(draft, edit)
                        })
                        if (model.task(id)?.let { it.task != null || it.local?.blocked != null } != false) {
                            DropdownMenuItem(
                                text = { Text(wording("移除本地副本", "Remove local copy"), color = colors.error) },
                                onClick = {
                                    menu = false
                                    remove = true
                                },
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.size(42.dp))
            }
        }

        if (draft == null) return@Column
        val editable = !draft.locked && !model.confirming
        val dateStamp = remember(draft.updatedAt, wording.chinese) {
            formatEditorialDate(wording, draft.updatedAt)
        }
        val siteLabel = draft.siteName ?: model.activeDevice?.name ?: wording("本地草稿", "LOCAL DRAFT")

        // Full-bleed open editorial canvas (centered at max 720dp for comfortable line length on widescreen)
        Column(
            Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(8.dp))

            // Editorial date + site eyebrow
            Row(
                Modifier.padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    dateStamp,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.8.sp,
                    color = inkMuted,
                )
                Text("·", style = MaterialTheme.typography.labelSmall, color = inkMuted)
                Text(
                    if (draft.locked) siteLabel else wording("$siteLabel 草稿", "$siteLabel DRAFT"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (draft.locked) {
                Box(Modifier.padding(bottom = 12.dp)) {
                    StatusMark(
                        draft.siteName ?: wording("等待桌面", "Waiting for desktop"),
                        positive = draft.publishedAt != null,
                        showDot = true,
                    )
                }
            }

            if (model.draftSaveFailed) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorContainer,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            wording("保存到本机失败", "Local save failed"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onErrorContainer,
                        )
                        TextButton(onClick = { model.changeDraft(id, draft.title, draft.content) }) {
                            Text(wording("重试", "Retry"), color = colors.onErrorContainer, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (editable && !preview) {
                DraftField(
                    label = wording("文章标题", "Article title"),
                    placeholder = wording("写一个标题…", "Title"),
                    value = titleInput.withDraftText(draft.title),
                    onChange = {
                        titleInput = it
                        if (it.text != draft.title) {
                            typingTick++
                            model.changeDraft(id, title = it.text)
                        }
                    },
                    textColor = inkPrimary,
                    placeholderColor = inkMuted.copy(alpha = 0.48f),
                    cursorColor = colors.primary,
                    onNext = { bodyFocus.requestFocus() },
                )

                // Inline cover photo preview directly on the editorial canvas
                if (draft.photo != null) {
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    ) {
                        DraftPhoto(draft.photo, Modifier.fillMaxSize())
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                                    ),
                                ),
                        )
                        Row(
                            Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.45f),
                            ) {
                                Text(
                                    wording("配图 · 将随正文一同发布", "Photo · Included when publishing"),
                                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !model.loadingPhoto, role = Role.Button) {
                                        model.pickPhoto(id, null)
                                    },
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.50f),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Close,
                                        wording("移除照片", "Remove photo"),
                                        Modifier.size(15.dp),
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                val liveMarkdown = remember(inkMuted, colors.primary, softCircleBg) {
                    LiveMarkdownVisualTransformation(inkMuted, colors.primary, softCircleBg)
                }
                DraftField(
                    label = wording("正文（Markdown）", "Body Markdown"),
                    placeholder = wording("点此继续写作…", "Tap here to continue"),
                    value = bodyInput.withDraftText(draft.content),
                    onChange = {
                        bodyInput = it
                        if (it.text != draft.content) {
                            typingTick++
                            history.record(it.text)
                            historyTick++
                            model.changeDraft(id, content = it.text)
                        }
                    },
                    textColor = inkBody,
                    placeholderColor = inkMuted.copy(alpha = 0.58f),
                    cursorColor = colors.primary,
                    visualTransformation = liveMarkdown,
                    modifier = Modifier.focusRequester(bodyFocus),
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Markdown",
                        style = MaterialTheme.typography.labelSmall,
                        color = inkMuted.copy(alpha = 0.7f),
                    )
                    Text(
                        wording("$charCount 字", if (charCount == 1) "1 char" else "$charCount chars"),
                        style = MaterialTheme.typography.labelSmall,
                        color = inkMuted.copy(alpha = 0.7f),
                    )
                }
            } else {
                Column(
                    Modifier.padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        draft.title.ifBlank { wording("无标题草稿", "Untitled draft") },
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Serif,
                            fontSize = 28.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp,
                        ),
                        color = inkPrimary,
                    )
                    draft.photo?.let {
                        DraftPhoto(it, Modifier.fillMaxWidth().heightIn(max = 260.dp))
                    }
                    if (draft.content.isBlank()) {
                        Text(
                            wording("暂无正文", "No body yet"),
                            style = MaterialTheme.typography.bodyLarge,
                            color = inkMuted,
                        )
                    } else {
                        ArticleText(draft.content, true)
                    }
                }
            }
        }

        // Bottom floating pill dock area (centered at max 720dp on widescreen)
        Column(
            Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!draft.locked) {
                AnimatedVisibility(visible = showFormatBar && editable && !preview) {
                    key(historyTick) {
                        MarkdownFormatToolbar(
                            canUndo = history.canUndo,
                            canRedo = history.canRedo,
                            chipBg = dockToolBg,
                            chipText = inkPrimary,
                            dividerColor = inkMuted.copy(alpha = 0.25f),
                            onUndo = {
                                history.undo()?.let { restored ->
                                    bodyInput = TextFieldValue(restored, androidx.compose.ui.text.TextRange(restored.length))
                                    historyTick++
                                    model.changeDraft(id, content = restored)
                                }
                            },
                            onRedo = {
                                history.redo()?.let { restored ->
                                    bodyInput = TextFieldValue(restored, androidx.compose.ui.text.TextRange(restored.length))
                                    historyTick++
                                    model.changeDraft(id, content = restored)
                                }
                            },
                            onTool = { tool ->
                                val current = bodyInput.withDraftText(draft.content)
                                val next = applyMarkdownTool(current, tool)
                                bodyInput = next
                                if (next.text != draft.content) {
                                    history.record(next.text)
                                    historyTick++
                                    model.changeDraft(id, content = next.text)
                                }
                                bodyFocus.requestFocus()
                            },
                        )
                    }
                }
                if (model.loadingPhoto) {
                    LinearProgressIndicator(
                        Modifier.fillMaxWidth().clip(CircleShape),
                        color = colors.primary,
                        trackColor = dockCapsuleBg,
                    )
                }

                val canPublish = draft.title.isNotBlank() && draft.content.isNotBlank() &&
                    !model.loadingPhoto && !model.draftSaveFailed && editable

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(10.dp, CircleShape, clip = false),
                    shape = CircleShape,
                    color = dockCapsuleBg,
                    border = BorderStroke(0.5.dp, dockCapsuleBorder),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // 1. Photo picker
                        JournalDockIconButton(
                            bg = if (draft.photo != null) ctaBg.copy(alpha = 0.14f) else dockToolBg,
                            enabled = editable && !model.loadingPhoto,
                            contentDescription = if (draft.photo == null) wording("添加配图", "Add Photo")
                            else wording("更换配图", "Replace Photo"),
                            onClick = {
                                focus.clearFocus()
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CameraGlyph(tint = inkPrimary)
                                if (draft.photo != null) {
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 5.dp, y = (-4).dp)
                                            .size(6.dp)
                                            .background(colors.primary, CircleShape),
                                    )
                                }
                            }
                        }

                        // 2. Markdown format toolbar toggle
                        JournalDockIconButton(
                            bg = if (showFormatBar && !preview) ctaBg else dockToolBg,
                            enabled = editable && !preview,
                            contentDescription = wording("格式工具栏", "Format toolbar"),
                            onClick = { showFormatBar = !showFormatBar },
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                null,
                                Modifier.size(20.dp),
                                tint = if (showFormatBar && !preview) ctaContent else inkPrimary,
                            )
                        }

                        // 3. Preview / Edit toggle
                        JournalDockIconButton(
                            bg = if (preview) ctaBg else dockToolBg,
                            enabled = editable,
                            contentDescription = if (preview) wording("返回编辑", "Back to edit")
                            else wording("预览", "Preview"),
                            onClick = {
                                focus.clearFocus()
                                preview = !preview
                            },
                        ) {
                            EyeGlyph(tint = if (preview) ctaContent else inkPrimary)
                        }

                        // 4. Quick bullet list insert
                        JournalDockIconButton(
                            bg = dockToolBg,
                            enabled = editable && !preview,
                            contentDescription = wording("插入列表", "Insert list"),
                            onClick = {
                                val current = bodyInput.withDraftText(draft.content)
                                val next = applyMarkdownTool(current, MarkdownTool.Bullet)
                                bodyInput = next
                                if (next.text != draft.content) {
                                    history.record(next.text)
                                    historyTick++
                                    model.changeDraft(id, content = next.text)
                                }
                                bodyFocus.requestFocus()
                            },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.List,
                                null,
                                Modifier.size(20.dp),
                                tint = inkPrimary,
                            )
                        }

                        // 5. High-contrast dark primary CTA (Publish)
                        Surface(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(CircleShape)
                                .clickable(
                                    enabled = canPublish,
                                    role = Role.Button,
                                    onClick = {
                                        focus.clearFocus()
                                        publish()
                                    },
                                ),
                            shape = CircleShape,
                            color = if (canPublish) ctaBg else ctaBg.copy(alpha = 0.24f),
                        ) {
                            Box(
                                Modifier.padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    wording("发布", "Publish"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (canPublish) ctaContent else ctaContent.copy(alpha = 0.65f),
                                )
                            }
                        }
                    }
                }
            } else {
                // Locked / published article floating pill bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    color = dockCapsuleBg,
                    border = BorderStroke(0.5.dp, dockCapsuleBorder),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (model.task(id) != null) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button, onClick = task),
                                shape = CircleShape,
                                color = dockToolBg,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        wording("查看发布任务", "View Task"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = inkPrimary,
                                    )
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = { model.createDraft(draft, edit) }),
                            shape = CircleShape,
                            color = ctaBg,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    wording("基于此文修订", "Revise Copy"),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ctaContent,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (remove) ConfirmDialog(
        wording("移除本地副本？", "Remove the local copy?"),
        wording("这份草稿将从手机移除。桌面已接收的文章和任务仍可在桌面查看。",
            "This removes the draft from your phone. The desktop keeps any article and task it already accepted."),
        wording("移除", "Remove"), { remove = false },
    ) {
        remove = false
        model.deleteDraft(id, back)
    }
}

@Composable
private fun JournalDockIconButton(
    bg: Color,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = CircleShape,
        color = if (enabled) bg else bg.copy(alpha = 0.45f),
    ) {
        Box(
            Modifier.graphicsLayer { alpha = if (enabled) 1f else 0.4f },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun CameraGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val w = size.width
        val h = size.height
        // Camera body
        drawRoundRect(
            color = tint,
            topLeft = androidx.compose.ui.geometry.Offset(w * 0.10f, h * 0.28f),
            size = androidx.compose.ui.geometry.Size(w * 0.80f, h * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = stroke,
        )
        // Top viewfinder bump
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.28f),
            end = androidx.compose.ui.geometry.Offset(w * 0.40f, h * 0.16f),
            strokeWidth = 1.7.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(w * 0.40f, h * 0.16f),
            end = androidx.compose.ui.geometry.Offset(w * 0.60f, h * 0.16f),
            strokeWidth = 1.7.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = androidx.compose.ui.geometry.Offset(w * 0.60f, h * 0.16f),
            end = androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.28f),
            strokeWidth = 1.7.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
        // Center lens
        drawCircle(
            color = tint,
            radius = w * 0.15f,
            center = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.56f),
            style = stroke,
        )
    }
}

@Composable
private fun EyeGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(20.dp)) {
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        val w = size.width
        val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.08f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.14f, w * 0.92f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.86f, w * 0.08f, h * 0.50f)
        }
        drawPath(path, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = w * 0.13f,
            center = androidx.compose.ui.geometry.Offset(w * 0.50f, h * 0.50f),
            style = stroke,
        )
    }
}

@Composable
private fun MarkdownFormatToolbar(
    canUndo: Boolean,
    canRedo: Boolean,
    chipBg: Color,
    chipText: Color,
    dividerColor: Color,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onTool: (MarkdownTool) -> Unit,
) {
    val wording = language()
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FormatChip("↶", chipBg, chipText, enabled = canUndo, onClick = onUndo)
        FormatChip("↷", chipBg, chipText, enabled = canRedo, onClick = onRedo)
        Box(Modifier.width(1.dp).height(18.dp).background(dividerColor))
        FormatChip("H2", chipBg, chipText, onClick = { onTool(MarkdownTool.Heading) })
        FormatChip("B", chipBg, chipText, bold = true, onClick = { onTool(MarkdownTool.Bold) })
        FormatChip("I", chipBg, chipText, onClick = { onTool(MarkdownTool.Italic) })
        FormatChip(wording("引用", "Quote"), chipBg, chipText, onClick = { onTool(MarkdownTool.Quote) })
        FormatChip(wording("列表", "List"), chipBg, chipText, onClick = { onTool(MarkdownTool.Bullet) })
        FormatChip("</>", chipBg, chipText, onClick = { onTool(MarkdownTool.Code) })
        FormatChip(wording("链接", "Link"), chipBg, chipText, onClick = { onTool(MarkdownTool.Link) })
    }
}

@Composable
private fun FormatChip(
    label: String,
    chipBg: Color,
    chipText: Color,
    enabled: Boolean = true,
    bold: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = CircleShape,
        color = if (enabled) chipBg else chipBg.copy(alpha = 0.4f),
    ) {
        Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                color = if (enabled) chipText else chipText.copy(alpha = 0.35f),
            )
        }
    }
}

private fun TextFieldValue.withDraftText(text: String): TextFieldValue =
    if (this.text == text) this else copy(text = text, composition = null)

@Composable
private fun DraftField(
    label: String,
    placeholder: String,
    value: TextFieldValue,
    onChange: (TextFieldValue) -> Unit,
    textColor: Color,
    placeholderColor: Color,
    cursorColor: Color,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onNext: (() -> Unit)? = null,
) {
    val isTitle = onNext != null
    val style = if (isTitle) {
        MaterialTheme.typography.headlineMedium.copy(
            fontFamily = FontFamily.Serif,
            fontSize = 28.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        )
    } else {
        MaterialTheme.typography.bodyLarge.copy(
            fontSize = 16.5.sp,
            lineHeight = 27.5.sp,
            letterSpacing = 0.1.sp,
        )
    }
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
        textStyle = style.copy(color = textColor),
        singleLine = false,
        minLines = if (isTitle) 1 else 12,
        maxLines = if (isTitle) 4 else Int.MAX_VALUE,
        cursorBrush = SolidColor(cursorColor),
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(imeAction = if (isTitle) ImeAction.Next else ImeAction.Default),
        keyboardActions = if (onNext == null) KeyboardActions.Default else KeyboardActions(onNext = { onNext() }),
        decorationBox = { field ->
            Box(
                Modifier.fillMaxWidth().heightIn(min = if (isTitle) 44.dp else 220.dp),
                contentAlignment = Alignment.TopStart,
            ) {
                if (value.text.isEmpty()) {
                    Text(
                        placeholder,
                        Modifier.clearAndSetSemantics {},
                        style = style,
                        color = placeholderColor,
                    )
                }
                field()
            }
        },
    )
}

@Composable
private fun DraftAttachment(
    encoded: String,
    enabled: Boolean,
    containerColor: Color,
    titleColor: Color,
    subtitleColor: Color,
    remove: () -> Unit,
) {
    val wording = language()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DraftPhoto(encoded, Modifier.size(38.dp), thumbnail = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(wording("草稿配图", "Draft Photo"), style = MaterialTheme.typography.titleSmall, color = titleColor)
                Text(wording("将随正文一同发布", "Included when publishing"), style = MaterialTheme.typography.bodySmall, color = subtitleColor)
            }
            IconButton(onClick = remove, enabled = enabled) {
                Icon(Icons.Default.Close, wording("移除照片", "Remove photo"), tint = subtitleColor)
            }
        }
    }
}

@Composable
private fun DraftPhoto(encoded: String, modifier: Modifier, thumbnail: Boolean = false) {
    val wording = language()
    val bitmap by produceState<ImageBitmap?>(null, encoded, thumbnail) {
        value = null
        value = withContext(Dispatchers.Default) {
            runCatching {
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                val options = BitmapFactory.Options().apply { inSampleSize = if (thumbnail) 4 else 1 }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        modifier.clip(RoundedCornerShape(if (thumbnail) 8.dp else 12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        bitmap?.let {
            Image(
                it,
                wording("这篇草稿的配图", "Draft photo"),
                modifier = if (thumbnail) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                contentScale = if (thumbnail) ContentScale.Crop else ContentScale.Fit,
            )
        }
    }
}

@Composable
internal fun ColumnScope.TargetScreen(
    model: WorkspaceModel, id: String, back: () -> Unit, desktops: () -> Unit, confirmed: () -> Unit,
) {
    val wording = language()
    val draft = model.draft?.takeIf { it.id == id }
    val space = model.workspace
    val device = model.activeDevice
    val sites = space?.sites.orEmpty().filter(Site::canPublish)
    val online = model.presence == Presence.Online
    val phoneOffline = model.presence == Presence.PhoneOffline
    var selectedId by rememberSaveable(id, device?.identity, space?.desktopId) { mutableStateOf<String?>(null) }
    var confirm by rememberSaveable(id, device?.identity, space?.desktopId) { mutableStateOf(false) }
    val target = sites.find { it.id == selectedId }
    val canChooseSite = device != null && model.presence != Presence.Attention && sites.isNotEmpty()
    val colors = MaterialTheme.colorScheme

    PageHeader(wording("选择发布站点", "Choose Site"), back) {
        IconButton(onClick = model::refresh, enabled = !model.refreshing) {
            Icon(Icons.Default.Refresh, wording("刷新", "Refresh"), tint = colors.primary)
        }
    }
    PaperPage(Modifier.weight(1f), spacing = 14.dp) {
        if (device != null) {
            KinCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(wording("当前桌面", "Active Desktop"), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        Text(device.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    }
                    StatusMark(
                        wording.presence(model.presence, model.connectionIssue),
                        positive = online,
                        error = model.presence == Presence.Attention,
                        showDot = true,
                    )
                }
            }
        }
        if (model.refreshing && space == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (device == null || model.presence == Presence.Attention) {
            EmptyPanel(
                title = wording("需要连接桌面", "Connect your desktop"),
                body = model.connectionIssue?.let(wording::issue)
                    ?: wording("配对后即可选择发布站点。", "Pair to choose a site."),
                action = {
                    Button(onClick = desktops, shape = RoundedCornerShape(12.dp)) {
                        Text(wording("连接电脑", "Desktop Connection"))
                    }
                },
            )
        } else if (sites.isEmpty() && !model.refreshing) {
            EmptyPanel(
                title = wording("没有可选的发布站点", "No publishing sites available"),
                body = if (space == null) wording("桌面在线后会同步可用站点。", "Sites will appear when the desktop is online.")
                else wording("请在桌面版邻页中设置站点的发布方式。", "Configure publishing for a site in KinPage on the desktop."),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Section(wording("可用站点", "Available Sites"))
                KinCard(contentPadding = PaddingValues(0.dp)) {
                    sites.forEachIndexed { index, site ->
                        val selected = target == site
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .selectable(selected = selected, role = Role.RadioButton, onClick = { selectedId = site.id })
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                site.name,
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurface,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            if (selected) {
                                Icon(Icons.Default.Check, null, Modifier.size(20.dp), tint = colors.primary)
                            }
                        }
                        if (index < sites.lastIndex) KinDivider(insetStart = 16.dp)
                    }
                }
            }
            if (draft?.photo != null && space?.supportsImages != true) {
                KinCard(containerColor = colors.secondaryContainer) {
                    Text(
                        wording.issue(Issue.Unsupported),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSecondaryContainer,
                    )
                }
            }
        }
    }
    if (canChooseSite) {
        val canConfirm = target != null && draft != null && !draft.locked &&
            (draft.photo == null || space?.supportsImages == true) && !model.confirming && !model.loadingPhoto
        BottomActions {
            Button(
                onClick = { confirm = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = canConfirm,
            ) {
                Text(
                    when {
                        online -> wording("确认发布", "Confirm Publication")
                        phoneOffline -> wording("联网后发布", "Publish After Reconnecting")
                        else -> wording("桌面上线后发布", "Publish When Desktop Is Online")
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
    if (confirm && canChooseSite && target != null && space != null && draft != null) {
        val title = when {
            online -> wording("确认发布文章？", "Publish this article?")
            phoneOffline -> wording("联网后发布？", "Publish after reconnecting?")
            else -> wording("桌面上线后发布？", "Publish when the desktop is online?")
        }
        ConfirmDialog(
            title,
            wording("《${draft.title.trim()}》将由 ${device.name} 发布至「${target.name}」。确认后会保存当前稿件和配图。",
                "“${draft.title.trim()}” will be published to ${target.name} by ${device.name}. Confirmation saves this version and photo for delivery."),
            wording("确认", "Confirm"), { confirm = false },
        ) {
            confirm = false
            model.confirm(id, target, device.identity, space.desktopId, confirmed)
        }
    }
}
