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
    MURKMIRE("Murkmire", 700L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)),
    MIRROR_LAKE("Mirror Lake", 700L, listOf(0.0, 90.0, 180.0, -90.0)),
    MOSSY_HOLLOW("Mossy Hollow", 750L, listOf(180.0, 135.0, 90.0, 45.0, 0.0)),
    WHISPERING_WOODS("Whispering Woods", 700L, listOf(-45.0, 0.0, 45.0, 90.0, 180.0)),
    SPIDERROOT_BURROW("Spiderroot Burrow", 750L, listOf(90.0, 135.0, 180.0, 225.0)),
    BLIGHTED_GROVE("Blighted Grove", 700L, listOf(0.0, 45.0, 90.0, 180.0)),
    THE_COLOSSEUM("The Colosseum", 650L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)),
    HALL_OF_ORDERS("Hall of Orders", 700L, listOf(-90.0, 0.0, 90.0, 180.0)),
    WAYFARERS_ROW("Wayfarer's Row", 700L, listOf(0.0, 180.0, 90.0, -90.0)),
    VELMOR_CELLARS("Velmor Cellars", 750L, listOf(90.0, 0.0, 180.0, -90.0)),
    VELMORS_KEEP("Velmor's Keep", 700L, listOf(-90.0, -45.0, 0.0, 45.0, 90.0)),
    REST_HARBOR("Rest Harbor", 750L, listOf(90.0, 135.0, 180.0, 0.0)),
    PYRAMID_OF_RAKHET("Pyramid of Rakhet", 700L, listOf(-90.0, -45.0, 0.0, 45.0, 180.0)),
    CRIMSON_SANDS("Crimson Sands", 650L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)),
    THE_BLOOD_OBELISK("The Blood Obelisk", 700L, listOf(-45.0, 45.0, 135.0, 225.0)),
    RAIDER_CAMP("Raider Camp", 700L, listOf(0.0, 90.0, 180.0, -90.0)),
    THE_RIDDLE_MAZE("The Riddle Maze", 750L, listOf(0.0, 90.0, 0.0, -90.0, 180.0)),
    GATE_OF_UMBREVALE("Gate of Umbrevale", 700L, listOf(180.0, -90.0, 0.0, 90.0)),
    FROSTFANG_GLACIER("Frostfang Glacier", 700L, listOf(-90.0, -45.0, 0.0, 180.0, 225.0)),
    RIMEFANG_CAVERNS("Rimefang Caverns", 750L, listOf(180.0, 225.0, -90.0, 0.0)),
    CLOCKWORK_HALLS("Clockwork Halls", 700L, listOf(0.0, 90.0, 180.0, -90.0)),
    GREYMALL_PRISON("Greymall Prison", 700L, listOf(0.0, 45.0, 90.0, 180.0)),
    VELMOR_HOT_SPRINGS("Velmor Hot Springs", 700L, listOf(90.0, 135.0, 180.0, 0.0)),
    THE_CHAPEL_CRYPT("The Chapel Crypt", 750L, listOf(180.0, 135.0, 90.0, 0.0)),
    DRAGONS_ROOST("Dragon's Roost", 650L, listOf(-90.0, -45.0, 0.0, 45.0, 180.0, 225.0)),
    ASHPEAK("Ashpeak", 700L, listOf(-45.0, 0.0, 45.0, 180.0, 225.0)),
    MOLTEN_DEPTHS("Molten Depths", 700L, listOf(90.0, 135.0, 180.0, 0.0)),
    KAMP("Kamp", 700L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0)),
    CUSTOM("Özel Desen (8 Yön)", 700L, listOf(0.0, 45.0, 90.0, 135.0, 180.0, 225.0, 270.0, 315.0))
}

enum class MacroProfile(val displayName: String) {
    CUSTOM("Özel Ayarlar"),
    AGGRESSIVE_FARM("Agresif Farm (Hızlı Saldırı + Daire)"),
    SAFE_SURVIVAL("Güvenli Hayatta Kalma (Erken Pot + Ulti)"),
    PATROL_ONLY("Sadece Devriye / Yürüyüş")
}

