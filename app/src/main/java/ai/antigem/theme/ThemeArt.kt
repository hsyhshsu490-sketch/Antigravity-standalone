package ai.antigem.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Animated 3D depth-layered "world" wallpapers (11 Dark + 7 Light).
 *
 * Each scene renders smoothly at 60-120fps using cached paths, shaders, and particle buffers in [ThemeArtCache]
 * (zero per-frame heap allocations) while keeping heavy shapes at the top and bottom so chat/terminal text stays clear.
 * Passing `time = 0f, camX = 0f, camY = 0f` draws the deterministic hero still frame when animation is off.
 */

internal fun DrawScope.drawThemeWorldArt(
    id: String,
    cache: ThemeArtCache,
    time: Float,
    camX: Float,
    camY: Float
) {
    if (cache.w <= 1f || cache.h <= 1f) return
    when (id) {
        // Dark worlds
        "starry_night" -> starryNight(cache, time, camX, camY)
        "nebula" -> nebula(cache, time, camX, camY)
        "moonlit_lake" -> moonlitLake(cache, time, camX, camY)
        "ocean_dusk" -> oceanDusk(cache, time, camX, camY)
        "firefly_forest" -> fireflyForest(cache, time, camX, camY)
        "dune_night" -> duneNight(cache, time, camX, camY)
        "neon_skyline" -> neonSkyline(cache, time, camX, camY)
        "deep_sea" -> deepSea(cache, time, camX, camY)
        "ember_peaks" -> emberPeaks(cache, time, camX, camY)
        "winter_night" -> winterNight(cache, time, camX, camY)
        "twilight_peaks" -> twilightPeaks(cache, time, camX, camY)
        // Light worlds (defined in ThemeArtLight.kt)
        "mountain_mist" -> mountainMist(cache, time, camX, camY)
        "sunny_sky" -> sunnySky(cache, time, camX, camY)
        "green_meadow" -> greenMeadow(cache, time, camX, camY)
        "seaside" -> seaside(cache, time, camX, camY)
        "desert_dawn" -> desertDawn(cache, time, camX, camY)
        "lavender_fields" -> lavenderFields(cache, time, camX, camY)
        "autumn_leaves" -> autumnLeaves(cache, time, camX, camY)
    }
}

// ================================================== 1. STARRY NIGHT ==================================================

private class StarryNightData(
    val skyBrush: Brush,
    val milkyWayBrush: Brush,
    val bgStars: List<StarParticle>,
    val warpStars: List<StarParticle>,
    val bright: List<BrightStar>,
    val moonPath: Path,
    val moonGlow: OriginGlow,
    val auroraGlow: OriginGlow
)

private fun starryNightData(cache: ThemeArtCache): StarryNightData = cache.getOrBuild("starry_night") {
    val w = cache.w
    val h = cache.h
    val skyBrush = Brush.verticalGradient(listOf(Color(0x46050816), Color.Transparent), endY = h * 0.52f)
    val band = minOf(w, h) * 0.34f
    val milkyWayBrush = Brush.verticalGradient(
        0f to Color.Transparent,
        0.5f to Color(0x209FB4FF),
        1f to Color.Transparent,
        startY = -band,
        endY = band
    )
    val count = (w * h / (cache.dp(34f) * cache.dp(34f))).toInt().coerceIn(85, 240)
    val bgStars = buildStars(cache, 11L, count, maxAlpha = 0.62f)
    val warpStars = buildStars(cache, 12L, (count / 3).coerceIn(24, 70), maxAlpha = 0.55f)
    val bright = buildBrightStars(cache, 13L, 7, 0f, 0.9f, Color(0xFFDCE4FF))
    val mr = cache.dp(22f)
    val moonPath = buildCrescentPath(mr, 0.48f, -0.22f)
    val moonGlow = buildOriginGlow(mr * 3.4f, Color(0x32FFE3A3))
    val auroraGlow = buildOriginGlow(minOf(w, h) * 0.48f, Color(0x168EA8FF))
    StarryNightData(skyBrush, milkyWayBrush, bgStars, warpStars, bright, moonPath, moonGlow, auroraGlow)
}

private fun DrawScope.starryNight(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = starryNightData(cache)
    val w = cache.w
    val h = cache.h
    drawRect(d.skyBrush, size = Size(w, h * 0.55f))

    val band = minOf(w, h) * 0.34f
    val mwCenter = Offset(w * 0.5f, h * 0.5f) + parallaxOffset(cache, 0.18f, camX, camY)
    translate(mwCenter.x, mwCenter.y) {
        rotate(-32f + sin(t * 0.12f) * 1.4f, Offset.Zero) {
            drawRect(d.milkyWayBrush, topLeft = Offset(-w * 1.6f, -band), size = Size(w * 3.2f, band * 2f))
        }
    }
    drawOriginGlow(Offset(w * (0.45f + 0.08f * sin(t * 0.21f)), h * 0.36f) + parallaxOffset(cache, 0.22f, camX, camY), d.auroraGlow)

    drawTwinklingStars(cache, d.bgStars, t, camX, camY, driftSpeedX = 0.0018f, panDp = 13f, zFlowOutward = false)
    drawTwinklingStars(cache, d.warpStars, t, camX, camY, panDp = 18f, zFlowOutward = true)
    drawBrightStars(cache, d.bright, t, camX, camY, Color(0xFFDCE4FF))

    drawShootingStar(cache, t, period = 5.6f, phaseOffset = 1.4f, startX = w * 0.14f, startY = h * 0.12f, dx = w * 0.36f, dy = h * 0.16f, color = Color(0xFFE0EAFF))
    drawShootingStar(cache, t, period = 7.4f, phaseOffset = 4.2f, startX = w * 0.72f, startY = h * 0.22f, dx = -w * 0.28f, dy = h * 0.14f, color = Color(0xFFFFF1D6))

    // High translucent night clouds gliding past moon
    val cloud1X = wrap01(0.74f + t * 0.011f) * (w + cache.dp(140f)) - cache.dp(70f)
    val c1Pos = Offset(cloud1X, h * 0.19f) + parallaxOffset(cache, 0.55f, camX, camY)
    drawSoftCloud(c1Pos, cache.dp(88f), alpha = 0.065f, shadeTint = Color(0xFF9FB4FF))

    // Crescent moon + breathing halo
    val mc = Offset(w * 0.80f, h * 0.17f) + parallaxOffset(cache, 0.34f, camX, camY)
    drawOriginGlow(mc, d.moonGlow, scaleFactor = 1f + 0.08f * sin(t * 1.1f))
    translate(mc.x, mc.y) {
        drawPath(d.moonPath, Color(0xFFFFE3A3).copy(alpha = 0.62f))
    }
}

// ================================================== 2. NEBULA ==================================================

private class NebulaWisp(val nx: Float, val ny: Float, val z: Float, val phase: Float, val glow: OriginGlow)

private class NebulaData(
    val pinkNebula: OriginGlow,
    val purpleNebula: OriginGlow,
    val cyanNebula: OriginGlow,
    val orchidNebula: OriginGlow,
    val wisps: List<NebulaWisp>,
    val stars: List<StarParticle>,
    val bright: List<BrightStar>,
    val planetGlow: OriginGlow,
    val planetBrush: Brush,
    val planetR: Float
)

private fun nebulaData(cache: ThemeArtCache): NebulaData = cache.getOrBuild("nebula") {
    val w = cache.w
    val rnd = java.util.Random(41L)
    val colors = listOf(Color(0xFFF472B6), Color(0xFFA855F7), Color(0xFF60A5FA))
    val wisps = List(18) {
        val col = colors[rnd.nextInt(colors.size)]
        NebulaWisp(
            nx = rnd.nextFloat(),
            ny = rnd.nextFloat(),
            z = 0.25f + rnd.nextFloat() * 0.7f,
            phase = rnd.nextFloat() * TAU,
            glow = buildOriginGlow(cache.dp(44f + rnd.nextFloat() * 82f), col.copy(alpha = 0.08f))
        )
    }
    val pr = cache.dp(20f)
    val planetBrush = Brush.linearGradient(
        listOf(Color(0xFFB99AF5), Color(0xFF3B2A6B)),
        Offset(-pr, -pr),
        Offset(pr, pr)
    )
    NebulaData(
        pinkNebula = buildOriginGlow(w * 0.78f, Color(0x30F472B6)),
        purpleNebula = buildOriginGlow(w * 0.82f, Color(0x28A855F7)),
        cyanNebula = buildOriginGlow(w * 0.68f, Color(0x1D22D3EE)),
        orchidNebula = buildOriginGlow(w * 0.62f, Color(0x22C084FC)),
        wisps = wisps,
        stars = buildStars(cache, 42L, 140, maxAlpha = 0.65f),
        bright = buildBrightStars(cache, 43L, 6, 0f, 1f, Color(0xFFF5D0FE)),
        planetGlow = buildOriginGlow(pr * 2.8f, Color(0x26C084FC)),
        planetBrush = planetBrush,
        planetR = pr
    )
}

