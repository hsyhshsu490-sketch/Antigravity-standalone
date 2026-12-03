package ai.antigem.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// ================================================== 12. MOUNTAIN MIST ==================================================

private class MountainMistData(
    val sunGlow: OriginGlow,
    val ridges: List<Pair<CachedLayer, Float>>,
    val mistBrushes: List<Brush>
)

private fun mountainMistData(cache: ThemeArtCache): MountainMistData = cache.getOrBuild("mountain_mist") {
    val h = cache.h
    val ridges = listOf(
        buildJaggedRidgeLayer(cache, 21L, 0.64f, 18f, 56f, 50f, 120f, Brush.verticalGradient(listOf(Color(0x3E9FB3C8), Color(0x307F97B0)), startY = h * 0.50f, endY = h + cache.overscan)).first to 0.45f,
        buildJaggedRidgeLayer(cache, 22L, 0.72f, 18f, 52f, 50f, 120f, Brush.verticalGradient(listOf(Color(0x477F97B0), Color(0x385E7A96)), startY = h * 0.60f, endY = h + cache.overscan)).first to 0.72f,
        buildJaggedRidgeLayer(cache, 23L, 0.80f, 16f, 46f, 50f, 115f, Brush.verticalGradient(listOf(Color(0x525E7A96), Color(0x424B6580)), startY = h * 0.70f, endY = h + cache.overscan)).first to 1.02f
    )
    val mists = listOf(0.64f, 0.72f, 0.80f).map { top ->
        val base = h * top
        Brush.verticalGradient(
            listOf(Color.Transparent, Color(0x3FF4F7FA), Color.Transparent),
            startY = base - cache.dp(40f),
            endY = base + cache.dp(32f)
        )
    }
    MountainMistData(buildOriginGlow(cache.dp(96f), Color(0x48FFD89A)), ridges, mists)
}

internal fun DrawScope.mountainMist(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = mountainMistData(cache)
    val w = cache.w
    val h = cache.h
    val sun = Offset(w * 0.76f, h * 0.22f) + parallaxOffset(cache, 0.22f, camX, camY)
    drawOriginGlow(sun, d.sunGlow, scaleFactor = 1f + 0.08f * sin(t * 0.7f))
    drawCircle(Color(0xFFFFE2B0).copy(alpha = 0.48f), cache.dp(26f), sun)

    // Slow pastel mountain clouds
    val c1x = wrap01(0.28f + t * 0.009f) * (w + cache.dp(150f)) - cache.dp(75f)
    val c2x = wrap01(0.58f + t * 0.006f) * (w + cache.dp(130f)) - cache.dp(65f)
    drawSoftCloud(Offset(c1x, h * 0.19f) + parallaxOffset(cache, 0.32f, camX, camY), cache.dp(95f), 0.36f)
    drawSoftCloud(Offset(c2x, h * 0.27f) + parallaxOffset(cache, 0.42f, camX, camY), cache.dp(74f), 0.28f)

    val bases = floatArrayOf(0.64f, 0.72f, 0.80f)
    for (i in 0 until 3) {
        val (layer, z) = d.ridges[i]
        val p = parallaxOffset(cache, z, camX, camY)
        translate(p.x, p.y) { drawPath(layer.path, layer.brush) }
        val mistShiftX = sin(t * (0.24f + i * 0.08f) + i * 1.9f) * cache.dp(22f)
        val baseY = h * bases[i] + p.y
        drawRect(
            d.mistBrushes[i],
            topLeft = Offset(-cache.overscan + mistShiftX, baseY - cache.dp(40f)),
            size = Size(w + cache.overscan * 2f, cache.dp(72f)),
            alpha = (0.84f + 0.16f * cos(t * 0.45f + i)).coerceIn(0f, 1f)
        )
    }
}

// ================================================== 13. SUNNY SKY ==================================================

private class SunnySkyData(
    val topBrush: Brush,
    val bottomBrush: Brush,
    val sunGlow: OriginGlow,
    val rayBrush: Brush
)

private fun sunnySkyData(cache: ThemeArtCache): SunnySkyData = cache.getOrBuild("sunny_sky") {
    val h = cache.h
    SunnySkyData(
        topBrush = Brush.verticalGradient(listOf(Color(0x99CFE6FA), Color.Transparent), endY = h * 0.46f),
        bottomBrush = Brush.verticalGradient(listOf(Color.Transparent, Color(0x66DCEBFA)), startY = h * 0.68f, endY = h + cache.overscan),
        sunGlow = buildOriginGlow(cache.dp(115f), Color(0x5CFFEA9A)),
        rayBrush = Brush.linearGradient(listOf(Color(0x20FFF0B8), Color.Transparent), Offset.Zero, Offset(0f, cache.dp(135f)))
    )
}

