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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.Immutable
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

@Immutable
private sealed interface ArticleSegment {
    data class TextBlock(val text: AnnotatedString) : ArticleSegment
    data class ImageBlock(val url: String, val caption: String) : ArticleSegment
}

private val SharedMarkdownParser: Parser = Parser.builder().build()
private val HtmlImgTagRegex = Regex("""<img[^>]+(?:data-src|data-original|src)=["']([^"']+)["'][^>]*>""", RegexOption.IGNORE_CASE)
private val HtmlAltAttrRegex = Regex("""alt=["']([^"']*)["']""", RegexOption.IGNORE_CASE)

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
            buildMarkdownSegments(SharedMarkdownParser.parse(body), linkColor, codeBg, quoteColor, baseUrl)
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
        for (match in HtmlImgTagRegex.findAll(html)) {
            val rawSrc = match.groupValues.getOrNull(1).orEmpty()
            val resolved = resolveHttpsUrl(rawSrc, baseUrl) ?: continue
            val alt = HtmlAltAttrRegex.find(match.value)?.groupValues?.getOrNull(1).orEmpty()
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