private fun DrawScope.nebula(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = nebulaData(cache)
    val w = cache.w
    val h = cache.h
    drawOriginGlow(
        Offset(w * (0.86f + 0.05f * sin(t * 0.28f)), h * (0.16f + 0.03f * cos(t * 0.23f))) + parallaxOffset(cache, 0.22f, camX, camY),
        d.pinkNebula,
        scaleFactor = 1f + 0.06f * sin(t * 0.55f)
    )
    drawOriginGlow(
        Offset(w * (0.14f + 0.05f * cos(t * 0.24f)), h * (0.31f + 0.04f * sin(t * 0.31f))) + parallaxOffset(cache, 0.28f, camX, camY),
        d.purpleNebula,
        scaleFactor = 1f + 0.06f * cos(t * 0.48f)
    )
    drawOriginGlow(
        Offset(w * (0.75f + 0.04f * sin(t * 0.33f + 1f)), h * (0.78f + 0.03f * cos(t * 0.21f))) + parallaxOffset(cache, 0.34f, camX, camY),
        d.cyanNebula,
        scaleFactor = 1f + 0.05f * sin(t * 0.62f + 1.2f)
    )
    drawOriginGlow(
        Offset(w * (0.30f + 0.05f * cos(t * 0.27f)), h * 0.91f) + parallaxOffset(cache, 0.38f, camX, camY),
        d.orchidNebula
    )

    for (i in d.wisps.indices) {
        val wp = d.wisps[i]
        val ox = wp.nx * w + cache.dp(14f) * sin(t * 0.35f + wp.phase)
        val oy = wp.ny * h + cache.dp(10f) * cos(t * 0.29f + wp.phase * 1.3f)
        drawOriginGlow(Offset(ox, oy) + parallaxOffset(cache, wp.z, camX, camY), wp.glow)
    }

    drawTwinklingStars(cache, d.stars, t, camX, camY, panDp = 16f, zFlowOutward = true)
    drawBrightStars(cache, d.bright, t, camX, camY, Color(0xFFF5D0FE))
    drawShootingStar(cache, t, period = 6.8f, phaseOffset = 2.0f, startX = w * 0.78f, startY = h * 0.14f, dx = -w * 0.34f, dy = h * 0.18f, color = Color(0xFF67E8F9))

    // 3D Ringed Planet with front/back ring occlusion & orbiting moon
    val pc = Offset(w * 0.18f, h * 0.19f + cache.dp(3.5f) * sin(t * 0.65f)) + parallaxOffset(cache, 0.50f, camX, camY)
    val pr = d.planetR
    val ringLeft = -pr * 1.9f
    val ringTop = -pr * 0.42f
    val ringSize = Size(pr * 3.8f, pr * 0.84f)
    val ringStroke = Stroke(width = cache.dp(1.8f))
    val moonAngle = t * 0.75f
    val moonX = cos(moonAngle) * pr * 2.25f
    val moonY = sin(moonAngle) * pr * 0.55f
    val moonInFront = sin(moonAngle) >= 0f

    drawOriginGlow(pc, d.planetGlow, scaleFactor = 1f + 0.05f * sin(t * 1.1f))
    translate(pc.x, pc.y) {
        rotate(-18f, Offset.Zero) {
            drawArc(Color(0xFFE9D5FF).copy(alpha = 0.28f), 180f, 180f, useCenter = false, topLeft = Offset(ringLeft, ringTop), size = ringSize, style = ringStroke)
            if (!moonInFront) {
                drawCircle(Color(0xFF93C5FD).copy(alpha = 0.65f), cache.dp(2.6f), Offset(moonX, moonY))
            }
        }
        drawCircle(d.planetBrush, pr, Offset.Zero, alpha = 0.82f)
        rotate(-18f, Offset.Zero) {
            if (moonInFront) {
                drawCircle(Color(0xFFE0E7FF).copy(alpha = 0.92f), cache.dp(3.2f), Offset(moonX, moonY))
            }
            drawArc(Color(0xFFE9D5FF).copy(alpha = 0.58f), 0f, 180f, useCenter = false, topLeft = Offset(ringLeft, ringTop), size = ringSize, style = ringStroke)
        }
    }
}

// ================================================== 3. MOONLIT LAKE ==================================================

private class MoonlitShimmer(val yFrac: Float, val spread: Float, val w: Float, val baseAlpha: Float, val jitter: Float, val phase: Float)

private class MoonlitLakeData(
    val stars: List<StarParticle>,
    val moonGlow: OriginGlow,
    val craters: List<Triple<Offset, Float, Float>>,
    val backHills: CachedLayer,
    val frontHills: CachedLayer,
    val lakeBrush: Brush,
    val shimmers: List<MoonlitShimmer>,
    val mistGlow: OriginGlow
)

private fun moonlitLakeData(cache: ThemeArtCache): MoonlitLakeData = cache.getOrBuild("moonlit_lake") {
    val w = cache.w
    val h = cache.h
    val horizon = 0.70f
    val mr = cache.dp(26f)
    val rnd = java.util.Random(52L)
    val craters = List(6) {
        Triple(
            Offset((rnd.nextFloat() - 0.5f) * mr * 1.2f, (rnd.nextFloat() - 0.5f) * mr * 1.2f),
            cache.dp(2f + rnd.nextFloat() * 4f),
            0.22f
        )
    }
    val backHills = buildRollingRidgeLayer(
        cache, horizon - 0.05f, cache.dp(18f), 1.6f, 0.8f,
        Brush.verticalGradient(listOf(Color(0xFF1A2B47), Color(0xFF13203A)), startY = h * (horizon - 0.10f), endY = h * (horizon + 0.02f))
    )
    val frontHills = buildRollingRidgeLayer(
        cache, horizon - 0.015f, cache.dp(12f), 2.4f, 2.2f,
        Brush.verticalGradient(listOf(Color(0xFF0E1830), Color(0xFF0A1428)), startY = h * (horizon - 0.06f), endY = h * (horizon + 0.02f))
    )
    val lakeTop = h * horizon
    val lakeBrush = Brush.verticalGradient(listOf(Color(0xFF0F1D33), Color(0xFF0A1424)), startY = lakeTop, endY = h + cache.overscan)

    val shimmers = ArrayList<MoonlitShimmer>()
    var yPx = lakeTop + cache.dp(5f)
    var i = 0
    while (yPx < h + cache.dp(12f)) {
        val spread = cache.dp(8f + i * 3.3f)
        val sw = cache.dp(8f + rnd.nextFloat() * 19f)
        shimmers += MoonlitShimmer(
            yFrac = yPx / h,
            spread = spread,
            w = sw,
            baseAlpha = (0.48f - i * 0.016f).coerceAtLeast(0.09f),
            jitter = (rnd.nextFloat() - 0.5f) * spread * 1.5f,
            phase = rnd.nextFloat() * TAU
        )
        yPx += cache.dp(3.4f + rnd.nextFloat() * 2.8f)
        i++
    }
    MoonlitLakeData(
        stars = buildStars(cache, 51L, 78, 0f, 0.68f, maxAlpha = 0.52f),
        moonGlow = buildOriginGlow(mr * 5.2f, Color(0x28F5F1E1)),
        craters = craters,
        backHills = backHills,
        frontHills = frontHills,
        lakeBrush = lakeBrush,
        shimmers = shimmers,
        mistGlow = buildOriginGlow(w * 0.55f, Color(0x168EB4E6))
    )
}