internal fun DrawScope.sunnySky(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = sunnySkyData(cache)
    val w = cache.w
    val h = cache.h
    drawRect(d.topBrush, size = Size(w, h * 0.48f))

    val sun = Offset(w * 0.80f, h * 0.19f) + parallaxOffset(cache, 0.22f, camX, camY)
    drawOriginGlow(sun, d.sunGlow, scaleFactor = 1f + 0.08f * sin(t * 0.75f))
    // Gently rotating translucent sunbeams
    val rayHalf = cache.dp(10f)
    val rayLen = cache.dp(130f)
    translate(sun.x, sun.y) {
        for (rIdx in 0 until 6) {
            val angle = rIdx * 60f + t * 2.8f
            rotate(angle, Offset.Zero) {
                val p = cache.workPath
                p.rewind()
                p.moveTo(-rayHalf * 0.3f, 0f)
                p.lineTo(rayHalf * 0.3f, 0f)
                p.lineTo(rayHalf * 1.9f, rayLen)
                p.lineTo(-rayHalf * 1.9f, rayLen)
                p.close()
                drawPath(p, d.rayBrush)
            }
        }
    }
    drawCircle(Color(0xFFFFE8B5).copy(alpha = 0.88f), cache.dp(24f), sun)

    // Drifting 3D depth-layered fluffy clouds wrapping smoothly across screen
    val specs = listOf(
        // baseX, baseYFrac, widthDp, alpha, speed, z
        floatArrayOf(0.28f, 0.18f, 130f, 0.95f, 0.011f, 0.45f),
        floatArrayOf(0.66f, 0.27f, 96f, 0.85f, 0.008f, 0.36f),
        floatArrayOf(0.12f, 0.34f, 70f, 0.70f, 0.006f, 0.28f),
        floatArrayOf(0.80f, 0.74f, 120f, 0.90f, 0.014f, 0.68f),
        floatArrayOf(0.25f, 0.80f, 150f, 0.95f, 0.018f, 0.90f)
    )
    for (s in specs) {
        val cw = cache.dp(s[2])
        val span = w + cw * 1.4f
        val x = wrap01(s[0] + t * s[4]) * span - cw * 0.7f
        val bob = cache.dp(2.5f) * sin(t * 0.55f + s[0] * 6f)
        val p = parallaxOffset(cache, s[5], camX, camY)
        drawSoftCloud(Offset(x + p.x, h * s[1] + bob + p.y), cw, s[3])
    }

    // Distant soaring swallows crossing upper sky
    val birdStroke = cache.dp(1.25f)
    for (b in 0 until 3) {
        val ux = wrap01(0.15f + b * 0.22f + t * 0.022f)
        val bx = ux * (w + cache.dp(60f)) - cache.dp(30f) + parallaxOffset(cache, 0.35f, camX, camY).x
        val by = h * (0.14f + b * 0.04f) + sin(t * 1.2f + b) * cache.dp(4f)
        drawFlappingBird(cache, Offset(bx, by), cache.dp(5f + b * 0.6f), t * 5.2f + b * 1.4f, Color(0xFF4B6B8A).copy(alpha = 0.42f * edgeFade(ux, 0.1f)), birdStroke)
    }

    drawRect(d.bottomBrush, topLeft = Offset(0f, h * 0.68f), size = Size(w, h * 0.32f + cache.overscan))
}

// ================================================== 14. GREEN MEADOW ==================================================

private class MeadowFlower(val x: Float, val y: Float, val r: Float, val color: Color, val phase: Float)
private class MeadowMote(val nx: Float, val ny: Float, val z: Float, val speed: Float, val phase: Float, val r: Float, val color: Color)

private class GreenMeadowData(
    val topBrush: Brush,
    val sunGlow: OriginGlow,
    val farHill: CachedLayer,
    val midHill: CachedLayer,
    val frontHill: CachedLayer,
    val flowers: List<MeadowFlower>,
    val motes: List<MeadowMote>
)

private fun greenMeadowData(cache: ThemeArtCache): GreenMeadowData = cache.getOrBuild("green_meadow") {
    val w = cache.w
    val h = cache.h
    val rnd = java.util.Random(201L)
    val flowerColors = listOf(Color.White, Color(0xFFFFE08A), Color(0xFFF7B2D0), Color(0xFFC9B6F2))
    val flowers = List(60) {
        MeadowFlower(
            x = rnd.nextFloat() * w,
            y = h * (0.76f + rnd.nextFloat() * 0.105f),
            r = cache.dp(1.2f + rnd.nextFloat() * 1.3f),
            color = flowerColors[rnd.nextInt(flowerColors.size)].copy(alpha = 0.9f),
            phase = rnd.nextFloat() * TAU
        )
    }
    val moteColors = listOf(Color(0xFFFFF5B8), Color(0xFFFFFFFF), Color(0xFFFDE68A))
    val motes = List(22) {
        val z = 0.55f + rnd.nextFloat() * 0.65f
        MeadowMote(rnd.nextFloat(), 0.48f + rnd.nextFloat() * 0.42f, z, 0.016f + 0.015f * z, rnd.nextFloat() * TAU, cache.dp(1.0f + rnd.nextFloat() * 1.1f), moteColors[rnd.nextInt(moteColors.size)])
    }
    GreenMeadowData(
        topBrush = Brush.verticalGradient(listOf(Color(0x80D6ECFA), Color.Transparent), endY = h * 0.4f),
        sunGlow = buildOriginGlow(cache.dp(95f), Color(0x48FFE3A3)),
        farHill = buildRollingRidgeLayer(cache, 0.66f, cache.dp(16f), 1.1f, 0.4f, Brush.verticalGradient(listOf(Color(0xCCD3E7C4), Color(0xCCC4DEB2)), startY = h * 0.62f, endY = h + cache.overscan)),
        midHill = buildRollingRidgeLayer(cache, 0.73f, cache.dp(14f), 1.6f, 2.1f, Brush.verticalGradient(listOf(Color(0xD9B8D9A4), Color(0xD9A8CF92)), startY = h * 0.69f, endY = h + cache.overscan)),
        frontHill = buildRollingRidgeLayer(cache, 0.80f, cache.dp(12f), 2.1f, 4.0f, Brush.verticalGradient(listOf(Color(0xE69CCB84), Color(0xE68BBF72)), startY = h * 0.76f, endY = h + cache.overscan)),
        flowers = flowers,
        motes = motes
    )
}

