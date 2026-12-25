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
