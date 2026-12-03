package ai.antigem.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.sin

internal const val TAU = (2.0 * PI).toFloat()

/**
 * Per-(scene, viewport size, density) geometry & shader cache so 60–120fps animated drawing allocates no Paths,
 * particle arrays, Random instances, or Brush shaders inside per-frame draw calls.
 */
internal class ThemeArtCache(
    val w: Float,
    val h: Float,
    val density: Float
) {
    val overscan: Float = dp(38f)
    val workPath: Path = Path()
    val workPath2: Path = Path()
    private val sceneData = HashMap<String, Any>(4)

    fun dp(v: Float): Float = v * density

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> getOrBuild(key: String, builder: () -> T): T =
        sceneData.getOrPut(key, builder) as T
}

internal fun wrap01(v: Float): Float {
    val r = v % 1f
    return if (r < 0f) r + 1f else r
}

internal fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    if (edge1 == edge0) return 0f
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun edgeFade(u: Float, margin: Float = 0.1f): Float =
    smoothstep(0f, margin, u) * (1f - smoothstep(1f - margin, 1f, u))

/** Depth-scaled 3D parallax offset; higher [z] moves more with camera pan/tilt, low [z] stays distant. */
internal fun parallaxOffset(cache: ThemeArtCache, z: Float, camX: Float, camY: Float, panDp: Float = 16f): Offset {
    val pan = cache.dp(panDp)
    return Offset(-camX * pan * z, -camY * pan * z * 0.72f)
}

internal class OriginGlow(val radius: Float, val brush: Brush)

internal fun buildOriginGlow(radius: Float, color: Color, midColor: Color? = null): OriginGlow {
    val r = radius.coerceAtLeast(1f)
    val brush = if (midColor != null) {
        Brush.radialGradient(
            0f to color,
            0.48f to midColor,
            1f to Color.Transparent,
            center = Offset.Zero,
            radius = r
        )
    } else {
        Brush.radialGradient(
            listOf(color, Color.Transparent),
            center = Offset.Zero,
            radius = r
        )
    }
    return OriginGlow(r, brush)
}

internal fun DrawScope.drawOriginGlow(center: Offset, glow: OriginGlow, scaleFactor: Float = 1f) {
    translate(center.x, center.y) {
        if (scaleFactor != 1f) {
            scale(scaleFactor, scaleFactor, Offset.Zero) {
                drawCircle(glow.brush, glow.radius, Offset.Zero)
            }
        } else {
            drawCircle(glow.brush, glow.radius, Offset.Zero)
        }
    }
}

internal class CachedLayer(val path: Path, val brush: Brush)

/** Precomputes an overscanned rolling terrain ridge into a cached Path + vertical Brush for parallax translation. */
internal fun buildRollingRidgeLayer(
    cache: ThemeArtCache,
    base: Float,
    amp: Float,
    waves: Float,
    phase: Float,
    brush: Brush
): CachedLayer {
    val ov = cache.overscan
    val y0 = cache.h * base
    val w = cache.w
    val bottomY = cache.h + ov
    val step = (w / 46f).coerceAtLeast(12f)
    val path = Path().apply {
        moveTo(-ov, bottomY)
        lineTo(-ov, y0)
        var x = -ov
        while (x <= w + ov) {
            val t = x / w
            val y = y0 + amp * (0.65f * sin(t * waves * TAU + phase) + 0.35f * sin(t * waves * 3.3f * PI.toFloat() + phase * 1.7f))
            lineTo(x, y)
            x += step
        }
        lineTo(w + ov, bottomY)
        close()
    }
    return CachedLayer(path, brush)
}

/** Draws an animated rolling wave ridge directly into [cache.workPath] (zero Path allocations per frame). */
internal fun DrawScope.drawDynamicRollingRidge(
    cache: ThemeArtCache,
    base: Float,
    amp: Float,
    waves: Float,
    phase: Float,
    brush: Brush,
    crestColor: Color = Color.Transparent,
    crestWidthPx: Float = 0f,
    yShiftPx: Float = 0f
) {
    val ov = cache.overscan
    val y0 = cache.h * base + yShiftPx
    val w = cache.w
    val bottomY = cache.h + ov
    val step = (w / 44f).coerceAtLeast(14f)
    val path = cache.workPath
    path.rewind()
    path.moveTo(-ov, bottomY)
    var x = -ov
    var first = true
    while (x <= w + ov + step * 0.5f) {
        val sx = x.coerceAtMost(w + ov)
        val t = sx / w
        val y = y0 + amp * (0.65f * sin(t * waves * TAU + phase) + 0.35f * sin(t * waves * 3.3f * PI.toFloat() + phase * 1.7f))
        if (first) {
            path.lineTo(sx, y)
            first = false
        } else {
            path.lineTo(sx, y)
        }
        x += step
    }
    path.lineTo(w + ov, bottomY)
    path.close()
    drawPath(path, brush)

    if (crestWidthPx > 0f && crestColor.alpha > 0f) {
        val crest = cache.workPath2
        crest.rewind()
        var cx = -ov
        var cFirst = true
        while (cx <= w + ov + step * 0.5f) {
            val sx = cx.coerceAtMost(w + ov)
            val t = sx / w
            val y = y0 + amp * (0.65f * sin(t * waves * TAU + phase) + 0.35f * sin(t * waves * 3.3f * PI.toFloat() + phase * 1.7f))
            if (cFirst) {
                crest.moveTo(sx, y)
                cFirst = false
            } else {
                crest.lineTo(sx, y)
            }
            cx += step
        }
        drawPath(crest, crestColor, style = Stroke(width = crestWidthPx, cap = StrokeCap.Round))
    }
}