internal fun DrawScope.greenMeadow(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = greenMeadowData(cache)
    val w = cache.w
    val h = cache.h
    drawRect(d.topBrush, size = Size(w, h * 0.42f))
    drawOriginGlow(Offset(w * 0.2f, h * 0.1f) + parallaxOffset(cache, 0.22f, camX, camY), d.sunGlow, scaleFactor = 1f + 0.06f * sin(t * 0.7f))

    val c1x = wrap01(0.62f + t * 0.010f) * (w + cache.dp(130f)) - cache.dp(65f)
    val c2x = wrap01(0.18f + t * 0.007f) * (w + cache.dp(100f)) - cache.dp(50f)
    drawSoftCloud(Offset(c1x, h * 0.17f) + parallaxOffset(cache, 0.34f, camX, camY), cache.dp(100f), 0.90f)
    drawSoftCloud(Offset(c2x, h * 0.26f) + parallaxOffset(cache, 0.42f, camX, camY), cache.dp(70f), 0.75f)

    // Far hill + lone tree gently swaying in meadow breeze
    val pFar = parallaxOffset(cache, 0.50f, camX, camY)
    translate(pFar.x, pFar.y) {
        drawPath(d.farHill.path, d.farHill.brush)
        val treeFoot = Offset(w * 0.72f, h * 0.665f)
        val sway = sin(t * 1.15f) * cache.dp(1.8f)
        drawRect(Color(0xFF8A6E4B).copy(alpha = 0.72f), topLeft = Offset(treeFoot.x - cache.dp(2f), treeFoot.y - cache.dp(22f)), size = Size(cache.dp(4f), cache.dp(22f)))
        drawCircle(Color(0xFF7DB56A).copy(alpha = 0.88f), cache.dp(15f), treeFoot - Offset(-sway, cache.dp(30f)))
        drawCircle(Color(0xFF8CC27A).copy(alpha = 0.88f), cache.dp(11f), treeFoot - Offset(cache.dp(9f) - sway * 0.8f, cache.dp(24f)))
    }

    val pMid = parallaxOffset(cache, 0.75f, camX, camY)
    translate(pMid.x, pMid.y) { drawPath(d.midHill.path, d.midHill.brush) }

    val pFront = parallaxOffset(cache, 1.02f, camX, camY)
    translate(pFront.x, pFront.y) {
        drawPath(d.frontHill.path, d.frontHill.brush)
        for (i in d.flowers.indices) {
            val fl = d.flowers[i]
            val gust = sin(t * 1.9f + fl.x / cache.dp(45f) + fl.phase * 0.3f) * cache.dp(1.6f)
            drawCircle(fl.color, fl.r, Offset(fl.x + gust, fl.y))
        }
    }

    // Floating sunlit dandelion/pollen wisps & fluttering meadow butterflies
    for (i in d.motes.indices) {
        val m = d.motes[i]
        val ux = wrap01(m.nx + t * m.speed)
        val p = parallaxOffset(cache, m.z, camX, camY)
        val mx = ux * w + p.x
        val my = m.ny * h + sin(t * 1.4f + m.phase) * cache.dp(10f) + p.y
        drawCircle(m.color.copy(alpha = 0.45f * edgeFade(ux, 0.1f)), m.r, Offset(mx, my))
    }
    for (b in 0 until 2) {
        val ux = wrap01(0.28f + b * 0.42f + t * (0.025f + b * 0.01f))
        val p = parallaxOffset(cache, 0.9f + b * 0.15f, camX, camY)
        val bx = ux * (w + cache.dp(40f)) - cache.dp(20f) + p.x
        val by = h * (0.71f + b * 0.05f) + sin(t * 2.3f + b * 2f) * cache.dp(9f) + p.y
        val wing = cache.dp(2.6f) * abs(cos(t * 8.5f + b))
        val col = if (b == 0) Color(0xFFFDF296) else Color(0xFFF9C8E4)
        val fade = edgeFade(ux, 0.1f)
        drawOval(col.copy(alpha = 0.85f * fade), topLeft = Offset(bx - wing, by - cache.dp(1.8f)), size = Size((wing * 2f).coerceAtLeast(1f), cache.dp(3.4f)))
    }
}

