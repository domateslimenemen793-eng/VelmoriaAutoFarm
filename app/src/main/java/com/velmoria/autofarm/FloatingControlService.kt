package com.velmoria.autofarm

import android.app.Service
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
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

class FloatingControlService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingRoot: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val uiHandler = Handler(Looper.getMainLooper())

    private var tvInfo: TextView? = null
    private var btnWalkView: Button? = null
    private var btnToggleView: Button? = null

    // 0 = Küçük (kompakt), 1 = Orta (standart), 2 = Geniş (detaylı)
    private var sizeMode = 1
    private var isMinimizedBubble = false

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
            0 -> (screenW * 0.56f).toInt().coerceAtLeast(240)
            2 -> (screenW * 0.90f).toInt().coerceAtLeast(420)
            else -> (screenW * 0.76f).toInt().coerceAtLeast(320)
        }

        val padH = if (sizeMode == 0) 10 else 18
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

        val infoView = TextView(this).apply {
            text = AutoTapService.instance?.statusNote ?: "Hazır"
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSp)
            setPadding(10, 0, 10, 0)
            maxLines = 1
        }
        tvInfo = infoView

        innerRow.addView(btnToggle)

        val sp1 = View(this).apply { layoutParams = LinearLayout.LayoutParams(6, 1) }
        innerRow.addView(sp1)
        innerRow.addView(btnWalk)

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
