package org.eachroot.kinpage.mobile

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    open: (EntryRef) -> Unit,
) {
    val wording = language()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var confirmMarkAll by remember { mutableStateOf(false) }

    val query = searchQuery.trim()
    val visibleEntries = if (query.isEmpty()) model.entries else model.entries.filter { e ->
        e.title.contains(query, ignoreCase = true) ||
            e.source.contains(query, ignoreCase = true) ||
            e.body.contains(query, ignoreCase = true)
    }
    val hasUnread = model.entries.any { !it.read }

    PageHeader(wording("阅读", "Reading")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (hasUnread) {
                TextButton(
                    onClick = { confirmMarkAll = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(
                        wording("全标已读", "Read All"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary,
                    )
                }
            }
            TextButton(
                onClick = subscriptions,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Text(
                    wording("订阅源", "Feeds"),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = colors.primary,
                )
            }
            if (model.sources.isNotEmpty()) {
                IconButton(onClick = model::refreshFeeds, enabled = !model.readingBusy) {
                    Icon(Icons.Default.Refresh, wording("刷新订阅", "Refresh subscriptions"), tint = colors.primary)
                }
            }
            IconButton(onClick = settings) {
                Icon(Icons.Outlined.Settings, wording("设置", "Settings"), tint = colors.primary)
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = model.readingBusy,
        onRefresh = { if (model.sources.isNotEmpty()) model.refreshFeeds() },
        modifier = Modifier.fillMaxSize(),
    ) {
        PaperList(bottomSpace = 108.dp, spacing = 14.dp) {
            item {
                SegmentedTabs(
                    items = listOf(
                        ReadingFilter.All to wording("全部", "All"),
                        ReadingFilter.Unread to wording("未读", "Unread"),
                        ReadingFilter.Starred to wording("收藏", "Saved"),
                    ),
                    selected = model.readingFilter,
                    onSelect = { model.filterReading(it) },
                )
            }
            if (model.entries.isNotEmpty() || searchQuery.isNotEmpty()) item {
                SearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = wording("搜索标题、来源或内容…", "Search articles…"),
                )
            }
            if (model.readingSource != null) item {
                val source = model.sources.find { it.id == model.readingSource }
                KinCard(
                    containerColor = colors.primaryContainer,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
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
                item {
                    KinCard(contentPadding = PaddingValues(0.dp)) {
                        visibleEntries.forEachIndexed { index, item ->
                            val timeText = item.publishedAt?.let {
                                val flags = if (DateUtils.isToday(it)) DateUtils.FORMAT_SHOW_TIME
                                    else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                                DateUtils.formatDateTime(context, it, flags)
                            }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button, onClick = { open(item.ref) })
                                    .padding(start = 12.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    Modifier.width(16.dp).padding(top = 6.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    if (!item.read) {
                                        Box(Modifier.size(8.dp).background(colors.primary, CircleShape))
                                    }
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            item.source,
                                            Modifier.weight(1f),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.onSurfaceVariant,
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
                                                color = colors.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            null,
                                            Modifier.size(16.dp),
                                            tint = colors.outline,
                                        )
                                    }
                                    Text(
                                        item.title.ifBlank { wording("无标题文章", "Untitled article") },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (item.read) FontWeight.Normal else FontWeight.SemiBold,
                                        color = if (item.read) colors.onSurface.copy(alpha = 0.72f) else colors.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.body.isNotBlank()) {
                                        Text(
                                            item.body.replace("\n", " ").trim(),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (index < visibleEntries.lastIndex) KinDivider(insetStart = 28.dp)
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
internal fun ColumnScope.EntryScreen(model: WorkspaceModel, source: String?, id: String?, back: () -> Unit) {
    val wording = language()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val prefs = LocalAppPrefs.current
    val item = model.entry?.takeIf { it.ref.id == id && it.ref.subscriptionId == source }
    val scrollState = rememberScrollState()
    var showTypography by remember { mutableStateOf(false) }

    val progress = if (scrollState.maxValue > 0) {
        (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
    } else 0f

    PageHeader(wording("文章", "Article"), back) {
        if (item != null && prefs != null) {
            TextButton(
                onClick = { showTypography = !showTypography },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Text(
                    "Aa",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                )
            }
        }
    }
    if (item != null && scrollState.maxValue > 0) {
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(2.dp),
            color = colors.primary,
            trackColor = Color.Transparent,
        )
    }

    AnimatedVisibility(visible = showTypography && prefs != null) {
        if (prefs != null) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                KinCard(
                    modifier = Modifier.widthIn(max = 680.dp),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
    }

    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (item == null) {
                EmptyPanel(
                    title = wording("这篇文章无法打开", "This Article Is Unavailable"),
                    body = wording("文章可能已被移除或尚未同步。", "The article may have been removed or not synced yet."),
                )
            } else {
                KinCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                item.source,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                            )
                            item.publishedAt?.let {
                                Text("·", color = colors.onSurfaceVariant)
                                Text(
                                    displayTime(it),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            item.title.ifBlank { wording("无标题文章", "Untitled article") },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = if (prefs?.readerSerif == true) FontFamily.Serif else FontFamily.SansSerif,
                            ),
                            color = colors.onSurface,
                        )
                        KinDivider(Modifier.padding(vertical = 4.dp))
                        if (item.body.isBlank()) {
                            Muted(wording("这个订阅源仅提供文章链接，请点击下方「打开原文」查看。", "This feed provides a link only. Open the original page below."))
                        } else {
                            ArticleText(item.body, item.format == "markdown")
                        }
                    }
                }
            }
        }
    }
    if (item != null) {
        BottomActions {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { model.setStarred(item) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Icon(
                        if (item.starred) Icons.Filled.Star else Icons.Outlined.Star,
                        null,
                        Modifier.size(20.dp),
                        tint = if (item.starred) colors.secondary else colors.primary,
                    )
                    Text(
                        if (item.starred) wording("已收藏", "Saved") else wording("收藏", "Save"),
                        Modifier.padding(start = 5.dp),
                        color = if (item.starred) colors.secondary else colors.primary,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { model.markUnread(item, back) }) {
                        Text(wording("标为未读", "Unread"), style = MaterialTheme.typography.bodyLarge)
                    }
                    if (httpsUri(item.url) != null) {
                        Button(
                            onClick = { context.openPage(item.url) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(wording("打开原文", "Original"), style = MaterialTheme.typography.labelLarge)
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
internal fun ArticleText(body: String, markdown: Boolean) {
    val colors = MaterialTheme.colorScheme
    val prefs = LocalAppPrefs.current
    val fontSize = prefs?.readerFontSize ?: ReaderFontSize.Medium
    val fontFamily = if (prefs?.readerSerif == true) FontFamily.Serif else FontFamily.SansSerif
    val linkColor = colors.primary
    val codeBg = colors.surfaceContainer
    val quoteColor = colors.onSurfaceVariant

    val segments by produceState<List<ArticleSegment>>(emptyList(), body, markdown, linkColor, codeBg, quoteColor) {
        value = if (markdown) withContext(Dispatchers.Default) {
            buildMarkdownSegments(Parser.builder().build().parse(body), linkColor, codeBg, quoteColor)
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
                val url = httpsUri(node.destination)?.toASCIIString()
                if (url == null) children()
                else builder.withLink(
                    LinkAnnotation.Url(
                        url,
                        TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)),
                    ),
                ) { children() }
            }
            is Image -> {
                val url = httpsUri(node.destination)?.toASCIIString()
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