// ================================================== 15. SEASIDE ==================================================

private class Seagull(val baseXFrac: Float, val baseYFrac: Float, val wingSpan: Float, val speed: Float, val flapSpeed: Float, val phase: Float, val z: Float)

private class SeasideData(
    val skyBrush: Brush,
    val sunGlow: OriginGlow,
    val gulls: List<Seagull>,
    val seaBrush: Brush,
    val shoreBrush: Brush
)

private fun seasideData(cache: ThemeArtCache): SeasideData = cache.getOrBuild("seaside") {
    val h = cache.h
    val rnd = java.util.Random(301L)
    val gulls = List(5) { i ->
        Seagull(
            baseXFrac = 0.12f + rnd.nextFloat() * 0.72f,
            baseYFrac = 0.10f + rnd.nextFloat() * 0.18f,
            wingSpan = cache.dp(6f + rnd.nextFloat() * 5f),
            speed = 0.016f + rnd.nextFloat() * 0.014f,
            flapSpeed = 4.2f + rnd.nextFloat() * 2.2f,
            phase = i * 1.4f + rnd.nextFloat(),
            z = 0.30f + i * 0.08f
        )
    }
    val seaTop = h * 0.68f
    SeasideData(
        skyBrush = Brush.verticalGradient(listOf(Color(0x80D3ECF6), Color.Transparent), endY = h * 0.45f),
        sunGlow = buildOriginGlow(cache.dp(94f), Color(0x48FFE3A3)),
        gulls = gulls,
        seaBrush = Brush.verticalGradient(listOf(Color(0xB3BFE6EE), Color(0xCC92D2E0)), startY = seaTop, endY = h * 0.84f),
        shoreBrush = Brush.verticalGradient(listOf(Color(0xE6F5E6CA), Color(0xE6EBD5AE)), startY = h * 0.76f, endY = h + cache.overscan)
    )
}

internal fun DrawScope.seaside(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = seasideData(cache)
    val w = cache.w
    val h = cache.h
    drawRect(d.skyBrush, size = Size(w, h * 0.46f))

    val sun = Offset(w * 0.78f, h * 0.14f) + parallaxOffset(cache, 0.22f, camX, camY)
    drawOriginGlow(sun, d.sunGlow, scaleFactor = 1f + 0.07f * sin(t * 0.8f))
    drawCircle(Color(0xFFFFEBC2).copy(alpha = 0.84f), cache.dp(20f), sun)

    // Animated flapping seagulls cruising horizontally
    val gullCol = Color(0xFF5B7385)
    val gullStroke = cache.dp(1.4f)
    for (i in d.gulls.indices) {
        val g = d.gulls[i]
        val ux = wrap01(g.baseXFrac + t * g.speed)
        val p = parallaxOffset(cache, g.z, camX, camY)
        val gx = ux * (w + cache.dp(50f)) - cache.dp(25f) + p.x
        val gy = g.baseYFrac * h + sin(t * 1.1f + g.phase) * cache.dp(4f) + p.y
        drawFlappingBird(cache, Offset(gx, gy), g.wingSpan, t * g.flapSpeed + g.phase, gullCol.copy(alpha = 0.56f * edgeFade(ux, 0.09f)), gullStroke)
    }

    // Sea + animated rolling surface wave lines
    val pSea = parallaxOffset(cache, 0.65f, camX, camY)
    val seaTop = h * 0.68f + pSea.y
    drawRect(d.seaBrush, topLeft = Offset(-cache.overscan, seaTop), size = Size(w + cache.overscan * 2f, h * 0.16f))
    val step = (w / 40f).coerceAtLeast(12f)
    for (k in 0 until 5) {
        val yBase = seaTop + cache.dp(4f + k * 9f)
        val wave = cache.workPath
        wave.rewind()
        var x = -cache.overscan
        var first = true
        while (x <= w + cache.overscan + step * 0.5f) {
            val wy = yBase + cache.dp(2f) * sin(x / cache.dp(22f) + k * 1.3f - t * (1.2f + k * 0.2f))
            if (first) {
                wave.moveTo(x, wy)
                first = false
            } else {
                wave.lineTo(x, wy)
            }
            x += step
        }
        drawPath(wave, Color.White.copy(alpha = 0.45f - k * 0.05f), style = Stroke(width = cache.dp(1.2f), cap = StrokeCap.Round))
    }

    // Tide-breathing sandy shoreline and white ocean surf foam
    val pShore = parallaxOffset(cache, 0.92f, camX, camY)
    val tideShiftY = sin(t * 0.95f) * cache.dp(4.2f)
    val foamY = h * 0.79f + pShore.y + tideShiftY
    drawDynamicRollingRidge(
        cache = cache,
        base = 0.79f,
        amp = cache.dp(6f),
        waves = 2.5f,
        phase = 1.0f + sin(t * 0.6f) * 0.22f,
        brush = d.shoreBrush,
        yShiftPx = pShore.y
    )
    val foam = cache.workPath
    foam.rewind()
    var fx = -cache.overscan
    var fFirst = true
    while (fx <= w + cache.overscan + step * 0.5f) {
        val sx = fx + pShore.x
        val tf = fx / w
        val fy = foamY + cache.dp(5.5f) * (0.65f * sin(tf * 2.5f * TAU + 1.0f + sin(t * 0.8f) * 0.3f) + 0.35f * sin(tf * 2.5f * 3.3f * PI.toFloat() + 1.7f))
        if (fFirst) {
            foam.moveTo(sx, fy)
            fFirst = false
        } else {
            foam.lineTo(sx, fy)
        }
        fx += step
    }
    val foamAlpha = (0.72f + 0.20f * cos(t * 0.95f)).coerceIn(0.45f, 0.95f)
    drawPath(foam, Color.White.copy(alpha = foamAlpha), style = Stroke(width = cache.dp(2.6f), cap = StrokeCap.Round))
}

