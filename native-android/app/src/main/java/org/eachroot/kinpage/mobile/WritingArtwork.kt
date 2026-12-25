package org.eachroot.kinpage.mobile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "press scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Custom illustrated vector scene backdrops for the 3 swipeable Hero cards.
 * Supports smooth scroll-driven parallax compression.
 */
@Composable
internal fun HeroSceneArtwork(
    page: Int,
    dark: Boolean,
    parallax: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shift = parallax * h * 0.14f

        when (page) {
            0 -> {
                // Morning Mist & Mountain Desk Horizon
                val sky = if (dark) {
                    listOf(Color(0xff0b2b57), Color(0xff143d73), Color(0xff1b2b45))
                } else {
                    listOf(Color(0xff1a75ff), Color(0xff3b82f6), Color(0xff60a5fa))
                }
                drawRect(Brush.verticalGradient(sky))

                // Warm sun / moon glow
                val sunCenter = Offset(w * 0.80f, h * 0.28f - shift * 0.5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xfffff3c4).copy(alpha = if (dark) 0.35f else 0.55f),
                            Color(0xffffe08a).copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = sunCenter,
                        radius = w * 0.34f,
                    ),
                    radius = w * 0.34f,
                    center = sunCenter,
                )
                drawCircle(
                    color = Color(0xfffff8dc).copy(alpha = if (dark) 0.48f else 0.72f),
                    radius = w * 0.068f,
                    center = sunCenter,
                )

                // Far mountain ridge
                val farRidge = Path().apply {
                    moveTo(0f, h * 0.72f + shift * 0.4f)
                    cubicTo(
                        w * 0.22f, h * 0.48f + shift * 0.4f,
                        w * 0.42f, h * 0.68f + shift * 0.4f,
                        w * 0.68f, h * 0.52f + shift * 0.4f,
                    )
                    cubicTo(
                        w * 0.82f, h * 0.44f + shift * 0.4f,
                        w * 0.92f, h * 0.58f + shift * 0.4f,
                        w, h * 0.54f + shift * 0.4f,
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(farRidge, Color.White.copy(alpha = if (dark) 0.08f else 0.14f))

                // Near ridge
                val nearRidge = Path().apply {
                    moveTo(0f, h * 0.84f + shift)
                    cubicTo(
                        w * 0.28f, h * 0.66f + shift,
                        w * 0.58f, h * 0.92f + shift,
                        w, h * 0.70f + shift,
                    )
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(nearRidge, Color(0xff0b254a).copy(alpha = if (dark) 0.38f else 0.16f))

                // Floating 4-point sparkles
                drawSparkle(Offset(w * 0.65f, h * 0.22f), 7.dp.toPx(), Color.White.copy(alpha = 0.62f))
                drawSparkle(Offset(w * 0.89f, h * 0.44f), 4.5.dp.toPx(), Color.White.copy(alpha = 0.45f))
                drawSparkle(Offset(w * 0.72f, h * 0.50f), 3.5.dp.toPx(), Color.White.copy(alpha = 0.35f))
            }

            1 -> {
                // Botanical Meadow & Sunbeam (Calendar Slide)
                val bg = if (dark) {
                    listOf(Color(0xff0f3524), Color(0xff174a34), Color(0xff152b21))
                } else {
                    listOf(Color(0xff177344), Color(0xff208b54), Color(0xff2da366))
                }
                drawRect(Brush.verticalGradient(bg))

                // Soft sunlit radial halo top-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xffd9f99d).copy(alpha = if (dark) 0.16f else 0.28f),
                            Color.Transparent,
                        ),
                        center = Offset(w * 0.88f, h * 0.14f),
                        radius = w * 0.48f,
                    ),
                    radius = w * 0.48f,
                    center = Offset(w * 0.88f, h * 0.14f),
                )

                // Soft botanical leaf silhouette bottom-left
                val leaf = Path().apply {
                    moveTo(-w * 0.04f, h * 0.96f)
                    cubicTo(w * 0.02f, h * 0.62f, w * 0.24f, h * 0.56f, w * 0.34f, h * 0.86f)
                    cubicTo(w * 0.18f, h * 0.96f, w * 0.04f, h * 0.98f, -w * 0.04f, h * 0.96f)
                    close()
                }
                drawPath(leaf, Color.White.copy(alpha = 0.08f))

                val hill = Path().apply {
                    moveTo(0f, h * 0.86f + shift * 0.5f)
                    cubicTo(w * 0.35f, h * 0.76f + shift * 0.5f, w * 0.7f, h * 0.95f + shift * 0.5f, w, h * 0.80f + shift * 0.5f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(hill, Color(0xff092b1a).copy(alpha = 0.20f))
            }

            else -> {
                // Golden Trophy Hall / Starlit Twilight (Badges Slide)
                val bg = if (dark) {
                    listOf(Color(0xff4a2d08), Color(0xff5e3a0c), Color(0xff291c0d))
                } else {
                    listOf(Color(0xffc96f00), Color(0xffe08b00), Color(0xfff59e0b))
                }
                drawRect(Brush.verticalGradient(bg))

                // Subtle sunburst glow top-center
                val burstCenter = Offset(w * 0.5f, h * 0.16f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xfffffbeb).copy(alpha = if (dark) 0.22f else 0.38f),
                            Color.Transparent,
                        ),
                        center = burstCenter,
                        radius = w * 0.55f,
                    ),
                    radius = w * 0.55f,
                    center = burstCenter,
                )

                // Geometric rays
                for (i in 0 until 7) {
                    val angle = (-150.0 + i * 20.0) * PI / 180.0
                    val end = Offset(
                        burstCenter.x + (cos(angle) * w * 0.75f).toFloat(),
                        burstCenter.y + (sin(angle) * w * 0.75f).toFloat(),
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = burstCenter,
                        end = end,
                        strokeWidth = 14.dp.toPx(),
                    )
                }

                drawSparkle(Offset(w * 0.16f, h * 0.28f), 6.dp.toPx(), Color(0xfffff8dc).copy(alpha = 0.6f))
                drawSparkle(Offset(w * 0.86f, h * 0.24f), 7.dp.toPx(), Color(0xfffff8dc).copy(alpha = 0.7f))
                drawSparkle(Offset(w * 0.78f, h * 0.62f), 4.dp.toPx(), Color.White.copy(alpha = 0.45f))
            }
        }
    }
}