private fun DrawScope.moonlitLake(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = moonlitLakeData(cache)
    val w = cache.w
    val h = cache.h
    drawTwinklingStars(cache, d.stars, t, camX, camY, driftSpeedX = 0.0012f, panDp = 10f)
    drawShootingStar(cache, t, period = 8.5f, phaseOffset = 3.1f, startX = w * 0.25f, startY = h * 0.10f, dx = w * 0.30f, dy = h * 0.14f, color = Color(0xFFF5F1E1))

    val mr = cache.dp(26f)
    val mc = Offset(w * 0.70f, h * 0.16f) + parallaxOffset(cache, 0.26f, camX, camY)
    drawOriginGlow(mc, d.moonGlow, scaleFactor = 1f + 0.06f * sin(t * 0.9f))
    drawCircle(Color(0xFFF5F1E1).copy(alpha = 0.76f), mr, mc)
    for (i in d.craters.indices) {
        val (off, r, a) = d.craters[i]
        drawCircle(Color(0xFFB8B2A0).copy(alpha = a), r, mc + off)
    }

    // Soft night cloud passing below the moon
    val cloudX = wrap01(0.55f + t * 0.009f) * (w + cache.dp(150f)) - cache.dp(75f)
    drawSoftCloud(Offset(cloudX, h * 0.22f) + parallaxOffset(cache, 0.38f, camX, camY), cache.dp(92f), alpha = 0.055f, shadeTint = Color(0xFF9FB4D6))

    val pFar = parallaxOffset(cache, 0.48f, camX, camY)
    translate(pFar.x, pFar.y) { drawPath(d.backHills.path, d.backHills.brush) }
    val pNear = parallaxOffset(cache, 0.68f, camX, camY)
    translate(pNear.x, pNear.y) { drawPath(d.frontHills.path, d.frontHills.brush) }

    val lakeTop = h * 0.70f + pNear.y * 0.85f
    drawRect(d.lakeBrush, topLeft = Offset(-cache.overscan, lakeTop), size = Size(w + cache.overscan * 2f, h - lakeTop + cache.overscan))
    drawOriginGlow(Offset(mc.x, lakeTop + cache.dp(28f)), d.mistGlow, scaleFactor = 1f + 0.05f * sin(t * 0.7f))

    // Animated shimmering moon reflection path on rippling water
    val shimmerStroke = cache.dp(1.45f)
    for (i in d.shimmers.indices) {
        val s = d.shimmers[i]
        val y = s.yFrac * h + pNear.y * 0.85f
        if (y < lakeTop + cache.dp(3f)) continue
        val sway = sin(t * 2.15f + i * 0.58f + s.phase) * s.spread * 0.34f + cos(t * 1.4f - i * 0.35f) * cache.dp(3f)
        val halfW = s.w * (0.42f + 0.16f * sin(t * 2.7f + s.phase))
        val cx = mc.x + s.jitter * 0.65f + sway
        val a = (s.baseAlpha * (0.72f + 0.32f * sin(t * 3.1f + s.phase))).coerceIn(0.06f, 0.65f)
        drawLine(Color(0xFFF5F1E1).copy(alpha = a), Offset(cx - halfW, y), Offset(cx + halfW, y), strokeWidth = shimmerStroke, cap = StrokeCap.Round)
    }
}

// ================================================== 4. OCEAN DUSK ==================================================

private class DuskGlint(val nx: Float, val bandIdx: Int, val r: Float, val phase: Float, val speed: Float)

private class OceanDuskData(
    val sunGlow: OriginGlow,
    val stars: List<StarParticle>,
    val waveBrushes: List<Brush>,
    val glints: List<DuskGlint>
)

private fun oceanDuskData(cache: ThemeArtCache): OceanDuskData = cache.getOrBuild("ocean_dusk") {
    val w = cache.w
    val h = cache.h
    val sunGlow = OriginGlow(
        maxOf(w, h) * 0.62f,
        Brush.radialGradient(
            listOf(Color(0x3AFF8A65), Color(0x16F472B6), Color.Transparent),
            center = Offset.Zero,
            radius = maxOf(w, h) * 0.62f
        )
    )
    val waveBrushes = listOf(
        Brush.verticalGradient(listOf(Color(0x1E38BDF8), Color(0x140E7490)), startY = h * 0.64f, endY = h + cache.overscan),
        Brush.verticalGradient(listOf(Color(0x2614B8A6), Color(0x1C0F766E)), startY = h * 0.70f, endY = h + cache.overscan),
        Brush.verticalGradient(listOf(Color(0x330EA5E9), Color(0x260369A1)), startY = h * 0.76f, endY = h + cache.overscan),
        Brush.verticalGradient(listOf(Color(0x3D0284C7), Color(0x33075985)), startY = h * 0.82f, endY = h + cache.overscan)
    )
    val rnd = java.util.Random(5L)
    val glints = List(28) {
        DuskGlint(
            nx = rnd.nextFloat(),
            bandIdx = rnd.nextInt(4),
            r = cache.dp(0.75f + rnd.nextFloat() * 1.15f),
            phase = rnd.nextFloat() * TAU,
            speed = 2.0f + rnd.nextFloat() * 2.5f
        )
    }
    OceanDuskData(sunGlow, buildStars(cache, 6L, 38, 0f, 0.40f, maxAlpha = 0.35f), waveBrushes, glints)
}

private fun DrawScope.oceanDusk(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = oceanDuskData(cache)
    val w = cache.w
    val h = cache.h
    drawOriginGlow(Offset(w * 0.5f, -h * 0.02f) + parallaxOffset(cache, 0.22f, camX, camY), d.sunGlow, scaleFactor = 1f + 0.06f * sin(t * 0.6f))
    drawTwinklingStars(cache, d.stars, t, camX, camY, driftSpeedX = 0.001f, panDp = 8f)

    // Drifting dusk clouds catching sunset glow
    val c1x = wrap01(0.24f + t * 0.012f) * (w + cache.dp(160f)) - cache.dp(80f)
    val c2x = wrap01(0.72f + t * 0.008f) * (w + cache.dp(150f)) - cache.dp(75f)
    drawSoftCloud(Offset(c1x, h * 0.16f) + parallaxOffset(cache, 0.30f, camX, camY), cache.dp(115f), 0.08f, Color(0xFFFF9E7A))
    drawSoftCloud(Offset(c2x, h * 0.23f) + parallaxOffset(cache, 0.42f, camX, camY), cache.dp(92f), 0.065f, Color(0xFFF472B6))

    // Four scrolling 3D ocean swells with luminous crests
    val waveHeights = floatArrayOf(0.67f, 0.725f, 0.78f, 0.84f)
    val waveFreqs = floatArrayOf(1.5f, 1.85f, 2.2f, 2.6f)
    val waveSpeeds = floatArrayOf(0.45f, -0.62f, 0.85f, -1.05f)
    val crestAlphas = floatArrayOf(0.14f, 0.18f, 0.22f, 0.28f)
    for (k in 0 until 4) {
        val z = 0.45f + k * 0.22f
        val p = parallaxOffset(cache, z, camX, camY)
        drawDynamicRollingRidge(
            cache = cache,
            base = waveHeights[k],
            amp = cache.dp(9.5f - k * 0.8f),
            waves = waveFreqs[k],
            phase = k * 1.25f + t * waveSpeeds[k] + camX * 0.18f * z,
            brush = d.waveBrushes[k],
            crestColor = Color(0xFFBAE6FD).copy(alpha = crestAlphas[k]),
            crestWidthPx = cache.dp(1.2f),
            yShiftPx = p.y
        )
    }

    // Golden glints bobbing on the swells
    for (i in d.glints.indices) {
        val g = d.glints[i]
        val bandY = h * waveHeights[g.bandIdx] + cache.dp(8f)
        val x = g.nx * w + parallaxOffset(cache, 0.5f + g.bandIdx * 0.15f, camX, camY).x
        val bob = cache.dp(5f) * sin(t * 1.4f + g.phase)
        val sparkle = 0.25f + 0.75f * ((0.5f + 0.5f * sin(t * g.speed + g.phase)).let { it * it })
        drawCircle(Color(0xFFFFE0C2).copy(alpha = 0.34f * sparkle), g.r * (0.85f + 0.35f * sparkle), Offset(x, bandY + bob))
    }
}

// ================================================== 5. FIREFLY FOREST ==================================================

private class ForestTree(val baseX: Float, val topY: Float, val trunkW: Float, val side: Float, val canopyRadii: FloatArray, val canopyDx: FloatArray, val canopyDy: FloatArray, val z: Float, val phase: Float)
private class Firefly(val nx: Float, val ny: Float, val z: Float, val ax: Float, val ay: Float, val speedX: Float, val speedY: Float, val blinkSpeed: Float, val phase: Float, val glow: OriginGlow, val coreR: Float)

private class FireflyForestData(
    val floorGlow: OriginGlow,
    val trees: List<ForestTree>,
    val floorBush: CachedLayer,
    val fireflies: List<Firefly>
)