// ================================================== 16. DESERT DAWN ==================================================

private class DesertDawnData(
    val glowBrush: Brush,
    val sunGlow: OriginGlow,
    val birds: List<Seagull>,
    val dunes: List<Pair<CachedLayer, Float>>,
    val dust: List<SandMote>
)

private fun desertDawnData(cache: ThemeArtCache): DesertDawnData = cache.getOrBuild("desert_dawn") {
    val h = cache.h
    val rnd = java.util.Random(401L)
    val birds = List(4) { i ->
        Seagull(
            baseXFrac = 0.15f + rnd.nextFloat() * 0.4f,
            baseYFrac = 0.18f + rnd.nextFloat() * 0.12f,
            wingSpan = cache.dp(5f + rnd.nextFloat() * 4f),
            speed = 0.012f + rnd.nextFloat() * 0.010f,
            flapSpeed = 3.8f + rnd.nextFloat() * 1.8f,
            phase = i * 1.6f,
            z = 0.28f + i * 0.07f
        )
    }
    val specs = listOf(
        Triple(0.68f, Color(0xFFF3DABA), 0.5f),
        Triple(0.74f, Color(0xFFEDC79A), 2.2f),
        Triple(0.80f, Color(0xFFE2B07C), 3.7f)
    )
    val dunes = specs.mapIndexed { i, (base, col, phase) ->
        buildRollingRidgeLayer(
            cache, base, cache.dp(13f - i * 2f), 1.1f + i * 0.4f, phase,
            Brush.verticalGradient(listOf(col.copy(alpha = 0.9f), col.copy(alpha = 0.96f)), startY = h * (base - 0.03f), endY = h + cache.overscan)
        ) to (0.50f + i * 0.28f)
    }
    val dust = List(30) {
        val z = 0.50f + rnd.nextFloat() * 0.7f
        SandMote(rnd.nextFloat(), 0.66f + rnd.nextFloat() * 0.24f, z, 0.025f + 0.022f * z, rnd.nextFloat() * TAU, cache.dp(0.8f + rnd.nextFloat() * 1.1f))
    }
    DesertDawnData(
        glowBrush = Brush.verticalGradient(listOf(Color.Transparent, Color(0x6AFBD3B0), Color(0x36FBD3B0)), startY = h * 0.40f, endY = h * 0.72f),
        sunGlow = buildOriginGlow(cache.dp(145f), Color(0x5AFFD9A8)),
        birds = birds,
        dunes = dunes,
        dust = dust
    )
}

internal fun DrawScope.desertDawn(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = desertDawnData(cache)
    val w = cache.w
    val h = cache.h
    drawRect(d.glowBrush, topLeft = Offset(0f, h * 0.40f), size = Size(w, h * 0.32f), alpha = (0.88f + 0.12f * sin(t * 0.6f)).coerceIn(0f, 1f))

    val sun = Offset(w * 0.64f, h * 0.64f - cache.dp(2f) * sin(t * 0.4f)) + parallaxOffset(cache, 0.24f, camX, camY)
    drawOriginGlow(sun, d.sunGlow, scaleFactor = 1f + 0.08f * sin(t * 0.7f))
    drawCircle(Color(0xFFFFD9A8).copy(alpha = 0.78f), cache.dp(42f), sun)

    val birdCol = Color(0xFF8C6A52)
    val birdStroke = cache.dp(1.3f)
    for (i in d.birds.indices) {
        val b = d.birds[i]
        val ux = wrap01(b.baseXFrac + t * b.speed)
        val p = parallaxOffset(cache, b.z, camX, camY)
        val bx = ux * (w + cache.dp(50f)) - cache.dp(25f) + p.x
        val by = b.baseYFrac * h + sin(t * 1.2f + b.phase) * cache.dp(3.5f) + p.y
        drawFlappingBird(cache, Offset(bx, by), b.wingSpan, t * b.flapSpeed + b.phase, birdCol.copy(alpha = 0.52f * edgeFade(ux, 0.09f)), birdStroke)
    }

    for (i in d.dunes.indices) {
        val (layer, z) = d.dunes[i]
        val p = parallaxOffset(cache, z, camX, camY)
        translate(p.x, p.y) { drawPath(layer.path, layer.brush) }
    }

    for (i in d.dust.indices) {
        val m = d.dust[i]
        val ux = wrap01(m.nx + t * m.speed)
        val p = parallaxOffset(cache, m.z, camX, camY)
        val x = ux * w + p.x
        val y = m.ny * h - sin(ux * TAU * 1.3f + m.phase) * cache.dp(5f) + p.y
        drawCircle(Color(0xFFFFE4BE).copy(alpha = 0.45f * edgeFade(ux, 0.12f)), m.r, Offset(x, y))
    }
}