/** Precomputes an overscanned jagged mountain ridge with rock shoulders and returns its Path + Brush + peak points. */
internal fun buildJaggedRidgeLayer(
    cache: ThemeArtCache,
    seed: Long,
    base: Float,
    minH: Float,
    maxH: Float,
    minW: Float,
    maxW: Float,
    brush: Brush
): Pair<CachedLayer, List<Offset>> {
    val rnd = java.util.Random(seed)
    val ov = cache.overscan
    val y0 = cache.h * base
    val peaks = ArrayList<Offset>()
    val path = Path().apply {
        moveTo(-ov, cache.h + ov)
        lineTo(-ov, y0)
        var x = -ov
        while (x < cache.w + ov) {
            val wSeg = cache.dp(minW + rnd.nextFloat() * (maxW - minW))
            val peak = Offset(x + wSeg * (0.4f + rnd.nextFloat() * 0.2f), y0 - cache.dp(minH + rnd.nextFloat() * (maxH - minH)))
            lineTo(x + (peak.x - x) * 0.55f, y0 - (y0 - peak.y) * (0.45f + rnd.nextFloat() * 0.25f))
            lineTo(peak.x, peak.y)
            if (peak.x in 0f..cache.w) peaks += peak
            lineTo(x + wSeg, y0 - cache.dp(rnd.nextFloat() * 8f))
            x += wSeg
        }
        lineTo(cache.w + ov, cache.h + ov)
        close()
    }
    return CachedLayer(path, brush) to peaks
}

/** Precomputes a unit crescent moon Path centered at `Offset.Zero` for cheap translated redrawing. */
internal fun buildCrescentPath(radius: Float, cutOffsetX: Float, cutOffsetY: Float): Path = Path().apply {
    op(
        Path().apply { addOval(Rect(Offset.Zero, radius)) },
        Path().apply { addOval(Rect(Offset(radius * cutOffsetX, radius * cutOffsetY), radius * 0.92f)) },
        PathOperation.Difference
    )
}

internal class StarParticle(
    val nx: Float,
    val ny: Float,
    val z: Float,
    val radius: Float,
    val baseAlpha: Float,
    val speed: Float,
    val phase: Float,
    val color: Color
)

internal class SandMote(
    val nx: Float,
    val ny: Float,
    val z: Float,
    val speed: Float,
    val phase: Float,
    val r: Float
)

internal fun buildStars(
    cache: ThemeArtCache,
    seed: Long,
    count: Int,
    topFrac: Float = 0f,
    bottomFrac: Float = 1f,
    maxAlpha: Float = 0.6f,
    tints: List<Color> = listOf(Color.White, Color(0xFFDCE4FF), Color(0xFFFFF1D6))
): List<StarParticle> {
    val rnd = java.util.Random(seed)
    return List(count) {
        val z = 0.16f + rnd.nextFloat() * 0.92f
        val r = cache.dp((0.45f + rnd.nextFloat() * rnd.nextFloat() * 1.15f) * (0.68f + 0.42f * z))
        StarParticle(
            nx = rnd.nextFloat(),
            ny = topFrac + rnd.nextFloat() * (bottomFrac - topFrac),
            z = z,
            radius = r,
            baseAlpha = 0.16f + rnd.nextFloat() * (maxAlpha - 0.16f),
            speed = 0.9f + rnd.nextFloat() * 2.1f,
            phase = rnd.nextFloat() * TAU,
            color = tints[rnd.nextInt(tints.size)]
        )
    }
}