private fun fireflyForestData(cache: ThemeArtCache): FireflyForestData = cache.getOrBuild("firefly_forest") {
    val w = cache.w
    val h = cache.h
    val rnd = java.util.Random(61L)
    val trees = ArrayList<ForestTree>()
    for (side in listOf(-1f, 1f)) {
        repeat(4) { i ->
            val far = i == 0
            val z = if (far) 0.48f else (0.78f + i * 0.12f)
            val x = if (side < 0) cache.dp(4f + i * 20f + rnd.nextFloat() * 8f) else w - cache.dp(4f + i * 20f + rnd.nextFloat() * 8f)
            val topY = h * (0.04f + rnd.nextFloat() * 0.26f)
            val trunkW = cache.dp(if (far) 4.5f else 5.5f + rnd.nextFloat() * 5f)
            val rArr = FloatArray(4) { cache.dp(17f + rnd.nextFloat() * 15f) }
            val dxArr = FloatArray(4) { k -> side * -rArr[k] * 0.3f + cache.dp((rnd.nextFloat() - 0.5f) * 14f) }
            val dyArr = FloatArray(4) { k -> k * cache.dp(34f) + cache.dp(rnd.nextFloat() * 12f) }
            trees += ForestTree(x, topY, trunkW, side, rArr, dxArr, dyArr, z, rnd.nextFloat() * TAU)
        }
    }
    val floorBush = buildRollingRidgeLayer(
        cache, 0.93f, cache.dp(10f), 3.2f, 0.4f,
        Brush.verticalGradient(listOf(Color(0xF2060E09), Color(0xFF040A06)), startY = h * 0.90f, endY = h + cache.overscan)
    )
    val flyColor = Color(0xFFD9F99D)
    val fireflies = List(48) {
        val edge = rnd.nextFloat() < 0.6f
        val x = if (edge) (if (rnd.nextBoolean()) rnd.nextFloat() * 0.28f else 0.72f + rnd.nextFloat() * 0.28f) else rnd.nextFloat()
        val y = (0.14f + rnd.nextFloat() * rnd.nextFloat().coerceAtLeast(0.32f) * 0.84f).coerceAtMost(0.96f)
        val z = 0.28f + rnd.nextFloat() * 1.05f
        Firefly(
            nx = x,
            ny = y,
            z = z,
            ax = cache.dp(10f + rnd.nextFloat() * 18f) * (0.6f + 0.5f * z),
            ay = cache.dp(8f + rnd.nextFloat() * 16f) * (0.6f + 0.5f * z),
            speedX = 0.45f + rnd.nextFloat() * 0.55f,
            speedY = 0.35f + rnd.nextFloat() * 0.50f,
            blinkSpeed = 1.2f + rnd.nextFloat() * 2.2f,
            phase = rnd.nextFloat() * TAU,
            glow = buildOriginGlow(cache.dp(7f + rnd.nextFloat() * 7f) * (0.7f + 0.4f * z), flyColor.copy(alpha = 0.44f)),
            coreR = cache.dp(1.2f + 0.55f * z)
        )
    }
    FireflyForestData(buildOriginGlow(w * 0.92f, Color(0x2884CC16)), trees, floorBush, fireflies)
}

private fun DrawScope.fireflyForest(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = fireflyForestData(cache)
    val w = cache.w
    val h = cache.h
    drawOriginGlow(Offset(w * 0.5f, h * 1.02f) + parallaxOffset(cache, 0.35f, camX, camY), d.floorGlow, scaleFactor = 1f + 0.06f * sin(t * 0.7f))

    // Volumetric moonbeams drifting gently through canopy
    for (b in 0 until 3) {
        val drift = sin(t * 0.28f + b * 1.7f) * cache.dp(18f)
        val bx = w * (0.24f + b * 0.26f) + drift + parallaxOffset(cache, 0.35f, camX, camY).x
        val beam = cache.workPath
        beam.rewind()
        beam.moveTo(bx - cache.dp(18f), 0f)
        beam.lineTo(bx + cache.dp(22f), 0f)
        beam.lineTo(bx + cache.dp(75f), h * 0.85f)
        beam.lineTo(bx + cache.dp(12f), h * 0.85f)
        beam.close()
        drawPath(beam, Color(0x0DA3E635))
    }

    // Parallax swaying forest silhouette trees
    for (i in d.trees.indices) {
        val tr = d.trees[i]
        val p = parallaxOffset(cache, tr.z, camX, camY)
        val col = if (tr.z < 0.6f) Color(0xA608140D) else Color(0xF0050C08)
        val sway = sin(t * 0.8f + tr.phase) * cache.dp(3.2f * tr.z)
        drawRect(col, topLeft = Offset(tr.baseX - tr.trunkW * 0.5f + p.x, tr.topY + p.y), size = Size(tr.trunkW, h - tr.topY + cache.overscan))
        for (k in 0 until 4) {
            val weight = (4 - k) * 0.25f
            drawCircle(col, tr.canopyRadii[k], Offset(tr.baseX + tr.canopyDx[k] + sway * weight + p.x, tr.topY + tr.canopyDy[k] + p.y))
        }
    }

    val floorP = parallaxOffset(cache, 1.05f, camX, camY)
    translate(floorP.x, floorP.y) { drawPath(d.floorBush.path, d.floorBush.brush) }

    // 3D depth fireflies orbiting on smooth Lissajous trails & pulsing
    val flyCore = Color(0xFFD9F99D)
    for (i in d.fireflies.indices) {
        val f = d.fireflies[i]
        val pulse = 0.22f + 0.78f * ((0.5f + 0.5f * sin(t * f.blinkSpeed + f.phase)).let { it * it })
        val pos = Offset(
            f.nx * w + sin(t * f.speedX + f.phase) * f.ax,
            f.ny * h + cos(t * f.speedY + f.phase * 1.4f) * f.ay
        ) + parallaxOffset(cache, f.z, camX, camY)
        drawOriginGlow(pos, f.glow, scaleFactor = 0.65f + 0.55f * pulse)
        drawCircle(flyCore.copy(alpha = (0.35f + 0.65f * pulse).coerceIn(0f, 1f)), f.coreR, pos)
    }
}

// ================================================== 6. DUNE NIGHT ==================================================

private class SandMote(val nx: Float, val ny: Float, val z: Float, val speed: Float, val phase: Float, val r: Float)

private class DuneNightData(
    val stars: List<StarParticle>,
    val bright: List<BrightStar>,
    val moonPath: Path,
    val moonGlow: OriginGlow,
    val horizonBrush: Brush,
    val dunes: List<Pair<CachedLayer, Float>>,
    val sandMotes: List<SandMote>
)

private fun duneNightData(cache: ThemeArtCache): DuneNightData = cache.getOrBuild("dune_night") {
    val h = cache.h
    val tints = listOf(Color.White, Color(0xFFFFF1D6), Color(0xFFFFE4C4))
    val mr = cache.dp(18f)
    val specs = listOf(
        Triple(0.70f, Color(0xFF3A2A44), Color(0xFF2A1F35)),
        Triple(0.76f, Color(0xFF5A3B3E), Color(0xFF3B2630)),
        Triple(0.82f, Color(0xFF7A4E38), Color(0xFF4A2E26))
    )
    val dunes = specs.mapIndexed { i, (base, light, dark) ->
        buildRollingRidgeLayer(
            cache, base, cache.dp(14f - i * 2f), 1.2f + i * 0.5f, 0.6f + i * 1.9f,
            Brush.verticalGradient(listOf(light.copy(alpha = 0.78f), dark.copy(alpha = 0.92f)), startY = h * (base - 0.03f), endY = h + cache.overscan)
        ) to (0.48f + i * 0.28f)
    }
    val rnd = java.util.Random(73L)
    val motes = List(36) {
        val z = 0.45f + rnd.nextFloat() * 0.8f
        SandMote(rnd.nextFloat(), 0.66f + rnd.nextFloat() * 0.26f, z, 0.035f + 0.03f * z, rnd.nextFloat() * TAU, cache.dp(0.7f + rnd.nextFloat() * 1.1f))
    }
    DuneNightData(
        stars = buildStars(cache, 71L, 96, 0f, 0.68f, maxAlpha = 0.62f, tints = tints),
        bright = buildBrightStars(cache, 72L, 4, 0.05f, 0.5f, Color(0xFFFFF1D6)),
        moonPath = buildCrescentPath(mr, -0.45f, -0.2f),
        moonGlow = buildOriginGlow(mr * 3.6f, Color(0x2AFFE3A3)),
        horizonBrush = Brush.verticalGradient(listOf(Color.Transparent, Color(0x26F5B971)), startY = h * 0.52f, endY = h * 0.73f),
        dunes = dunes,
        sandMotes = motes
    )
}

private fun DrawScope.duneNight(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = duneNightData(cache)
    val w = cache.w
    val h = cache.h
    drawTwinklingStars(cache, d.stars, t, camX, camY, driftSpeedX = 0.0014f, panDp = 10f)
    drawBrightStars(cache, d.bright, t, camX, camY, Color(0xFFFFF1D6))
    drawShootingStar(cache, t, period = 7.8f, phaseOffset = 2.6f, startX = w * 0.75f, startY = h * 0.10f, dx = -w * 0.30f, dy = h * 0.14f, color = Color(0xFFFFE3A3))

    val mc = Offset(w * 0.20f, h * 0.15f) + parallaxOffset(cache, 0.26f, camX, camY)
    drawOriginGlow(mc, d.moonGlow, scaleFactor = 1f + 0.06f * sin(t * 0.85f))
    translate(mc.x, mc.y) { drawPath(d.moonPath, Color(0xFFFFE3A3).copy(alpha = 0.65f)) }

    drawRect(d.horizonBrush, topLeft = Offset(0f, h * 0.52f), size = Size(w, h * 0.21f), alpha = (0.85f + 0.15f * sin(t * 0.5f)).coerceIn(0f, 1f))

    for (i in d.dunes.indices) {
        val (layer, z) = d.dunes[i]
        val p = parallaxOffset(cache, z, camX, camY)
        translate(p.x, p.y) { drawPath(layer.path, layer.brush) }
    }

    // Wind-swept golden Sahara sand motes curving over dunes
    for (i in d.sandMotes.indices) {
        val m = d.sandMotes[i]
        val ux = wrap01(m.nx + t * m.speed)
        val x = ux * w + parallaxOffset(cache, m.z, camX, camY).x
        val y = m.ny * h - sin(ux * TAU * 1.4f + m.phase) * cache.dp(6f) + parallaxOffset(cache, m.z, camX, camY).y
        val fade = edgeFade(ux, 0.12f)
        drawCircle(Color(0xFFFFD89A).copy(alpha = 0.34f * fade), m.r, Offset(x, y))
    }
}

