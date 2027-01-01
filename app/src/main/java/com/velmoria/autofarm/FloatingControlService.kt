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
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

class FloatingControlService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingRoot: LinearLayout? = null
    private val uiHandler = Handler(Looper.getMainLooper())
    private var tvInfo: TextView? = null
    private var btnWalkView: Button? = null

    private val infoUpdater = object : Runnable {
        override fun run() {
            val svc = AutoTapService.instance
            tvInfo?.text = svc?.statusNote ?: "Hazır"
            val walkOn = AutoTapService.config.walkEnabled
            btnWalkView?.text = if (walkOn) "YÜRÜ: AÇIK" else "YÜRÜ: KAPALI"
            uiHandler.postDelayed(this, 400L)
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

        val maxPanelWidth = (resources.displayMetrics.widthPixels * 0.82f).toInt().coerceAtLeast(360)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 180
        }

        val barBg = GradientDrawable().apply {
            setColor(Color.parseColor("#E6111622"))
            cornerRadius = 28f
            setStroke(2, Color.parseColor("#334155"))
        }

        val outerBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = barBg
            setPadding(12, 8, 12, 8)
            gravity = Gravity.CENTER_VERTICAL
        }

        val scrollArea = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                0,
                WindowManager.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                width = (maxPanelWidth - 110).coerceAtLeast(220)
            }
        }

        val innerContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val btnToggle = Button(this).apply {
            minWidth = 0
            minimumWidth = 0
            setPadding(18, 6, 18, 6)
            text = if (AutoTapService.instance?.isRunning == true) "DURDUR" else "BAŞLAT"
            setOnClickListener {
                val service = AutoTapService.instance
                if (service != null) {
                    if (service.isRunning) {
                        service.stopLoop()
                        text = "BAŞLAT"
                    } else {
                        service.startLoop()
                        text = "DURDUR"
                    }
                } else {
                    text = "İZİN YOK"
                }
            }
        }

        val btnWalk = Button(this).apply {
            minWidth = 0
            minimumWidth = 0
            setPadding(16, 6, 16, 6)
            text = if (AutoTapService.config.walkEnabled) "YÜRÜ: AÇIK" else "YÜRÜ: KAPALI"
            setOnClickListener {
                val next = !AutoTapService.config.walkEnabled
                AutoTapService.instance?.setWalkEnabledRuntime(next) ?: run {
                    AutoTapService.config = AutoTapService.config.copy(walkEnabled = next)
                }
                text = if (next) "YÜRÜ: AÇIK" else "YÜRÜ: KAPALI"
            }
        }
        btnWalkView = btnWalk

        val infoView = TextView(this).apply {
            text = "Hazır"
            setTextColor(Color.parseColor("#F8FAFC"))
            setPadding(10, 0, 10, 0)
            maxLines = 1
        }
        tvInfo = infoView

        innerContainer.addView(btnToggle)
        innerContainer.addView(btnWalk)
        innerContainer.addView(infoView)
        scrollArea.addView(innerContainer)

        val btnClose = Button(this).apply {
            minWidth = 0
            minimumWidth = 0
            setPadding(18, 6, 18, 6)
            text = "X"
            setOnClickListener {
                AutoTapService.instance?.stopLoop()
                stopSelf()
            }
        }

        outerBar.addView(scrollArea)
        outerBar.addView(btnClose)

        if (floatingRoot == null) {
            windowManager?.addView(outerBar, params)
            floatingRoot = outerBar
            uiHandler.post(infoUpdater)
        }
    }

    override fun onDestroy() {
        uiHandler.removeCallbacks(infoUpdater)
        tvInfo = null
        btnWalkView = null
        floatingRoot?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        floatingRoot = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
