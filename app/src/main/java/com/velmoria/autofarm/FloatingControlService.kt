package com.velmoria.autofarm

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class FloatingControlService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingView: LinearLayout? = null
    private val uiHandler = Handler(Looper.getMainLooper())
    private var tvInfo: TextView? = null

    private val infoUpdater = object : Runnable {
        override fun run() {
            val svc = AutoTapService.instance
            tvInfo?.text = svc?.statusNote ?: "Hazır"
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

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 180
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#DD000000"))
            setPadding(14, 10, 14, 10)
        }

        val btnToggle = Button(this).apply {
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
            text = if (AutoTapService.config.walkEnabled) "YÜRÜ: AÇIK" else "YÜRÜ: KAPALI"
            setOnClickListener {
                val next = !AutoTapService.config.walkEnabled
                AutoTapService.instance?.setWalkEnabledRuntime(next) ?: run {
                    AutoTapService.config = AutoTapService.config.copy(walkEnabled = next)
                }
                text = if (next) "YÜRÜ: AÇIK" else "YÜRÜ: KAPALI"
            }
        }

        val infoView = TextView(this).apply {
            text = "Hazır"
            setTextColor(Color.WHITE)
            setPadding(10, 0, 10, 0)
        }
        tvInfo = infoView

        val btnClose = Button(this).apply {
            text = "X"
            setOnClickListener {
                AutoTapService.instance?.stopLoop()
                stopSelf()
            }
        }

        container.addView(btnToggle)
        container.addView(btnWalk)
        container.addView(infoView)
        container.addView(btnClose)

        if (floatingView == null) {
            windowManager?.addView(container, params)
            floatingView = container
            uiHandler.post(infoUpdater)
        }
    }

    override fun onDestroy() {
        uiHandler.removeCallbacks(infoUpdater)
        tvInfo = null
        floatingView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        floatingView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