// ================================================== 7. NEON SKYLINE ==================================================

private class NeonBuilding(val x: Float, val w: Float, val top: Float, val hasAntenna: Boolean, val antennaPhase: Float, val winStartIdx: Int, val winCount: Int)
private class NeonWindow(val x: Float, val y: Float, val color: Color, val phase: Float, val speed: Float)

private class NeonSkylineData(
    val stars: List<StarParticle>,
    val horizonBrush: Brush,
    val sunGlow: OriginGlow,
    val sunBrush: Brush,
    val sunR: Float,
    val buildings: List<NeonBuilding>,
    val windows: List<NeonWindow>,
    val gridFloorBrush: Brush
)

private fun neonSkylineData(cache: ThemeArtCache): NeonSkylineData = cache.getOrBuild("neon_skyline") {
    val w = cache.w
    val h = cache.h
    val horizon = h * 0.80f
    val scY = horizon - cache.dp(18f)
    val sr = cache.dp(62f)
    val horizonBrush = Brush.verticalGradient(listOf(Color.Transparent, Color(0x36F472B6), Color(0x2A22D3EE)), startY = h * 0.54f, endY = horizon)
    val sunBrush = Brush.verticalGradient(listOf(Color(0xFFFDBA74), Color(0xFFF472B6)), startY = scY - sr, endY = scY + sr)

    val rnd = java.util.Random(82L)
    val lights = listOf(Color(0xFFFDE68A), Color(0xFF67E8F9), Color(0xFFF9A8D4))
    val buildings = ArrayList<NeonBuilding>()
    val windows = ArrayList<NeonWindow>()
    var bx = -cache.overscan
    while (bx < w + cache.overscan) {
        val bw = cache.dp(18f + rnd.nextFloat() * 26f)
        val top = horizon - cache.dp(16f + rnd.nextFloat() * 76f)
        val ant = rnd.nextFloat() < 0.25f
        val antPhase = rnd.nextFloat() * TAU
        val wStart = windows.size
        var wy = top + cache.dp(5f)
        while (wy < horizon - cache.dp(4f)) {
            var wx = bx + cache.dp(4f)
            while (wx < bx + bw - cache.dp(7f)) {
                if (rnd.nextFloat() < 0.24f) {
                    windows += NeonWindow(wx, wy, lights[rnd.nextInt(lights.size)], rnd.nextFloat() * TAU, 0.8f + rnd.nextFloat() * 1.9f)
                }
                wx += cache.dp(6f)
            }
            wy += cache.dp(8f)
        }
        buildings += NeonBuilding(bx, bw, top, ant, antPhase, wStart, windows.size - wStart)
        bx += bw
    }
    val gridFloorBrush = Brush.verticalGradient(listOf(Color(0xF50B0718), Color(0xFF130B2A)), startY = horizon, endY = h + cache.overscan)
    NeonSkylineData(buildStars(cache, 81L, 76, 0f, 0.58f, maxAlpha = 0.52f), horizonBrush, buildOriginGlow(sr * 2.3f, Color(0x2AFB923C)), sunBrush, sr, buildings, windows, gridFloorBrush)
}

private fun DrawScope.neonSkyline(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = neonSkylineData(cache)
    val w = cache.w
    val h = cache.h
    val horizonBase = h * 0.80f

    drawTwinklingStars(cache, d.stars, t, camX, camY, driftSpeedX = 0.0012f, panDp = 9f)
    drawShootingStar(cache, t, period = 6.2f, phaseOffset = 1.8f, startX = w * 0.16f, startY = h * 0.14f, dx = w * 0.42f, dy = h * 0.12f, color = Color(0xFF22D3EE))

    drawRect(d.horizonBrush, topLeft = Offset(0f, h * 0.54f), size = Size(w, horizonBase - h * 0.54f), alpha = (0.86f + 0.14f * sin(t * 0.9f)).coerceIn(0f, 1f))

    // Pulsing synthwave sun with animated rising CRT stripes
    val sunShift = parallaxOffset(cache, 0.30f, camX, camY)
    val sc = Offset(w * 0.5f, horizonBase - cache.dp(18f)) + sunShift
    val sr = d.sunR
    drawOriginGlow(sc, d.sunGlow, scaleFactor = 1f + 0.07f * sin(t * 1.2f))
    drawCircle(d.sunBrush, sr, sc, alpha = 0.46f)
    val stripeScroll = wrap01(t * 0.25f)
    var bandIdx = 0
    while (bandIdx < 8) {
        val u = wrap01((bandIdx / 8f) - stripeScroll)
        val sy = sc.y + sr * (0.04f + 0.96f * u)
        val gap = cache.dp(1.5f + u * 5.2f)
        if (sy < horizonBase) {
            drawRect(Color(0xFF0F0B1E), topLeft = Offset(sc.x - sr, sy), size = Size(sr * 2f, gap))
        }
        bandIdx++
    }

    // Parallax city skyline + twinkling apartment neon windows + blinking rooftop beacons
    val cityP = parallaxOffset(cache, 0.68f, camX, camY)
    val buildingCol = Color(0xF707050F)
    val winW = cache.dp(2.5f)
    val winH = cache.dp(3.5f)
    val gapPx = cache.dp(2f)
    val antLen = cache.dp(14f)
    val antStroke = cache.dp(1.4f)
    val beaconR = cache.dp(1.7f)
    for (i in d.buildings.indices) {
        val b = d.buildings[i]
        val bx = b.x + cityP.x
        val by = b.top + cityP.y
        drawRect(buildingCol, topLeft = Offset(bx, by), size = Size((b.w - gapPx).coerceAtLeast(2f), horizonBase - by + cache.dp(4f)))
        if (b.hasAntenna) {
            val ax = bx + b.w * 0.5f
            drawLine(buildingCol, Offset(ax, by), Offset(ax, by - antLen), strokeWidth = antStroke)
            val blink = 0.35f + 0.65f * ((0.5f + 0.5f * sin(t * 2.8f + b.antennaPhase)).let { it * it })
            drawCircle(Color(0xFFF43F5E).copy(alpha = blink), beaconR, Offset(ax, by - antLen))
        }
    }
    for (i in d.windows.indices) {
        val win = d.windows[i]
        val blink = 0.55f + 0.45f * sin(t * win.speed + win.phase)
        drawRect(win.color.copy(alpha = 0.52f * blink), topLeft = Offset(win.x + cityP.x, win.y + cityP.y), size = Size(winW, winH))
    }

    // True 3D perspective synthwave grid rushing toward viewer below the skyline
    val gridTop = (horizonBase + cityP.y * 0.8f).coerceAtMost(h - cache.dp(24f))
    val gridH = (h + cache.overscan - gridTop).coerceAtLeast(1f)
    drawRect(d.gridFloorBrush, topLeft = Offset(-cache.overscan, gridTop), size = Size(w + cache.overscan * 2f, gridH))
    val vpX = w * 0.5f - camX * cache.dp(26f)
    val railStroke = cache.dp(1.0f)
    drawLine(Color(0xFFF472B6).copy(alpha = 0.55f), Offset(-cache.overscan, gridTop), Offset(w + cache.overscan, gridTop), strokeWidth = cache.dp(1.3f))
    for (k in -8..8) {
        val bottomX = vpX + k * (w * 0.14f)
        drawLine(Color(0xFF22D3EE).copy(alpha = 0.24f), Offset(vpX, gridTop), Offset(bottomX, h + cache.overscan), strokeWidth = railStroke)
    }
    val rowCount = 9
    val scroll = wrap01(t * 0.38f)
    for (r in 0 until rowCount) {
        val frac = wrap01((r.toFloat() / rowCount) + scroll)
        val perspY = gridTop + (h - gridTop) * frac * frac
        val lineAlpha = (0.14f + 0.36f * frac).coerceIn(0f, 0.52f)
        drawLine(Color(0xFFF472B6).copy(alpha = lineAlpha), Offset(-cache.overscan, perspY), Offset(w + cache.overscan, perspY), strokeWidth = cache.dp(0.8f + 0.8f * frac))
    }
}

// ================================================== 8. DEEP SEA ==================================================