internal fun DrawScope.drawTwinklingStars(
    cache: ThemeArtCache,
    stars: List<StarParticle>,
    time: Float,
    camX: Float,
    camY: Float,
    driftSpeedX: Float = 0.002f,
    panDp: Float = 14f,
    zFlowOutward: Boolean = false
) {
    val pan = cache.dp(panDp)
    val cx = cache.w * 0.5f
    val cy = cache.h * 0.5f
    for (i in stars.indices) {
        val s = stars[i]
        val twinkle = 0.58f + 0.42f * sin(time * s.speed + s.phase)
        if (zFlowOutward) {
            val zProgress = wrap01(s.z * 0.85f + time * 0.022f * s.z)
            val persp = 0.35f + zProgress * 1.35f
            val dirX = s.nx - 0.5f
            val dirY = s.ny - 0.5f
            val sx = cx + dirX * cache.w * persp - camX * pan * zProgress
            val sy = cy + dirY * cache.h * persp - camY * pan * zProgress * 0.72f
            if (sx in -16f..cache.w + 16f && sy in -16f..cache.h + 16f) {
                val a = (s.baseAlpha * twinkle * edgeFade(zProgress, 0.16f)).coerceIn(0f, 0.9f)
                drawCircle(s.color.copy(alpha = a), s.radius * (0.6f + 0.65f * zProgress), Offset(sx, sy))
            }
        } else {
            val nx = wrap01(s.nx + time * driftSpeedX * s.z)
            val sx = nx * cache.w - camX * pan * s.z
            val sy = s.ny * cache.h - camY * pan * s.z * 0.72f
            drawCircle(s.color.copy(alpha = (s.baseAlpha * twinkle).coerceIn(0f, 0.9f)), s.radius, Offset(sx, sy))
        }
    }
}

internal class BrightStar(
    val x: Float,
    val y: Float,
    val z: Float,
    val armLen: Float,
    val coreR: Float,
    val phase: Float,
    val glow: OriginGlow
)

internal fun buildBrightStars(
    cache: ThemeArtCache,
    seed: Long,
    count: Int,
    topFrac: Float = 0f,
    bottomFrac: Float = 0.6f,
    tint: Color = Color(0xFFDCE4FF)
): List<BrightStar> {
    val rnd = java.util.Random(seed)
    return List(count) {
        val z = 0.35f + rnd.nextFloat() * 0.5f
        val glowR = cache.dp(9.5f + rnd.nextFloat() * 4f)
        BrightStar(
            x = rnd.nextFloat() * cache.w,
            y = cache.h * (topFrac + rnd.nextFloat() * (bottomFrac - topFrac)),
            z = z,
            armLen = cache.dp(4.2f + rnd.nextFloat() * 4.5f),
            coreR = cache.dp(1.45f),
            phase = rnd.nextFloat() * TAU,
            glow = buildOriginGlow(glowR, tint.copy(alpha = 0.34f))
        )
    }
}

internal fun DrawScope.drawBrightStars(
    cache: ThemeArtCache,
    stars: List<BrightStar>,
    time: Float,
    camX: Float,
    camY: Float,
    tint: Color
) {
    val stroke = cache.dp(0.85f)
    for (i in stars.indices) {
        val st = stars[i]
        val pulse = 0.68f + 0.32f * sin(time * 1.9f + st.phase)
        val p = Offset(st.x, st.y) + parallaxOffset(cache, st.z, camX, camY, panDp = 14f)
        drawOriginGlow(p, st.glow, scaleFactor = 0.85f + 0.3f * pulse)
        val l = st.armLen * (0.78f + 0.35f * pulse)
        val crossCol = tint.copy(alpha = 0.38f * pulse)
        drawLine(crossCol, Offset(p.x - l, p.y), Offset(p.x + l, p.y), strokeWidth = stroke)
        drawLine(crossCol, Offset(p.x, p.y - l), Offset(p.x, p.y + l), strokeWidth = stroke)
        drawCircle(Color.White.copy(alpha = 0.72f + 0.25f * pulse), st.coreR, p)
    }
}

/** Periodic seamless meteor streak across sky without allocations. */
internal fun DrawScope.drawShootingStar(
    cache: ThemeArtCache,
    time: Float,
    period: Float,
    phaseOffset: Float,
    startX: Float,
    startY: Float,
    dx: Float,
    dy: Float,
    color: Color
) {
    if (time <= 0f) return
    val cycle = (time + phaseOffset) % period
    val duration = 1.05f
    if (cycle >= duration) return
    val u = cycle / duration
    val headU = smoothstep(0f, 1f, u)
    val tailU = (headU - 0.28f).coerceAtLeast(0f)
    val hx = startX + dx * headU
    val hy = startY + dy * headU
    val tx = startX + dx * tailU
    val ty = startY + dy * tailU
    val fade = edgeFade(u, 0.22f)
    if (fade <= 0.01f) return
    val midX = (hx + tx) * 0.5f
    val midY = (hy + ty) * 0.5f
    drawLine(color.copy(alpha = 0.22f * fade), Offset(tx, ty), Offset(midX, midY), strokeWidth = cache.dp(1.2f), cap = StrokeCap.Round)
    drawLine(color.copy(alpha = 0.75f * fade), Offset(midX, midY), Offset(hx, hy), strokeWidth = cache.dp(2.0f), cap = StrokeCap.Round)
    drawCircle(Color.White.copy(alpha = 0.9f * fade), cache.dp(1.8f), Offset(hx, hy))
}

