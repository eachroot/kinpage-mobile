/* finesse · register=h5+product · design-language=apple · apple-mode=app
 * A=system-grouped+blue · B=system-sans · C=inset-grouped-list · D=ios-push · E=clean-surface */
package org.eachroot.kinpage.mobile

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.core.net.toUri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.util.Date

internal val IosGreenLight = Color(0xff248a3d)
internal val IosGreenDark = Color(0xff30d158)

private val KinPageLight = lightColorScheme(
    primary = Color(0xff007aff),
    onPrimary = Color(0xffffffff),
    primaryContainer = Color(0xffe5f1ff),
    onPrimaryContainer = Color(0xff0051b3),
    secondary = Color(0xffff9500),
    onSecondary = Color(0xffffffff),
    secondaryContainer = Color(0xfffff3e0),
    onSecondaryContainer = Color(0xff995700),
    tertiary = IosGreenLight,
    onTertiary = Color(0xffffffff),
    tertiaryContainer = Color(0xffe3f7e8),
    onTertiaryContainer = Color(0xff145926),
    background = Color(0xfff2f2f7),
    onBackground = Color(0xff000000),
    surface = Color(0xfff2f2f7),
    onSurface = Color(0xff000000),
    surfaceContainerLowest = Color(0xffffffff),
    surfaceContainerLow = Color(0xffffffff),
    surfaceContainer = Color(0xffe5e5ea),
    surfaceContainerHigh = Color(0xffd1d1d6),
    surfaceVariant = Color(0xffe5e5ea),
    onSurfaceVariant = Color(0xff636366),
    outline = Color(0xff8e8e93),
    outlineVariant = Color(0x293c3c43),
    error = Color(0xffd70015),
    onError = Color(0xffffffff),
    errorContainer = Color(0xffffebea),
    onErrorContainer = Color(0xffb31b12),
)

private val KinPageDark = darkColorScheme(
    primary = Color(0xff0a84ff),
    onPrimary = Color(0xffffffff),
    primaryContainer = Color(0xff0a294d),
    onPrimaryContainer = Color(0xff70b8ff),
    secondary = Color(0xffff9f0a),
    onSecondary = Color(0xff000000),
    secondaryContainer = Color(0xff3d290a),
    onSecondaryContainer = Color(0xffffd080),
    tertiary = IosGreenDark,
    onTertiary = Color(0xff000000),
    tertiaryContainer = Color(0xff12361c),
    onTertiaryContainer = Color(0xff8ae8a1),
    background = Color(0xff000000),
    onBackground = Color(0xffffffff),
    surface = Color(0xff000000),
    onSurface = Color(0xffffffff),
    surfaceContainerLowest = Color(0xff1c1c1e),
    surfaceContainerLow = Color(0xff1c1c1e),
    surfaceContainer = Color(0xff2c2c2e),
    surfaceContainerHigh = Color(0xff3a3a3c),
    surfaceVariant = Color(0xff2c2c2e),
    onSurfaceVariant = Color(0xff98989f),
    outline = Color(0xff636366),
    outlineVariant = Color(0x52545458),
    error = Color(0xffff453a),
    onError = Color(0xffffffff),
    errorContainer = Color(0xff3d1513),
    onErrorContainer = Color(0xffff9a94),
)

private val KinPageTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
        fontWeight = FontWeight.Bold,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 24.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.3).sp,
        fontWeight = FontWeight.Bold,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 17.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
    ),
)

private val KinPageShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
internal fun isKinPageDark(): Boolean = when (LocalAppPrefs.current?.themeMode ?: ThemeMode.System) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

@Composable
internal fun KinPageTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = if (isKinPageDark()) KinPageDark else KinPageLight,
    typography = KinPageTypography,
    shapes = KinPageShapes,
    content = content,
)

internal class Language(configuration: Configuration, override: AppLanguage = AppLanguage.System) {
    val chinese = when (override) {
        AppLanguage.Chinese -> true
        AppLanguage.English -> false
        AppLanguage.System -> configuration.locales[0]?.language == "zh"
    }
    operator fun invoke(zh: String, en: String): String = if (chinese) zh else en

