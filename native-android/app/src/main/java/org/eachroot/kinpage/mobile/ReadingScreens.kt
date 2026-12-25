package org.eachroot.kinpage.mobile

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.commonmark.node.BlockQuote
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListBlock
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.parser.Parser
import org.commonmark.node.Text as MarkdownText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadingHome(
    model: WorkspaceModel,
    add: () -> Unit,
    subscriptions: () -> Unit,
    settings: () -> Unit,
    onDockHiddenChange: (Boolean) -> Unit = {},
    open: (EntryRef) -> Unit,
) {
    val wording = language()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val dark = isKinPageDark()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var confirmMarkAll by remember { mutableStateOf(false) }

    val paperBg = if (dark) Color(0xff000000) else Color(0xffffffff)
    val inkPrimary = colors.onSurface
    val inkMuted = colors.onSurfaceVariant
    val chipBg = if (dark) Color(0xff2c2c2e) else Color(0xfff2f2f7)
    val hairline = colors.outlineVariant

    val query = searchQuery.trim()
    val visibleEntries = if (query.isEmpty()) model.entries else model.entries.filter { e ->
        e.title.contains(query, ignoreCase = true) ||
            e.source.contains(query, ignoreCase = true) ||
            e.body.contains(query, ignoreCase = true)
    }
    val unreadCount = model.entries.count { !it.read }
    val hasUnread = unreadCount > 0
    val todayKicker = remember(wording.chinese) { formatMastheadDate(wording) }

    Column(Modifier.fillMaxSize().background(paperBg)) {
        // Editorial Magazine Masthead (centered to match 680dp content column on widescreen)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 18.dp, top = 14.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    todayKicker,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp,
                    color = colors.primary,
                )
                Text(
                    wording("今日订阅", "Reading"),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = inkPrimary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            showSearch = !showSearch
                            if (!showSearch) searchQuery = ""
                        },
                    shape = CircleShape,
                    color = if (showSearch) colors.primaryContainer else chipBg,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (showSearch) Icons.Default.Close else Icons.Outlined.Search,
                            wording("搜索", "Search"),
                            Modifier.size(18.dp),
                            tint = if (showSearch) colors.primary else inkPrimary,
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = subscriptions),
                    shape = CircleShape,
                    color = chipBg,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Add,
                            wording("订阅源", "Feeds"),
                            Modifier.size(19.dp),
                            tint = inkPrimary,
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = settings),
                    shape = CircleShape,
                    color = chipBg,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Settings,
                            wording("设置", "Settings"),
                            Modifier.size(18.dp),
                            tint = inkPrimary,
                        )
                    }
                }
            }
        }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(hairline))

        // Editorial underline filter bar + Mark All Read (aligned with 680dp column)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                val tabs = listOf(
                    ReadingFilter.All to wording("精选", "All"),
                    ReadingFilter.Unread to (if (unreadCount > 0) wording("未读 $unreadCount", "Unread $unreadCount") else wording("未读", "Unread")),
                    ReadingFilter.Starred to wording("收藏", "Saved"),
                )
                tabs.forEach { (filter, label) ->
                    val selected = model.readingFilter == filter
                    Column(
                        Modifier
                            .clickable(role = Role.Tab) { model.filterReading(filter) }
                            .padding(top = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) inkPrimary else inkMuted,
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            Modifier
                                .width(22.dp)
                                .height(2.dp)
                                .background(if (selected) colors.primary else Color.Transparent, CircleShape),
                        )
                    }
                }
            }
            if (hasUnread) {
                TextButton(
                    onClick = { confirmMarkAll = true },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Text(
                        wording("全标已读", "Read All"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary,
                    )
                }
            }
        }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(hairline))

        val dockScrollConnection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y < -12f) onDockHiddenChange(true)
                    else if (available.y > 12f) onDockHiddenChange(false)
                    return Offset.Zero
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = model.readingBusy,
            onRefresh = { if (model.sources.isNotEmpty()) model.refreshFeeds() },
            modifier = Modifier.fillMaxSize().nestedScroll(dockScrollConnection),
        ) {
            PaperList(bottomSpace = 108.dp, spacing = 12.dp) {
                if (showSearch || searchQuery.isNotEmpty()) item {
                    SearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = wording("搜索标题、来源或内容…", "Search articles…"),
                    )
                }
                if (model.readingSource != null) item {
                    val source = model.sources.find { it.id == model.readingSource }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.primaryContainer,
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                source?.title.orEmpty(),
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            TextButton(
                                onClick = { model.filterReading(model.readingFilter, null) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Default.Close, null, Modifier.size(15.dp))
                                Text(wording("全部订阅", "All Feeds"), Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                }
                if (visibleEntries.isEmpty()) item {
                    if (model.sources.isEmpty()) {
                        EmptyPanel(
                            title = wording("还没有订阅", "No Subscriptions"),
                            body = wording("添加网站或 RSS 订阅源后，即可离线专注阅读。", "Add a website or RSS feed to read articles offline."),
                            icon = Icons.AutoMirrored.Outlined.List,
                            action = {
                                Button(onClick = add, shape = RoundedCornerShape(12.dp)) {
                                    Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                                    Text(wording("添加订阅", "Add Subscription"), Modifier.padding(start = 6.dp))
                                }
                            },
                        )
                    } else {
                        EmptyPanel(
                            title = wording("这里还没有文章", "No Articles Here"),
                            body = if (query.isNotEmpty()) wording("没有匹配「$query」的文章。", "No articles match \"$query\".")
                            else wording("试试下拉刷新订阅，或切换到其他筛选标签。", "Pull to refresh or choose another filter."),
                            icon = Icons.AutoMirrored.Outlined.List,
                        )
                    }
                } else {
                    // Featured Cover Story Card for the lead article when browsing
                    val lead = if (query.isEmpty()) visibleEntries.firstOrNull() else null
                    val listItems = if (lead != null) visibleEntries.drop(1) else visibleEntries

                    if (lead != null) item {
                        val leadTime = lead.publishedAt?.let {
                            val flags = if (DateUtils.isToday(it)) DateUtils.FORMAT_SHOW_TIME
                            else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                            DateUtils.formatDateTime(context, it, flags)
                        }
                        EditorialCoverStoryCard(
                            source = lead.source,
                            title = lead.title,
                            body = lead.body,
                            articleUrl = lead.url,
                            timeText = leadTime,
                            onClick = { open(lead.ref) },
                        )
                    }

                    // Borderless hairline-separated editorial magazine list
                    if (listItems.isNotEmpty()) item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                            listItems.forEachIndexed { index, item ->
                                val timeText = item.publishedAt?.let {
                                    val flags = if (DateUtils.isToday(it)) DateUtils.FORMAT_SHOW_TIME
                                    else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                                    DateUtils.formatDateTime(context, it, flags)
                                }
                                val thumbUrl = remember(item.body, item.url) { extractLeadImageUrl(item.body, item.url) }
                                val thumbBitmap by rememberRemoteImageBitmap(thumbUrl)
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button, onClick = { open(item.ref) })
                                        .padding(vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(
                                        Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (!item.read) {
                                                Box(Modifier.size(7.dp).background(colors.primary, CircleShape))
                                            }
                                            Text(
                                                item.source,
                                                Modifier.weight(1f),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (!item.read) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (!item.read) colors.primary else inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (item.starred) {
                                                Icon(
                                                    Icons.Filled.Star,
                                                    wording("已收藏", "Saved"),
                                                    Modifier.size(14.dp),
                                                    tint = colors.secondary,
                                                )
                                            }
                                            if (timeText != null) {
                                                Text(
                                                    timeText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = inkMuted,
                                                )
                                            }
                                        }
                                        Text(
                                            item.title.ifBlank { wording("无标题文章", "Untitled article") },
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 17.5.sp,
                                                lineHeight = 24.sp,
                                                fontWeight = if (item.read) FontWeight.Medium else FontWeight.Bold,
                                            ),
                                            color = if (item.read) inkPrimary.copy(alpha = 0.68f) else inkPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (item.body.isNotBlank()) {
                                            Text(
                                                item.body.replace("\n", " ").trim(),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                                color = inkMuted,
                                            )
                                        }
                                    }
                                    thumbBitmap?.let { bmp ->
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(68.dp)
                                                .clip(RoundedCornerShape(14.dp)),
                                        )
                                    }
                                }
                                if (index < listItems.lastIndex) {
                                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(hairline))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmMarkAll) {
        ConfirmDialog(
            wording("全部标为已读？", "Mark all as read?"),
            wording("当前列表中的所有未读文章都会标为已读。", "All unread articles in the current view will be marked as read."),
            wording("标为已读", "Mark Read"),
            { confirmMarkAll = false },
        ) {
            confirmMarkAll = false
            model.markAllRead()
        }
    }
}

@Composable
private fun EditorialCoverStoryCard(
    source: String,
    title: String,
    body: String,
    articleUrl: String? = null,
    timeText: String?,
    onClick: () -> Unit,
) {
    val wording = language()
    val coverUrl = remember(body, articleUrl) { extractLeadImageUrl(body, articleUrl) }
    val coverBitmap by rememberRemoteImageBitmap(coverUrl)
    Box(
        Modifier
            .fillMaxWidth()
            .height(206.dp)
            .shadow(10.dp, RoundedCornerShape(24.dp), clip = false)
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Atmospheric architectural editorial backdrop
            Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xff0d2238), Color(0xff1d4d78), Color(0xff0a1320)),
                    start = Offset(0f, 0f),
                    end = Offset(w * 0.85f, h),
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xff60b5ff).copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(w * 0.80f, h * 0.22f),
                    radius = w * 0.55f,
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.80f, h * 0.22f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = w * 0.17f,
                center = Offset(w * 0.80f, h * 0.23f),
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = w * 0.27f,
                center = Offset(w * 0.80f, h * 0.23f),
                style = Stroke(width = 1.dp.toPx()),
            )
            val hill = Path().apply {
                moveTo(0f, h * 0.76f)
                cubicTo(w * 0.28f, h * 0.56f, w * 0.58f, h * 0.82f, w, h * 0.60f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill, Color(0xff07101c).copy(alpha = 0.74f))
        }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f)),
                    ),
                ),
        )
        Column(
            Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f),
                ) {
                    Text(
                        if (wording.chinese) "封面推荐 · $source" else "COVER STORY · ${source.uppercase()}",
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.6.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (timeText != null) {
                    Text(timeText, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.82f))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    title.ifBlank { wording("无标题文章", "Untitled article") },
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 21.sp,
                        lineHeight = 28.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (body.isNotBlank()) {
                    Text(
                        body.replace("\n", " ").trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun SubscriptionsScreen(model: WorkspaceModel, back: () -> Unit, add: () -> Unit) {
    val wording = language()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var removing by remember { mutableStateOf<Subscription?>(null) }
    var opmlStatus by remember { mutableStateOf<String?>(null) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val xml = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (xml.isNullOrBlank()) {
                opmlStatus = wording("无法读取所选 OPML 文件。", "Could not read the selected OPML file.")
            } else {
                opmlStatus = wording("正在导入 OPML 订阅…", "Importing OPML feeds…")
                model.importOpml(xml) { imported, failed ->
                    opmlStatus = wording(
                        "已导入 $imported 个订阅" + if (failed > 0) "，$failed 个未能加载。" else "。",
                        "Imported $imported feeds" + if (failed > 0) ", $failed could not be loaded." else ".",
                    )
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/xml")) { uri ->
        if (uri != null) {
            val saved = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(buildOpml(model.sources))
                }
                true
            }.getOrDefault(false)
            opmlStatus = if (saved) wording("已导出 OPML 订阅列表。", "Exported OPML subscriptions.")
            else wording("导出 OPML 失败。", "Failed to export OPML.")
        }
    }

    PageHeader(wording("订阅管理", "Subscriptions"), back) {
        TextButton(
            onClick = add,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Icon(Icons.Default.Add, null, Modifier.size(18.dp), tint = colors.primary)
            Text(
                wording("添加", "Add"),
                Modifier.padding(start = 2.dp),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.primary,
            )
        }
    }
    PaperPage(spacing = 14.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilledTonalButton(
                onClick = { importLauncher.launch(arrayOf("text/xml", "application/xml", "text/x-opml", "*/*")) },
                enabled = !model.readingBusy,
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(wording("导入 OPML", "Import OPML"))
            }
            FilledTonalButton(
                onClick = { exportLauncher.launch("kinpage-subscriptions.opml") },
                enabled = model.sources.isNotEmpty(),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(wording("导出 OPML", "Export OPML"))
            }
        }
        if (model.readingBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
        opmlStatus?.let { status ->
            KinCard(
                containerColor = colors.primaryContainer,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(status, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
            }
        }
        if (model.sources.isEmpty()) {
            EmptyPanel(
                title = wording("还没有订阅源", "No Subscriptions Yet"),
                body = wording("支持 HTTPS 站点、RSS、Atom、JSON Feed 和 Planet 站点。", "Supports HTTPS sites, RSS, Atom, JSON Feed, and Planet."),
                icon = Icons.AutoMirrored.Outlined.List,
                action = {
                    Button(onClick = add, shape = RoundedCornerShape(12.dp)) {
                        Text(wording("添加第一个订阅", "Add First Subscription"))
                    }
                },
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Section(wording("已订阅站点", "Subscribed Feeds"))
                KinCard(contentPadding = PaddingValues(0.dp)) {
                    model.sources.forEachIndexed { index, source ->
                        val unread = model.unreadBySource[source.id] ?: 0
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    source.title,
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (unread > 0) {
                                    StatusMark(wording("$unread 未读", "$unread unread"), positive = true)
                                }
                            }
                            Text(
                                source.url,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = colors.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TextButton(
                                    onClick = {
                                        model.filterReading(ReadingFilter.All, source.id)
                                        back()
                                    },
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                                ) {
                                    Text(wording("查看文章", "View Articles"), fontWeight = FontWeight.Medium)
                                }
                                TextButton(
                                    onClick = { removing = source },
                                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                                ) {
                                    Text(wording("移除", "Remove"), color = colors.error)
                                }
                            }
                        }
                        if (index < model.sources.lastIndex) KinDivider(insetStart = 16.dp)
                    }
                }
            }
        }
    }
    removing?.let { source ->
        ConfirmDialog(
            wording("移除此订阅？", "Remove this subscription?"),
            wording("此订阅的缓存文章和收藏会从本机移除。", "This removes cached articles and saved items for this subscription."),
            wording("移除", "Remove"), { removing = null },
        ) {
            removing = null
            model.removeFeed(source.id)
        }
    }
}

@Composable
internal fun AddFeedScreen(model: WorkspaceModel, back: () -> Unit, initialUrl: String = "") {
    val wording = language()
    var url by rememberSaveable(initialUrl) { mutableStateOf(initialUrl) }

    PageHeader(wording("添加订阅", "Add Subscription"), back)
    PaperPage {
        KinCard(contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(wording("站点或源地址", "Website or Feed URL"), style = MaterialTheme.typography.titleMedium)
                Muted(wording("输入 HTTPS 站点或 RSS、Atom、JSON Feed 地址。", "Enter an HTTPS website or RSS, Atom or JSON Feed URL."))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text(wording("HTTPS 地址", "HTTPS URL")) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                if (model.readingBusy) LinearProgressIndicator(Modifier.fillMaxWidth())
                Button(
                    onClick = { model.addFeed(url, back) },
                    enabled = url.isNotBlank() && !model.readingBusy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(wording("添加订阅", "Subscribe"), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
internal fun ColumnScope.EntryScreen(
    model: WorkspaceModel,
    source: String?,
    id: String?,
    back: () -> Unit,
    onOverCoverChange: (Boolean) -> Unit = {},
) {
    val item = model.entry?.takeIf { it.ref.id == id && it.ref.subscriptionId == source }
    EditorialArticleReader(
        source = item?.source,
        title = item?.title,
        body = item?.body,
        markdown = item?.format == "markdown",
        url = item?.url,
        publishedAt = item?.publishedAt,
        loadingBody = false,
        emptyBodyHint = language()(
            "这个订阅源仅提供文章链接，请点击下方「打开原文」查看。",
            "This feed provides a link only. Open the original page below.",
        ),
        back = back,
        onOverCoverChange = onOverCoverChange,
        starred = item?.starred,
        onToggleStar = item?.let { entry -> { model.setStarred(entry) } },
        onMarkUnread = item?.let { entry -> { model.markUnread(entry, back) } },
    )
}

@Composable
internal fun ColumnScope.DesktopArticleScreen(
    model: WorkspaceModel,
    articleId: String,
    back: () -> Unit,
    onOverCoverChange: (Boolean) -> Unit = {},
) {
    val wording = language()
    val article = model.desktopArticles.find { it.articleId == articleId }
    // Check if we already have the full body from desktop sync or a matching subscribed Reading entry
    val matchedFeedEntry = remember(article, model.entries) {
        if (article == null) null
        else model.entries.firstOrNull { entry ->
            (!article.articleUrl.isNullOrBlank() && entry.url.trimEnd('/') == article.articleUrl.trimEnd('/')) ||
                (article.title.isNotBlank() && entry.title.equals(article.title, ignoreCase = true))
        }
    }
    val localBody = article?.content?.takeIf { it.isNotBlank() }
        ?: matchedFeedEntry?.body?.takeIf { it.isNotBlank() }

    val fetchedState by produceState<Pair<Boolean, String?>>(
        initialValue = (localBody == null && !article?.articleUrl.isNullOrBlank()) to localBody,
        article?.articleId,
        article?.articleUrl,
        localBody,
    ) {
        if (localBody != null) {
            value = false to localBody
            return@produceState
        }
        val url = article?.articleUrl
        if (url.isNullOrBlank()) {
            value = false to article?.preview
            return@produceState
        }
        value = true to null
        val downloaded = withContext(Dispatchers.IO) {
            fetchPublishedArticleMarkdown(url, article.title)
        }
        value = false to (downloaded?.takeIf { it.isNotBlank() } ?: article.preview.takeIf { it.isNotBlank() })
    }

    val (loadingBody, resolvedBody) = fetchedState
    EditorialArticleReader(
        source = article?.siteName,
        title = article?.title,
        body = resolvedBody,
        markdown = true,
        url = article?.articleUrl,
        publishedAt = article?.publishedAt ?: article?.updatedAt,
        loadingBody = loadingBody,
        emptyBodyHint = wording(
            "暂时无法拉取完整正文，可点击下方「打开原文」查看。",
            "Full article body could not be loaded right now. Open the original page below.",
        ),
        back = back,
        onOverCoverChange = onOverCoverChange,
    )
}

@Composable
private fun EditorialArticleReader(
    source: String?,
    title: String?,
    body: String?,
    markdown: Boolean,
    url: String?,
    publishedAt: Long?,
    loadingBody: Boolean,
    emptyBodyHint: String,
    back: () -> Unit,
    onOverCoverChange: (Boolean) -> Unit = {},
    starred: Boolean? = null,
    onToggleStar: (() -> Unit)? = null,
    onMarkUnread: (() -> Unit)? = null,
) {
    val wording = language()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val dark = isKinPageDark()
    val prefs = LocalAppPrefs.current
    val available = source != null && title != null
    val scrollState = rememberScrollState()
    var showTypography by remember { mutableStateOf(false) }

    val paperBg = if (dark) Color(0xff000000) else Color(0xffffffff)
    val inkPrimary = colors.onSurface
    val inkMuted = colors.onSurfaceVariant
    val chipBg = if (dark) Color(0xff2c2c2e) else Color(0xfff2f2f7)
    val pillBg = if (dark) Color(0xff1c1c1e) else Color(0xffffffff)
    val hairline = colors.outlineVariant
    val ctaBg = if (dark) Color(0xffffffff) else Color(0xff111315)
    val ctaInk = if (dark) Color(0xff111315) else Color(0xffffffff)

    val progress = if (scrollState.maxValue > 0) {
        (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val overCover = available && scrollState.value < 220
    LaunchedEffect(overCover) { onOverCoverChange(overCover) }
    val topBtnBg = if (overCover) Color.Black.copy(alpha = 0.30f) else chipBg
    val topBtnInk = if (overCover) Color.White else inkPrimary

    Box(Modifier.fillMaxSize().background(paperBg)) {
        // Full-bleed editorial reading canvas (cover spans 100% width; prose centers in 680dp)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!available) {
                Box(Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 76.dp)) {
                    EmptyPanel(
                        title = wording("这篇文章无法打开", "This Article Is Unavailable"),
                        body = wording("文章可能已被移除或尚未同步。", "The article may have been removed or not synced yet."),
                    )
                }
            } else {
                // Full-bleed atmospheric cover header (bleeds 100% width behind status bar)
                val readerCoverUrl = remember(body, url) { extractLeadImageUrl(body.orEmpty(), url) }
                val readerCoverBitmap by rememberRemoteImageBitmap(readerCoverUrl)
                Box(Modifier.fillMaxWidth().height(248.dp)) {
                    if (readerCoverBitmap != null) {
                        Image(
                            bitmap = readerCoverBitmap!!,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent),
                                    ),
                                ),
                        )
                    } else {
                        Canvas(Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xff102542), Color(0xff22577a), Color(0xff4ea8de)),
                                start = Offset(0f, 0f),
                                end = Offset(w, h),
                            ),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.11f),
                            radius = w * 0.20f,
                            center = Offset(w * 0.80f, h * 0.28f),
                        )
                        drawCircle(
                            color = Color(0xffffd166).copy(alpha = 0.22f),
                            radius = w * 0.10f,
                            center = Offset(w * 0.80f, h * 0.28f),
                        )
                        val ridge = Path().apply {
                            moveTo(0f, h * 0.72f)
                            quadraticTo(w * 0.30f, h * 0.50f, w * 0.58f, h * 0.68f)
                            quadraticTo(w * 0.82f, h * 0.80f, w, h * 0.58f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(ridge, Color(0xff0b1a2e).copy(alpha = 0.52f))
                    }
                    }
                    // Soft vertical melt gradient into exact paperBg
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(124.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, paperBg.copy(alpha = 0.72f), paperBg),
                                ),
                            ),
                    )
                }

                // Centered article header + prose
                Column(
                    Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                        val readMins = (body.orEmpty().trim().length / 320).coerceAtLeast(1)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                source.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.9.sp,
                                color = colors.primary,
                            )
                            Text("·", style = MaterialTheme.typography.labelSmall, color = inkMuted)
                            Text(
                                if (loadingBody) wording("正在加载正文…", "Loading…")
                                else wording("约 $readMins 分钟阅读", "$readMins MIN READ"),
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.4.sp,
                                color = inkMuted,
                            )
                        }
                        Text(
                            title.ifBlank { wording("无标题文章", "Untitled article") },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = FontFamily.Serif,
                                fontSize = 27.sp,
                                lineHeight = 35.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                            ),
                            color = inkPrimary,
                        )
                        // Source avatar + publish date row
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    modifier = Modifier.size(26.dp),
                                    shape = CircleShape,
                                    color = colors.primary,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            source.trim().take(1).uppercase().ifEmpty { "K" },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                    }
                                }
                                Text(
                                    source,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            publishedAt?.let {
                                Text(
                                    displayTime(it),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = inkMuted,
                                )
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(0.5.dp).background(hairline))
                        if (loadingBody) {
                            LinearProgressIndicator(
                                Modifier.fillMaxWidth().clip(CircleShape),
                                color = colors.primary,
                                trackColor = chipBg,
                            )
                        } else if (body.isNullOrBlank()) {
                            Muted(emptyBodyHint)
                        } else {
                            ArticleText(body, markdown, baseUrl = url)
                        }
                    }
                }
            }

        // Floating glass top controls over cover (adapt smoothly when scrolled past cover)
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = back),
                shape = CircleShape,
                color = topBtnBg,
                border = if (overCover) BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)) else null,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        wording("返回", "Back"),
                        Modifier.size(22.dp),
                        tint = topBtnInk,
                    )
                }
            }
            if (available && (onMarkUnread != null || onToggleStar != null)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onMarkUnread != null) {
                        Surface(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onMarkUnread),
                            shape = CircleShape,
                            color = topBtnBg,
                            border = if (overCover) BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)) else null,
                        ) {
                            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    wording("标为未读", "Unread"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = topBtnInk,
                                )
                            }
                        }
                    }
                    if (onToggleStar != null && starred != null) {
                        Surface(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onToggleStar),
                            shape = CircleShape,
                            color = if (starred) colors.secondaryContainer else topBtnBg,
                            border = if (overCover && !starred) BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)) else null,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (starred) Icons.Filled.Star else Icons.Outlined.Star,
                                    if (starred) wording("已收藏", "Saved") else wording("收藏", "Save"),
                                    Modifier.size(19.dp),
                                    tint = if (starred) colors.secondary else topBtnInk,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Frosted Bottom Reader Pill Bar + collapsible Aa sheet
        if (available) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(visible = showTypography && prefs != null) {
                    if (prefs != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(12.dp, RoundedCornerShape(22.dp), clip = false),
                            shape = RoundedCornerShape(22.dp),
                            color = pillBg,
                            border = BorderStroke(0.5.dp, hairline),
                        ) {
                            Column(
                                Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                SegmentedTabs(
                                    items = listOf(
                                        ReaderFontSize.Small to wording("小", "S"),
                                        ReaderFontSize.Medium to wording("标准", "M"),
                                        ReaderFontSize.Large to wording("大", "L"),
                                        ReaderFontSize.ExtraLarge to wording("特大", "XL"),
                                    ),
                                    selected = prefs.readerFontSize,
                                    onSelect = prefs::updateReaderFontSize,
                                )
                                SegmentedTabs(
                                    items = listOf(
                                        false to wording("无衬线", "Sans"),
                                        true to wording("衬线体", "Serif"),
                                    ),
                                    selected = prefs.readerSerif,
                                    onSelect = prefs::updateReaderSerif,
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(10.dp, CircleShape, clip = false),
                    shape = CircleShape,
                    color = pillBg,
                    border = BorderStroke(0.5.dp, hairline),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Reading progress indicator
                        Row(
                            Modifier.padding(start = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LinearProgressIndicator(
                                progress = { if (scrollState.maxValue > 0) progress else 1f },
                                modifier = Modifier.width(52.dp).height(4.dp).clip(CircleShape),
                                color = colors.primary,
                                trackColor = chipBg,
                            )
                            Text(
                                "${((if (scrollState.maxValue > 0) progress else 1f) * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = inkMuted,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (prefs != null) {
                                Surface(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) { showTypography = !showTypography },
                                    shape = CircleShape,
                                    color = if (showTypography) ctaBg else chipBg,
                                ) {
                                    Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            if (prefs.readerSerif) wording("Aa 衬线", "Aa Serif")
                                            else wording("Aa 无衬线", "Aa Sans"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (showTypography) ctaInk else inkPrimary,
                                        )
                                    }
                                }
                            }
                            val originalUrl = url?.let(::httpsUri)?.toASCIIString()
                            Surface(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) {
                                        val sharePayload = if (originalUrl != null) "${title.orEmpty()}\n$originalUrl"
                                        else "# ${title.orEmpty()}\n\n${body.orEmpty()}"
                                        context.shareText(sharePayload.trim(), wording("分享文章", "Share article"))
                                    },
                                shape = CircleShape,
                                color = chipBg,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Share,
                                        wording("分享", "Share"),
                                        Modifier.size(17.dp),
                                        tint = inkPrimary,
                                    )
                                }
                            }
                            if (originalUrl != null) {
                                Surface(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) { context.openPage(originalUrl) },
                                    shape = CircleShape,
                                    color = ctaBg,
                                ) {
                                    Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            wording("打开原文", "Original"),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ctaInk,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface ArticleSegment {
    data class TextBlock(val text: AnnotatedString) : ArticleSegment
    data class ImageBlock(val url: String, val caption: String) : ArticleSegment
}

@Composable
internal fun ArticleText(body: String, markdown: Boolean, baseUrl: String? = null) {
    val colors = MaterialTheme.colorScheme
    val prefs = LocalAppPrefs.current
    val fontSize = prefs?.readerFontSize ?: ReaderFontSize.Medium
    val fontFamily = if (prefs?.readerSerif == true) FontFamily.Serif else FontFamily.SansSerif
    val linkColor = colors.primary
    val codeBg = colors.surfaceContainer
    val quoteColor = colors.onSurfaceVariant

    val segments by produceState<List<ArticleSegment>>(emptyList(), body, markdown, baseUrl, linkColor, codeBg, quoteColor) {
        value = if (markdown) withContext(Dispatchers.Default) {
            buildMarkdownSegments(Parser.builder().build().parse(body), linkColor, codeBg, quoteColor, baseUrl)
        } else listOf(ArticleSegment.TextBlock(AnnotatedString(body)))
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is ArticleSegment.TextBlock -> {
                    if (segment.text.isNotBlank()) {
                        Text(
                            segment.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = fontSize.bodySp.sp,
                                lineHeight = fontSize.lineHeightSp.sp,
                                fontFamily = fontFamily,
                            ),
                            color = colors.onSurface,
                        )
                    }
                }
                is ArticleSegment.ImageBlock -> {
                    RemoteArticleImage(url = segment.url, caption = segment.caption)
                }
            }
        }
    }
}

