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
    MURKMIRE("Murkmire", 950L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)),
    MIRROR_LAKE("Mirror Lake", 950L, listOf(0.0, 90.0, 180.0, -90.0)),
    MOSSY_HOLLOW("Mossy Hollow", 1000L, listOf(180.0, 135.0, 90.0, 45.0, 0.0)),
    WHISPERING_WOODS("Whispering Woods", 950L, listOf(-45.0, 0.0, 45.0, 90.0, 180.0)),
    SPIDERROOT_BURROW("Spiderroot Burrow", 1000L, listOf(90.0, 135.0, 180.0, 225.0)),
    BLIGHTED_GROVE("Blighted Grove", 950L, listOf(0.0, 45.0, 90.0, 180.0)),
    THE_COLOSSEUM("The Colosseum", 900L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)),
    HALL_OF_ORDERS("Hall of Orders", 950L, listOf(-90.0, 0.0, 90.0, 180.0)),
    WAYFARERS_ROW("Wayfarer's Row", 950L, listOf(0.0, 180.0, 90.0, -90.0)),
    VELMOR_CELLARS("Velmor Cellars", 1000L, listOf(90.0, 0.0, 180.0, -90.0)),
    VELMORS_KEEP("Velmor's Keep", 950L, listOf(-90.0, -45.0, 0.0, 45.0, 90.0)),
    REST_HARBOR("Rest Harbor", 1000L, listOf(90.0, 135.0, 180.0, 0.0)),
    PYRAMID_OF_RAKHET("Pyramid of Rakhet", 950L, listOf(-90.0, -45.0, 0.0, 45.0, 180.0)),
    CRIMSON_SANDS("Crimson Sands", 900L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)),
    THE_BLOOD_OBELISK("The Blood Obelisk", 950L, listOf(-45.0, 45.0, 135.0, 225.0)),
    RAIDER_CAMP("Raider Camp", 950L, listOf(0.0, 90.0, 180.0, -90.0)),
    THE_RIDDLE_MAZE("The Riddle Maze", 1000L, listOf(0.0, 90.0, 0.0, -90.0, 180.0)),
    GATE_OF_UMBREVALE("Gate of Umbrevale", 950L, listOf(180.0, -90.0, 0.0, 90.0)),
    FROSTFANG_GLACIER("Frostfang Glacier", 950L, listOf(-90.0, -45.0, 0.0, 180.0, 225.0)),
    RIMEFANG_CAVERNS("Rimefang Caverns", 1000L, listOf(180.0, 225.0, -90.0, 0.0)),
    CLOCKWORK_HALLS("Clockwork Halls", 950L, listOf(0.0, 90.0, 180.0, -90.0)),
    GREYMALL_PRISON("Greymall Prison", 950L, listOf(0.0, 45.0, 90.0, 180.0)),
    VELMOR_HOT_SPRINGS("Velmor Hot Springs", 950L, listOf(90.0, 135.0, 180.0, 0.0)),
    THE_CHAPEL_CRYPT("The Chapel Crypt", 1000L, listOf(180.0, 135.0, 90.0, 0.0)),
    DRAGONS_ROOST("Dragon's Roost", 900L, listOf(-90.0, -45.0, 0.0, 45.0, 180.0, 225.0)),
    ASHPEAK("Ashpeak", 950L, listOf(-45.0, 0.0, 45.0, 180.0, 225.0)),
    MOLTEN_DEPTHS("Molten Depths", 950L, listOf(90.0, 135.0, 180.0, 0.0)),
    KAMP("Kamp", 950L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)),
    CUSTOM("Özel Desen (8 Yön)", 950L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0))
}