private class SeaRay(val xFrac: Float, val topW: Float, val lenFrac: Float, val baseLean: Float, val phase: Float, val brush: Brush)
private class SeaBubble(val nx: Float, val ny: Float, val z: Float, val r: Float, val riseSpeed: Float, val wobbleAmp: Float, val phase: Float, val baseAlpha: Float)
private class SeaKelp(val x0: Float, val h: Float, val sway: Float, val width: Float, val color: Color, val phase: Float, val z: Float)
private class SeaSwimmer(val ny: Float, val z: Float, val speed: Float, val sizePx: Float, val phase: Float)

private class DeepSeaData(
    val topGlowBrush: Brush,
    val floorBrush: Brush,
    val rays: List<SeaRay>,
    val bubbles: List<SeaBubble>,
    val kelp: List<SeaKelp>,
    val swimmers: List<SeaSwimmer>
)

private fun deepSeaData(cache: ThemeArtCache): DeepSeaData = cache.getOrBuild("deep_sea") {
    val w = cache.w
    val h = cache.h
    val rnd = java.util.Random(91L)
    val rays = List(6) {
        val lenFrac = 0.45f + rnd.nextFloat() * 0.32f
        SeaRay(
            xFrac = 0.05f + rnd.nextFloat() * 0.9f,
            topW = cache.dp(10f + rnd.nextFloat() * 20f),
            lenFrac = lenFrac,
            baseLean = (rnd.nextFloat() - 0.3f) * w * 0.25f,
            phase = rnd.nextFloat() * TAU,
            brush = Brush.verticalGradient(listOf(Color(0x24CFFAFE), Color.Transparent), startY = 0f, endY = h * lenFrac)
        )
    }
    val bubbles = List(40) {
        val z = 0.25f + rnd.nextFloat() * 1.05f
        SeaBubble(
            nx = rnd.nextFloat(),
            ny = rnd.nextFloat(),
            z = z,
            r = cache.dp((1.4f + rnd.nextFloat() * rnd.nextFloat() * 4.8f) * (0.65f + 0.45f * z)),
            riseSpeed = 0.025f + 0.032f * z,
            wobbleAmp = cache.dp(4f + rnd.nextFloat() * 8f),
            phase = rnd.nextFloat() * TAU,
            baseAlpha = 0.16f + rnd.nextFloat() * 0.22f
        )
    }
    val kelpColors = listOf(Color(0xFF14532D), Color(0xFF166534), Color(0xFF0F766E))
    val kelp = ArrayList<SeaKelp>()
    for (side in listOf(0f, 1f)) {
        repeat(5) {
            val x0 = if (side == 0f) cache.dp(6f + rnd.nextFloat() * 70f) else w - cache.dp(6f + rnd.nextFloat() * 70f)
            kelp += SeaKelp(
                x0 = x0,
                h = h * (0.18f + rnd.nextFloat() * 0.22f),
                sway = cache.dp(8f + rnd.nextFloat() * 11f),
                width = cache.dp(3f + rnd.nextFloat() * 3f),
                color = kelpColors[rnd.nextInt(kelpColors.size)].copy(alpha = 0.62f),
                phase = side * 2f + rnd.nextFloat() * TAU,
                z = 0.65f + rnd.nextFloat() * 0.5f
            )
        }
    }
    val swimmers = List(3) { idx ->
        SeaSwimmer(
            ny = 0.24f + idx * 0.14f,
            z = 0.25f + idx * 0.1f,
            speed = 0.022f + idx * 0.008f,
            sizePx = cache.dp(12f + idx * 4f),
            phase = idx * 2.1f
        )
    }
    DeepSeaData(
        topGlowBrush = Brush.verticalGradient(listOf(Color(0x322DD4BF), Color.Transparent), endY = h * 0.5f),
        floorBrush = Brush.verticalGradient(listOf(Color.Transparent, Color(0x46103A3A)), startY = h * 0.87f, endY = h + cache.overscan),
        rays = rays,
        bubbles = bubbles,
        kelp = kelp,
        swimmers = swimmers
    )
}

private fun DrawScope.deepSea(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = deepSeaData(cache)
    val w = cache.w
    val h = cache.h
    drawRect(d.topGlowBrush, size = Size(w, h * 0.52f))

    // Volumetric underwater caustic light rays swaying slowly
    val rayParallax = parallaxOffset(cache, 0.30f, camX, camY)
    for (i in d.rays.indices) {
        val r = d.rays[i]
        val rx = r.xFrac * w + sin(t * 0.35f + r.phase) * cache.dp(12f) + rayParallax.x
        val len = h * r.lenFrac
        val lean = r.baseLean + sin(t * 0.42f + r.phase) * cache.dp(18f)
        val rayAlpha = (0.72f + 0.28f * sin(t * 0.65f + r.phase)).coerceIn(0f, 1f)
        val p = cache.workPath
        p.rewind()
        p.moveTo(rx - r.topW * 0.5f, 0f)
        p.lineTo(rx + r.topW * 0.5f, 0f)
        p.lineTo(rx + lean + r.topW * 2.2f, len)
        p.lineTo(rx + lean - r.topW * 0.6f, len)
        p.close()
        drawPath(p, r.brush, alpha = rayAlpha)
    }

    // Distant swimming deep-sea rays gliding across the depth
    for (i in d.swimmers.indices) {
        val sw = d.swimmers[i]
        val dir = if (i % 2 == 0) 1f else -1f
        val ux = wrap01(if (dir > 0f) 0.1f + i * 0.3f + t * sw.speed else 0.9f - i * 0.25f - t * sw.speed)
        val px = ux * (w + cache.dp(80f)) - cache.dp(40f) + parallaxOffset(cache, sw.z, camX, camY).x
        val py = sw.ny * h + sin(t * 1.4f + sw.phase) * cache.dp(5f) + parallaxOffset(cache, sw.z, camX, camY).y
        val flap = sin(t * 3.0f + sw.phase) * sw.sizePx * 0.22f
        val fish = cache.workPath
        fish.rewind()
        fish.moveTo(px - sw.sizePx * dir, py + flap * 0.3f)
        fish.quadraticTo(px, py - sw.sizePx * 0.36f - flap, px + sw.sizePx * 0.9f * dir, py)
        fish.quadraticTo(px, py + sw.sizePx * 0.36f - flap, px - sw.sizePx * dir, py + flap * 0.3f)
        fish.close()
        drawPath(fish, Color(0x2667E8F9))
    }

    // 3D rising bubbles with spiral wobble and specular highlights
    val bubbleStroke = Stroke(width = cache.dp(1.0f))
    for (i in d.bubbles.indices) {
        val b = d.bubbles[i]
        val uY = wrap01(b.ny - t * b.riseSpeed)
        val fade = edgeFade(uY, 0.08f)
        val p = parallaxOffset(cache, b.z, camX, camY)
        val bx = b.nx * w + sin(t * 1.9f + b.phase) * b.wobbleAmp + p.x
        val by = uY * h + p.y
        val center = Offset(bx, by)
        val a = b.baseAlpha * fade
        drawCircle(Color(0xFFCFFAFE).copy(alpha = a), b.r, center, style = bubbleStroke)
        drawCircle(Color.White.copy(alpha = a * 1.1f), b.r * 0.28f, center + Offset(-b.r * 0.35f, -b.r * 0.35f))
    }

    drawRect(d.floorBrush, topLeft = Offset(0f, h * 0.87f), size = Size(w, h * 0.13f + cache.overscan))

    // Swaying multi-depth kelp on both corners
    for (i in d.kelp.indices) {
        val k = d.kelp[i]
        val p = parallaxOffset(cache, k.z, camX, camY)
        val strand = cache.workPath
        strand.rewind()
        val baseY = h + cache.dp(14f) + p.y
        val baseX = k.x0 + p.x
        strand.moveTo(baseX, baseY)
        var frac = 0f
        while (frac <= 1.001f) {
            val bend = sin(frac * 3f * PI.toFloat() - t * 1.45f + k.phase) * k.sway * (0.25f + 0.9f * frac)
            strand.lineTo(baseX + bend, baseY - k.h * frac)
            frac += 0.08f
        }
        drawPath(strand, k.color, style = Stroke(width = k.width, cap = StrokeCap.Round))
    }
}

// ================================================== 9. EMBER PEAKS ==================================================

private class EmberSpark(val nx: Float, val ny: Float, val z: Float, val speed: Float, val swirlAmp: Float, val phase: Float, val r: Float, val color: Color, val glow: OriginGlow)

private class EmberPeaksData(
    val smokeGlow: OriginGlow,
    val stars: List<StarParticle>,
    val magmaGlow1: OriginGlow,
    val magmaGlow2: OriginGlow,
    val backRidge: CachedLayer,
    val frontRidge: CachedLayer,
    val lavaPoints: List<Offset>,
    val embers: List<EmberSpark>
)