    fun issue(issue: Issue): String = when (issue) {
        Issue.PairLink -> invoke("无法识别配对链接。请扫描桌面版邻页生成的二维码，或粘贴配对链接。", "This is not a KinPage desktop pairing link.")
        Issue.PairCode -> invoke("配对码已使用或已过期，请在电脑上重新生成。", "This code has expired or was used. Generate another on the desktop.")
        Issue.DeviceLimit -> invoke("这台电脑的配对设备数量已达上限。", "This desktop has reached its paired device limit.")
        Issue.Name -> invoke("请输入简短的手机名称，不能留空或包含控制字符。", "Enter a shorter phone name.")
        Issue.Address -> invoke("请输入可信的 HTTPS 主机地址。", "Enter a trusted HTTPS origin.")
        Issue.Authentication -> invoke("桌面拒绝访问。请重新配对或检查口令。", "Access was denied. Pair again or check the credentials.")
        Issue.Offline -> invoke("无法连接电脑，请检查桌面版邻页是否正在运行，并确认网络连接正常。", "Could not connect. Check the desktop and your network.")
        Issue.Timeout -> invoke("桌面响应超时。可以重试。", "The desktop took too long to respond. You can retry.")
        Issue.Unsupported -> invoke("请使用支持此功能的新版邻页桌面端。", "Update KinPage on the desktop to use this feature.")
        Issue.WrongDesktop -> invoke("请连接最初为这份稿件选择的电脑。", "Reconnect to the desktop originally selected for this draft.")
        Issue.UnknownTask -> invoke("电脑上找不到这项任务。", "The desktop could not find this task.")
        Issue.Conflict -> invoke("稿件版本不一致，请核对内容后再继续。", "The desktop has a different version. Review the article before continuing.")
        Issue.Site -> invoke("所选站点已更改或暂不可发布。", "The target site changed or cannot publish.")
        Issue.Publication -> invoke("稿件无法提交，请检查标题、正文和图片大小。", "Check the draft title, body and image size before publishing.")
        Issue.Response -> invoke("无法验证电脑返回的结果，请重试。", "The desktop response could not be verified. You can retry.")
        Issue.Photo -> invoke("无法保存这张照片，请选择另一张。", "This photo could not be saved. Choose another.")
        Issue.Storage -> invoke("无法读取或写入本机存储。", "The device’s local storage could not be accessed.")
        Issue.Feed -> invoke("无法从这个 HTTPS 地址读取订阅。", "No readable feed could be loaded from this HTTPS address.")
    }

    fun presence(state: Presence, issue: Issue?) = when (state) {
        Presence.Unknown -> invoke("正在检查连接", "Checking connection")
        Presence.Online -> invoke("桌面在线", "Desktop online")
        Presence.Offline -> invoke("桌面离线", "Desktop offline")
        Presence.PhoneOffline -> invoke("手机未联网", "Phone offline")
        Presence.Attention -> if (issue == Issue.Authentication) invoke("需要重新授权", "Authorization needed")
            else invoke("桌面暂不可用", "Desktop unavailable")
    }

    fun taskStatus(row: TaskRow, presence: Presence): String = when (row.task?.status) {
        TaskStatus.accepted -> invoke("桌面已接收", "Accepted by desktop")
        TaskStatus.publishing -> invoke("发布中", "Publishing")
        TaskStatus.verifying -> invoke("托管核验", "Verifying hosting")
        TaskStatus.completed -> invoke("已完成", "Completed")
        TaskStatus.failed -> invoke("失败", "Failed")
        null -> when {
            row.local?.blocked != null -> invoke("待处理", "Needs review")
            presence == Presence.PhoneOffline -> invoke("等待手机联网", "Waiting for a connection")
            presence == Presence.Online -> invoke("等待桌面确认", "Waiting for desktop confirmation")
            else -> invoke("等待桌面上线", "Waiting for desktop")
        }
    }
}

@Composable
internal fun language() = Language(LocalConfiguration.current, LocalAppPrefs.current?.appLanguage ?: AppLanguage.System)

@Composable
internal fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val wording = language()
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        color = colors.surfaceContainer,
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 38.dp).padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Outlined.Search, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.outline.copy(alpha = 0.25f))
                        .clickable(role = Role.Button, onClick = { onQueryChange("") }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Close, wording("清空", "Clear"), Modifier.size(13.dp), tint = colors.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * iOS-style navigation bar:
 * - Root tabs (back == null): Large bold title on left + clean blue/icon actions on right.
 * - Subpages (back != null): Compact inline bar with iOS blue back button, centered title, right actions, and hairline divider.
 */
@Composable
internal fun PageHeader(
    title: String,
    back: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable () -> Unit = {},
) {
    val wording = language()
    val colors = MaterialTheme.colorScheme
    if (back == null) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                actions()
            }
        }
    } else {
        Surface(color = colors.surfaceContainerLow.copy(alpha = 0.96f), modifier = Modifier.fillMaxWidth()) {
            Column {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 6.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 10.dp)
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = back),
                            shape = CircleShape,
                            color = colors.surfaceContainer,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    wording("返回", "Back"),
                                    Modifier.size(22.dp),
                                    tint = colors.onSurface,
                                )
                            }
                        }
                        Column(
                            Modifier
                                .align(Alignment.Center)
                                .widthIn(max = 210.dp)
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            subtitle?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Box(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) {
                            actions()
                        }
                    }
                }
                KinDivider()
            }
        }
    }
}

@Composable
internal fun PaperPage(
    modifier: Modifier = Modifier,
    spacing: Dp = 16.dp,
    topSpace: Dp = 14.dp,
    bottomSpace: Dp = 32.dp,
    body: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = topSpace, bottom = bottomSpace),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = body,
        )
    }
}

@Composable
internal fun PaperList(
    modifier: Modifier = Modifier,
    bottomSpace: Dp = 32.dp,
    spacing: Dp = 14.dp,
    content: LazyListScope.() -> Unit,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomSpace),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
}

/**
 * iOS Inset Grouped surface container (clean #FFFFFF light / #1C1C1E dark, 12.dp radius, no border).
 */
