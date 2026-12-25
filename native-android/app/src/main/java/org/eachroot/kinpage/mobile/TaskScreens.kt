package org.eachroot.kinpage.mobile

import android.text.format.DateUtils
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TasksScreen(
    model: WorkspaceModel,
    back: (() -> Unit)?,
    desktops: () -> Unit,
    settings: (() -> Unit)? = null,
    open: (TaskRow) -> Unit,
) {
    val wording = language()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val dark = isKinPageDark()
    val chipBg = if (dark) Color(0xff2c2c2e) else Color(0xffe5e5ea).copy(alpha = 0.72f)
    val rows = model.taskRows
    val activeRows = rows.filter { row ->
        val s = taskResult(row, model, wording)
        s.working || s.problem || s.warning
    }
    val completedRows = rows.filterNot { it in activeRows }
    val latestVerified = rows.firstOrNull { taskResult(it, model, wording).success }

    if (back == null) {
        // Editorial Masthead (centered to match 680dp content column on widescreen)
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    wording("站点发布", "SITE CONSOLE"),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp,
                    color = colors.primary,
                )
                Text(
                    wording("发布", "Publish"),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = colors.onSurface,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = !model.refreshing && model.activeDevice != null,
                            role = Role.Button,
                            onClick = model::refresh,
                        ),
                    shape = CircleShape,
                    color = chipBg,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Refresh,
                            wording("刷新", "Refresh"),
                            Modifier.size(18.dp),
                            tint = if (model.activeDevice != null) colors.onSurface else colors.outline,
                        )
                    }
                }
                if (settings != null) {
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
                                tint = colors.onSurface,
                            )
                        }
                    }
                }
            }
        }
        }
    } else {
        PageHeader(wording("发布任务", "Publish Tasks"), back) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = model::refresh, enabled = !model.refreshing && model.activeDevice != null) {
                    Icon(Icons.Default.Refresh, wording("刷新", "Refresh"), tint = colors.primary)
                }
                if (settings != null) {
                    IconButton(onClick = settings) {
                        Icon(Icons.Outlined.Settings, wording("设置", "Settings"), tint = colors.primary)
                    }
                }
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = model.refreshing,
        onRefresh = { if (model.activeDevice != null) model.refresh() },
    ) {
        PaperList(bottomSpace = if (back == null) 108.dp else 32.dp, spacing = 14.dp) {
            // Live Site Console Summary Card
            item {
                val activeDevice = model.activeDevice
                val online = model.presence == Presence.Online
                val attention = model.presence == Presence.Attention
                val dotColor = when {
                    activeDevice == null -> colors.primary
                    online -> colors.tertiary
                    attention -> colors.error
                    else -> colors.outline
                }
                val sites = model.workspace?.sites.orEmpty()
                val primarySiteName = sites.firstOrNull()?.name
                    ?: latestVerified?.siteName?.takeIf { it.isNotBlank() }
                val latestTime = latestVerified?.updatedAt?.let {
                    val flags = if (DateUtils.isToday(it)) DateUtils.FORMAT_SHOW_TIME
                    else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
                    DateUtils.formatDateTime(context, it, flags)
                }
                KinCard(
                    onClick = desktops,
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(9.dp).background(dotColor, CircleShape))
                                Text(
                                    activeDevice?.name ?: wording("未连接桌面端", "No Desktop Paired"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (online) colors.tertiaryContainer else chipBg,
                            ) {
                                Text(
                                    if (activeDevice == null) wording("去配对", "Pair")
                                    else wording.presence(model.presence, model.connectionIssue),
                                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (online) colors.onTertiaryContainer
                                    else if (attention) colors.error
                                    else colors.onSurfaceVariant,
                                )
                            }
                        }
                        if (primarySiteName != null || latestTime != null) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    primarySiteName?.let {
                                        if (sites.size > 1) wording("$it 等 ${sites.size} 个站点", "$it +${sites.size - 1}")
                                        else it
                                    } ?: wording("等待首次发布", "Ready to publish"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                                if (latestTime != null) {
                                    Text(
                                        wording("最近核验 · $latestTime", "Verified · $latestTime"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.tertiary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (rows.isEmpty() && !model.refreshing) item {
                EmptyPanel(
                    title = wording("还没有发布任务", "No Publish Tasks"),
                    body = wording("在电脑或手机上发起的发布任务都会显示在这里。", "Publications from the desktop or phone appear here."),
                    icon = Icons.AutoMirrored.Filled.List,
                )
            } else {
                // Active / Attention tasks with inline step indicator
                if (activeRows.isNotEmpty()) item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Section(wording("进行中 / 需关注", "ACTIVE & ATTENTION"))
                        KinCard(contentPadding = PaddingValues(0.dp)) {
                            activeRows.forEachIndexed { index, row ->
                                val status = taskResult(row, model, wording)
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button, onClick = { open(row) })
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(
                                                row.title.ifBlank { row.siteName },
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = FontFamily.Serif,
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = colors.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                StatusMark(
                                                    text = status.label,
                                                    positive = status.success,
                                                    error = status.problem,
                                                    warning = status.warning,
                                                    showDot = true,
                                                )
                                                if (row.siteName.isNotBlank()) {
                                                    Text(
                                                        row.siteName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            null,
                                            Modifier.size(18.dp),
                                            tint = colors.outline,
                                        )
                                    }
                                    PublishStepRail(
                                        status = row.task?.status,
                                        failed = status.problem,
                                        hostingUnverified = status.warning,
                                        wording = wording,
                                    )
                                }
                                if (index < activeRows.lastIndex) KinDivider(insetStart = 16.dp)
                            }
                        }
                    }
                }

                // Completed history collapsed into crisp, calm 1-row entries
                if (completedRows.isNotEmpty()) item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Section(wording("已完成记录", "COMPLETED HISTORY"))
                        KinCard(contentPadding = PaddingValues(0.dp)) {
                            completedRows.forEachIndexed { index, row ->
                                val status = taskResult(row, model, wording)
                                val timeText = DateUtils.formatDateTime(
                                    context,
                                    row.updatedAt,
                                    if (DateUtils.isToday(row.updatedAt)) DateUtils.FORMAT_SHOW_TIME
                                    else DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
                                )
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button, onClick = { open(row) })
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier.size(26.dp).background(colors.tertiaryContainer, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Default.Check,
                                            null,
                                            Modifier.size(15.dp),
                                            tint = colors.onTertiaryContainer,
                                        )
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            row.title.ifBlank { row.siteName },
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 16.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            listOfNotNull(
                                                row.siteName.takeIf { it.isNotBlank() },
                                                status.label,
                                                timeText,
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        null,
                                        Modifier.size(18.dp),
                                        tint = colors.outline,
                                    )
                                }
                                if (index < completedRows.lastIndex) KinDivider(insetStart = 54.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ColumnScope.TaskScreen(
    model: WorkspaceModel,
    row: TaskRow?,
    back: () -> Unit,
    openDraft: (String) -> Unit,
    subscribeSite: (String) -> Unit = {},
) {
    val wording = language()
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    PageHeader(wording("发布详情", "Publish Details"), back) {
        IconButton(onClick = model::refresh, enabled = !model.refreshing && model.activeDevice != null) {
            Icon(Icons.Default.Refresh, wording("刷新", "Refresh"), tint = colors.primary)
        }
    }
    if (row == null) {
        if (model.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
        else PaperPage {
            EmptyPanel(
                title = wording("找不到这条任务", "This Task Is Unavailable"),
                body = wording("这项任务可能已被清除，也可能是在另一台电脑上创建的。", "The task may have been cleared or belongs to another desktop."),
            )
        }
        return
    }
    val task = row.task
    val local = row.local
    val articleUrl = task?.articleUrl
    val result = taskResult(row, model, wording)
    val issue = when {
        local?.blocked != null -> wording.issue(local.blocked)
        task?.failure != null -> task.failure
        task?.status?.finished == true -> null
        !result.matchesDesktop -> wording.issue(Issue.WrongDesktop)
        model.presence == Presence.PhoneOffline -> wording(
            "手机恢复联网后会更新任务。", "The task will update when your phone reconnects.",
        )
        model.presence == Presence.Offline -> wording(
            "桌面重新上线后会更新任务。", "The task will update when the desktop comes back online.",
        )
        else -> model.connectionIssue?.let(wording::issue)
    }

    PaperPage(Modifier.weight(1f), spacing = 14.dp, topSpace = 14.dp) {
        KinCard(contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    row.title.ifBlank { row.siteName },
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                )
                val tint = when {
                    result.problem -> colors.onErrorContainer
                    result.warning -> colors.onSecondaryContainer
                    result.success -> colors.onTertiaryContainer
                    result.working -> colors.onPrimaryContainer
                    else -> colors.onSurfaceVariant
                }
                val surface = when {
                    result.problem -> colors.errorContainer
                    result.warning -> colors.secondaryContainer
                    result.success -> colors.tertiaryContainer
                    result.working -> colors.primaryContainer
                    else -> colors.surfaceContainer
                }
                Row(
                    Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(40.dp).background(surface, CircleShape), contentAlignment = Alignment.Center) {
                        if (result.working) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = tint)
                        } else {
                            Icon(
                                if (result.success) Icons.Default.Check else Icons.Default.Info,
                                null,
                                Modifier.size(20.dp),
                                tint = tint,
                            )
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(result.label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        articleUrl?.let(::httpsUri)?.host?.let { host ->
                            Text(host, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }

                PublishStepRail(
                    status = task?.status,
                    failed = result.problem,
                    hostingUnverified = result.hostingUnverified && !result.laterSiteVerified,
                    verifiedLater = result.laterSiteVerified,
                    wording = wording,
                )

                if (issue != null) {
                    val activeWarning = result.hostingUnverified && !result.laterSiteVerified
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(
                                when {
                                    result.problem -> colors.errorContainer
                                    activeWarning -> colors.secondaryContainer
                                    else -> colors.background
                                },
                                RoundedCornerShape(10.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (result.laterSiteVerified) {
                                Text(
                                    wording(
                                        "该站点后续整站发布已通过托管核验（当次历史记录：$issue）。",
                                        "A later site-wide publish passed hosting verification (original record: $issue).",
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    issue,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = when {
                                        result.problem -> colors.onErrorContainer
                                        activeWarning -> colors.onSecondaryContainer
                                        else -> colors.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    }
                }

                if (articleUrl != null) {
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { context.openPage(articleUrl) },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(wording("打开文章", "Open Article"))
                        }
                        FilledTonalButton(
                            onClick = { context.shareText(articleUrl, wording("分享链接", "Share link")) },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                            Text(wording("分享链接", "Share Link"), Modifier.padding(start = 6.dp))
                        }
                        httpsUri(articleUrl)?.let { parsed ->
                            val origin = "https://${parsed.authority}/"
                            TextButton(onClick = { subscribeSite(origin) }) {
                                Text(wording("在阅读中订阅此站", "Follow in Reading"))
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Section(wording("任务信息", "Task Details"))
            KinCard(contentPadding = PaddingValues(0.dp)) {
                if (row.siteName.isNotBlank()) DetailLine(wording("发布站点", "Site"), row.siteName)
                DetailLine(wording("发起方式", "Submitted by"), taskSource(row, wording))
                if (row.updatedAt > 0) DetailLine(
                    wording("更新时间", "Updated"),
                    displayTime(row.updatedAt),
                    showDivider = task != null,
                )
                if (task != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                wording("任务 ID", "Task ID"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                            )
                            Text(
                                task.id,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = colors.onSurface,
                            )
                        }
                        TextButton(onClick = { context.copyText(task.id, wording("任务 ID", "Task ID")) }) {
                            Text(wording("复制", "Copy"), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }

    if (local != null) {
        BottomActions {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (task?.status?.finished != true && local.blocked == null && result.matchesDesktop) {
                    Button(
                        onClick = { model.retry(local.draftId) },
                        enabled = !model.refreshing,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(wording("重试连接", "Retry Connection"))
                    }
                }
                FilledTonalButton(
                    onClick = { openDraft(local.draftId) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(wording("查看草稿", "View Draft"))
                }
            }
        }
    }
}

@Composable
private fun PublishStepRail(
    status: TaskStatus?,
    failed: Boolean,
    hostingUnverified: Boolean,
    verifiedLater: Boolean = false,
    wording: Language,
) {
    val colors = MaterialTheme.colorScheme
    val steps = listOf(
        wording("已接收", "Accepted"),
        wording("发布中", "Publish"),
        wording("核验", "Verify"),
        wording("完成", "Done"),
    )
    val completed = status == TaskStatus.completed || verifiedLater
    val activeIndex = when {
        completed -> 3
        hostingUnverified -> 2
        status == TaskStatus.accepted -> 0
        status == TaskStatus.publishing -> 1
        status == TaskStatus.verifying -> 2
        status == TaskStatus.failed -> 1
        else -> -1
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.indices.forEach { index ->
                val color = when {
                    hostingUnverified && index == 2 -> colors.secondary
                    failed && index == activeIndex -> colors.error
                    completed -> colors.tertiary
                    activeIndex >= index -> colors.primary
                    else -> colors.surfaceContainer
                }
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(color, CircleShape),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            steps.forEachIndexed { index, label ->
                val isCurrent = index == activeIndex
                Text(
                    label,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        hostingUnverified && isCurrent -> colors.secondary
                        failed && isCurrent -> colors.error
                        activeIndex >= index -> colors.onSurface
                        else -> colors.onSurfaceVariant
                    },
                    textAlign = when (index) {
                        0 -> TextAlign.Start
                        steps.lastIndex -> TextAlign.End
                        else -> TextAlign.Center
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String, showDivider: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
        Spacer(Modifier.size(16.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.End,
        )
    }
    if (showDivider) KinDivider(insetStart = 16.dp)
}

internal data class TaskResult(
    val label: String,
    val success: Boolean,
    val problem: Boolean,
    val warning: Boolean,
    val hostingUnverified: Boolean,
    val laterSiteVerified: Boolean,
    val working: Boolean,
    val matchesDesktop: Boolean,
)

internal fun isHostingVerificationFailure(task: PublishTask?): Boolean =
    task != null && task.status == TaskStatus.failed && (task.articleUrl != null || task.cid != null)

internal fun hasLaterSiteHostedVerification(task: PublishTask?, allTasks: List<PublishTask>): Boolean {
    if (task == null) return false
    return allTasks.any { other ->
        other.id != task.id &&
            other.desktopId == task.desktopId &&
            other.siteId == task.siteId &&
            other.articleId == null &&
            other.status == TaskStatus.completed &&
            other.hosted &&
            other.updatedAt > task.updatedAt
    }
}

private fun taskResult(row: TaskRow, model: WorkspaceModel, wording: Language): TaskResult {
    val status = row.task?.status
    val expected = row.task?.desktopId ?: row.local?.desktopId
    val current = model.workspace?.desktopId ?: (model.activeDevice as? DesktopConnection.Relay)?.desktopId
    val selected = model.activeDevice?.identity == row.identity
    val matches = selected && (current == null || current == expected)
    val presence = if (matches) model.presence else Presence.Offline
    val wrongWorkspace = selected && !matches && status?.finished != true
    val hosted = status == TaskStatus.completed && row.task.hosted
    val hostingUnverified = isHostingVerificationFailure(row.task)
    val laterSiteVerified = hostingUnverified && hasLaterSiteHostedVerification(
        row.task,
        model.taskRows.mapNotNull(TaskRow::task),
    )
    val problem = row.local?.blocked != null || (status == TaskStatus.failed && !hostingUnverified) || wrongWorkspace
    val working = !problem && !hostingUnverified && status?.finished != true && presence == Presence.Online
    val activeUnverified = hostingUnverified && !laterSiteVerified
    val label = when {
        hosted -> wording("已托管", "Hosted")
        laterSiteVerified -> wording("已发布（后续已核验）", "Published (verified later)")
        activeUnverified -> wording("已发布，托管未核验", "Published, hosting unverified")
        wrongWorkspace && status == null -> wording("待处理", "Needs review")
        else -> wording.taskStatus(row, presence)
    }
    return TaskResult(
        label = label,
        success = status == TaskStatus.completed || laterSiteVerified,
        problem = problem,
        warning = activeUnverified || working,
        hostingUnverified = hostingUnverified,
        laterSiteVerified = laterSiteVerified,
        working = working,
        matchesDesktop = matches,
    )
}

private fun taskSource(row: TaskRow, wording: Language) = if (row.task?.source == "desktop") {
    wording("桌面发起", "From desktop")
} else wording("手机发起", "From phone")