private fun emberPeaksData(cache: ThemeArtCache): EmberPeaksData = cache.getOrBuild("ember_peaks") {
    val w = cache.w
    val h = cache.h
    val (backRidge, _) = buildJaggedRidgeLayer(
        cache, 102L, 0.80f, 40f, 110f, 70f, 130f,
        Brush.verticalGradient(listOf(Color(0xE81A0F0C), Color(0xF50A0605)), startY = h * 0.62f, endY = h + cache.overscan)
    )
    val (frontRidge, frontPeaks) = buildJaggedRidgeLayer(
        cache, 103L, 0.88f, 18f, 60f, 50f, 100f,
        Brush.verticalGradient(listOf(Color(0xF50D0806), Color(0xFF070403)), startY = h * 0.78f, endY = h + cache.overscan)
    )
    val lavaPoints = ArrayList<Offset>()
    frontPeaks.minByOrNull { it.y }?.let { peak ->
        var ly = peak.y + cache.dp(2f)
        var lx = peak.x
        val rndLava = java.util.Random(104L)
        lavaPoints += Offset(lx, ly)
        while (ly < h + cache.dp(16f)) {
            ly += cache.dp(10f)
            lx += cache.dp((rndLava.nextFloat() - 0.4f) * 8f)
            lavaPoints += Offset(lx, ly)
        }
    }
    val rnd = java.util.Random(105L)
    val colors = listOf(Color(0xFFFB923C), Color(0xFFFDBA74), Color(0xFFF43F5E))
    val embers = List(54) {
        val z = 0.28f + rnd.nextFloat() * 1.05f
        val c = colors[rnd.nextInt(colors.size)]
        EmberSpark(
            nx = rnd.nextFloat(),
            ny = 1f - rnd.nextFloat() * rnd.nextFloat() * 0.88f,
            z = z,
            speed = 0.045f + 0.055f * z,
            swirlAmp = cache.dp(6f + rnd.nextFloat() * 12f),
            phase = rnd.nextFloat() * TAU,
            r = cache.dp((0.75f + rnd.nextFloat() * 0.85f) * (0.65f + 0.4f * z)),
            color = c,
            glow = buildOriginGlow(cache.dp(4.5f * (0.7f + 0.45f * z)), c.copy(alpha = 0.45f))
        )
    }
    EmberPeaksData(
        smokeGlow = buildOriginGlow(w * 0.75f, Color(0x1E57534E)),
        stars = buildStars(cache, 101L, 38, 0f, 0.45f, maxAlpha = 0.4f, tints = listOf(Color(0xFFFFE4C4), Color.White)),
        magmaGlow1 = buildOriginGlow(w * 0.98f, Color(0x46F97316)),
        magmaGlow2 = buildOriginGlow(w * 0.50f, Color(0x3AF43F5E)),
        backRidge = backRidge,
        frontRidge = frontRidge,
        lavaPoints = lavaPoints,
        embers = embers
    )
}

private fun DrawScope.emberPeaks(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = emberPeaksData(cache)
    val w = cache.w
    val h = cache.h
    drawOriginGlow(Offset(w * (0.30f + 0.06f * sin(t * 0.25f)), 0f) + parallaxOffset(cache, 0.22f, camX, camY), d.smokeGlow)
    drawTwinklingStars(cache, d.stars, t, camX, camY, driftSpeedX = 0.0008f, panDp = 8f)

    // Breathing volcanic horizon magma illumination
    val magmaPulse = 1f + 0.09f * sin(t * 1.45f) + 0.04f * cos(t * 2.9f)
    drawOriginGlow(Offset(w * 0.5f, h * 0.86f) + parallaxOffset(cache, 0.42f, camX, camY), d.magmaGlow1, scaleFactor = magmaPulse)
    drawOriginGlow(Offset(w * 0.62f, h * 0.80f) + parallaxOffset(cache, 0.48f, camX, camY), d.magmaGlow2, scaleFactor = 1f + 0.12f * cos(t * 1.8f))

    val pBack = parallaxOffset(cache, 0.58f, camX, camY)
    translate(pBack.x, pBack.y) { drawPath(d.backRidge.path, d.backRidge.brush) }

    val pFront = parallaxOffset(cache, 0.90f, camX, camY)
    translate(pFront.x, pFront.y) {
        drawPath(d.frontRidge.path, d.frontRidge.brush)
        if (d.lavaPoints.size >= 2) {
            val lava = cache.workPath
            lava.rewind()
            lava.moveTo(d.lavaPoints[0].x, d.lavaPoints[0].y)
            for (k in 1 until d.lavaPoints.size) {
                lava.lineTo(d.lavaPoints[k].x, d.lavaPoints[k].y)
            }
            drawPath(lava, Color(0xFFFB923C).copy(alpha = 0.22f + 0.08f * sin(t * 2.4f)), style = Stroke(width = cache.dp(6f), cap = StrokeCap.Round))
            drawPath(lava, Color(0xFFFDBA74).copy(alpha = 0.55f + 0.18f * cos(t * 3.1f)), style = Stroke(width = cache.dp(1.9f), cap = StrokeCap.Round))
            // Bright magma pulses rolling down the peak
            val pulseIdx = ((wrap01(t * 0.45f)) * (d.lavaPoints.size - 1)).toInt().coerceIn(0, d.lavaPoints.size - 1)
            drawCircle(Color(0xFFFEF08A).copy(alpha = 0.8f), cache.dp(2.6f), d.lavaPoints[pulseIdx])
        }
    }

    // 3D rising spiraling volcanic embers
    for (i in d.embers.indices) {
        val e = d.embers[i]
        val uY = wrap01(e.ny - t * e.speed)
        val life = smoothstep(0.05f, 0.25f, 1f - uY) * smoothstep(0f, 0.22f, uY)
        val p = parallaxOffset(cache, e.z, camX, camY)
        val ex = e.nx * w + sin(t * 2.1f + e.phase + uY * 6f) * e.swirlAmp + p.x
        val ey = uY * h + p.y
        val pos = Offset(ex, ey)
        val flicker = 0.65f + 0.35f * sin(t * 4.5f + e.phase)
        drawOriginGlow(pos, e.glow, scaleFactor = 0.7f + 0.5f * flicker)
        drawCircle(e.color.copy(alpha = (0.35f + 0.55f * flicker) * life), e.r, pos)
    }
}

// ================================================== 10. WINTER NIGHT ==================================================

private class WinterPine(val x: Float, val footY: Float, val h: Float, val z: Float, val phase: Float)
private class SnowFlake(val nx: Float, val ny: Float, val z: Float, val fallSpeed: Float, val swayAmp: Float, val r: Float, val baseAlpha: Float, val phase: Float)

private class WinterNightData(
    val moonGlow: OriginGlow,
    val stars: List<StarParticle>,
    val backHill: CachedLayer,
    val frontHill: CachedLayer,
    val pines: List<WinterPine>,
    val windowGlow: OriginGlow,
    val flakes: List<SnowFlake>
)

private fun winterNightData(cache: ThemeArtCache): WinterNightData = cache.getOrBuild("winter_night") {
    val w = cache.w
    val h = cache.h
    val rnd = java.util.Random(112L)
    val pines = List(7) { i ->
        val left = i % 2 == 0
        val x = if (left) cache.dp(8f + rnd.nextFloat() * 110f) else w - cache.dp(8f + rnd.nextFloat() * 110f)
        val footY = h * (0.78f + rnd.nextFloat() * 0.05f)
        WinterPine(x, footY, cache.dp(36f + rnd.nextFloat() * 34f), 0.62f + (i % 3) * 0.18f, rnd.nextFloat() * TAU)
    }
    val flakes = List(120) {
        val z = 0.22f + rnd.nextFloat() * 1.18f
        SnowFlake(
            nx = rnd.nextFloat(),
            ny = rnd.nextFloat(),
            z = z,
            fallSpeed = 0.032f + 0.048f * z,
            swayAmp = cache.dp(4f + rnd.nextFloat() * 9f),
            r = cache.dp((0.65f + rnd.nextFloat() * rnd.nextFloat() * 1.9f) * (0.65f + 0.45f * z)),
            baseAlpha = 0.14f + rnd.nextFloat() * 0.36f,
            phase = rnd.nextFloat() * TAU
        )
    }
    WinterNightData(
        moonGlow = buildOriginGlow(cache.dp(84f), Color(0x26E0F2FE)),
        stars = buildStars(cache, 111L, 52, 0f, 0.5f, maxAlpha = 0.42f),
        backHill = buildRollingRidgeLayer(cache, 0.73f, cache.dp(20f), 0.9f, 2.6f, Brush.verticalGradient(listOf(Color(0x32E0ECFA), Color(0x1AE0ECFA)), startY = h * 0.69f, endY = h + cache.overscan)),
        frontHill = buildRollingRidgeLayer(cache, 0.80f, cache.dp(14f), 1.3f, 0.7f, Brush.verticalGradient(listOf(Color(0x4AE8F0FA), Color(0x2EE8F0FA)), startY = h * 0.76f, endY = h + cache.overscan)),
        pines = pines,
        windowGlow = buildOriginGlow(cache.dp(20f), Color(0x5FFBBF24)),
        flakes = flakes
    )
}