private fun DrawScope.drawSparkle(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path, color)
}

internal fun badgeAccentColor(id: BadgeId): Color = when (id) {
    BadgeId.ActiveDays -> Color(0xff007aff)
    BadgeId.Published -> Color(0xffd97706)
    BadgeId.Streak -> Color(0xffea580c)
    BadgeId.Planet -> Color(0xff16a34a)
}

@Immutable
internal data class MedalArtworkSet(
    val front: ImageBitmap,
    val rim: ImageBitmap,
    val backLight: ImageBitmap,
    val backDark: ImageBitmap,
)

private object WindowsMedalArtworkCache {
    private val cache = ConcurrentHashMap<BadgeId, MedalArtworkSet>()

    fun drawableFor(id: BadgeId): Int = when (id) {
        BadgeId.ActiveDays -> R.drawable.medal_active_days
        BadgeId.Streak -> R.drawable.medal_streak
        BadgeId.Published -> R.drawable.medal_published
        BadgeId.Planet -> R.drawable.medal_planet
    }

    fun load(context: Context, id: BadgeId): MedalArtworkSet? {
        cache[id]?.let { return it }
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val src = BitmapFactory.decodeResource(context.resources, drawableFor(id), opts) ?: return null
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return null
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val alpha = IntArray(w * h) { (pixels[it] ushr 24) and 0xFF }

        fun isEdge(x: Int, y: Int): Boolean {
            if (alpha[y * w + x] < 24) return false
            var dy = -4
            while (dy <= 4) {
                var dx = -4
                while (dx <= 4) {
                    val nx = x + dx
                    val ny = y + dy
                    if (nx < 0 || nx >= w || ny < 0 || ny >= h || alpha[ny * w + nx] < 24) {
                        return true
                    }
                    dx += 2
                }
                dy += 2
            }
            return false
        }

        val rimPx = IntArray(w * h)
        val backLightPx = IntArray(w * h)
        val backDarkPx = IntArray(w * h)
        for (y in 0 until h) {
            val fy = y.toFloat() / h.toFloat()
            val row = y * w
            for (x in 0 until w) {
                val a = alpha[row + x]
                if (a == 0) continue
                val fx = x.toFloat() / w.toFloat()
                // Metallic champagne-bronze gradient matching Windows badges_assets.go
                val sheen = 1.0f - 0.24f * fy + 0.08f * (1.0f - fx)
                val rr = (192f * sheen).toInt().coerceIn(0, 255)
                val rg = (174f * sheen).toInt().coerceIn(0, 255)
                val rb = (146f * sheen).toInt().coerceIn(0, 255)
                rimPx[row + x] = (a shl 24) or (rr shl 16) or (rg shl 8) or rb

                val grain = (((x + y) % 6) - 3) * 1.4f
                if (isEdge(x, y)) {
                    backLightPx[row + x] = (a shl 24) or (204 shl 16) or (189 shl 8) or 164
                    backDarkPx[row + x] = (a shl 24) or (112 shl 16) or (104 shl 8) or 92
                } else {
                    val lShade = 1.0f - 0.07f * fy + 0.04f * (1.0f - fx)
                    val lr = (242f * lShade + grain).toInt().coerceIn(0, 255)
                    val lg = (238f * lShade + grain).toInt().coerceIn(0, 255)
                    val lb = (230f * lShade + grain).toInt().coerceIn(0, 255)
                    backLightPx[row + x] = (a shl 24) or (lr shl 16) or (lg shl 8) or lb

                    val dShade = 1.0f - 0.10f * fy + 0.05f * (1.0f - fx)
                    val dr = (48f * dShade + grain * 0.6f).toInt().coerceIn(0, 255)
                    val dg = (50f * dShade + grain * 0.6f).toInt().coerceIn(0, 255)
                    val db = (56f * dShade + grain * 0.6f).toInt().coerceIn(0, 255)
                    backDarkPx[row + x] = (a shl 24) or (dr shl 16) or (dg shl 8) or db
                }
            }
        }

        val rimBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(rimPx, 0, w, 0, 0, w, h) }
        val backLBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(backLightPx, 0, w, 0, 0, w, h) }
        val backDBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply { setPixels(backDarkPx, 0, w, 0, 0, w, h) }
        val set = MedalArtworkSet(
            front = src.asImageBitmap(),
            rim = rimBmp.asImageBitmap(),
            backLight = backLBmp.asImageBitmap(),
            backDark = backDBmp.asImageBitmap(),
        )
        cache[id] = set
        return set
    }
}

