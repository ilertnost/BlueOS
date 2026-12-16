/*
 * SPDX-FileCopyrightText: 2026 m89wppy (BlueOS)
 * SPDX-License-Identifier: Apache-2.0
 *
 * Part of BlueOS by m89wppy: https://github.com/m89wppy/BlueOS
 * Reusing this code (as it is, changed or renamed)? Keep this notice, copy NOTICE and say
 * "based on BlueOS by m89wppy" with the link in your project's description. See LICENSE.
 */

package org.blueos.arona

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.SystemClock
import android.util.Log
import android.view.Choreographer
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Phone motion for live objects, one per process, sensors on only while someone visible holds it ([acquire]).
 *  - tilt: −1…1 left/right and forward/back, from gravity;
 *  - inertia: [jigX]/[jigY] (dp) — live objects lag behind the phone's motion on a damped spring and come back;
 *    how far = «Сила инерции» (4…40 dp), small motions are cut by a dead zone;
 *  - shake: enough strong direction changes within the last second («Чувствительность»: 8 × 1.8 g … 4 × 0.6 g),
 *    ignored while the step detector counts steps, at most once per 5 s;
 *  - fall: free fall → impact within 1 s («Чувствительность»: 220 ms / 3.0 g … 80 ms / 1.4 g; below 50 the phone
 *    must also lie still after the impact); ignored with the proximity sensor covered (pocket) or during a call.
 * 0.7.1: everything is measured in time, not in samples — the accelerometer comes at a different rate in
 * each process (that is why shaking worked on the lock screen but not in the launcher's widget).
 * Debug: `setprop log.tag.BlueOSMotion DEBUG` prints free falls, impacts and shakes.
 */
object BlueOSMotion : SensorEventListener, Choreographer.FrameCallback {
    interface Listener {
        fun onShake() {}
        fun onFall() {}
    }

    private const val TAG = "BlueOSMotion"
    private const val G = SensorManager.GRAVITY_EARTH
    private const val RING = 512

    /** Smoothed tilt, x: right edge down = +1, y: top away from you = +1. */
    val tilt = FloatArray(2)
    /** Inertia offset in dp (screen axes, y down). */
    var jigX = 0f; private set
    var jigY = 0f; private set

    private lateinit var app: Context
    private val listeners = mutableListOf<Listener>()
    private var sm: SensorManager? = null
    private val grav = FloatArray(3)
    /** The phone's own acceleration without gravity, g, sensor axes (x right, y up); 0.9 chibis throw by it. */
    var linX = 0f; private set
    var linY = 0f; private set
    private var tiltTX = 0f
    private var tiltTY = 0f
    private var vx = 0f
    private var vy = 0f
    private var boostUntil = 0L
    private var lastFrame = 0L
    private var lastStep = 0L
    private var lastShake = 0L
    private var lastFall = 0L
    private var near = false

    // the dominant-axis linear acceleration (g) with its time, for the shake detector
    private val ringV = FloatArray(RING)
    private val ringT = LongArray(RING)
    private var ringPos = 0

    // fall state machine
    private var freeFallSince = 0L
    private var freeFallMin = 9f
    private var impactDeadline = 0L
    private var impactPeak = 0f
    private var stillSince = 0L

    // settings, re-read twice a second (not per sensor event)
    private var cfgAt = 0L
    private var shakeOn = true
    private var shakeSteps = true
    private var shakeBig = true
    private var shakeSens = 50
    private var fallOn = true
    private var fallPocket = true
    private var fallSens = 70
    private var inertiaStr = 50

    private var clients = 0

    /** Main thread. Sensors run while at least one holder is visible; call the returned action to release. */
    fun acquire(context: Context, listener: Listener? = null): () -> Unit {
        app = context.applicationContext
        listener?.let { listeners += it }
        if (clients++ == 0) register()
        var released = false
        return {
            if (!released) {
                released = true
                listener?.let { listeners -= it }
                if (--clients == 0) unregister()
            }
        }
    }

    private fun register() {
        if (sm != null) return
        val m = app.getSystemService(SensorManager::class.java) ?: return
        sm = m
        cfgAt = 0L
        m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { m.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        m.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)?.let { m.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        m.getDefaultSensor(Sensor.TYPE_PROXIMITY)?.let { m.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        lastFrame = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun unregister() {
        sm?.unregisterListener(this)
        sm = null
        Choreographer.getInstance().removeFrameCallback(this)
        jigX = 0f; jigY = 0f; vx = 0f; vy = 0f
        freeFallSince = 0L; impactDeadline = 0L; stillSince = 0L
    }

    private fun config(now: Long) {
        if (now - cfgAt < 500) return
        cfgAt = now
        val cr = app.contentResolver
        shakeOn = BlueOSSettings.on(cr, BlueOSSettings.SHAKE)
        shakeSteps = BlueOSSettings.on(cr, BlueOSSettings.SHAKE_STEPS)
        shakeBig = BlueOSSettings.on(cr, BlueOSSettings.SHAKE_BIG)
        shakeSens = BlueOSSettings.int(cr, BlueOSSettings.SHAKE_SENS).coerceIn(0, 100)
        fallOn = BlueOSSettings.on(cr, BlueOSSettings.FALL)
        fallPocket = BlueOSSettings.on(cr, BlueOSSettings.FALL_POCKET)
        fallSens = BlueOSSettings.int(cr, BlueOSSettings.FALL_SENS).coerceIn(0, 100)
        inertiaStr = BlueOSSettings.int(cr, BlueOSSettings.INERTIA_STR).coerceIn(0, 100)
    }

    private val debug get() = Log.isLoggable(TAG, Log.DEBUG)

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onSensorChanged(e: SensorEvent) {
        val now = SystemClock.uptimeMillis()
        when (e.sensor.type) {
            Sensor.TYPE_STEP_DETECTOR -> lastStep = now
            Sensor.TYPE_PROXIMITY -> near = e.values[0] < e.sensor.maximumRange
            Sensor.TYPE_ACCELEROMETER -> accel(e.values, now)
        }
    }

    private fun accel(a: FloatArray, now: Long) {
        config(now)
        for (i in 0..2) grav[i] = grav[i] * 0.8f + a[i] * 0.2f
        // tilt from gravity (≈ ±30° = full scale), 40° forward is "straight" when holding a phone
        tiltTX = (-grav[0] / (G * 0.5f)).coerceIn(-1f, 1f)
        val pitch = Math.toDegrees(asin((grav[1] / G).coerceIn(-1f, 1f).toDouble())).toFloat()
        tiltTY = ((40f - pitch) / 30f).coerceIn(-1f, 1f)
        linX = (a[0] - grav[0]) / G
        linY = (a[1] - grav[1]) / G

        // shake
        ringV[ringPos] = if (abs(linX) > abs(linY)) linX else linY
        ringT[ringPos] = now
        ringPos = (ringPos + 1) % RING
        if (shakeOn && now - lastShake > 5000 && shakeNow(now)) {
            val walking = shakeSteps && now - lastStep < 2000
            if (debug) Log.d(TAG, "shake (sens $shakeSens)${if (walking) " ignored: steps" else ""}")
            if (!walking) {
                lastShake = now
                if (shakeBig) {
                    boostUntil = now + 1800
                    vx += (if (Math.random() < .5) -1f else 1f) * 260f
                    vy += (Math.random().toFloat() - .5f) * 200f
                }
                listeners.toList().forEach { it.onShake() }
            }
        }
        // fall
        if (fallOn) fall(sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]) / G, now)
    }

    /** ≥ need direction changes of ≥ thr g within the last second. */
    private fun shakeNow(now: Long): Boolean {
        val s = shakeSens / 100f
        val thr = 1.8f - 1.2f * s
        val need = (8f - 4f * s).roundToInt()
        var cross = 0
        var last = 0f
        for (i in 0 until RING) {
            val k = (ringPos + i) % RING                         // oldest first
            if (now - ringT[k] > 1000) continue
            val v = ringV[k]
            if (abs(v) < thr) continue
            val sg = sign(v)
            if (last != 0f && sg != last) cross++
            last = sg
        }
        return cross >= need
    }

    private fun fall(m: Float, now: Long) {
        val s = fallSens / 100f
        val ffThr = 0.3f + 0.25f * s                              // "weightless" below this, g
        val ffMin = (220f - 140f * s).toLong()                    // for at least this long, ms
        val hit = 3.0f - 1.6f * s                                 // then an impact of at least this, g
        val needStill = s < 0.5f                                  // low sensitivity: must lie still afterwards
        when {
            stillSince > 0 -> {
                if (abs(m - 1f) > 0.5f && now - stillSince > 300) {
                    if (debug) Log.d(TAG, "fall: moved again after the impact — not a drop")
                    stillSince = 0
                } else if (now - stillSince > 700) { stillSince = 0; fire(now) }
            }
            impactDeadline > 0 -> {
                impactPeak = maxOf(impactPeak, m)
                if (m >= hit) {
                    if (debug) Log.d(TAG, "fall: impact %.2f g (need %.2f)".format(m, hit))
                    impactDeadline = 0
                    if (needStill) stillSince = now else fire(now)
                } else if (now > impactDeadline) {
                    if (debug) Log.d(TAG, "fall: impact too soft, peak %.2f g (need %.2f)".format(impactPeak, hit))
                    impactDeadline = 0
                }
            }
            m < ffThr -> {
                if (freeFallSince == 0L) { freeFallSince = now; freeFallMin = m }
                freeFallMin = minOf(freeFallMin, m)
            }
            freeFallSince > 0 -> {
                val dur = now - freeFallSince
                freeFallSince = 0
                if (debug && dur >= 50) Log.d(TAG, "free fall %d ms, min %.2f g (need %d ms)".format(dur, freeFallMin, ffMin))
                if (dur >= ffMin) {
                    impactDeadline = now + 1000
                    impactPeak = m
                    if (m >= hit) { impactDeadline = 0; if (needStill) stillSince = now else fire(now) }
                }
            }
        }
    }

    private fun fire(now: Long) {
        if (now - lastFall < 2000) return
        val pocket = fallPocket && (near || app.getSystemService(AudioManager::class.java).mode == AudioManager.MODE_IN_CALL)
        if (debug) Log.d(TAG, "fall!${if (pocket) " ignored: pocket / call" else ""}")
        if (pocket) return
        lastFall = now
        listeners.toList().forEach { it.onFall() }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (sm == null) return
        val dt = if (lastFrame == 0L) 0.016f else ((frameTimeNanos - lastFrame) / 1e9f).coerceIn(0.001f, 0.05f)
        lastFrame = frameTimeNanos
        val k = 1f - kotlin.math.exp(-dt * 5f)
        tilt[0] += (tiltTX - tilt[0]) * k
        tilt[1] += (tiltTY - tilt[1]) * k
        // inertia spring; «Сила инерции» 0…100 → up to 4…40 dp, a smaller dead zone when stronger
        val s = inertiaStr / 100f
        val dead = 0.25f - 0.12f * s
        var ax = linX
        var ay = linY
        val mag = hypot(ax, ay)
        val f = if (mag > dead) (mag - dead) / mag else 0f
        ax *= f; ay *= f
        val boost = if (SystemClock.uptimeMillis() < boostUntil) 2.4f else 1f
        val gain = (2f + 16f * s) * boost
        val lim = (4f + 36f * s) * boost
        // the phone accelerates right/up → objects lag left/down (screen y is down, sensor y is up)
        vx += (-jigX * 140f - vx * 8f - ax * gain * 140f) * dt
        vy += (-jigY * 140f - vy * 8f + ay * gain * 140f) * dt
        jigX = (jigX + vx * dt).coerceIn(-lim, lim)
        jigY = (jigY + vy * dt).coerceIn(-lim, lim)
        Choreographer.getInstance().postFrameCallback(this)
    }
}

/**
 * 0.8: the music's spectrum for what draws it outside the widgets — the wallpaper's equalizer, the halo's pulse.
 * Filled in SystemUI (BlueOSMusicPulse, from the visualizer service) only while one of them is on, the screen is on
 * and music plays; smoothed like the widgets' bars (quick rise, slow fall). Readers may see a half-written frame — it's
 * only bar heights.
 */
object BlueOSBeat {
    const val BANDS = 32

    /** 0…1 per band, low to high. */
    @JvmField val shown = FloatArray(BANDS)

    /** Music is playing and someone listens. */
    @Volatile @JvmField var playing = false

    /** 0…1: the low end (kick, bass) — for pulses. */
    @Volatile @JvmField var energy = 0f

    /** The wallpaper wants to know where the lock screen's clock block ends («Волна под часами»). */
    @Volatile @JvmField var wantTopBlock = false

    /** Screen px: the lock screen's clock, greeting and date together; set by the lock screen while [wantTopBlock]. */
    @Volatile @JvmField var topBlock: android.graphics.RectF? = null

    private val listeners = java.util.concurrent.CopyOnWriteArrayList<Runnable>()

    fun addListener(r: Runnable) { listeners += r }
    fun removeListener(r: Runnable) { listeners -= r }

    /** [playing] changed (or the bars fell back to rest). */
    fun changed() = listeners.forEach { it.run() }

    /** Still something to draw: playing, or the bars still falling. */
    val visible get() = playing || energy > 0.004f || shown.any { it > 0.004f }

    /** The shown level at [f] (0…1, low to high), between the bands. */
    fun level(f: Float): Float {
        val x = f.coerceIn(0f, 1f) * (BANDS - 1)
        val i = x.toInt()
        val j = minOf(BANDS - 1, i + 1)
        return shown[i] + (shown[j] - shown[i]) * (x - i)
    }
}

/**
 * 0.8: whether a live view is really on the screen. isShown stays true on another home screen page and under
 * «Все приложения» (the home screen only fades out): Arona on page 2 kept animating 60 times a second there, and every
 * frame of hers made the launcher redraw the page in view (and SurfaceFlinger re-blur every widget and icon) — idle,
 * the launcher drew 600 frames in 10 s. Main thread only.
 */
object BlueOSOnScreen {
    private val loc = IntArray(2)
    private var lastIdleBucket = -1L
    private var lastIdleFrameNs = 0L

    /**
     * Phase-locked ~30 fps idle gate shared by all home-screen animations so they invalidate on
     * the exact same VSync (aligned across processes via frameTimeNanos / 33_333_333L).
     */
    @JvmStatic
    fun phaseBucket30(frameTimeNanos: Long): Long = ((frameTimeNanos + 8_333_333L) / 16_666_667L) ushr 1

    @JvmStatic
    fun phaseBucket15(frameTimeNanos: Long): Long = phaseBucket30(frameTimeNanos) ushr 1

    @JvmStatic
    fun idleTick(frameTimeNanos: Long): Boolean {
        val bucket = phaseBucket30(frameTimeNanos)
        if (bucket == lastIdleBucket) return false
        lastIdleBucket = bucket
        return true
    }

    /** True for every caller within the same VSync as the latest [idleTick] trigger. */
    @JvmStatic
    fun idleFrame(frameTimeNanos: Long): Boolean {
        if (frameTimeNanos == lastIdleFrameNs) return true
        val bucket = phaseBucket30(frameTimeNanos)
        if (bucket != lastIdleBucket) {
            lastIdleBucket = bucket
            lastIdleFrameNs = frameTimeNanos
            return true
        }
        return false
    }

    @JvmStatic
    fun visible(v: android.view.View): Boolean {
        if (!v.isShown || v.width == 0 || v.height == 0) return false
        val root = v.rootView
        // Pause launcher idle animations while another focusable window (e.g. NotificationShade)
        // sits over the home screen so SurfaceFlinger doesn't re-blur the launcher behind it.
        if (root.context.packageName == "com.android.launcher3" && !v.hasWindowFocus()) return false
        v.getLocationInWindow(loc)
        if (loc[0] >= root.width || loc[0] + v.width <= 0 || loc[1] >= root.height || loc[1] + v.height <= 0) return false
        var p: android.view.View? = v
        while (p != null) {
            if (p.alpha < 0.004f) return false
            p = p.parent as? android.view.View
        }
        return true
    }

    /**
     * Moves [v] only by a visible amount: a new translation each frame — even 0.01 px from the spring — is a new frame
     * of the whole window. Back to exactly 0 always.
     */
    @JvmStatic
    fun nudge(v: android.view.View, x: Float, y: Float) {
        if (abs(v.translationX - x) >= MIN_PX || (x == 0f && v.translationX != 0f)) v.translationX = x
        if (abs(v.translationY - y) >= MIN_PX || (y == 0f && v.translationY != 0f)) v.translationY = y
    }

    /** Below a quarter of a pixel a move can't be seen. */
    const val MIN_PX = 0.25f
}


// === BlueOS 1.1: App Animation Profiles (System, One UI, iOS) ===

/**
 * Unified animation profile registry for BlueOS 1.1.
 * Shared across Launcher3QuickStep and ThemePicker via BlueOSAronaLib.
 *
 * Styles:
 *   0 — System (stock AOSP / LineageOS 24.0 untouched)
 *   5 — One UI (BlueOS original imitation: 450ms launch, restrained workspace recession, 480ms return)
 *   6 — iOS (BlueOS original Apple-spring imitation: 460ms zoom, 520ms velocity-inheriting return)
 */
class BlueOSAnimProfile private constructor(
    @JvmField val id: Int,
    @JvmField val isCustom: Boolean,
    @JvmField val openDurationMs: Long,
    @JvmField val openInterpolator: android.view.animation.Interpolator,
    @JvmField val openXInterpolator: android.view.animation.Interpolator,
    @JvmField val openCornerInterpolator: android.view.animation.Interpolator,
    @JvmField val openIconFadeMode: Int,
    @JvmField val homeScale: Float,
    @JvmField val homePushDurationMs: Long,
    @JvmField val homePushInterpolator: android.view.animation.Interpolator,
    @JvmField val closeStiffnessX: Float,
    @JvmField val closeDampingX: Float,
    @JvmField val closeStiffnessY: Float,
    @JvmField val closeDampingY: Float,
    @JvmField val closeScaleStiffness: Float,
    @JvmField val closeScaleDamping: Float,
    @JvmField val closeWindowAlphaEnd: Float,
    @JvmField val revealDurationMs: Long,
    @JvmField val revealInterpolator: android.view.animation.Interpolator,
    @JvmField val revealFadeDurationMs: Long,
    @JvmField val wallpaperOpenDurationMs: Long,
    @JvmField val wallpaperOpenInterpolator: android.view.animation.Interpolator,
    @JvmField val wallpaperCloseDurationMs: Long,
    @JvmField val wallpaperCloseInterpolator: android.view.animation.Interpolator,
    @JvmField val fallbackCloseDurationMs: Int,
) {
    fun scaledOpenDuration(context: Context): Long =
        kotlin.math.max(120L, kotlin.math.round(openDurationMs * launchSpeedScale(context)).toLong())

    fun scaledHomePushDuration(context: Context): Long =
        kotlin.math.max(120L, kotlin.math.round(homePushDurationMs * launchSpeedScale(context)).toLong())

    fun scaledRevealDuration(context: Context): Long =
        kotlin.math.max(180L, kotlin.math.round(revealDurationMs * closeSpeedScale(context)).toLong())

    fun scaledRevealFadeDuration(context: Context): Long =
        kotlin.math.max(60L, kotlin.math.round(revealFadeDurationMs * closeSpeedScale(context)).toLong())

    fun scaledWallpaperOpenDuration(context: Context): Long =
        kotlin.math.max(150L, kotlin.math.round(wallpaperOpenDurationMs * launchSpeedScale(context)).toLong())

    fun scaledWallpaperCloseDuration(context: Context): Long =
        kotlin.math.max(220L, kotlin.math.round(wallpaperCloseDurationMs * closeSpeedScale(context)).toLong())

    fun scaledFallbackCloseDuration(context: Context): Int =
        kotlin.math.max(120, kotlin.math.round(fallbackCloseDurationMs * closeSpeedScale(context)).toInt())

    /**
     * Returns an interpolator mapping overall open progress [0..1] to icon fade-out progress [0..1]
     * (1 = icon fully faded out, app fully opaque).
     */
    fun openIconAlphaInterpolator(launchDurationMs: Long): android.view.animation.Interpolator = when (openIconFadeMode) {
        ICON_FADE_ONE_UI -> ONE_UI_ALPHA
        ICON_FADE_IOS -> IOS_ALPHA
        else -> android.view.animation.Interpolator { p ->
            val start = 25f / kotlin.math.max(1L, launchDurationMs)
            val span = 50f / kotlin.math.max(1L, launchDurationMs)
            ((p - start) / span).coerceIn(0f, 1f)
        }
    }

    /**
     * Smooth window alpha during gesture/button close into icon (fallback paths).
     */
    fun closeWindowAlpha(progress: Float): Float {
        val start = when (id) {
            STYLE_ONE_UI -> 0.49f
            STYLE_IOS -> 0.55f
            else -> 0.14f
        }
        val end = closeWindowAlphaEnd
        if (progress <= start) return 1f
        if (progress >= end) return 0f
        val t = (progress - start) / (end - start)
        return 1f - t * t * (3f - 2f * t)
    }

    companion object {
        const val STYLE_SYSTEM = 0
        const val STYLE_ONE_UI = 5
        const val STYLE_IOS = 6

        const val ICON_FADE_STOCK = 0
        private const val ICON_FADE_ONE_UI = 5
        private const val ICON_FADE_IOS = 6

        private val LINEAR_INTERP = android.view.animation.LinearInterpolator()

        private fun iconDissolve(start: Float, span: Float) =
            android.view.animation.Interpolator { progress ->
                val t = ((progress - start) / span).coerceIn(0f, 1f)
                t * t * (3f - 2f * t)
            }

        @JvmField
        val SYSTEM = BlueOSAnimProfile(
            id = STYLE_SYSTEM,
            isCustom = false,
            openDurationMs = 500L,
            openInterpolator = LINEAR_INTERP,
            openXInterpolator = LINEAR_INTERP,
            openCornerInterpolator = LINEAR_INTERP,
            openIconFadeMode = ICON_FADE_STOCK,
            homeScale = 0.85f,
            homePushDurationMs = 350L,
            homePushInterpolator = LINEAR_INTERP,
            closeStiffnessX = 450f,
            closeDampingX = 0.965f,
            closeStiffnessY = 400f,
            closeDampingY = 0.95f,
            closeScaleStiffness = 500f,
            closeScaleDamping = 0.99f,
            closeWindowAlphaEnd = 0.85f,
            revealDurationMs = 1000L,
            revealInterpolator = LINEAR_INTERP,
            revealFadeDurationMs = 200L,
            wallpaperOpenDurationMs = 500L,
            wallpaperOpenInterpolator = LINEAR_INTERP,
            wallpaperCloseDurationMs = 1000L,
            wallpaperCloseInterpolator = LINEAR_INTERP,
            fallbackCloseDurationMs = 250,
        )

        // The launcher owns the direct icon morph (BlueOSOneUiMotion / BlueOSIosMotion).
        // These standard Bezier curves support widget, interrupted, predictive back
        // and non-icon launch/return paths.
        private val ONE_UI_OPEN = android.view.animation.PathInterpolator(0.22f, 0.25f, 0f, 1f)
        private val ONE_UI_ALPHA = iconDissolve(0.025f, 0.19f)
        private val ONE_UI_REVEAL = android.view.animation.PathInterpolator(0.32f, 0.54f, 0.02f, 1f)

        @JvmField
        val ONE_UI = BlueOSAnimProfile(
            id = STYLE_ONE_UI,
            isCustom = true,
            openDurationMs = 450L,
            openInterpolator = ONE_UI_OPEN,
            openXInterpolator = ONE_UI_OPEN,
            openCornerInterpolator = android.view.animation.PathInterpolator(0.28f, 0.32f, 0.14f, 1f),
            openIconFadeMode = ICON_FADE_ONE_UI,
            homeScale = 0.964f,
            homePushDurationMs = 450L,
            homePushInterpolator = ONE_UI_OPEN,
            closeStiffnessX = 340f,
            closeDampingX = 0.87f,
            closeStiffnessY = 320f,
            closeDampingY = 0.88f,
            closeScaleStiffness = 390f,
            closeScaleDamping = 0.94f,
            closeWindowAlphaEnd = 0.88f,
            revealDurationMs = 480L,
            revealInterpolator = ONE_UI_REVEAL,
            revealFadeDurationMs = 145L,
            wallpaperOpenDurationMs = 450L,
            wallpaperOpenInterpolator = ONE_UI_OPEN,
            wallpaperCloseDurationMs = 480L,
            wallpaperCloseInterpolator = ONE_UI_REVEAL,
            fallbackCloseDurationMs = 480,
        )

        private val IOS_OPEN = android.view.animation.PathInterpolator(0.14f, 0.84f, 0.18f, 1f)
        private val IOS_ALPHA = iconDissolve(0.02f, 0.15f)
        private val IOS_REVEAL = android.view.animation.PathInterpolator(0.18f, 0.88f, 0.20f, 1f)

        @JvmField
        val IOS = BlueOSAnimProfile(
            id = STYLE_IOS,
            isCustom = true,
            openDurationMs = 460L,
            openInterpolator = IOS_OPEN,
            openXInterpolator = android.view.animation.PathInterpolator(0.12f, 0.86f, 0.16f, 1f),
            openCornerInterpolator = android.view.animation.PathInterpolator(0.20f, 0.82f, 0.18f, 1f),
            openIconFadeMode = ICON_FADE_IOS,
            homeScale = 0.875f,
            homePushDurationMs = 460L,
            homePushInterpolator = IOS_OPEN,
            closeStiffnessX = 340f,
            closeDampingX = 0.89f,
            closeStiffnessY = 305f,
            closeDampingY = 0.88f,
            closeScaleStiffness = 460f,
            closeScaleDamping = 0.87f,
            closeWindowAlphaEnd = 0.86f,
            revealDurationMs = 520L,
            revealInterpolator = IOS_REVEAL,
            revealFadeDurationMs = 150L,
            wallpaperOpenDurationMs = 460L,
            wallpaperOpenInterpolator = IOS_OPEN,
            wallpaperCloseDurationMs = 520L,
            wallpaperCloseInterpolator = IOS_REVEAL,
            fallbackCloseDurationMs = 520,
        )

        @JvmStatic
        fun currentForOpening(context: Context): BlueOSAnimProfile = current(context)

        @JvmStatic
        fun byId(id: Int): BlueOSAnimProfile = when (id) {
            STYLE_ONE_UI -> ONE_UI
            STYLE_IOS -> IOS
            else -> SYSTEM
        }

        @JvmStatic
        fun current(context: Context): BlueOSAnimProfile {
            val id = BlueOSSettings.int(context.contentResolver, BlueOSSettings.APP_TRANSITION_STYLE)
            return byId(id)
        }

        @JvmStatic
        fun launchSpeedScale(context: Context): Float = when (
            BlueOSSettings.int(context.contentResolver, BlueOSSettings.APP_TRANSITION_SPEED)
        ) {
            1 -> 0.80f
            2 -> 0.60f
            else -> 1.0f
        }

        @JvmStatic
        fun closeSpeedScale(context: Context): Float = launchSpeedScale(context)

        @JvmStatic
        fun stiffnessScale(context: Context): Float {
            val s = closeSpeedScale(context)
            return 1f / (s * s)
        }

        @JvmStatic
        fun isBlurEnabled(context: Context): Boolean =
            BlueOSSettings.on(context.contentResolver, BlueOSSettings.APP_TRANSITION_BLUR)
    }
}


/**
 * Lightweight state & event bridge between SystemUI's [BlueOSDynamicIsland] and Launcher3.
 * Lets closing apps associated with an active Dynamic Island source (music player, timer/clock,
 * active call) spring smoothly straight into the island pill (or secondary bubble) and trigger
 * a tactile absorb bounce on arrival.
 */
object BlueOSIslandBridge {
    const val KEY_STATE = "blueos_island_live_state"
    const val ACTION_ABSORB = "org.blueos.intent.action.ISLAND_ABSORB"
    const val EXTRA_TARGET = "target"
    const val EXTRA_PKG = "pkg"
    const val TARGET_PRIMARY = "primary"
    const val TARGET_SECONDARY = "secondary"

    data class IslandCloseTarget(
        @JvmField val rect: android.graphics.RectF,
        @JvmField val cornerRadius: Float,
        @JvmField val isSecondary: Boolean,
        @JvmField val pkg: String,
    )

    private data class Snapshot(
        val rotation: Int,
        val visible: Boolean,
        val primaryRect: android.graphics.RectF,
        val primaryPkgs: Set<String>,
        val secondaryRect: android.graphics.RectF?,
        val secondaryPkgs: Set<String>,
    )

    @Volatile private var lastPublished: String? = null
    @Volatile private var cachedRaw: String? = null
    @Volatile private var cachedSnap: Snapshot? = null
    @Volatile private var observerRegistered = false

    @JvmStatic
    fun publish(
        context: Context,
        rotation: Int,
        visible: Boolean,
        primaryRect: android.graphics.RectF?,
        primaryPkgs: Collection<String>,
        secondaryRect: android.graphics.RectF?,
        secondaryPkgs: Collection<String>,
    ) {
        val encoded = if (!visible || primaryRect == null || primaryRect.width() < 4f || primaryRect.height() < 4f) {
            ""
        } else {
            val pRectStr = "${primaryRect.left.roundToInt()},${primaryRect.top.roundToInt()},${primaryRect.right.roundToInt()},${primaryRect.bottom.roundToInt()}"
            val pPkgStr = primaryPkgs.asSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(",")
            val sRectStr = if (secondaryRect != null && secondaryRect.width() >= 4f && secondaryRect.height() >= 4f) {
                "${secondaryRect.left.roundToInt()},${secondaryRect.top.roundToInt()},${secondaryRect.right.roundToInt()},${secondaryRect.bottom.roundToInt()}"
            } else ""
            val sPkgStr = secondaryPkgs.asSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(",")
            if (pPkgStr.isEmpty() && sPkgStr.isEmpty()) "" else "$rotation|1|$pRectStr|$pPkgStr|$sRectStr|$sPkgStr"
        }
        if (encoded == lastPublished) return
        lastPublished = encoded
        try {
            android.provider.Settings.Secure.putString(context.contentResolver, KEY_STATE, encoded)
        } catch (_: Throwable) {}
    }

    @JvmStatic
    fun clear(context: Context) {
        if (lastPublished == "") return
        lastPublished = ""
        try {
            android.provider.Settings.Secure.putString(context.contentResolver, KEY_STATE, "")
        } catch (_: Throwable) {}
    }

    private fun ensureObserver(context: Context) {
        if (observerRegistered) return
        synchronized(this) {
            if (observerRegistered) return
            val app = context.applicationContext ?: context
            try {
                val cr = app.contentResolver
                val obs = object : android.database.ContentObserver(
                    android.os.Handler(android.os.Looper.getMainLooper())
                ) {
                    override fun onChange(selfChange: Boolean) {
                        val raw = try {
                            android.provider.Settings.Secure.getString(cr, KEY_STATE) ?: ""
                        } catch (_: Throwable) { "" }
                        cachedRaw = raw
                        cachedSnap = parse(raw)
                    }
                }
                cr.registerContentObserver(
                    android.provider.Settings.Secure.getUriFor(KEY_STATE), false, obs
                )
                val initial = try {
                    android.provider.Settings.Secure.getString(cr, KEY_STATE) ?: ""
                } catch (_: Throwable) { "" }
                cachedRaw = initial
                cachedSnap = parse(initial)
                observerRegistered = true
            } catch (_: Throwable) {}
        }
    }

    private fun parseRect(s: String): android.graphics.RectF? {
        if (s.isEmpty()) return null
        val p = s.split(',')
        if (p.size != 4) return null
        val l = p[0].toFloatOrNull() ?: return null
        val t = p[1].toFloatOrNull() ?: return null
        val r = p[2].toFloatOrNull() ?: return null
        val b = p[3].toFloatOrNull() ?: return null
        if (r - l < 4f || b - t < 4f) return null
        return android.graphics.RectF(l, t, r, b)
    }

    private fun parse(raw: String): Snapshot? {
        if (raw.isEmpty()) return null
        val parts = raw.split('|')
        if (parts.size < 6) return null
        val rot = parts[0].toIntOrNull() ?: return null
        if (parts[1] != "1") return null
        val pRect = parseRect(parts[2]) ?: return null
        val pPkgs = if (parts[3].isEmpty()) emptySet() else parts[3].split(',').filter { it.isNotEmpty() }.toSet()
        val sRect = parseRect(parts[4])
        val sPkgs = if (parts[5].isEmpty()) emptySet() else parts[5].split(',').filter { it.isNotEmpty() }.toSet()
        if (pPkgs.isEmpty() && sPkgs.isEmpty()) return null
        return Snapshot(rot, true, pRect, pPkgs, sRect, sPkgs)
    }

    @JvmStatic
    fun resolveTarget(context: Context, packageName: String?, currentRotation: Int): IslandCloseTarget? {
        if (packageName.isNullOrEmpty()) return null
        val cr = context.contentResolver
        if (!BlueOSSettings.on(cr, BlueOSSettings.ISLAND_ON)) return null
        ensureObserver(context)
        val snap = if (observerRegistered) {
            cachedSnap
        } else {
            val raw = try {
                android.provider.Settings.Secure.getString(cr, KEY_STATE) ?: ""
            } catch (_: Throwable) { "" }
            if (raw != cachedRaw) {
                cachedRaw = raw
                cachedSnap = parse(raw)
            }
            cachedSnap
        } ?: return null

        if (!snap.visible || snap.rotation != currentRotation) return null
        if (packageName in snap.primaryPkgs) {
            val r = android.graphics.RectF(snap.primaryRect)
            return IslandCloseTarget(r, kotlin.math.min(r.width(), r.height()) * 0.5f, false, packageName)
        }
        if (packageName in snap.secondaryPkgs) {
            val sr = snap.secondaryRect
            if (sr != null) {
                val r = android.graphics.RectF(sr)
                return IslandCloseTarget(r, kotlin.math.min(r.width(), r.height()) * 0.5f, true, packageName)
            }
            val r = android.graphics.RectF(snap.primaryRect)
            return IslandCloseTarget(r, kotlin.math.min(r.width(), r.height()) * 0.5f, false, packageName)
        }
        return null
    }

    @JvmStatic
    fun notifyAbsorb(context: Context, isSecondary: Boolean, packageName: String) {
        try {
            val i = android.content.Intent(ACTION_ABSORB)
                .setPackage("com.android.systemui")
                .putExtra(EXTRA_TARGET, if (isSecondary) TARGET_SECONDARY else TARGET_PRIMARY)
                .putExtra(EXTRA_PKG, packageName)
            context.sendBroadcast(i)
        } catch (_: Throwable) {}
    }
}