// ================================================== 17. LAVENDER FIELDS ==================================================

private class LavenderTip(val rowIdx: Int, val depthT: Float, val xJitterFrac: Float, val r: Float, val phase: Float)

private class LavenderFieldsData(
    val skyBrush: Brush,
    val hazeGlow: OriginGlow,
    val farHill: CachedLayer,
    val groundBrush: Brush,
    val rowBrush: Brush,
    val tips: List<LavenderTip>,
    val pollen: List<MeadowMote>
)

private fun lavenderFieldsData(cache: ThemeArtCache): LavenderFieldsData = cache.getOrBuild("lavender_fields") {
    val w = cache.w
    val h = cache.h
    val horizon = h * 0.665f
    val bottom = h * 0.88f
    val rnd = java.util.Random(501L)
    val rows = 11
    val tips = List(76) {
        val depthT = 0.50f + rnd.nextFloat() * 0.50f
        LavenderTip(
            rowIdx = rnd.nextInt(rows),
            depthT = depthT,
            xJitterFrac = (rnd.nextFloat() - 0.5f) * 0.11f,
            r = cache.dp(1.0f + depthT * 1.7f),
            phase = rnd.nextFloat() * TAU
        )
    }
    val pollen = List(22) {
        val z = 0.65f + rnd.nextFloat() * 0.65f
        MeadowMote(rnd.nextFloat(), 0.58f + rnd.nextFloat() * 0.30f, z, 0.015f + 0.018f * z, rnd.nextFloat() * TAU, cache.dp(1.1f + rnd.nextFloat() * 1.1f), if (it % 2 == 0) Color(0xFFC4A8EC) else Color(0xFFFFE9C4))
    }
    LavenderFieldsData(
        skyBrush = Brush.verticalGradient(listOf(Color(0x66F6DCEB), Color.Transparent), endY = h * 0.45f),
        hazeGlow = buildOriginGlow(cache.dp(120f), Color(0x48FFE3C4)),
        farHill = buildRollingRidgeLayer(cache, 0.63f, cache.dp(10f), 1.2f, 1.1f, Brush.verticalGradient(listOf(Color(0x99D9CDEB), Color(0x99CFC1E6)), startY = h * 0.60f, endY = h + cache.overscan)),
        groundBrush = Brush.verticalGradient(listOf(Color(0xCCD7E6C8), Color(0xCCC5DBB2)), startY = horizon, endY = h + cache.overscan),
        rowBrush = Brush.verticalGradient(listOf(Color(0x80C4A8EC), Color(0xE6A584DB)), startY = horizon, endY = bottom),
        tips = tips,
        pollen = pollen
    )
}