data class FarmConfig(
    val macroProfile: MacroProfile = MacroProfile.CUSTOM,
    val randomJitter: Boolean = true,
    val jitterMs: Long = 140L,
    val sessionLimitMin: Int = 0,
    val walkEnabled: Boolean = true,
    val continuousWalk: Boolean = true,
    val circleWalkMode: Boolean = true,
    val targetPlace: TargetPlace = TargetPlace.MURKMIRE,
    val walkX: Float = 145f,
    val walkY: Float = 760f,
    val walkIntervalMs: Long = 700L,

    val ocrEnabled: Boolean = true,
    val stopWalkOnMobMatch: Boolean = false,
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
    val ultiX: Float = 774f,
    val ultiY: Float = 629f,
    val ultiIntervalMs: Long = 4000L,

    val lootDuringWalk: Boolean = true,
    val lootEnabled: Boolean = true,
    val detectLootButton: Boolean = true,
    val lootX: Float = 860f,
    val lootY: Float = 690f,
    val lootIntervalMs: Long = 1400L,

    val autoReviveEnabled: Boolean = false,
    val reviveX: Float = 500f,
    val reviveY: Float = 740f,
    val reviveIntervalSec: Int = 25,

    val smallPotX: Float = 400f,
    val smallPotY: Float = 913f,
    val potCooldownMs: Long = 1800L,

    val hpBarStartX: Float = 370f,
    val hpBarEndX: Float = 629f,
    val hpBarY: Float = 757f,
    val hpThresholdPct: Int = 65,
    val hpColorMode: Int = 0,
    val autoPotFallback: Boolean = false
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
    private var lastLootMs = 0L
    private var lastLootRegionColor: Int? = null
    private var lastReviveMs = 0L
    private var sessionStartMs = 0L
    private var busyUntilMs = 0L
    private var walkStepIndex = 0
    private var chaseEndMs = 0L
    private var lastMobSeenMs = 0L
    private var ultiCount = 0
    private var potCount = 0
    private var lastEnterAvgColor: Int? = null
    private val hpHistory = ArrayDeque<Int>(3)

    @Suppress("DEPRECATION")
    private fun screenMetrics(): android.util.DisplayMetrics {
        val wm = getSystemService(WINDOW_SERVICE) as android.view.WindowManager
        return android.util.DisplayMetrics().also { wm.defaultDisplay.getRealMetrics(it) }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        stopLoop()
        if (instance == this) instance = null
        super.onDestroy()
    }

    fun setStatusNoteFromHud(note: String) {
        statusNote = note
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
            val metrics = screenMetrics()
            val cfg = config

            if (cfg.sessionLimitMin > 0 && sessionStartMs > 0L) {
                val limitMs = cfg.sessionLimitMin * 60_000L
                if ((now - sessionStartMs) >= limitMs) {
                    stopLoop()
                    statusNote = "Süre doldu (${cfg.sessionLimitMin}dk)"
                    return
                }
            }
            val width = metrics.widthPixels.toFloat()
            val height = metrics.heightPixels.toFloat()

            val rawHpPct = estimateHpPercentage(cfg)
            val hpPct = updateSmoothedHp(rawHpPct)
            val hpLabel = when {
                hpPct != null -> "Can %$hpPct"
                cfg.autoPotFallback -> "Can Oto"
                else -> "Can ?"
            }

            val ocrService = ScreenCaptureService.instance
            val matchedMob = if (cfg.ocrEnabled && ocrService != null) {
                ocrService.maybeRunOcr(now)
                findMatchedMobName(ocrService.latestOcrText, cfg.targetMobNames)
            } else {
                null
            }

            if (matchedMob != null && cfg.stopWalkOnMobMatch && config.walkEnabled) {
                config = config.copy(walkEnabled = false)
                statusNote = "OCR: $matchedMob · Durdu"
            }

            // 0. Ulti / Yetenek butonu (süre dolduğunda bekleme/hedef engeline takılmadan bas)
            if (cfg.ultiEnabled && now >= busyUntilMs && (now - lastUltiMs >= jitteredInterval(cfg.ultiIntervalMs, cfg))) {
                val ux = (cfg.ultiX / 1000f) * width
                val uy = (cfg.ultiY / 1000f) * height
                val dispatched = tap(ux, uy)
                lastUltiMs = now
                busyUntilMs = now + 110L
                if (dispatched) {
                    ultiCount++
                    statusNote = "$hpLabel · Ulti #$ultiCount"
                } else {
                    statusNote = "$hpLabel · Ulti İzin?"
                }
                handler.postDelayed(this, 65L)
                return
            }

            if (now < busyUntilMs) {
                handler.postDelayed(this, 60L)
                return
            }

            // 1. Can azalınca veya can barı okunamadığında yedek mod açıksa pot bas
            val effectivePotCooldown = if (hpPct != null && hpPct < (cfg.hpThresholdPct / 2)) {
                (cfg.potCooldownMs * 0.75).toLong().coerceAtLeast(600L)
            } else {
                cfg.potCooldownMs
            }

            val shouldPot = when {
                hpPct != null -> hpPct <= cfg.hpThresholdPct
                cfg.autoPotFallback -> true
                else -> false
            }

            if (shouldPot && (now - lastPotMs >= effectivePotCooldown)) {
                val ok = tap((cfg.smallPotX / 1000f) * width, (cfg.smallPotY / 1000f) * height)
                lastPotMs = now
                busyUntilMs = now + 100L
                if (ok) potCount++
                val tag = if (hpPct != null) "%$hpPct" else "Oto"
                statusNote = if (ok) "Pot #$potCount ($tag)" else "Pot hatası"
                handler.postDelayed(this, 65L)
                return
            }

            // 2. Mağara / Giriş butonu
            if (cfg.enterCaveEnabled && (now - lastEnterMs >= cfg.enterCaveCooldownMs) && isEnterButtonVisible(cfg)) {
                val ok = tap((cfg.enterCaveX / 1000f) * width, (cfg.enterCaveY / 1000f) * height)
                lastEnterMs = now
                busyUntilMs = now + 120L
                statusNote = if (ok) "Giriş tıklandı" else "Giriş hatası"
                handler.postDelayed(this, 70L)
                return
            }

            // Yaratık takibi: en yakın etikete doğru joystick'i it
            if (config.walkEnabled && ocrService != null && cfg.ocrEnabled &&
                ocrService.mobLabelsAt > chaseEndMs && now - ocrService.mobLabelsAt < 1500L
            ) {
                // Karakter ekranın ortasında; yaratık etiketin biraz altında
                val cx = width / 2f
                val cy = height / 2f
                val wanted = cfg.targetMobNames.split(",").map { it.trim().lowercase() }.filter { it.length >= 2 }
                val labels = ocrService.mobLabels
                val preferred = labels.filter { label -> wanted.any { label.first.lowercase().contains(it) } }
                val nearest = preferred.ifEmpty { labels }
                    .map { (it.second.exactCenterX() - cx) to (it.second.exactCenterY() + height * 0.08f - cy) }
                    .minByOrNull { kotlin.math.hypot(it.first, it.second) }

                if (nearest != null) {
                    lastMobSeenMs = now
                    val dist = kotlin.math.hypot(nearest.first, nearest.second)
                    if (dist > height * 0.15f) {
                        val durationMs = (dist / height * 1400f).toLong().coerceIn(300L, 800L)
                        val ok = chase(
                            (cfg.walkX / 1000f) * width, (cfg.walkY / 1000f) * height,
                            nearest.first / dist, nearest.second / dist, height * 0.11f, durationMs
                        )
                        chaseEndMs = now + durationMs
                        busyUntilMs = chaseEndMs + 40L
                        statusNote = if (ok) "$hpLabel · Yaratığa gidiyor" else "$hpLabel · Sürükleme İzin?"
                        handler.postDelayed(this, 60L)
                        return
                    }
                }
            }

            // Hedef kontrolü
            val targetPresent = if (matchedMob != null) {
                true
            } else if (!cfg.mobCheckEnabled || cfg.mobMode == 0) {
                true
            } else {
                isTargetIndicatorPresent(cfg)
            }

            // 3b. Oto Toplama (Loot) - Yürüyüş modunda ve/veya toplama tuşu algılandığında
            val activeByWalkMode = config.walkEnabled && cfg.lootDuringWalk
            val lootActive = cfg.lootEnabled || activeByWalkMode
            val lootButtonDetected = if (cfg.detectLootButton) isLootButtonPresent(cfg, ocrService?.latestOcrText.orEmpty()) else true
            if (lootActive && lootButtonDetected && (now - lastLootMs >= jitteredInterval(cfg.lootIntervalMs, cfg))) {
                val ok = tap((cfg.lootX / 1000f) * width, (cfg.lootY / 1000f) * height)
                lastLootMs = now
                busyUntilMs = now + 80L
                val modeTag = if (activeByWalkMode) "Yürü+Topla" else "Topla"
                if (ok) statusNote = "$hpLabel · $modeTag"
                handler.postDelayed(this, 65L)
                return
            }

            // 3c. Periyodik Dirilme / Yeniden Doğma
            val reviveIntervalMs = cfg.reviveIntervalSec.coerceAtLeast(5) * 1000L
            if (cfg.autoReviveEnabled && (now - lastReviveMs >= reviveIntervalMs)) {
                val ok = tap((cfg.reviveX / 1000f) * width, (cfg.reviveY / 1000f) * height)
                lastReviveMs = now
                busyUntilMs = now + 120L
                if (ok) statusNote = "$hpLabel · Dirilme"
                handler.postDelayed(this, 70L)
                return
            }

            // 4. Saldırı butonu
            if (targetPresent && (now - lastAttackMs >= jitteredInterval(cfg.attackIntervalMs, cfg))) {
                val dispatched = tap((cfg.attackX / 1000f) * width, (cfg.attackY / 1000f) * height)
                lastAttackMs = now
                busyUntilMs = now + 90L
                statusNote = when {
                    !dispatched -> "$hpLabel · Dokunma İzin?"
                    matchedMob != null -> "$hpLabel · OCR: $matchedMob"
                    config.walkEnabled -> "$hpLabel · ${cfg.targetPlace.displayName}"
                    else -> "$hpLabel · Yürü Kapalı"
                }
                handler.postDelayed(this, 70L)
                return
            }

            // 5. Oto Yürüme (kesintisiz sürükleme modunda araya uzun boşluk koymadan sürüklemeyi yeniler)
            val effectiveWalkInterval = if (cfg.continuousWalk) {
                cfg.walkIntervalMs.coerceAtMost(550L)
            } else {
                cfg.walkIntervalMs
            }

            if (config.walkEnabled && now - lastMobSeenMs > 2500L && (now - lastWalkMs >= effectiveWalkInterval)) {
                val angleDeg = if (cfg.circleWalkMode) {
                    val circleStep = 16
                    val deg = (walkStepIndex % circleStep) * (360.0 / circleStep)
                    walkStepIndex++
                    deg
                } else {
                    val angles = cfg.targetPlace.anglesDeg
                    val deg = angles[walkStepIndex % angles.size]
                    walkStepIndex++
                    deg
                }

                val rad = Math.toRadians(angleDeg)
                val radiusNorm = if (cfg.continuousWalk) 72f else 56f
                val startX = ((cfg.walkX / 1000f) * width).coerceIn(1f, width - 2f)
                val startY = ((cfg.walkY / 1000f) * height).coerceIn(1f, height - 2f)
                val endX = ((cfg.walkX + (cos(rad) * radiusNorm).toFloat()).coerceIn(0f, 1000f) / 1000f) * width
                val endY = ((cfg.walkY + (sin(rad) * radiusNorm).toFloat()).coerceIn(0f, 1000f) / 1000f) * height

                val durationMs = if (cfg.continuousWalk) 760L else 560L
                val dispatched = dragJoystick(startX, startY, endX, endY, durationMs)
                lastWalkMs = now
                busyUntilMs = now + durationMs + 80L
                statusNote = if (dispatched) {
                    val modeTag = if (cfg.circleWalkMode) "○ " else ""
                    if (cfg.continuousWalk) "$hpLabel · ▶ $modeTag${cfg.targetPlace.displayName}"
                    else "$hpLabel · $modeTag${cfg.targetPlace.displayName}"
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

            handler.postDelayed(this, 70L)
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

    private fun isLootButtonPresent(cfg: FarmConfig, ocrText: String): Boolean {
        val lower = ocrText.lowercase()
        val hasLootKeyword = listOf("loot", "collect", "pick", "topla", "al", "item", "drop").any { lower.contains(it) }
        if (hasLootKeyword) return true

        val captureService = ScreenCaptureService.instance ?: return true
        val avgPixel = captureService.sampleAverageNormalizedColor(cfg.lootX, cfg.lootY) ?: return true
        val r = Color.red(avgPixel)
        val g = Color.green(avgPixel)
        val b = Color.blue(avgPixel)
        val brightness = (r + g + b) / 3
        val spread = max(r, max(g, b)) - minOf(r, minOf(g, b))

        val prev = lastLootRegionColor
        lastLootRegionColor = avgPixel
        val changed = prev != null && (
            abs(Color.red(prev) - r) + abs(Color.green(prev) - g) + abs(Color.blue(prev) - b) > 45
        )

        return (brightness >= 95 && (spread >= 24 || brightness >= 165)) || changed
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
        if (hpHistory.size >= 2) {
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

        val sampleCount = 20
        var activeSamples = 0
        var validSamples = 0

        val yOffsets = listOf(-6f, -3f, 0f, 3f, 6f)
        for (i in 0 until sampleCount) {
            val frac = i.toFloat() / (sampleCount - 1).toFloat()
            val sx = cfg.hpBarStartX + (cfg.hpBarEndX - cfg.hpBarStartX) * frac
            var columnFilled = false
            var columnValid = false

            for (dy in yOffsets) {
                val sy = (cfg.hpBarY + dy).coerceIn(0f, 1000f)
                val pixel = captureService.sampleNormalizedPixel(sx, sy) ?: continue
                columnValid = true
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val brightness = (r + g + b) / 3

                val matched = when (cfg.hpColorMode) {
                    0 -> r >= 120 && g <= 105 && b <= 105 && (r - g) >= 40
                    2 -> ((r >= 120 && g <= 105 && b <= 105 && (r - g) >= 40) ||
                        (r >= 150 && g >= 95 && b <= 90))
                    else -> r >= 115 && g <= 115 && b <= 115 && (r - g) >= 35 || (brightness >= 110 && r >= 120)
                }
                if (matched) {
                    columnFilled = true
                    break
                }
            }

            if (columnValid) {
                validSamples++
                if (columnFilled) {
                    activeSamples++
                }
            }
        }

        // Hiç dolu nokta yoksa can barı görünmüyor demektir (%0 sayma)
        if (validSamples < 3 || activeSamples == 0) return null
        return ((activeSamples.toFloat() / validSamples.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    }

    fun startLoop() {
        if (isRunning) return
        handler.removeCallbacks(loopRunnable)
        isRunning = true
        sessionStartMs = System.currentTimeMillis()
        lastAttackMs = 0L
        lastWalkMs = 0L
        lastUltiMs = 0L
        lastPotMs = 0L
        lastEnterMs = 0L
        busyUntilMs = 0L
        walkStepIndex = 0
        chaseEndMs = 0L
        lastMobSeenMs = 0L
        ultiCount = 0
        potCount = 0
        lastEnterAvgColor = null
        hpHistory.clear()
        statusNote = "Başladı · ${config.targetPlace.displayName}"
        handler.post(loopRunnable)
    }

    fun stopLoop() {
        isRunning = false
        sessionStartMs = 0L
        handler.removeCallbacks(loopRunnable)
        busyUntilMs = 0L
        statusNote = "Durduruldu"
    }

    private fun jitteredInterval(baseMs: Long, cfg: FarmConfig): Long {
        if (!cfg.randomJitter || cfg.jitterMs <= 0L) return baseMs
        val delta = kotlin.random.Random.nextLong(-cfg.jitterMs, cfg.jitterMs + 1L)
        return (baseMs + delta).coerceAtLeast(180L)
    }

    private fun tap(x: Float, y: Float): Boolean {
        return try {
            val path = Path().apply { moveTo(x, y) }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 95L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            dispatchGesture(gesture, null, null)
        } catch (_: Exception) {
            false
        }
    }

    // Joystick'i hızla kenara itip süre boyunca orada tutar
    private fun chase(x: Float, y: Float, dx: Float, dy: Float, radius: Float, durationMs: Long): Boolean {
        return try {
            val ex = x + dx * radius
            val ey = y + dy * radius
            val path = Path().apply {
                moveTo(x, y)
                lineTo(ex, ey)
                repeat(30) { i ->
                    val side = if (i % 2 == 0) 6f else -6f
                    lineTo(ex - dy * side, ey + dx * side)
                }
            }
            val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
            dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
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
