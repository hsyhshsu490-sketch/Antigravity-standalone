package ai.antigem.theme

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val worldArtIds = setOf(
    // Dark worlds
    "starry_night", "nebula", "moonlit_lake", "ocean_dusk", "firefly_forest",
    "dune_night", "neon_skyline", "deep_sea", "ember_peaks", "winter_night", "twilight_peaks",
    // Light worlds
    "mountain_mist", "sunny_sky", "green_meadow", "seaside",
    "desert_dawn", "lavender_fields", "autumn_leaves"
)

/**
 * Built-in "world" themes have animated 3D depth-layered wallpapers drawn in code ([ThemeArt], [ThemeArtLight]) behind
 * the chat, sidebar, and (more faintly) terminal. User pictures and custom `"art:<id>"` themes follow the same path.
 */
object ThemeExtras {
    /** The font of the theme [themeId] for the whole app (code keeps its own monospace font); null: the normal one. */
    @Suppress("UNUSED_PARAMETER")
    private fun fontOf(themeId: String): FontFamily? = null

    /** The app's typography in the theme's font (every style: Material's own parts and plain text alike). */
    fun typographyFor(themeId: String): androidx.compose.material3.Typography {
        val base = ai.antigem.theme.Typography
        val f = fontOf(themeId) ?: return base
        return base.copy(
            displayLarge = base.displayLarge.copy(fontFamily = f),
            displayMedium = base.displayMedium.copy(fontFamily = f),
            displaySmall = base.displaySmall.copy(fontFamily = f),
            headlineLarge = base.headlineLarge.copy(fontFamily = f),
            headlineMedium = base.headlineMedium.copy(fontFamily = f),
            headlineSmall = base.headlineSmall.copy(fontFamily = f),
            titleLarge = base.titleLarge.copy(fontFamily = f),
            titleMedium = base.titleMedium.copy(fontFamily = f),
            titleSmall = base.titleSmall.copy(fontFamily = f),
            bodyLarge = base.bodyLarge.copy(fontFamily = f),
            bodyMedium = base.bodyMedium.copy(fontFamily = f),
            bodySmall = base.bodySmall.copy(fontFamily = f),
            labelLarge = base.labelLarge.copy(fontFamily = f),
            labelMedium = base.labelMedium.copy(fontFamily = f),
            labelSmall = base.labelSmall.copy(fontFamily = f)
        )
    }
}

/** Whether the built-in theme [id] has a drawn 3D world wallpaper. */
fun themeHasArt(id: String): Boolean = id in worldArtIds

/** Resolves the drawn world id of [t] (`"art:<id>"` for custom themes or `t.id` for built-in world themes), or null. */
private fun artIdFor(t: AppTheme): String? =
    t.wallpaper?.takeIf { it.startsWith(AppTheme.WALLPAPER_ART) }
        ?.removePrefix(AppTheme.WALLPAPER_ART)
        ?.takeIf(::themeHasArt)
        ?: if (t.builtIn && themeHasArt(t.id)) t.id else null

/** Whether [t] has a wallpaper of its own: a drawn 3D world or (a custom theme) its own picture. */
fun themeHasWallpaper(t: AppTheme): Boolean = artIdFor(t) != null || t.wallpaper == AppTheme.WALLPAPER_IMAGE

/** Whether something is drawn behind the chat now (the theme's wallpaper or the user's picture): its parts then let it show through. */
@Composable
fun hasThemeWallpaper(): Boolean = when (ChatWallpaper.mode) {
    ChatWallpaper.Mode.NONE -> false
    ChatWallpaper.Mode.PICTURE -> ChatWallpaper.pictureReady || themeHasWallpaper(ThemeManager.current)
    ChatWallpaper.Mode.THEME -> themeHasWallpaper(ThemeManager.current)
}

/**
 * The background of a part of the chat screen (the screen itself, its top bar, the input area): see-through when a
 * wallpaper is drawn behind the whole screen ([themeWallpaper]), else the theme's background.
 */
@Composable
fun chatPartBackground(): Color = if (hasThemeWallpaper()) Color.Transparent else MaterialTheme.colorScheme.background

/**
 * The wallpaper behind this element (the whole chat screen, the sidebar): the user's picture under its fade, or the
 * theme's 3D animated world on its background; nothing when there is neither.
 */
@Composable
fun Modifier.themeWallpaper(): Modifier =
    wallpaper(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.onBackground, artFade = 0f, pictureBoost = 0f, contrast = 7f, screenSized = false)
        ?.let { this.then(it) } ?: this