private fun buildMarkdownSegments(
    root: Node,
    linkColor: Color,
    codeBg: Color,
    quoteColor: Color,
    baseUrl: String? = null,
): List<ArticleSegment> {
    val segments = mutableListOf<ArticleSegment>()
    var builder = AnnotatedString.Builder()

    fun flushText() {
        val built = builder.toAnnotatedString()
        if (built.text.isNotBlank()) {
            segments.add(ArticleSegment.TextBlock(built))
        }
        builder = AnnotatedString.Builder()
    }

    fun emitHtmlImages(html: String) {
        val imgRegex = Regex("""<img[^>]+(?:data-src|data-original|src)=["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
        val altRegex = Regex("""alt=["']([^"']*)["']""", RegexOption.IGNORE_CASE)
        for (match in imgRegex.findAll(html)) {
            val rawSrc = match.groupValues.getOrNull(1).orEmpty()
            val resolved = resolveHttpsUrl(rawSrc, baseUrl) ?: continue
            val alt = altRegex.find(match.value)?.groupValues?.getOrNull(1).orEmpty()
            flushText()
            segments.add(ArticleSegment.ImageBlock(resolved, alt))
        }
    }

    fun walk(node: Node) {
        fun children() {
            var child = node.firstChild
            while (child != null) {
                walk(child)
                child = child.next
            }
        }
        when (node) {
            is MarkdownText -> builder.append(node.literal)
            is SoftLineBreak -> builder.append(' ')
            is HardLineBreak -> builder.append('\n')
            is Heading -> {
                builder.withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (node.level <= 2) 21.sp else 18.sp,
                    ),
                ) { children() }
                builder.append("\n\n")
            }
            is StrongEmphasis -> builder.withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { children() }
            is Emphasis -> builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { children() }
            is BlockQuote -> {
                builder.withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = quoteColor)) {
                    builder.append("│  ")
                    children()
                }
            }
            is Code -> builder.withStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, background = codeBg),
            ) { builder.append(" ${node.literal} ") }
            is FencedCodeBlock -> builder.withStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 13.5.sp, background = codeBg),
            ) { builder.append(node.literal + "\n") }
            is IndentedCodeBlock -> builder.withStyle(
                SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 13.5.sp, background = codeBg),
            ) { builder.append(node.literal + "\n") }
            is Link -> {
                val url = resolveHttpsUrl(node.destination, baseUrl)
                if (url == null) children()
                else builder.withLink(
                    LinkAnnotation.Url(
                        url,
                        TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                    ),
                ) { children() }
            }
            is Image -> {
                val url = resolveHttpsUrl(node.destination, baseUrl)
                if (url != null) {
                    flushText()
                    val caption = buildString {
                        var c = node.firstChild
                        while (c != null) {
                            if (c is MarkdownText) append(c.literal)
                            c = c.next
                        }
                    }
                    segments.add(ArticleSegment.ImageBlock(url, caption))
                } else {
                    children()
                }
            }
            is HtmlBlock -> emitHtmlImages(node.literal)
            is HtmlInline -> emitHtmlImages(node.literal)
            is Paragraph -> {
                children()
                builder.append(if (node.parent is ListItem) "\n" else "\n\n")
            }
            is ListItem -> {
                val list = node.parent as? OrderedList
                val index = generateSequence(node.previous) { it.previous }.count()
                builder.append(if (list == null) "•  " else "${(list.markerStartNumber ?: 1) + index}.  ")
                children()
            }
            is ListBlock -> {
                children()
                builder.append('\n')
            }
            else -> children()
        }
    }

    walk(root)
    flushText()
    return segments
}
