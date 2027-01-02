package com.velmoria.autofarm

import android.app.AlertDialog
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

class FloatingControlService : Service() {

    private enum class CalibrationTarget(val label: String) {
        ULTI("Ulti Tuşu"),
        HP_START("Can Barı Sol Uç"),
        HP_END("Can Barı Sağ Uç"),
        POT("Pot Tuşu"),
        ATTACK("Saldırı Tuşu"),
        LOOT("Toplama Tuşu"),
        WALK("Joystick Merkez")
    }

    private var windowManager: WindowManager? = null
    private var floatingRoot: View? = null
    private var pickerOverlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val uiHandler = Handler(Looper.getMainLooper())

    private var tvInfo: TextView? = null
    private var btnWalkView: Button? = null
    private var btnToggleView: Button? = null

    private var sizeMode = 1
    private var isMinimizedBubble = false
    private var selectedTarget = CalibrationTarget.ULTI

    private val infoUpdater = object : Runnable {
        override fun run() {
            val svc = AutoTapService.instance
            val note = svc?.statusNote ?: "Hazır"
            tvInfo?.text = if (sizeMode == 0) note.take(14) else note

            val running = svc?.isRunning == true
            btnToggleView?.text = if (running) "DURDUR" else "BAŞLAT"

            val walkOn = AutoTapService.config.walkEnabled
            btnWalkView?.text = if (sizeMode == 0) {
                if (walkOn) "YÜRÜ✓" else "YÜRÜ✕"
            } else {
                if (walkOn) "YÜRÜ: AÇIK" else "YÜRÜ: KAPALI"
            }

            uiHandler.postDelayed(this, 280L)
        }
    }

    // Dokunuşlarla aynı ölçek: çentik ve gezinme çubuğu dahil tüm ekran
    @Suppress("DEPRECATION")
    private fun screenMetrics(): android.util.DisplayMetrics {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        return android.util.DisplayMetrics().also { wm.defaultDisplay.getRealMetrics(it) }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 20
            y = 160
        }
        layoutParams = params