internal fun DrawScope.lavenderFields(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = lavenderFieldsData(cache)
    val w = cache.w
    val h = cache.h
    drawRect(d.skyBrush, size = Size(w, h * 0.46f))
    drawOriginGlow(Offset(w * 0.25f, h * 0.58f) + parallaxOffset(cache, 0.25f, camX, camY), d.hazeGlow, scaleFactor = 1f + 0.06f * sin(t * 0.7f))

    val c1x = wrap01(0.70f + t * 0.008f) * (w + cache.dp(140f)) - cache.dp(70f)
    drawSoftCloud(Offset(c1x, h * 0.18f) + parallaxOffset(cache, 0.34f, camX, camY), cache.dp(100f), 0.80f)

    val pHill = parallaxOffset(cache, 0.48f, camX, camY)
    translate(pHill.x, pHill.y) { drawPath(d.farHill.path, d.farHill.brush) }

    val pField = parallaxOffset(cache, 0.76f, camX, camY)
    val horizon = h * 0.665f + pField.y
    val bottom = h * 0.88f + pField.y
    drawRect(d.groundBrush, topLeft = Offset(-cache.overscan, horizon), size = Size(w + cache.overscan * 2f, h - horizon + cache.overscan))

    // 3D vanishing point field rows swaying smoothly with passing summer wind waves
    val vp = Offset(w * 0.5f + pField.x * 0.45f, horizon)
    val rows = 11
    val spanX = w * 2.2f / (rows - 1)
    val halfW = w * 0.07f
    for (i in 0 until rows) {
        val x0 = -w * 0.6f + i * spanX + pField.x
        val midWind = sin(t * 1.85f + i * 0.52f + 1.4f) * cache.dp(5.5f)
        val nearWind = sin(t * 1.85f + i * 0.52f + 2.8f) * cache.dp(9f)
        val topLeftX = vp.x + (x0 - vp.x) * 0.02f
        val leftX = x0 - halfW + nearWind
        val rightX = x0 + halfW + nearWind
        val midY = (horizon + bottom) * 0.5f
        val rowPath = cache.workPath
        rowPath.rewind()
        rowPath.moveTo(topLeftX, horizon + 1f)
        rowPath.quadraticTo((topLeftX + leftX) * 0.5f + midWind * 0.6f, midY, leftX, bottom)
        rowPath.lineTo(rightX, bottom)
        rowPath.quadraticTo((topLeftX + rightX) * 0.5f + midWind * 0.6f, midY, topLeftX, horizon + 1f)
        rowPath.close()
        drawPath(rowPath, d.rowBrush)
    }

    // Perspective lavender flower tips riding the same wind wave along each 3D row
    val tipColor = Color(0xFF9B72D6).copy(alpha = 0.76f)
    for (i in d.tips.indices) {
        val tp = d.tips[i]
        val x0 = -w * 0.6f + tp.rowIdx * spanX + pField.x
        val windAtDepth = sin(t * 1.85f + tp.rowIdx * 0.52f + tp.depthT * 2.8f + tp.phase * 0.15f) * cache.dp(9f) * tp.depthT
        val x = vp.x + (x0 - vp.x) * tp.depthT + tp.xJitterFrac * w * tp.depthT + windAtDepth
        val y = horizon + (bottom - horizon) * tp.depthT
        drawCircle(tipColor, tp.r, Offset(x, y))
    }

    for (i in d.pollen.indices) {
        val m = d.pollen[i]
        val ux = wrap01(m.nx + t * m.speed)
        val p = parallaxOffset(cache, m.z, camX, camY)
        drawCircle(m.color.copy(alpha = 0.5f * edgeFade(ux, 0.12f)), m.r, Offset(ux * w + p.x, m.ny * h + cos(t * 1.3f + m.phase) * cache.dp(6f) + p.y))
    }
}

// ================================================== 18. AUTUMN LEAVES ==================================================

private class BranchLeaf(val tPos: Float, val yJitterPx: Float, val len: Float, val color: Color, val turnDeg: Float, val phase: Float)
private class FallingLeaf(val nx: Float, val ny: Float, val z: Float, val fallSpeed: Float, val windSpeed: Float, val swayAmp: Float, val len: Float, val color: Color, val baseTurn: Float, val spinSpeed: Float, val flipSpeed: Float, val phase: Float)
private class GroundLeaf(val x: Float, val y: Float, val len: Float, val color: Color, val turnDeg: Float)

private class AutumnLeavesData(
    val topBrush: Brush,
    val branchLeaves: List<BranchLeaf>,
    val fallingLeaves: List<FallingLeaf>,
    val farHill: CachedLayer,
    val nearHill: CachedLayer,
    val groundLeaves: List<GroundLeaf>
)