private fun DrawScope.winterNight(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = winterNightData(cache)
    val w = cache.w
    val h = cache.h
    drawTwinklingStars(cache, d.stars, t, camX, camY, driftSpeedX = 0.001f, panDp = 8f)

    val mc = Offset(w * 0.22f, h * 0.15f) + parallaxOffset(cache, 0.25f, camX, camY)
    drawOriginGlow(mc, d.moonGlow, scaleFactor = 1f + 0.06f * sin(t * 0.8f))
    drawCircle(Color(0xFFF1F5F9).copy(alpha = 0.58f), cache.dp(16f), mc)

    val pBack = parallaxOffset(cache, 0.48f, camX, camY)
    translate(pBack.x, pBack.y) { drawPath(d.backHill.path, d.backHill.brush) }
    val pFront = parallaxOffset(cache, 0.78f, camX, camY)
    translate(pFront.x, pFront.y) { drawPath(d.frontHill.path, d.frontHill.brush) }

    val pineCol = Color(0xE606101C)
    val snowCap = Color(0xB3F1F5F9)
    for (i in d.pines.indices) {
        val pine = d.pines[i]
        val p = parallaxOffset(cache, pine.z, camX, camY)
        val sway = sin(t * 1.15f + pine.phase) * cache.dp(2.6f)
        drawSwayingPine(cache, Offset(pine.x + p.x, pine.footY + p.y), pine.h, pineCol, snowCap, sway)
    }

    // Cozy alpine cabin with hearth flicker + curling chimney smoke
    val cp = parallaxOffset(cache, 0.80f, camX, camY)
    val cx = w * 0.66f + cp.x
    val cy = h * 0.79f + cp.y
    val cw = cache.dp(30f)
    val ch = cache.dp(20f)
    // Chimney + rising smoke puffs
    val chimX = cx - cw * 0.30f
    val chimTopY = cy - ch - cache.dp(13f)
    drawRect(Color(0xF00A1220), topLeft = Offset(chimX - cache.dp(2.2f), chimTopY), size = Size(cache.dp(4.4f), cache.dp(8f)))
    for (sIdx in 0 until 7) {
        val u = wrap01(sIdx / 7f + t * 0.24f)
        val sx = chimX + u * cache.dp(20f) + sin(u * 5f + t) * cache.dp(3f)
        val sy = chimTopY - u * cache.dp(34f)
        val sr = cache.dp(2.4f + u * 5.2f)
        drawCircle(Color(0xFFE2E8F0).copy(alpha = 0.20f * edgeFade(u, 0.18f)), sr, Offset(sx, sy))
    }
    drawRect(Color(0xF00A1220), topLeft = Offset(cx - cw * 0.5f, cy - ch), size = Size(cw, ch))
    val roof = cache.workPath
    roof.rewind()
    roof.moveTo(cx - cw * 0.62f, cy - ch)
    roof.lineTo(cx, cy - ch - cache.dp(15f))
    roof.lineTo(cx + cw * 0.62f, cy - ch)
    roof.close()
    drawPath(roof, Color(0xD9E8F0FA))
    val hearth = 0.82f + 0.14f * sin(t * 7.2f) + 0.06f * cos(t * 13.4f)
    val winPos = Offset(cx + cw * 0.18f, cy - ch * 0.5f)
    drawOriginGlow(winPos, d.windowGlow, scaleFactor = hearth)
    drawRect(Color(0xFFFCD34D).copy(alpha = (0.85f * hearth).coerceIn(0f, 1f)), topLeft = Offset(cx + cw * 0.08f, cy - ch * 0.68f), size = Size(cache.dp(7f), cache.dp(6f)))

    // 3D depth falling snow
    for (i in d.flakes.indices) {
        val f = d.flakes[i]
        val uY = wrap01(f.ny + t * f.fallSpeed)
        val uX = wrap01(f.nx + (sin(t * 0.9f + f.phase) * f.swayAmp) / w + t * 0.008f * f.z)
        val p = parallaxOffset(cache, f.z, camX, camY)
        val alpha = f.baseAlpha * edgeFade(uY, 0.06f)
        drawCircle(Color.White.copy(alpha = alpha), f.r, Offset(uX * w + p.x, uY * h + p.y))
    }
}

// ================================================== 11. TWILIGHT PEAKS ==================================================

private class TwilightPeaksData(
    val stars: List<StarParticle>,
    val venusGlow: OriginGlow,
    val twilightBrush: Brush,
    val mistBrush1: Brush,
    val mistBrush2: Brush,
    val ridges: List<Pair<CachedLayer, Float>>
)

private fun twilightPeaksData(cache: ThemeArtCache): TwilightPeaksData = cache.getOrBuild("twilight_peaks") {
    val w = cache.w
    val h = cache.h
    val ridges = listOf(
        buildJaggedRidgeLayer(cache, 122L, 0.76f, 50f, 120f, 80f, 150f, Brush.verticalGradient(listOf(Color(0xB33B2F63), Color(0xCC2A2150)), startY = h * 0.60f, endY = h + cache.overscan)).first to 0.45f,
        buildJaggedRidgeLayer(cache, 123L, 0.84f, 30f, 80f, 60f, 120f, Brush.verticalGradient(listOf(Color(0xE02A2150), Color(0xEB1E183D)), startY = h * 0.70f, endY = h + cache.overscan)).first to 0.72f,
        buildJaggedRidgeLayer(cache, 124L, 0.91f, 16f, 46f, 40f, 90f, Brush.verticalGradient(listOf(Color(0xF219142F), Color(0xFF120F24)), startY = h * 0.82f, endY = h + cache.overscan)).first to 1.05f
    )
    val mist1 = Brush.verticalGradient(listOf(Color.Transparent, Color(0x20F9A8D4), Color.Transparent), startY = h * 0.68f, endY = h * 0.82f)
    val mist2 = Brush.verticalGradient(listOf(Color.Transparent, Color(0x1AC4B5FD), Color.Transparent), startY = h * 0.76f, endY = h * 0.90f)
    TwilightPeaksData(
        stars = buildStars(cache, 121L, 64, 0f, 0.50f, maxAlpha = 0.52f),
        venusGlow = buildOriginGlow(cache.dp(15f), Color(0x5FFFD1D6)),
        twilightBrush = Brush.verticalGradient(0f to Color.Transparent, 0.55f to Color(0x28F9A8D4), 1f to Color(0x3CFDBA74), startY = h * 0.45f, endY = h * 0.80f),
        mistBrush1 = mist1,
        mistBrush2 = mist2,
        ridges = ridges
    )
}

private fun DrawScope.twilightPeaks(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = twilightPeaksData(cache)
    val w = cache.w
    val h = cache.h
    drawTwinklingStars(cache, d.stars, t, camX, camY, driftSpeedX = 0.001f, panDp = 9f)

    val venus = Offset(w * 0.14f, h * 0.64f) + parallaxOffset(cache, 0.25f, camX, camY)
    val vp = 0.88f + 0.16f * sin(t * 2.0f)
    drawOriginGlow(venus, d.venusGlow, scaleFactor = vp)
    drawCircle(Color.White.copy(alpha = 0.88f), cache.dp(2f), venus)

    drawRect(d.twilightBrush, topLeft = Offset(0f, h * 0.45f), size = Size(w, h * 0.35f), alpha = (0.88f + 0.12f * sin(t * 0.55f)).coerceIn(0f, 1f))

    // Ridge 0 + drifting valley mist 1 + Ridge 1 + mist 2 + Ridge 2
    val p0 = parallaxOffset(cache, d.ridges[0].second, camX, camY)
    translate(p0.x, p0.y) { drawPath(d.ridges[0].first.path, d.ridges[0].first.brush) }

    val m1x = sin(t * 0.22f) * cache.dp(22f)
    drawRect(d.mistBrush1, topLeft = Offset(-cache.overscan + m1x, h * 0.68f), size = Size(w + cache.overscan * 2f, h * 0.14f))

    val p1 = parallaxOffset(cache, d.ridges[1].second, camX, camY)
    translate(p1.x, p1.y) { drawPath(d.ridges[1].first.path, d.ridges[1].first.brush) }

    val m2x = cos(t * 0.19f) * cache.dp(26f)
    drawRect(d.mistBrush2, topLeft = Offset(-cache.overscan + m2x, h * 0.76f), size = Size(w + cache.overscan * 2f, h * 0.14f))

    val p2 = parallaxOffset(cache, d.ridges[2].second, camX, camY)
    translate(p2.x, p2.y) { drawPath(d.ridges[2].first.path, d.ridges[2].first.brush) }
}
