package com.velmoria.autofarm

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

enum class TargetPlace(
    val displayName: String,
    val defaultIntervalMs: Long,
    val anglesDeg: List<Double>
) {
    THE_KEEPERS(
        displayName = "The Keepers",
        defaultIntervalMs = 1500L,
        anglesDeg = listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)
    ),
    GRAVEYARD(
        displayName = "Graveyard",
        defaultIntervalMs = 1600L,
        anglesDeg = listOf(-90.0, -45.0, 0.0, 45.0, 180.0, 225.0)
    ),
    MURKMIRE(
        displayName = "Murkmire",
        defaultIntervalMs = 1450L,
        anglesDeg = listOf(0.0, 90.0, 180.0, -90.0, 45.0, 135.0)
    ),
    CUSTOM(
        displayName = "Özel Bölge (8 Yön)",
        defaultIntervalMs = 1500L,
        anglesDeg = listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)
    )
}

data class FarmConfig(
    val walkEnabled: Boolean = true,
    val targetPlace: TargetPlace = TargetPlace.THE_KEEPERS,
    val walkX: Float = 145f,
    val walkY: Float = 760f,
    val walkIntervalMs: Long = 1500L,

    val enterCaveEnabled: Boolean = true,
    val enterCaveX: Float = 820f,
    val enterCaveY: Float = 650f,
    val enterCaveCooldownMs: Long = 2500L,

    val attackX: Float = 910f,
    val attackY: Float = 780f,
    val attackIntervalMs: Long = 450L,

    val ultiX: Float = 760f,
    val ultiY: Float = 560f,
    val ultiIntervalMs: Long = 3200L,

    val smallPotX: Float = 430f,
    val smallPotY: Float = 885f,
    val potCooldownMs: Long = 1800L,

    val hpBarStartX: Float = 438f,
    val hpBarEndX: Float = 562f,
    val hpBarY: Float = 682f,
    val hpThresholdPct: Int = 65
)