@Composable
internal fun rememberMedalArtwork(id: BadgeId): MedalArtworkSet? {
    val context = LocalContext.current.applicationContext
    val art by produceState<MedalArtworkSet?>(initialValue = null, id) {
        value = withContext(Dispatchers.Default) { WindowsMedalArtworkCache.load(context, id) }
    }
    return art
}

@Immutable
internal data class TrophyRankInfo(
    val drawableRes: Int,
    val titleZh: String,
    val titleEn: String,
    val unlocked: Boolean,
    val totalTier: Int,
)

internal fun writingTrophyRank(badges: List<WritingBadge>): TrophyRankInfo {
    var totalTier = 0
    var unlocked = false
    for (b in badges) {
        if (b.unlocked) {
            unlocked = true
            totalTier += b.tier
        }
    }
    return when {
        totalTier >= 15 -> TrophyRankInfo(R.drawable.trophy_orbit, "星轨写作奖杯", "Orbit Trophy", unlocked, totalTier)
        totalTier >= 11 -> TrophyRankInfo(R.drawable.trophy_platinum, "铂金写作奖杯", "Platinum Trophy", unlocked, totalTier)
        totalTier >= 7 -> TrophyRankInfo(R.drawable.trophy_gold, "黄金写作奖杯", "Gold Trophy", unlocked, totalTier)
        totalTier >= 4 -> TrophyRankInfo(R.drawable.trophy_silver, "白银写作奖杯", "Silver Trophy", unlocked, totalTier)
        else -> TrophyRankInfo(R.drawable.trophy_bronze, "青铜写作奖杯", "Bronze Trophy", unlocked, totalTier)
    }
}