/**
 * The terminal's background: the same wallpaper as the chat but calmer (`artFade = 0.45f`), drawn at screen size
 * so the keyboard opening covers the bottom instead of squishing the scene. Use after `clipToBounds()`.
 */
@Composable
fun Modifier.terminalWallpaper(base: Color): Modifier {
    val w = if (ChatWallpaper.inTerminal) wallpaper(base, AppColors.terminalFg, artFade = 0.45f, pictureBoost = 0.15f, contrast = 9f, screenSized = true) else null
    return if (w != null) this.then(w) else this.background(base)
}

@Composable
private fun wallpaper(
    base: Color,
    text: Color,
    artFade: Float,
    pictureBoost: Float,
    contrast: Float,
    screenSized: Boolean
): Modifier? {
    val theme = ThemeManager.current
    val mode = ChatWallpaper.mode
    if (mode == ChatWallpaper.Mode.NONE) return null
    val user = ChatWallpaper.userImage
    val own = ChatWallpaper.themeImageOf(theme)
    val picture: WallpaperImage? = if (mode == ChatWallpaper.Mode.PICTURE && user != null) user else own
    val image = picture?.let { if (ChatWallpaper.soften || it.sharp == null) it.soft else it.sharp }
    val chosenFade = if (picture != null && picture === user) ChatWallpaper.fade else (theme.wallpaperFade ?: 0.5f)
    val fade = if (picture != null) min(0.95f, max(chosenFade + pictureBoost, ChatWallpaper.minFade(picture, base, text, contrast))) else artFade
    val artId = if (picture == null) artIdFor(theme) else null
    val animate = ChatWallpaper.liveAnimation
    val hasBg = image != null || artId != null
    val motion = if (hasBg) rememberWallpaperMotionState(enabled = animate) else null
    if (!hasBg || motion == null) return null
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val screen = if (!screenSized) null else with(density) {
        IntSize(config.screenWidthDp.dp.roundToPx(), config.screenHeightDp.dp.roundToPx())
    }
    return remember(theme.id, theme.wallpaper, mode, image, artId, fade, base, screen, animate, motion) {
        if (animate) {
            Modifier.drawWithCache {
                val viewport = screen?.let {
                    Size(maxOf(it.width.toFloat(), size.width), maxOf(it.height.toFloat(), size.height))
                } ?: size
                val cache = ThemeArtCache(viewport.width, viewport.height, this.density)
                onDrawBehind {
                    val t = motion.time()
                    val cx = motion.camX()
                    val cy = motion.camY()
                    clipRect(0f, 0f, size.width, size.height) {
                        drawRect(base)
                        if (image != null) {
                            pictureWallpaper3D(image, viewport, base, fade, t, cx, cy)
                        } else if (artId != null) {
                            drawThemeWorldArt(artId, cache, t, cx, cy)
                            if (fade > 0f) drawRect(base.copy(alpha = fade))
                        }
                    }
                }
            }
        } else {
            Modifier.drawWithCache {
                val layer = obtainGraphicsLayer()
                layer.compositingStrategy = CompositingStrategy.Offscreen
                val recordSize = screen?.let {
                    IntSize(maxOf(it.width, size.width.toInt()), maxOf(it.height, size.height.toInt()))
                } ?: IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
                val cache = ThemeArtCache(recordSize.width.toFloat(), recordSize.height.toFloat(), this.density)
                layer.record(size = recordSize) {
                    drawRect(base)
                    if (image != null) {
                        pictureWallpaperStatic(image, recordSize, base, fade)
                    } else if (artId != null) {
                        drawThemeWorldArt(artId, cache, 0f, 0f, 0f)
                        if (fade > 0f) drawRect(base.copy(alpha = fade))
                    }
                }
                onDrawBehind { drawLayer(layer) }
            }
        }
    }
}

/**
 * Preview of [t]'s drawn world on its background (Theme cards & Wallpaper intro).
 * When [animated] is true (e.g. selected theme card or WallpaperThemesIntro), plays the live 3D scene smoothly;
 * otherwise caches one crisp hero frame so scrolling theme grids stay at 0 GPU frame overhead.
 */
