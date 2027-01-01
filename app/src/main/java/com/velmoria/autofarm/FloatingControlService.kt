package com.velmoria.autofarm

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout

class FloatingControlService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingView: LinearLayout? = null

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
            y = 200
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#AA000000"))
            setPadding(16, 12, 16, 12)
        }

        val btnToggle = Button(this).apply {
            text = "BAŞLAT"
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

        val btnClose = Button(this).apply {
            text = "X"
            setOnClickListener {
                AutoTapService.instance?.stopLoop()
                stopSelf()
            }
        }

        container.addView(btnToggle)
        container.addView(btnClose)

        floatingView = container
        windowManager?.addView(floatingView, params)
    }

    override fun onDestroy() {
        floatingView?.let { windowManager?.removeView(it) }
        floatingView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