class AutoTapService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    var isRunning = false
        private set

    var statusNote: String = "Hazır"
        private set

    private var lastAttackMs = 0L
    private var lastWalkMs = 0L
    private var lastUltiMs = 0L
    private var lastPotMs = 0L
    private var lastEnterMs = 0L
    private var actionBusyUntilMs = 0L
    private var walkStepIndex = 0
    private var lastEnterAvgColor: Int? = null
    private val hpHistory = ArrayDeque<Int>(3)

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        stopLoop()
        if (instance == this) instance = null
        super.onDestroy()
    }

    fun setWalkEnabledRuntime(enabled: Boolean) {
        config = config.copy(walkEnabled = enabled)
        if (!enabled) {
            statusNote = "Yürüme kapalı"
        }
    }

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return

            val now = System.currentTimeMillis()
            val metrics = resources.displayMetrics
            val width = metrics.widthPixels.toFloat()
            val height = metrics.heightPixels.toFloat()
            val cfg = config

            val rawHpPct = estimateHpPercentage(cfg)
            val hpPct = updateSmoothedHp(rawHpPct)
            val hpLabel = if (hpPct != null) "Can %$hpPct" else "Can ?"

            if (now < actionBusyUntilMs) {
                statusNote = if (cfg.walkEnabled) "$hpLabel · ${cfg.targetPlace.displayName}" else "$hpLabel · Yürü Kapalı"
                handler.postDelayed(this, 100L)
                return
            }

            // 1. Öncelik: Can azalınca en küçük pot
            val effectivePotCooldown = if (hpPct != null && hpPct < (cfg.hpThresholdPct / 2)) {
                (cfg.potCooldownMs * 0.75).toLong().coerceAtLeast(600L)
            } else {
                cfg.potCooldownMs
            }

            if (hpPct != null && hpPct <= cfg.hpThresholdPct && (now - lastPotMs >= effectivePotCooldown)) {
                tap((cfg.smallPotX / 1000f) * width, (cfg.smallPotY / 1000f) * height)
                lastPotMs = now
                actionBusyUntilMs = now + 150L
                statusNote = "Küçük Pot (%$hpPct)"
                handler.postDelayed(this, 120L)
                return
            }

            // 2. Öncelik: Mağara / Zindan / Giriş butonu algılama ve tıklama
            if (cfg.enterCaveEnabled && (now - lastEnterMs >= cfg.enterCaveCooldownMs) && isEnterButtonVisible(cfg)) {
                tap((cfg.enterCaveX / 1000f) * width, (cfg.enterCaveY / 1000f) * height)
                lastEnterMs = now
                actionBusyUntilMs = now + 220L
                statusNote = "Giriş basıldı (${cfg.targetPlace.displayName})"
                handler.postDelayed(this, 140L)
                return
            }

            // 3. Öncelik: Ulti / Yetenek
            if (now - lastUltiMs >= cfg.ultiIntervalMs) {
                tap((cfg.ultiX / 1000f) * width, (cfg.ultiY / 1000f) * height)
                lastUltiMs = now
                actionBusyUntilMs = now + 160L
                statusNote = "$hpLabel · Ulti"
                handler.postDelayed(this, 120L)
                return
            }

            // 4. Öncelik: Saldırı
            if (now - lastAttackMs >= cfg.attackIntervalMs) {
                tap((cfg.attackX / 1000f) * width, (cfg.attackY / 1000f) * height)
                lastAttackMs = now
                actionBusyUntilMs = now + 120L
                statusNote = if (cfg.walkEnabled) "$hpLabel · ${cfg.targetPlace.displayName}" else "$hpLabel · Yürü Kapalı"
                handler.postDelayed(this, 120L)
                return
            }

            // 5. Öncelik: Seçilen bölgeye göre oto yürüme (yalnızca yürümeyi aç/kapa anahtarı açıksa)
            if (cfg.walkEnabled && (now - lastWalkMs >= cfg.walkIntervalMs)) {
                val angles = cfg.targetPlace.anglesDeg
                val angleDeg = angles[walkStepIndex % angles.size]
                walkStepIndex++

                val rad = Math.toRadians(angleDeg)
                val radiusNorm = 56f
                val startX = ((cfg.walkX / 1000f) * width).coerceIn(1f, width - 2f)
                val startY = ((cfg.walkY / 1000f) * height).coerceIn(1f, height - 2f)
                val endX = ((cfg.walkX + (cos(rad) * radiusNorm).toFloat()).coerceIn(0f, 1000f) / 1000f) * width
                val endY = ((cfg.walkY + (sin(rad) * radiusNorm).toFloat()).coerceIn(0f, 1000f) / 1000f) * height

                val durationMs = 580L
                dragJoystick(startX, startY, endX, endY, durationMs)
                lastWalkMs = now
                actionBusyUntilMs = now + durationMs + 80L
                statusNote = "$hpLabel · ${cfg.targetPlace.displayName}"
            } else {
                statusNote = if (cfg.walkEnabled) "$hpLabel · ${cfg.targetPlace.displayName}" else "$hpLabel · Yürü Kapalı"
            }

            handler.postDelayed(this, 120L)
        }
    }

    private fun updateSmoothedHp(rawHpPct: Int?): Int? {
        if (rawHpPct == null) {
            hpHistory.clear()
            return null
        }
        if (hpHistory.size >= 3) {
            hpHistory.removeFirst()
        }
        hpHistory.addLast(rawHpPct)
        return hpHistory.average().roundToInt().coerceIn(0, 100)
    }

    private fun isEnterButtonVisible(cfg: FarmConfig): Boolean {
        val captureService = ScreenCaptureService.instance ?: return false
        val avgPixel = captureService.sampleAverageNormalizedColor(cfg.enterCaveX, cfg.enterCaveY) ?: return false

        val r = Color.red(avgPixel)
        val g = Color.green(avgPixel)
        val b = Color.blue(avgPixel)
        val brightness = (r + g + b) / 3
        val saturationSpread = max(r, max(g, b)) - minOf(r, minOf(g, b))

        val looksLikeActiveButton = brightness >= 100 && (saturationSpread >= 30 || brightness >= 170)

        val prev = lastEnterAvgColor
        lastEnterAvgColor = avgPixel
        val changedFromEmpty = prev != null && (
            abs(Color.red(prev) - r) + abs(Color.green(prev) - g) + abs(Color.blue(prev) - b) > 85
        )

        return looksLikeActiveButton && changedFromEmpty
    }

    private fun estimateHpPercentage(cfg: FarmConfig): Int? {
        val captureService = ScreenCaptureService.instance ?: return null
        if (cfg.hpBarEndX <= cfg.hpBarStartX) return null

        val sampleCount = 11
        var activeSamples = 0
        var validSamples = 0

        for (i in 0 until sampleCount) {
            val frac = i.toFloat() / (sampleCount - 1).toFloat()
            val sx = cfg.hpBarStartX + (cfg.hpBarEndX - cfg.hpBarStartX) * frac
            val pixel = captureService.sampleNormalizedPixel(sx, cfg.hpBarY) ?: continue
            validSamples++

            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)

            val isRedHp = r >= 135 && g <= 95 && b <= 95 && (r - g) >= 55 && (r - b) >= 55
            if (isRedHp) {
                activeSamples++
            }
        }

        // Hiç kırmızı yoksa can barı görünmüyor demektir (%0 sayma)
        if (validSamples < (sampleCount / 2) || activeSamples == 0) return null
        return ((activeSamples.toFloat() / validSamples.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun startLoop() {
        if (isRunning) return
        handler.removeCallbacks(loopRunnable)
        isRunning = true
        lastAttackMs = 0L
        lastWalkMs = 0L
        lastUltiMs = 0L
        lastPotMs = 0L
        lastEnterMs = 0L
        actionBusyUntilMs = 0L
        walkStepIndex = 0
        lastEnterAvgColor = null
        hpHistory.clear()
        statusNote = "Başladı · ${config.targetPlace.displayName}"
        handler.post(loopRunnable)
    }

    fun stopLoop() {
        isRunning = false
        handler.removeCallbacks(loopRunnable)
        actionBusyUntilMs = 0L
        statusNote = "Durduruldu"
    }

    private fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 65L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    private fun dragJoystick(startX: Float, startY: Float, endX: Float, endY: Float, durationMs: Long) {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {
        stopLoop()
    }

    companion object {
        var instance: AutoTapService? = null
        var config: FarmConfig = FarmConfig()
    }
}
