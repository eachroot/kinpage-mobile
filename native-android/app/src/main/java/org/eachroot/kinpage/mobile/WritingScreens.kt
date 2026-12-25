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
import androidx.compose.runtime.Immutable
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

    val phoneDrafts = remember(model.drafts) { model.drafts.filter { it.publishedAt == null } }
    val phonePublished = remember(model.drafts) { model.drafts.filter { it.publishedAt != null } }
    val authoritativeDesktop = model.workspace?.supportsArticles == true
    val desktopLiveArticles = if (authoritativeDesktop) model.desktopArticles else emptyList()
    val desktopPublished = remember(desktopLiveArticles) { desktopLiveArticles.filter { it.status == DesktopArticleStatus.published } }
    val desktopDrafts = remember(desktopLiveArticles) { desktopLiveArticles.filter { it.status == DesktopArticleStatus.draft } }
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
    val drafts = remember(phoneDrafts, query) {
        if (query.isEmpty()) phoneDrafts else phoneDrafts.filter { d ->
            d.title.contains(query, ignoreCase = true) || d.preview.contains(query, ignoreCase = true)
        }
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
                    // Borderless Editorial Publication Stream: Lead Story (index 0) + crisp hairline rows (virtualized)
                    itemsIndexed(
                        items = publishedItems,
                        key = { _, item ->
                            when (item) {
                                is PublishedFeedItem.PhoneDraft -> "pub-phone-${item.draft.id}"
                                is PublishedFeedItem.DesktopArticleItem -> "pub-desktop-${item.article.siteId}-${item.article.articleId}"
                            }
                        },
                        contentType = { index, _ -> if (index == 0 && query.isEmpty()) "published_lead" else "published_row" },
                    ) { index, item ->
                        val isLead = index == 0 && query.isEmpty()
                        val timeLabel = remember(item.updatedAt) {
                            val dateFlags = if (DateUtils.isToday(item.updatedAt)) DateUtils.FORMAT_SHOW_TIME
                                else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                            DateUtils.formatDateTime(context, item.updatedAt, dateFlags)
                        }
                        val metaLine = listOfNotNull(
                            item.siteName.takeIf { it.isNotBlank() },
                            timeLabel,
                        ).joinToString(" · ")

                        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 20.dp)) {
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
                } else {
                    if (drafts.isNotEmpty()) {
                        item(key = "draft-header") {
                            Row(
                                Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 32.dp)
                                    .padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    wording("全部草稿", "DRAFTS"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant,
                                )
                                Text(
                                    wording("${drafts.size} 篇", "${drafts.size}"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        itemsIndexed(
                            items = drafts,
                            key = { _, draft -> "draft-${draft.id}" },
                            contentType = { _, _ -> "phone_draft" },
                        ) { index, draft ->
                            val timeLabel = remember(draft.updatedAt) {
                                val dateFlags = if (DateUtils.isToday(draft.updatedAt)) DateUtils.FORMAT_SHOW_TIME
                                    else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                                DateUtils.formatDateTime(context, draft.updatedAt, dateFlags)
                            }
                            val charCount = draft.charCount
                            val hasPhoto = draft.hasPhoto || draft.photo != null
                            val canSwipeDelete = !draft.locked &&
                                model.task(draft.id)?.let { it.task != null || it.local?.blocked != null } != false
                            val shape = RoundedCornerShape(
                                topStart = if (index == 0) 16.dp else 0.dp,
                                topEnd = if (index == 0) 16.dp else 0.dp,
                                bottomStart = if (index == drafts.lastIndex) 16.dp else 0.dp,
                                bottomEnd = if (index == drafts.lastIndex) 16.dp else 0.dp,
                            )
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
                                            if (hasPhoto) add(wording("含配图", "Photo"))
                                            if (charCount > 0) add(wording("$charCount 字", if (charCount == 1) "1 char" else "$charCount chars"))
                                        }
                                        if (metaParts.isNotEmpty()) {
                                            Text(
                                                metaParts.joinToString(" · "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant,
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
                            Surface(
                                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp),
                                shape = shape,
                                color = colors.surfaceContainerLow,
                            ) {
                                Column {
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
                        }
                    }
                    if (visibleDesktopDrafts.isNotEmpty()) {
                        item(key = "desktop-draft-header") {
                            Row(
                                Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxWidth()
                                    .padding(horizontal = 32.dp)
                                    .padding(top = 18.dp, bottom = 6.dp),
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
                        }
                        itemsIndexed(
                            items = visibleDesktopDrafts,
                            key = { _, item -> "desktop-draft-${item.siteId}-${item.articleId}" },
                            contentType = { _, _ -> "desktop_draft" },
                        ) { index, item ->
                            val timeLabel = remember(item.updatedAt) {
                                val dateFlags = if (DateUtils.isToday(item.updatedAt)) DateUtils.FORMAT_SHOW_TIME
                                    else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                                DateUtils.formatDateTime(context, item.updatedAt, dateFlags)
                            }
                            val shape = RoundedCornerShape(
                                topStart = if (index == 0) 16.dp else 0.dp,
                                topEnd = if (index == 0) 16.dp else 0.dp,
                                bottomStart = if (index == visibleDesktopDrafts.lastIndex) 16.dp else 0.dp,
                                bottomEnd = if (index == visibleDesktopDrafts.lastIndex) 16.dp else 0.dp,
                            )
                            Surface(
                                modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp),
                                shape = shape,
                                color = colors.surfaceContainerLow,
                            ) {
                                Column {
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

@Immutable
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

internal fun formatCompactNumber(value: Long): String = when {
    value >= 10_000 -> String.format(java.util.Locale.ROOT, "%.1fw", value / 10_000f)
    value >= 1_000 -> String.format(java.util.Locale.ROOT, "%.1fk", value / 1_000f)
    else -> value.toString()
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