private fun autumnLeavesData(cache: ThemeArtCache): AutumnLeavesData = cache.getOrBuild("autumn_leaves") {
    val w = cache.w
    val h = cache.h
    val colors = listOf(Color(0xFFE07A3A), Color(0xFFD1492E), Color(0xFFE9A93B), Color(0xFFB8572E))
    val rnd = java.util.Random(601L)
    val branchLeaves = List(14) {
        val tPos = rnd.nextFloat()
        BranchLeaf(
            tPos = tPos,
            yJitterPx = cache.dp((rnd.nextFloat() - 0.3f) * 18f),
            len = cache.dp(13f + rnd.nextFloat() * 8f),
            color = colors[rnd.nextInt(colors.size)].copy(alpha = 0.78f),
            turnDeg = rnd.nextFloat() * 360f,
            phase = rnd.nextFloat() * TAU
        )
    }
    val falling = List(26) {
        val z = 0.38f + rnd.nextFloat() * 0.92f
        val side = rnd.nextFloat() < 0.65f
        val nx = if (side) (if (rnd.nextBoolean()) rnd.nextFloat() * 0.24f else 0.76f + rnd.nextFloat() * 0.24f) else rnd.nextFloat()
        FallingLeaf(
            nx = nx,
            ny = rnd.nextFloat(),
            z = z,
            fallSpeed = 0.032f + 0.044f * z,
            windSpeed = 0.012f + 0.016f * z,
            swayAmp = cache.dp(12f + rnd.nextFloat() * 18f),
            len = cache.dp((9f + rnd.nextFloat() * 7f) * (0.72f + 0.35f * z)),
            color = colors[rnd.nextInt(colors.size)].copy(alpha = 0.50f + rnd.nextFloat() * 0.24f),
            baseTurn = rnd.nextFloat() * 360f,
            spinSpeed = 24f + rnd.nextFloat() * 38f,
            flipSpeed = 1.4f + rnd.nextFloat() * 2.2f,
            phase = rnd.nextFloat() * TAU
        )
    }
    val farHill = buildRollingRidgeLayer(cache, 0.72f, cache.dp(14f), 1.3f, 0.9f, Brush.verticalGradient(listOf(Color(0x99F0C9A0), Color(0x99E8B88A)), startY = h * 0.68f, endY = h + cache.overscan))
    val nearHill = buildRollingRidgeLayer(cache, 0.79f, cache.dp(12f), 1.9f, 2.7f, Brush.verticalGradient(listOf(Color(0xCCE3A877), Color(0xCCD99560)), startY = h * 0.76f, endY = h + cache.overscan))
    val groundLeaves = List(28) {
        GroundLeaf(rnd.nextFloat() * w, h * (0.80f + rnd.nextFloat() * 0.06f), cache.dp(6f + rnd.nextFloat() * 4f), colors[rnd.nextInt(colors.size)].copy(alpha = 0.72f), rnd.nextFloat() * 360f)
    }
    AutumnLeavesData(
        topBrush = Brush.verticalGradient(listOf(Color(0x55FCE3C8), Color.Transparent), endY = h * 0.40f),
        branchLeaves = branchLeaves,
        fallingLeaves = falling,
        farHill = farHill,
        nearHill = nearHill,
        groundLeaves = groundLeaves
    )
}

internal fun DrawScope.autumnLeaves(cache: ThemeArtCache, t: Float, camX: Float, camY: Float) {
    val d = autumnLeavesData(cache)
    val w = cache.w
    val h = cache.h
    drawRect(d.topBrush, size = Size(w, h * 0.42f))

    // Swaying upper-left autumn branch + cluster leaves
    val pBranch = parallaxOffset(cache, 0.78f, camX, camY)
    val tipSwayY = sin(t * 1.15f) * cache.dp(4.5f)
    val branchEndY = h * 0.14f + tipSwayY + pBranch.y
    val branch = cache.workPath
    branch.rewind()
    branch.moveTo(-cache.dp(6f) + pBranch.x, h * 0.15f + pBranch.y)
    branch.quadraticTo(w * 0.25f + pBranch.x, h * 0.18f + tipSwayY * 0.4f + pBranch.y, w * 0.48f + pBranch.x, branchEndY)
    drawPath(branch, Color(0xFF7A5638).copy(alpha = 0.78f), style = Stroke(width = cache.dp(3f), cap = StrokeCap.Round))
    for (i in d.branchLeaves.indices) {
        val bl = d.branchLeaves[i]
        val lx = w * 0.48f * bl.tPos + pBranch.x
        val ly = h * (0.15f + 0.03f * sin(bl.tPos * PI.toFloat())) + bl.yJitterPx + tipSwayY * bl.tPos + pBranch.y
        val flutter = sin(t * 2.2f + bl.phase) * 5f
        drawLeaf3D(cache, Offset(lx, ly), bl.len, bl.color, bl.turnDeg + flutter)
    }

    // Parallax rust autumn hills & ground leaves
    val pFar = parallaxOffset(cache, 0.65f, camX, camY)
    translate(pFar.x, pFar.y) { drawPath(d.farHill.path, d.farHill.brush) }
    val pNear = parallaxOffset(cache, 0.92f, camX, camY)
    translate(pNear.x, pNear.y) {
        drawPath(d.nearHill.path, d.nearHill.brush)
        for (i in d.groundLeaves.indices) {
            val gl = d.groundLeaves[i]
            drawLeaf3D(cache, Offset(gl.x, gl.y), gl.len, gl.color, gl.turnDeg, veinAlpha = 0.25f)
        }
    }

    // 3D falling & tumbling autumn leaves with true horizontal tumble foreshortening
    for (i in d.fallingLeaves.indices) {
        val lf = d.fallingLeaves[i]
        val uY = wrap01(lf.ny + t * lf.fallSpeed)
        val uX = wrap01(lf.nx + t * lf.windSpeed + (sin(t * 1.15f + lf.phase) * lf.swayAmp) / w)
        val p = parallaxOffset(cache, lf.z, camX, camY)
        val fade = edgeFade(uY, 0.12f)
        val lx = uX * w + p.x
        val ly = uY * (h * 0.86f) + p.y
        val tumbleScaleX = cos(t * lf.flipSpeed + lf.phase)
        drawLeaf3D(cache, Offset(lx, ly), lf.len, lf.color.copy(alpha = lf.color.alpha * fade), lf.baseTurn + t * lf.spinSpeed, scaleX3d = tumbleScaleX)
    }
}