data class FarmConfig(
    val walkEnabled: Boolean = true,
    val continuousWalk: Boolean = true,
    val targetPlace: TargetPlace = TargetPlace.MURKMIRE,
    val walkX: Float = 145f,
    val walkY: Float = 760f,
    val walkIntervalMs: Long = 950L,

    val ocrEnabled: Boolean = true,
    val stopWalkOnMobMatch: Boolean = true,
    val targetMobNames: String = "Giant Rat",

    val mobCheckEnabled: Boolean = false,
    val mobSampleX: Float = 500f,
    val mobSampleY: Float = 220f,
    val mobMode: Int = 0,

    val enterCaveEnabled: Boolean = true,
    val enterCaveX: Float = 820f,
    val enterCaveY: Float = 650f,
    val enterCaveCooldownMs: Long = 2500L,

    val attackX: Float = 910f,
    val attackY: Float = 780f,
    val attackIntervalMs: Long = 500L,

    val ultiEnabled: Boolean = true,
    val ultiX: Float = 760f,
    val ultiY: Float = 560f,
    val ultiIntervalMs: Long = 3500L,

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
    private var busyUntilMs = 0L
    private var walkStepIndex = 0
    private var ultiCount = 0
    private var potCount = 0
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

            val ocrService = ScreenCaptureService.instance
            val matchedMob = if (cfg.ocrEnabled && ocrService != null) {
                ocrService.maybeRunOcr(now)
                findMatchedMobName(ocrService.latestOcrText, cfg.targetMobNames)
            } else {
                null
            }

            if (matchedMob != null && cfg.stopWalkOnMobMatch && cfg.walkEnabled) {
                config = config.copy(walkEnabled = false)
                statusNote = "OCR: $matchedMob · Durdu"
            }

            if (now < busyUntilMs) {
                handler.postDelayed(this, 80L)
                return
            }

            val effectivePotCooldown = if (hpPct != null && hpPct < (cfg.hpThresholdPct / 2)) {
                (cfg.potCooldownMs * 0.75).toLong().coerceAtLeast(600L)
            } else {
                cfg.potCooldownMs
            }

            if (hpPct != null && hpPct <= cfg.hpThresholdPct && (now - lastPotMs >= effectivePotCooldown)) {
                val ok = tap((cfg.smallPotX / 1000f) * width, (cfg.smallPotY / 1000f) * height)
                lastPotMs = now
                busyUntilMs = now + 150L
                if (ok) potCount++
                statusNote = if (ok) "Pot #$potCount (%$hpPct)" else "Pot hatası"
                handler.postDelayed(this, 100L)
                return
            }

            if (cfg.enterCaveEnabled && (now - lastEnterMs >= cfg.enterCaveCooldownMs) && isEnterButtonVisible(cfg)) {
                val ok = tap((cfg.enterCaveX / 1000f) * width, (cfg.enterCaveY / 1000f) * height)
                lastEnterMs = now
                busyUntilMs = now + 200L
                statusNote = if (ok) "Giriş tıklandı" else "Giriş hatası"
                handler.postDelayed(this, 110L)
                return
            }

            val targetPresent = if (matchedMob != null) {
                true
            } else if (!cfg.mobCheckEnabled || cfg.mobMode == 0) {
                true
            } else {
                isTargetIndicatorPresent(cfg)
            }

            if (cfg.ultiEnabled && targetPresent && (now - lastUltiMs >= cfg.ultiIntervalMs)) {
                val dispatched = tap((cfg.ultiX / 1000f) * width, (cfg.ultiY / 1000f) * height)
                lastUltiMs = now
                busyUntilMs = now + 170L
                if (dispatched) ultiCount++
                statusNote = if (dispatched) "$hpLabel · Ulti #$ultiCount" else "$hpLabel · Ulti İzin?"
                handler.postDelayed(this, 100L)
                return
            }

            if (targetPresent && (now - lastAttackMs >= cfg.attackIntervalMs)) {
                val dispatched = tap((cfg.attackX / 1000f) * width, (cfg.attackY / 1000f) * height)
                lastAttackMs = now
                busyUntilMs = now + 140L
                statusNote = when {
                    !dispatched -> "$hpLabel · Dokunma İzin?"
                    matchedMob != null -> "$hpLabel · OCR: $matchedMob"
                    config.walkEnabled -> "$hpLabel · ${cfg.targetPlace.displayName}"
                    else -> "$hpLabel · Yürü Kapalı"
                }
                handler.postDelayed(this, 100L)
                return
            }

            val effectiveWalkInterval = if (cfg.continuousWalk) {
                cfg.walkIntervalMs.coerceAtMost(750L)
            } else {
                cfg.walkIntervalMs
            }

            if (config.walkEnabled && (now - lastWalkMs >= effectiveWalkInterval)) {
                val angles = cfg.targetPlace.anglesDeg
                val angleDeg = angles[walkStepIndex % angles.size]
                walkStepIndex++

                val rad = Math.toRadians(angleDeg)
                val radiusNorm = if (cfg.continuousWalk) 68f else 56f
                val startX = ((cfg.walkX / 1000f) * width).coerceIn(1f, width - 2f)
                val startY = ((cfg.walkY / 1000f) * height).coerceIn(1f, height - 2f)
                val endX = ((cfg.walkX + (cos(rad) * radiusNorm).toFloat()).coerceIn(0f, 1000f) / 1000f) * width
                val endY = ((cfg.walkY + (sin(rad) * radiusNorm).toFloat()).coerceIn(0f, 1000f) / 1000f) * height

                val durationMs = if (cfg.continuousWalk) 880L else 560L
                val dispatched = dragJoystick(startX, startY, endX, endY, durationMs)
                lastWalkMs = now
                busyUntilMs = if (cfg.continuousWalk) now + 180L else now + durationMs + 100L
                statusNote = if (dispatched) {
                    if (cfg.continuousWalk) "$hpLabel · ▶ ${cfg.targetPlace.displayName}"
                    else "$hpLabel · ${cfg.targetPlace.displayName}"
                } else {
                    "$hpLabel · Sürükleme İzin?"
                }
            } else {
                statusNote = when {
                    matchedMob != null -> "$hpLabel · OCR: $matchedMob"
                    config.walkEnabled -> "$hpLabel · ${cfg.targetPlace.displayName}"
                    else -> "$hpLabel · Yürü Kapalı"
                }
            }

            handler.postDelayed(this, 90L)
        }
    }

    private fun findMatchedMobName(ocrText: String, targetNamesCsv: String): String? {
        if (ocrText.isBlank() || targetNamesCsv.isBlank()) return null
        val haystack = ocrText.lowercase()
        val targets = targetNamesCsv.split(",").map { it.trim() }.filter { it.length >= 2 }
        for (t in targets) {
            if (haystack.contains(t.lowercase())) {
                return t
            }
        }
        return null
    }

    private fun isTargetIndicatorPresent(cfg: FarmConfig): Boolean {
        val captureService = ScreenCaptureService.instance ?: return true
        val avgPixel = captureService.sampleAverageNormalizedColor(cfg.mobSampleX, cfg.mobSampleY) ?: return true
        val r = Color.red(avgPixel)
        val g = Color.green(avgPixel)
        val b = Color.blue(avgPixel)
        val brightness = (r + g + b) / 3
        val hasWarmOrAlertTint = (r >= 130 && g <= 115 && b <= 115) ||
            (r >= 165 && g >= 110 && b <= 90) ||
            (r >= 145 && b >= 145 && g <= 105)
        return brightness >= 75 && hasWarmOrAlertTint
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
        busyUntilMs = 0L
        walkStepIndex = 0
        ultiCount = 0
        potCount = 0
        lastEnterAvgColor = null
        hpHistory.clear()
        statusNote = "Başladı · ${config.targetPlace.displayName}"
        handler.post(loopRunnable)
    }

    fun stopLoop() {
        isRunning = false
        handler.removeCallbacks(loopRunnable)
        busyUntilMs = 0L
        statusNote = "Durduruldu"
    }

    private fun tap(x: Float, y: Float): Boolean {
        return try {
            val path = Path().apply { moveTo(x, y) }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 70L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            dispatchGesture(gesture, null, null)
        } catch (_: Exception) {
            false
        }
    }

    private fun dragJoystick(startX: Float, startY: Float, endX: Float, endY: Float, durationMs: Long): Boolean {
        return try {
            val path = Path().apply {
                moveTo(startX, startY)
                lineTo(endX, endY)
            }
            val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            dispatchGesture(gesture, null, null)
        } catch (_: Exception) {
            false
        }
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