internal fun badgeAchievementCode(badge: WritingBadge): String {
    val prefix = when (badge.id) {
        BadgeId.ActiveDays -> "DAYS"
        BadgeId.Streak -> "STRK"
        BadgeId.Published -> "PUBL"
        BadgeId.Planet -> "SITE"
    }
    if (!badge.unlocked) return "KP-$prefix-00"
    return "KP-$prefix-L${badge.tier}-${badge.value.toString().padStart(2, '0')}"
}

@Immutable
internal data class BadgeTierStyle(
    val rimLight: Color,
    val rimDark: Color,
    val labelZh: String,
    val labelEn: String,
)

internal fun badgeTierStyle(tier: Int): BadgeTierStyle = when {
    tier >= 5 -> BadgeTierStyle(Color(0xfffff0b3), Color(0xffb45309), "传奇", "Legend")
    tier == 4 -> BadgeTierStyle(Color(0xffe0f2fe), Color(0xff0284c7), "铂金", "Platinum")
    tier == 3 -> BadgeTierStyle(Color(0xfffef08a), Color(0xffca8a04), "黄金", "Gold")
    tier == 2 -> BadgeTierStyle(Color(0xfff1f5f9), Color(0xff64748b), "白银", "Silver")
    tier == 1 -> BadgeTierStyle(Color(0xfffed7aa), Color(0xffb45309), "青铜", "Bronze")
    else -> BadgeTierStyle(Color(0xffd1d5db), Color(0xff9ca3af), "未解锁", "Locked")
}

private val GrayscaleFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

/**
 * Windows-matched PNG medal graphic with grayscale 30% locked state and optional bottom-right value pill.
 */