        renderCurrentView()
        uiHandler.post(infoUpdater)
    }

    private fun saveCurrentConfig() {
        val cfg = AutoTapService.config
        val prefs = getSharedPreferences("velmoria_farm_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("macroProfile", cfg.macroProfile.name)
            .putBoolean("randomJitter", cfg.randomJitter)
            .putLong("jitterMs", cfg.jitterMs)
            .putInt("sessionLimitMin", cfg.sessionLimitMin)
            .putBoolean("lootDuringWalk", cfg.lootDuringWalk)
            .putBoolean("walkEnabled", cfg.walkEnabled)
            .putBoolean("continuousWalk", cfg.continuousWalk)
            .putBoolean("circleWalkMode", cfg.circleWalkMode)
            .putString("targetPlace", cfg.targetPlace.name)
            .putFloat("walkX", cfg.walkX)
            .putFloat("walkY", cfg.walkY)
            .putLong("walkIntervalMs", cfg.walkIntervalMs)
            .putBoolean("ocrEnabled", cfg.ocrEnabled)
            .putBoolean("stopWalkOnMobMatch", cfg.stopWalkOnMobMatch)
            .putString("targetMobNames", cfg.targetMobNames)
            .putBoolean("mobCheckEnabled", cfg.mobCheckEnabled)
            .putFloat("mobSampleX", cfg.mobSampleX)
            .putFloat("mobSampleY", cfg.mobSampleY)
            .putInt("mobMode", cfg.mobMode)
            .putBoolean("enterCaveEnabled", cfg.enterCaveEnabled)
            .putFloat("enterCaveX", cfg.enterCaveX)
            .putFloat("enterCaveY", cfg.enterCaveY)
            .putLong("enterCaveCooldownMs", cfg.enterCaveCooldownMs)
            .putFloat("attackX", cfg.attackX)
            .putFloat("attackY", cfg.attackY)
            .putLong("attackIntervalMs", cfg.attackIntervalMs)
            .putBoolean("ultiEnabled", cfg.ultiEnabled)
            .putFloat("ultiX", cfg.ultiX)
            .putFloat("ultiY", cfg.ultiY)
            .putLong("ultiIntervalMs", cfg.ultiIntervalMs)
            .putBoolean("lootEnabled", cfg.lootEnabled)
            .putBoolean("detectLootButton", cfg.detectLootButton)
            .putFloat("lootX", cfg.lootX)
            .putFloat("lootY", cfg.lootY)
            .putLong("lootIntervalMs", cfg.lootIntervalMs)
            .putBoolean("autoReviveEnabled", cfg.autoReviveEnabled)
            .putFloat("reviveX", cfg.reviveX)
            .putFloat("reviveY", cfg.reviveY)
            .putInt("reviveIntervalSec", cfg.reviveIntervalSec)
            .putFloat("smallPotX", cfg.smallPotX)
            .putFloat("smallPotY", cfg.smallPotY)
            .putLong("potCooldownMs", cfg.potCooldownMs)
            .putFloat("hpBarStartX", cfg.hpBarStartX)
            .putFloat("hpBarEndX", cfg.hpBarEndX)
            .putFloat("hpBarY", cfg.hpBarY)
            .putInt("hpThresholdPct", cfg.hpThresholdPct)
            .putInt("hpColorMode", cfg.hpColorMode)
            .putBoolean("autoPotFallback", cfg.autoPotFallback)
            .apply()
    }

    private fun applyPickedCoordinate(normX: Float, normY: Float) {
        val current = AutoTapService.config
        val updated = when (selectedTarget) {
            CalibrationTarget.ULTI -> current.copy(ultiX = normX, ultiY = normY, ultiEnabled = true)
            CalibrationTarget.HP_START -> current.copy(hpBarStartX = normX, hpBarY = normY)
            CalibrationTarget.HP_END -> current.copy(hpBarEndX = normX, hpBarY = normY)
            CalibrationTarget.POT -> current.copy(smallPotX = normX, smallPotY = normY, autoPotFallback = false)
            CalibrationTarget.ATTACK -> current.copy(attackX = normX, attackY = normY)
            CalibrationTarget.LOOT -> current.copy(lootX = normX, lootY = normY, lootEnabled = true)
            CalibrationTarget.WALK -> current.copy(walkX = normX, walkY = normY, walkEnabled = true)
        }
        AutoTapService.config = updated
        saveCurrentConfig()
        AutoTapService.instance?.setStatusNoteFromHud("${selectedTarget.label}: ${normX.toInt()},${normY.toInt()}")
    }

    private fun openQuickSettingsOverlay() {
        val wm = windowManager ?: return
        if (pickerOverlayView != null) {
            closePickerOverlay()
            return
        }

        val wasRunning = AutoTapService.instance?.isRunning == true
        if (wasRunning) {
            AutoTapService.instance?.stopLoop()
            renderCurrentView()
        }

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val overlayParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        val container = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#66090D14"))
        }

        val bannerBg = GradientDrawable().apply {
            setColor(Color.parseColor("#F0141923"))
            cornerRadius = 28f
            setStroke(3, Color.parseColor("#E5C158"))
        }

        val topPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = bannerBg
            setPadding(24, 18, 24, 18)
            val lp = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            )
            lp.topMargin = 28
            layoutParams = lp
        }

        val tvTitle = TextView(this).apply {
            text = "HEDEF KONUM AYARLAYICI · Seçili: ${selectedTarget.label}"
            setTextColor(Color.parseColor("#FDE68A"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            gravity = Gravity.CENTER
        }

        val tvCoordHint = TextView(this).apply {
            text = "Ekranda yerleştirmek istediğin düğmeye veya can barı ucuna dokun"
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 10)
        }

        val btnRow1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val btnRow2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 0)
        }

        fun makeTargetBtn(target: CalibrationTarget): Button {
            val active = (selectedTarget == target)
            return makePillButton(
                label = target.label,
                bgHex = if (active) "#B4891C" else "#1D2433",
                textHex = if (active) "#FFFBEB" else "#E2E8F0",
                strokeHex = if (active) "#F3D27A" else "#475569",
                padH = 12,
                padV = 6,
                textSp = 11f
            ) {
                selectedTarget = target
                closePickerOverlay()
                openQuickSettingsOverlay()
            }
        }

        btnRow1.addView(makeTargetBtn(CalibrationTarget.ULTI))
        btnRow1.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(8, 1) })
        btnRow1.addView(makeTargetBtn(CalibrationTarget.HP_START))
        btnRow1.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(8, 1) })
        btnRow1.addView(makeTargetBtn(CalibrationTarget.HP_END))
        btnRow1.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(8, 1) })
        btnRow1.addView(makeTargetBtn(CalibrationTarget.POT))

        btnRow2.addView(makeTargetBtn(CalibrationTarget.ATTACK))
        btnRow2.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(8, 1) })
        btnRow2.addView(makeTargetBtn(CalibrationTarget.LOOT))
        btnRow2.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(8, 1) })
        btnRow2.addView(makeTargetBtn(CalibrationTarget.WALK))
        btnRow2.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(12, 1) })

        val btnStartNow = makePillButton(
            label = "BAŞLAT",
            bgHex = "#15803D",
            textHex = "#F0FDF4",
            strokeHex = "#4ADE80",
            padH = 14,
            padV = 6,
            textSp = 11f
        ) {
            closePickerOverlay()
            AutoTapService.instance?.startLoop()
            renderCurrentView()
        }

        val btnDone = makePillButton(
            label = "TAMAM",
            bgHex = "#334155",
            textHex = "#F8FAFC",
            strokeHex = "#94A3B8",
            padH = 14,
            padV = 6,
            textSp = 11f
        ) {
            closePickerOverlay()
            renderCurrentView()
        }

        btnRow2.addView(btnStartNow)
        btnRow2.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(8, 1) })
        btnRow2.addView(btnDone)

        topPanel.addView(tvTitle)
        topPanel.addView(tvCoordHint)
        topPanel.addView(btnRow1)
        topPanel.addView(btnRow2)

        topPanel.setOnTouchListener { _, _ -> true }

        container.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                val w = screenMetrics().widthPixels.coerceAtLeast(1)
                val h = screenMetrics().heightPixels.coerceAtLeast(1)
                val nx = ((event.rawX / w.toFloat()) * 1000f).coerceIn(0f, 1000f)
                val ny = ((event.rawY / h.toFloat()) * 1000f).coerceIn(0f, 1000f)
                applyPickedCoordinate(nx, ny)
                tvCoordHint.text = "Kaydedildi -> ${selectedTarget.label}: X=${nx.toInt()}, Y=${ny.toInt()}"
                true
            } else {
                false
            }
        }

        container.addView(topPanel)
        wm.addView(container, overlayParams)
        pickerOverlayView = container
    }

    private fun closePickerOverlay() {
        pickerOverlayView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        pickerOverlayView = null
    }

    private fun attachDrag(view: View) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            val p = layoutParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = p.x
                    initialY = p.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) {
                        moved = true
                        p.x = (initialX + dx).coerceAtLeast(0)
                        p.y = (initialY + dy).coerceAtLeast(0)
                        try {
                            windowManager?.updateViewLayout(floatingRoot, p)
                        } catch (_: Exception) {
                        }
                        true
                    } else {
                        false
                    }
                }
                MotionEvent.ACTION_UP -> {
                    moved
                }
                else -> false
            }
        }
    }

    private fun makePillButton(
        label: String,
        bgHex: String,
        textHex: String,
        strokeHex: String,
        padH: Int,
        padV: Int,
        textSp: Float,
        onClick: () -> Unit
    ): Button {
        val bg = GradientDrawable().apply {
            setColor(Color.parseColor(bgHex))
            cornerRadius = 999f
            setStroke(2, Color.parseColor(strokeHex))
        }
        return Button(this).apply {
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            setPadding(padH, padV, padH, padV)
            text = label
            setTextColor(Color.parseColor(textHex))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp)
            background = bg
            setAllCaps(false)
            setOnClickListener { onClick() }
        }
    }

    private fun renderCurrentView() {
        val wm = windowManager ?: return
        val params = layoutParams ?: return

        floatingRoot?.let {
            try {
                wm.removeView(it)
            } catch (_: Exception) {
            }
        }
        floatingRoot = null
        tvInfo = null
        btnWalkView = null
        btnToggleView = null

        if (isMinimizedBubble) {
            val running = AutoTapService.instance?.isRunning == true
            val bubbleBg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor(if (running) "#1E2923" else "#151A24"))
                setStroke(4, Color.parseColor("#E5C158"))
            }
            val bubbleBtn = Button(this).apply {
                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0
                setPadding(24, 24, 24, 24)
                text = if (running) "●" else "▶"
                setTextColor(Color.parseColor("#FDE68A"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                background = bubbleBg
                setOnClickListener {
                    isMinimizedBubble = false
                    renderCurrentView()
                }
            }
            attachDrag(bubbleBtn)
            wm.addView(bubbleBtn, params)
            floatingRoot = bubbleBtn
            return
        }

        val screenW = resources.displayMetrics.widthPixels
        val panelWidth = when (sizeMode) {
            0 -> (screenW * 0.62f).toInt().coerceAtLeast(260)
            2 -> (screenW * 0.92f).toInt().coerceAtLeast(440)
            else -> (screenW * 0.80f).toInt().coerceAtLeast(340)
        }

        val padH = if (sizeMode == 0) 10 else 16
        val padV = if (sizeMode == 0) 5 else 8
        val fontSp = when (sizeMode) {
            0 -> 11f
            2 -> 13f
            else -> 12f
        }

        val barBg = GradientDrawable().apply {
            setColor(Color.parseColor("#F010141D"))
            cornerRadius = 999f
            setStroke(3, Color.parseColor("#8C6D24"))
        }

        val outerBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = barBg
            setPadding(10, 7, 10, 7)
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(panelWidth, WindowManager.LayoutParams.WRAP_CONTENT)
        }
        attachDrag(outerBar)

        val handleTv = TextView(this).apply {
            text = "❖"
            setTextColor(Color.parseColor("#E5C158"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(8, 0, 8, 0)
        }
        attachDrag(handleTv)

        val scrollArea = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                0,
                WindowManager.LayoutParams.WRAP_CONTENT,
                1f
            )
        }

        val innerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val runningNow = AutoTapService.instance?.isRunning == true
        val btnToggle = makePillButton(
            label = if (runningNow) "DURDUR" else "BAŞLAT",
            bgHex = if (runningNow) "#7F1D1D" else "#B4891C",
            textHex = "#FFFBEB",
            strokeHex = "#F3D27A",
            padH = padH,
            padV = padV,
            textSp = fontSp
        ) {
            val service = AutoTapService.instance
            if (service != null) {
                if (service.isRunning) {
                    service.stopLoop()
                } else {
                    service.startLoop()
                }
                renderCurrentView()
            } else {
                btnToggleView?.text = "İZİN YOK"
            }
        }
        btnToggleView = btnToggle

        val walkOnNow = AutoTapService.config.walkEnabled
        val btnWalk = makePillButton(
            label = if (sizeMode == 0) {
                if (walkOnNow) "YÜRÜ✓" else "YÜRÜ✕"
            } else {
                if (walkOnNow) "YÜRÜ: AÇIK" else "YÜRÜ: KAPALI"
            },
            bgHex = "#182232",
            textHex = "#5EEAD4",
            strokeHex = "#2DD4BF",
            padH = (padH - 2).coerceAtLeast(8),
            padV = padV,
            textSp = fontSp
        ) {
            val next = !AutoTapService.config.walkEnabled
            AutoTapService.instance?.setWalkEnabledRuntime(next) ?: run {
                AutoTapService.config = AutoTapService.config.copy(walkEnabled = next)
            }
            renderCurrentView()
        }
        btnWalkView = btnWalk

        val btnGear = makePillButton(
            label = "⚙",
            bgHex = "#1E293B",
            textHex = "#FDE68A",
            strokeHex = "#E5C158",
            padH = 10,
            padV = padV,
            textSp = 12f
        ) {
            openQuickSettingsOverlay()
        }

        val infoView = TextView(this).apply {
            text = AutoTapService.instance?.statusNote ?: "Hazır"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSp)
            setPadding(10, 0, 10, 0)
            maxLines = 1
        }
        tvInfo = infoView

        innerRow.addView(btnToggle)
        innerRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(6, 1) })
        innerRow.addView(btnWalk)
        innerRow.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(6, 1) })
        innerRow.addView(btnGear)

        if (sizeMode >= 1) {
            innerRow.addView(infoView)
        }
        scrollArea.addView(innerRow)

        val btnSizeCycle = makePillButton(
            label = when (sizeMode) {
                0 -> "+"
                1 -> "−"
                else -> "−"
            },
            bgHex = "#1D2433",
            textHex = "#FDE68A",
            strokeHex = "#8C6D24",
            padH = 11,
            padV = padV,
            textSp = 12f
        ) {
            sizeMode = when (sizeMode) {
                0 -> 1
                1 -> 2
                else -> 0
            }
            renderCurrentView()
        }

        val btnBubble = makePillButton(
            label = "◎",
            bgHex = "#182232",
            textHex = "#E5C158",
            strokeHex = "#8C6D24",
            padH = 10,
            padV = padV,
            textSp = 11f
        ) {
            isMinimizedBubble = true
            renderCurrentView()
        }

        val btnClose = makePillButton(
            label = "✕",
            bgHex = "#2A151B",
            textHex = "#FCA5A5",
            strokeHex = "#991B1B",
            padH = 11,
            padV = padV,
            textSp = 11f
        ) {
            closePickerOverlay()
            AutoTapService.instance?.stopLoop()
            stopSelf()
        }

        val rightGroup = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 0, 0, 0)
        }
        rightGroup.addView(btnSizeCycle)
        rightGroup.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(4, 1) })
        rightGroup.addView(btnBubble)
        rightGroup.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(4, 1) })
        rightGroup.addView(btnClose)

        outerBar.addView(handleTv)
        outerBar.addView(scrollArea)
        outerBar.addView(rightGroup)

        wm.addView(outerBar, params)
        floatingRoot = outerBar
    }

    override fun onDestroy() {
        uiHandler.removeCallbacks(infoUpdater)
        closePickerOverlay()
        tvInfo = null
        btnWalkView = null
        btnToggleView = null
        floatingRoot?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        floatingRoot = null
        layoutParams = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