@Composable
internal fun KinCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(13.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
    ) {
        val inner = if (onClick != null) {
            Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(contentPadding)
        } else {
            Modifier.fillMaxWidth().padding(contentPadding)
        }
        Column(modifier = inner, content = content)
    }
}

/**
 * iOS-style UISegmentedControl: full-width compact pill track with crisp raised thumb.
 */
@Composable
internal fun <T> SegmentedTabs(
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val dark = isKinPageDark()
    val thumbColor = if (dark) Color(0xff636366) else Color(0xffffffff)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceContainer, RoundedCornerShape(9.dp))
            .padding(2.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { (key, label) ->
            val active = key == selected
            val bg by animateColorAsState(
                if (active) thumbColor else Color.Transparent,
                animationSpec = tween(150),
                label = "ios segment bg",
            )
            val fg by animateColorAsState(
                if (active) colors.onSurface else colors.onSurfaceVariant,
                animationSpec = tween(150),
                label = "ios segment fg",
            )
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 32.dp)
                    .then(
                        if (active && !dark) Modifier.shadow(1.5.dp, RoundedCornerShape(7.dp), clip = false)
                        else Modifier
                    )
                    .clip(RoundedCornerShape(7.dp))
                    .background(bg)
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(key) })
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun IosBadgeIcon(
    icon: ImageVector,
    background: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(30.dp)
            .background(background, RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(17.dp), tint = Color.White)
    }
}

@Composable
internal fun BottomActions(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerLow.copy(alpha = 0.96f), modifier = Modifier.fillMaxWidth()) {
        Column {
            KinDivider()
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun Section(title: String, modifier: Modifier = Modifier) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 16.dp, top = 4.dp, bottom = 0.dp),
    )
}

@Composable
internal fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
internal fun KinDivider(modifier: Modifier = Modifier, insetStart: Dp = 0.dp) {
    HorizontalDivider(
        modifier = modifier.padding(start = insetStart),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
internal fun EmptyPanel(
    title: String,
    body: String,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    KinCard(contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp)) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (icon != null) {
                Box(
                    Modifier.size(48.dp).background(colors.primaryContainer, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, Modifier.size(22.dp), tint = colors.primary)
                }
                Spacer(Modifier.height(2.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (action != null) {
                Spacer(Modifier.height(6.dp))
                action()
            }
        }
    }
}

@Composable
internal fun StatusMark(
    text: String,
    positive: Boolean = false,
    error: Boolean = false,
    warning: Boolean = false,
    showDot: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val container = when {
        error -> colors.errorContainer
        positive -> colors.tertiaryContainer
        warning -> colors.secondaryContainer
        else -> colors.surfaceContainer
    }
    val content = when {
        error -> colors.onErrorContainer
        positive -> colors.onTertiaryContainer
        warning -> colors.onSecondaryContainer
        else -> colors.onSurfaceVariant
    }
    val dotColor = when {
        error -> colors.error
        positive -> colors.tertiary
        warning -> colors.secondary
        else -> colors.onSurfaceVariant
    }
    Surface(shape = CircleShape, color = container, contentColor = content) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (showDot) {
                Box(Modifier.size(6.dp).background(dotColor, CircleShape))
            }
            Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
internal fun ConfirmDialog(
    title: String, message: String, action: String, dismiss: () -> Unit, confirm: () -> Unit,
) {
    val wording = language()
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = dismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = colors.surfaceContainerLow,
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        text = {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(wording("取消", "Cancel")) } },
        confirmButton = { TextButton(onClick = confirm) { Text(action, fontWeight = FontWeight.SemiBold) } },
    )
}

internal fun displayTime(value: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(value))

internal fun formatMastheadDate(wording: Language, epochMillis: Long = System.currentTimeMillis()): String {
    val date = java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
    return if (wording.chinese) {
        val formatter = java.time.format.DateTimeFormatter.ofPattern("M月d日 · EEEE", java.util.Locale.SIMPLIFIED_CHINESE)
        date.format(formatter)
    } else {
        val formatter = java.time.format.DateTimeFormatter.ofPattern("EEEE · MMM d", java.util.Locale.US)
        date.format(formatter).uppercase(java.util.Locale.US)
    }
}

internal fun formatEditorialDate(wording: Language, epochMillis: Long): String {
    val date = java.time.Instant.ofEpochMilli(epochMillis)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
    return if (wording.chinese) {
        val formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy年M月d日", java.util.Locale.SIMPLIFIED_CHINESE)
        date.format(formatter)
    } else {
        val formatter = java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.US)
        date.format(formatter).uppercase(java.util.Locale.US)
    }
}

internal fun Context.openPage(value: String) {
    val url = httpsUri(value) ?: return
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toASCIIString().toUri()).addCategory(Intent.CATEGORY_BROWSABLE))
    } catch (_: ActivityNotFoundException) {
        copyText(url.toASCIIString(), "HTTPS")
    }
}

internal fun Context.shareText(value: String, label: String) {
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, value)
    }
    startActivity(Intent.createChooser(share, label))
}

internal fun Context.copyText(value: String, label: String) {
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, value))
}