internal fun DrawScope.drawSoftCloud(
    center: Offset,
    w: Float,
    alpha: Float,
    shadeTint: Color = Color(0xFFD6E4F2)
) {
    val h = w * 0.34f
    val shade = shadeTint.copy(alpha = alpha)
    val white = Color.White.copy(alpha = alpha)
    drawOval(shade, topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.15f), size = Size(w, h * 0.55f))
    drawCircle(white, h * 0.55f, Offset(center.x - w * 0.22f, center.y))
    drawCircle(white, h * 0.75f, Offset(center.x + w * 0.02f, center.y - h * 0.25f))
    drawCircle(white, h * 0.5f, Offset(center.x + w * 0.27f, center.y + h * 0.02f))
    drawOval(white, topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.05f), size = Size(w, h * 0.45f))
}

/** Animated wing-flapping bird silhouette using [cache.workPath]. */
internal fun DrawScope.drawFlappingBird(
    cache: ThemeArtCache,
    pos: Offset,
    wingSpan: Float,
    flapPhase: Float,
    color: Color,
    strokeWidth: Float
) {
    val wingLift = sin(flapPhase) * wingSpan * 0.58f
    val p = cache.workPath
    p.rewind()
    p.moveTo(pos.x - wingSpan, pos.y + wingLift * 0.35f)
    p.quadraticTo(pos.x - wingSpan * 0.5f, pos.y - wingSpan * 0.42f - wingLift, pos.x, pos.y)
    p.quadraticTo(pos.x + wingSpan * 0.5f, pos.y - wingSpan * 0.42f - wingLift, pos.x + wingSpan, pos.y + wingLift * 0.35f)
    drawPath(p, color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
}

/** Gently swaying three-tier pine tree with optional snow cap. */
internal fun DrawScope.drawSwayingPine(
    cache: ThemeArtCache,
    foot: Offset,
    h: Float,
    color: Color,
    snow: Color?,
    swayPx: Float
) {
    val w = h * 0.42f
    drawRect(color, topLeft = Offset(foot.x - w * 0.06f, foot.y - h * 0.14f), size = Size(w * 0.12f, h * 0.14f))
    for (i in 0 until 3) {
        val tierBottom = foot.y - h * (0.12f + i * 0.24f)
        val tierTop = tierBottom - h * 0.42f
        val half = w * (0.5f - i * 0.12f)
        val tipShift = swayPx * (0.35f + i * 0.32f)
        val tier = cache.workPath
        tier.rewind()
        tier.moveTo(foot.x + tipShift, tierTop)
        tier.lineTo(foot.x + half + tipShift * 0.25f, tierBottom)
        tier.lineTo(foot.x - half + tipShift * 0.25f, tierBottom)
        tier.close()
        drawPath(tier, color)
        if (snow != null) {
            val cap = cache.workPath2
            cap.rewind()
            cap.moveTo(foot.x + tipShift, tierTop)
            cap.lineTo(foot.x + half * 0.38f + tipShift * 0.6f, tierTop + h * 0.16f)
            cap.lineTo(foot.x - half * 0.38f + tipShift * 0.6f, tierTop + h * 0.16f)
            cap.close()
            drawPath(cap, snow)
        }
    }
}

/** 3D-tumbling autumn/botanical leaf using horizontal perspective foreshortening [scaleX3d]. */
internal fun DrawScope.drawLeaf3D(
    cache: ThemeArtCache,
    center: Offset,
    len: Float,
    color: Color,
    turnDeg: Float,
    scaleX3d: Float = 1f,
    veinAlpha: Float = 0.35f
) {
    val sx = if (scaleX3d < 0f) (-scaleX3d).coerceAtLeast(0.16f) else scaleX3d.coerceAtLeast(0.16f)
    rotate(turnDeg, center) {
        scale(sx, 1f, center) {
            val p = cache.workPath
            p.rewind()
            p.moveTo(center.x, center.y - len * 0.5f)
            p.quadraticTo(center.x + len * 0.42f, center.y, center.x, center.y + len * 0.5f)
            p.quadraticTo(center.x - len * 0.42f, center.y, center.x, center.y - len * 0.5f)
            p.close()
            drawPath(p, color)
            drawLine(
                Color.White.copy(alpha = veinAlpha),
                Offset(center.x, center.y - len * 0.42f),
                Offset(center.x, center.y + len * 0.48f),
                strokeWidth = cache.dp(0.8f)
            )
        }
    }
}