@Composable
fun Modifier.themeArtPreview(t: AppTheme, animated: Boolean = ChatWallpaper.liveAnimation): Modifier {
    val artId = artIdFor(t) ?: return this
    val base = remember(t) { ThemeManager.schemeOf(t).background }
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val screen = with(density) {
        IntSize(config.screenWidthDp.dp.roundToPx().coerceAtLeast(1), config.screenHeightDp.dp.roundToPx().coerceAtLeast(1))
    }
    val motion = if (animated) rememberWallpaperMotionState(enabled = true, useTiltSensor = false) else null
    return this.then(remember(t.id, artId, screen, base, animated, motion) {
        if (animated && motion != null) {
            Modifier.drawWithCache {
                val aspect = if (size.height > 1f) size.width / size.height else 1f
                val vpH = screen.height.toFloat()
                val vpW = if (aspect > 1f) vpH * aspect else screen.width.toFloat()
                val s = max(size.width / vpW, size.height / vpH)
                val dx = (size.width - vpW * s) * 0.5f
                val cache = ThemeArtCache(vpW, vpH, this.density)
                onDrawBehind {
                    val time = motion.time()
                    val cx = motion.camX()
                    val cy = motion.camY()
                    clipRect(0f, 0f, size.width, size.height) {
                        drawRect(base)
                        translate(left = dx, top = 0f) {
                            scale(s, s, pivot = Offset.Zero) {
                                drawThemeWorldArt(artId, cache, time, cx, cy)
                            }
                        }
                    }
                }
            }
        } else {
            Modifier.drawWithCache {
                val layer = obtainGraphicsLayer()
                layer.compositingStrategy = CompositingStrategy.Offscreen
                val aspect = if (size.height > 1f) size.width / size.height else 1f
                val vpH = screen.height.toFloat()
                val vpW = if (aspect > 1f) vpH * aspect else screen.width.toFloat()
                val recordW = vpW.toInt().coerceAtLeast(1)
                val recordH = vpH.toInt().coerceAtLeast(1)
                val cache = ThemeArtCache(vpW, vpH, this.density)
                layer.record(size = IntSize(recordW, recordH)) {
                    drawRect(base)
                    drawThemeWorldArt(artId, cache, 0f, 0f, 0f)
                }
                val s = max(size.width / vpW, size.height / vpH)
                val dx = (size.width - vpW * s) * 0.5f
                onDrawBehind {
                    clipRect(0f, 0f, size.width, size.height) {
                        translate(left = dx, top = 0f) {
                            scale(s, s, pivot = Offset.Zero) { drawLayer(layer) }
                        }
                    }
                }
            }
        }
    })
}

private fun DrawScope.pictureWallpaperStatic(image: ImageBitmap, dst: IntSize, base: Color, fade: Float) {
    val iw = image.width.toFloat()
    val ih = image.height.toFloat()
    val dw = dst.width.toFloat().coerceAtLeast(1f)
    val dh = dst.height.toFloat().coerceAtLeast(1f)
    val scale = max(dw / iw, dh / ih)
    val sw = (dw / scale).coerceAtMost(iw)
    val sh = (dh / scale).coerceAtMost(ih)
    drawImage(
        image,
        srcOffset = IntOffset(((iw - sw) / 2f).toInt(), ((ih - sh) / 2f).toInt()),
        srcSize = IntSize(sw.toInt().coerceAtLeast(1), sh.toInt().coerceAtLeast(1)),
        dstSize = dst,
        filterQuality = FilterQuality.High
    )
    drawRect(base.copy(alpha = fade))
}

/** Gentle 3D camera pan/zoom (Ken-Burns + tilt parallax) for user/custom wallpaper images. */
private fun DrawScope.pictureWallpaper3D(
    image: ImageBitmap,
    viewport: Size,
    base: Color,
    fade: Float,
    time: Float,
    camX: Float,
    camY: Float
) {
    val iw = image.width.toFloat()
    val ih = image.height.toFloat()
    val dw = viewport.width.coerceAtLeast(1f)
    val dh = viewport.height.coerceAtLeast(1f)
    val scale = max(dw / iw, dh / ih)
    val sw = (dw / scale).coerceAtMost(iw)
    val sh = (dh / scale).coerceAtMost(ih)
    val zoom = 1.045f + 0.015f * sin(time * 0.28f)
    val panX = -camX * (dw * 0.018f)
    val panY = -camY * (dh * 0.014f)
    val pivot = Offset(dw * 0.5f, dh * 0.5f)
    translate(panX, panY) {
        scale(zoom, zoom, pivot = pivot) {
            drawImage(
                image,
                srcOffset = IntOffset(((iw - sw) / 2f).toInt(), ((ih - sh) / 2f).toInt()),
                srcSize = IntSize(sw.toInt().coerceAtLeast(1), sh.toInt().coerceAtLeast(1)),
                dstSize = IntSize(dw.toInt().coerceAtLeast(1), dh.toInt().coerceAtLeast(1)),
                filterQuality = FilterQuality.High
            )
        }
    }
    if (fade > 0f) drawRect(base.copy(alpha = fade), size = viewport)
}
