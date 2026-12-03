package ai.antigem.theme

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val PI_F = PI.toFloat()
private const val TWO_PI_F = (2.0 * PI).toFloat()

/**
 * Shared reference-counted tilt sensor for gentle 3D parallax depth when tilting the phone.
 * Fails silently on devices without motion sensors so autonomous 3D video motion keeps running smoothly.
 */
private object WallpaperTiltSensor : SensorEventListener {
    private var sensorManager: SensorManager? = null
    private var activeSensorType: Int = 0
    private var refCount: Int = 0

    private val rotMatrix = FloatArray(9)
    private val orient = FloatArray(3)
    private var hasBaseline = false
    private var baseX = 0f
    private var baseY = 0f

    @Volatile
    var tiltX: Float = 0f
        private set

    @Volatile
    var tiltY: Float = 0f
        private set

    fun acquire(context: Context) {
        refCount++
        if (refCount != 1) return
        runCatching {
            val sm = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
            val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                ?: sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
                ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
                ?: return
            sensorManager = sm
            activeSensorType = sensor.type
            hasBaseline = false
            sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun release() {
        if (refCount <= 0) return
        refCount--
        if (refCount > 0) return
        runCatching { sensorManager?.unregisterListener(this) }
        sensorManager = null
        activeSensorType = 0
        hasBaseline = false
        tiltX = 0f
        tiltY = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        val values = event.values
        when (activeSensorType) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                if (values.size < 3) return
                SensorManager.getRotationMatrixFromVector(rotMatrix, values)
                SensorManager.getOrientation(rotMatrix, orient)
                val pitch = orient[1]
                val roll = orient[2]
                if (!hasBaseline) {
                    baseX = roll
                    baseY = pitch
                    hasBaseline = true
                    return
                }
                val dx = wrapAngle(roll - baseX)
                val dy = wrapAngle(pitch - baseY)
                baseX = wrapAngle(baseX + dx * 0.018f)
                baseY = wrapAngle(baseY + dy * 0.018f)
                tiltX = (dx * 3.0f).coerceIn(-1f, 1f)
                tiltY = (dy * 3.0f).coerceIn(-1f, 1f)
            }
            Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER -> {
                if (values.size < 2) return
                val gx = (values[0] / 9.81f).coerceIn(-1.5f, 1.5f)
                val gy = (values[1] / 9.81f).coerceIn(-1.5f, 1.5f)
                if (!hasBaseline) {
                    baseX = gx
                    baseY = gy
                    hasBaseline = true
                    return
                }
                val dx = gx - baseX
                val dy = gy - baseY
                baseX += dx * 0.018f
                baseY += dy * 0.018f
                tiltX = (-dx * 3.2f).coerceIn(-1f, 1f)
                tiltY = (dy * 3.2f).coerceIn(-1f, 1f)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun wrapAngle(delta: Float): Float {
        var d = delta
        while (d > PI_F) d -= TWO_PI_F
        while (d < -PI_F) d += TWO_PI_F
        return d
    }
}

/**
 * Holds continuous elapsed animation seconds and smoothed 3D camera coordinates `(camX, camY)`
 * backed by a Compose float state so reading inside `DrawScope` only invalidates the draw pass
 * without triggering recompositions or layout passes.
 */
@Stable
internal class WallpaperMotionState {
    private val timeState = mutableFloatStateOf(0f)
    private var smoothTiltX = 0f
    private var smoothTiltY = 0f
    private var camXVal = 0f
    private var camYVal = 0f
    internal var lastElapsedSec = 0f
        private set
    internal var enabled = false

    fun time(): Float = if (enabled) timeState.floatValue else 0f

    fun camX(): Float {
        time()
        return if (enabled) camXVal else 0f
    }

    fun camY(): Float {
        time()
        return if (enabled) camYVal else 0f
    }

    internal fun reset() {
        lastElapsedSec = 0f
        smoothTiltX = 0f
        smoothTiltY = 0f
        camXVal = 0f
        camYVal = 0f
        timeState.floatValue = 0f
    }

    internal fun step(elapsedSec: Float, targetTiltX: Float, targetTiltY: Float) {
        lastElapsedSec = elapsedSec
        smoothTiltX += (targetTiltX - smoothTiltX) * 0.08f
        smoothTiltY += (targetTiltY - smoothTiltY) * 0.08f
        camXVal = (0.46f * sin(elapsedSec * 0.34f) + 0.22f * cos(elapsedSec * 0.19f) + smoothTiltX * 0.55f).coerceIn(-1.15f, 1.15f)
        camYVal = (0.40f * cos(elapsedSec * 0.29f) + 0.18f * sin(elapsedSec * 0.15f) + smoothTiltY * 0.55f).coerceIn(-1.15f, 1.15f)
        timeState.floatValue = elapsedSec
    }
}

@Composable
internal fun rememberWallpaperMotionState(
    enabled: Boolean,
    useTiltSensor: Boolean = true
): WallpaperMotionState {
    val state = remember { WallpaperMotionState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    state.enabled = enabled
    var isStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(enabled, useTiltSensor, lifecycleOwner, context) {
        var sensorAcquired = false
        fun sync(started: Boolean) {
            isStarted = started
            val needSensor = enabled && useTiltSensor && started
            if (needSensor && !sensorAcquired) {
                sensorAcquired = true
                WallpaperTiltSensor.acquire(context)
            } else if (!needSensor && sensorAcquired) {
                sensorAcquired = false
                WallpaperTiltSensor.release()
            }
        }
        val observer = LifecycleEventObserver { source, _ ->
            sync(source.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        sync(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        onDispose {
            if (sensorAcquired) {
                sensorAcquired = false
                WallpaperTiltSensor.release()
            }
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(enabled, isStarted) {
        if (!enabled) {
            state.reset()
            return@LaunchedEffect
        }
        if (!isStarted) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos
                val nextElapsed = state.lastElapsedSec + dt
                state.step(
                    elapsedSec = nextElapsed,
                    targetTiltX = if (useTiltSensor) WallpaperTiltSensor.tiltX else 0f,
                    targetTiltY = if (useTiltSensor) WallpaperTiltSensor.tiltY else 0f
                )
            }
        }
    }

    return state
}