@Composable
internal fun BadgeMedalGraphic(
    id: BadgeId,
    unlocked: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    tier: Int = if (unlocked) 1 else 0,
    progress: Float? = null,
    showRing: Boolean = false,
    valueCount: Int? = null,
) {
    val colors = MaterialTheme.colorScheme
    val accent = badgeAccentColor(id)
    val tierStyle = badgeTierStyle(if (unlocked) tier.coerceAtLeast(1) else 0)
    val resId = WindowsMedalArtworkCache.drawableFor(id)

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (showRing) {
            Canvas(Modifier.fillMaxSize()) {
                val strokeW = (this.size.minDimension * 0.055f).coerceAtLeast(2.dp.toPx())
                val inset = strokeW / 2f
                val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
                drawArc(
                    color = if (unlocked) accent.copy(alpha = 0.20f) else colors.outline.copy(alpha = 0.22f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
                val sweep = ((progress ?: if (unlocked) 1f else 0f).coerceIn(0f, 1f)) * 360f
                if (sweep > 0f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(tierStyle.rimLight, accent, tierStyle.rimLight),
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
            }
        }

        val imgPad = if (showRing) size * 0.10f else 0.dp
        Image(
            painter = painterResource(resId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = if (unlocked) null else GrayscaleFilter,
            modifier = Modifier
                .fillMaxSize()
                .padding(imgPad)
                .alpha(if (unlocked) 1f else 0.30f),
        )

        if (unlocked && valueCount != null) {
            val valText = if (valueCount > 999) "999+" else valueCount.toString()
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd),
                shape = CircleShape,
                color = colors.surfaceContainerLow,
                border = BorderStroke(0.5.dp, colors.outlineVariant),
                shadowElevation = 2.dp,
            ) {
                Text(
                    valText,
                    Modifier.padding(horizontal = if (size >= 72.dp) 7.dp else 5.dp, vertical = 1.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (size >= 72.dp) 11.sp else 9.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.onSurface,
                )
            }
        }
    }
}

/**
 * Windows-faithful 3D interactive medal with 7-layer metallic silhouette extrusion,
 * silhouette-matched brushed metallic back face with engraved KINPAGE achievement code,
 * and dynamic specular sheen as you drag 360° or tilt.
 */
@Composable
internal fun InteractiveMedal3D(
    badge: WritingBadge,
    modifier: Modifier = Modifier,
    size: Dp = 184.dp,
    flipTrigger: Int = 0,
) {
    val wording = language()
    val dark = isKinPageDark()
    val scope = rememberCoroutineScope()
    val art = rememberMedalArtwork(badge.id)
    val accent = badgeAccentColor(badge.id)
    val code = remember(badge) { badgeAchievementCode(badge) }

    val rotY = remember(badge.id) { Animatable(0f) }
    val rotX = remember(badge.id) { Animatable(0f) }
    val scale = remember(badge.id) { Animatable(0.90f) }

    LaunchedEffect(badge.id) {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
    }

    LaunchedEffect(flipTrigger) {
        if (flipTrigger > 0) {
            val norm = ((rotY.value % 360f) + 360f) % 360f
            val target = if (norm in 90f..270f) rotY.value + (360f - norm) else rotY.value + (180f - norm)
            rotY.animateTo(target, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow))
            rotX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }

    val normalizedY = ((rotY.value % 360f) + 360f) % 360f
    val showingBack = normalizedY in 90f..270f
    val sinY = sin(rotY.value * PI / 180.0).toFloat()
    val sinX = sin(rotX.value * PI / 180.0).toFloat()
    val edgeShiftX = -sinY * 10.5f
    val edgeShiftY = sinX * 5.0f

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(size + 32.dp)
                .pointerInput(badge.id) {
                    detectTapGestures(
                        onTap = {
                            scope.launch {
                                val next = if (showingBack) rotY.value + (360f - normalizedY) else rotY.value + (180f - normalizedY)
                                rotY.animateTo(next, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow))
                                rotX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            }
                        },
                    )
                }
                .pointerInput(badge.id) {
                    detectDragGestures(
                        onDragStart = {
                            scope.launch { scale.animateTo(1.05f, spring(stiffness = Spring.StiffnessMedium)) }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                rotY.snapTo(rotY.value + dragAmount.x * 0.68f)
                                rotX.snapTo((rotX.value - dragAmount.y * 0.42f).coerceIn(-28f, 28f))
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                rotX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                val nearestHalfTurn = kotlin.math.round(rotY.value / 180f) * 180f
                                rotY.animateTo(nearestHalfTurn, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow))
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                scale.animateTo(1f, spring())
                                rotX.animateTo(0f, spring())
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // Subtle ambient glow under unlocked badge
            if (badge.unlocked) {
                Canvas(Modifier.size(size + 14.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(this.size.width / 2f, this.size.height / 2f),
                            radius = this.size.width / 2f,
                        ),
                    )
                }
            }

            // 7-layer champagne-bronze metallic silhouette extrusion (exact Windows 3D thickness)
            if (art != null && (abs(edgeShiftX) > 0.25f || abs(edgeShiftY) > 0.25f)) {
                val layers = 7
                for (i in layers downTo 1) {
                    val frac = i.toFloat() / layers.toFloat()
                    val layerAlpha = (0.95f - 0.28f * frac) * (if (badge.unlocked) 1f else 0.38f)
                    Image(
                        bitmap = art.rim,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (badge.unlocked) null else GrayscaleFilter,
                        modifier = Modifier
                            .size(size)
                            .graphicsLayer {
                                translationX = edgeShiftX * frac * density
                                translationY = (edgeShiftY * frac + 0.8f * frac) * density
                                rotationX = rotX.value
                                rotationY = rotY.value
                                scaleX = scale.value
                                scaleY = scale.value
                                alpha = layerAlpha
                                cameraDistance = 14f * density
                            },
                    )
                }
            }

            // Active 3D face (Front PNG or Engraved Brushed Metallic Back)
            Box(
                Modifier
                    .size(size)
                    .graphicsLayer {
                        rotationX = rotX.value
                        rotationY = rotY.value
                        scaleX = scale.value
                        scaleY = scale.value
                        cameraDistance = 14f * density
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (showingBack) {
                    // Reverse-mirrored brushed metallic back face so engraving reads normally
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { rotationY = 180f },
                        contentAlignment = Alignment.Center,
                    ) {
                        val backBmp = if (dark) art?.backDark else art?.backLight
                        if (backBmp != null) {
                            Image(
                                bitmap = backBmp,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                colorFilter = if (badge.unlocked) null else GrayscaleFilter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .alpha(if (badge.unlocked) 1f else 0.45f),
                            )
                        }
                        val backInk = if (dark) Color(0xfff4f6f9) else Color(0xff1b1815)
                        val backMuted = if (dark) Color(0xffa1a6b2) else Color(0xff6b655c)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Text(
                                "KINPAGE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 1.8.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = backMuted,
                            )
                            Text(
                                wording(badge.titleZh, badge.titleEn),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = backInk,
                            )
                            Text(
                                code,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp,
                                ),
                                color = backMuted,
                            )
                        }
                    }
                } else {
                    BadgeMedalGraphic(
                        id = badge.id,
                        unlocked = badge.unlocked,
                        size = size,
                        tier = badge.tier,
                        valueCount = if (badge.unlocked) badge.value else null,
                    )
                    // Dynamic specular sheen sweeping across the PNG face while rotating
                    if (badge.unlocked && (abs(sinY) > 0.04f || abs(sinX) > 0.04f)) {
                        Canvas(
                            Modifier
                                .size(size - 14.dp)
                                .clip(CircleShape),
                        ) {
                            val cx = this.size.width * (0.5f + sinY * 0.36f)
                            val cy = this.size.height * (0.45f - sinX * 0.25f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                                    center = Offset(cx, cy),
                                    radius = this.size.width * 0.55f,
                                ),
                                radius = this.size.width * 0.55f,
                                center = Offset(cx, cy),
                            )
                        }
                    }
                }
            }
        }

        // Dynamic pedestal contact shadow responding to 3D spin angle
        val shadowWidthFactor = (0.32f + 0.68f * abs(cos(rotY.value * PI / 180.0)).toFloat()).coerceIn(0.32f, 1f)
        Canvas(Modifier.width(size * 0.68f).height(14.dp)) {
            val w = this.size.width * shadowWidthFactor
            val h = this.size.height
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(this.size.width / 2f, h / 2f),
                    radius = (w / 2f).coerceAtLeast(1f),
                ),
                topLeft = Offset((this.size.width - w) / 2f, 0f),
                size = Size(w, h),
            )
        }
    }
}

private val StickerPalette = listOf(
    Color(0xffffd166), // warm sun yellow
    Color(0xff93c5fd), // soft sky blue
    Color(0xfffda4af), // coral pink
    Color(0xffc4b5fd), // soft lavender
    Color(0xff6ee7b7), // mint green
)

/**
 * Expressive sticker-style marker for active calendar days.
 */
@Composable
internal fun CalendarDaySticker(
    dayOfMonth: Int,
    seed: Int,
    isToday: Boolean,
    modifier: Modifier = Modifier,
) {
    val stickerColor = StickerPalette[seed.mod(StickerPalette.size)]
    Box(modifier.size(25.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            if (isToday) {
                drawCircle(Color.White, radius = r, style = Stroke(width = 1.6.dp.toPx()))
            }
            drawCircle(stickerColor, radius = if (isToday) r * 0.82f else r * 0.92f)
            // Tiny sticker shine dot top-left
            drawCircle(
                Color.White.copy(alpha = 0.55f),
                radius = r * 0.16f,
                center = Offset(size.width * 0.30f, size.height * 0.26f),
            )
        }
        Text(
            dayOfMonth.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = Color(0xff14261c),
            fontWeight = FontWeight.Bold,
        )
    }
}
