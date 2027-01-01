package com.velmoria.autofarm

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.IBinder
import androidx.core.app.NotificationCompat

class ScreenCaptureService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        startForegroundNotification()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resultCode = intent?.getIntExtra("RESULT_CODE", Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val data: Intent? = intent?.getParcelableExtra("DATA")

        if (resultCode == Activity.RESULT_OK && data != null) {
            setupProjection(resultCode, data)
        } else {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun setupProjection(resultCode: Int, data: Intent) {
        releaseProjection()

        val metrics = resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = mgr.getMediaProjection(resultCode, data)

        if (projection == null) {
            reader.close()
            stopSelf()
            return
        }

        // Android 14+: sanal ekrandan önce geri çağrı kaydı zorunlu
        projection.registerCallback(object : MediaProjection.Callback() {}, Handler(Looper.getMainLooper()))

        val display = projection.createVirtualDisplay(
            "VelmoriaScreenCapture",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            null
        )

        imageReader = reader
        mediaProjection = projection
        virtualDisplay = display
    }

    // Ekran döndüğünde yakalama boyutunu güncelle
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val display = virtualDisplay ?: return
        val metrics = resources.displayMetrics
        val reader = ImageReader.newInstance(metrics.widthPixels, metrics.heightPixels, PixelFormat.RGBA_8888, 2)
        display.resize(metrics.widthPixels, metrics.heightPixels, metrics.densityDpi)
        display.surface = reader.surface
        imageReader?.close()
        imageReader = reader
    }

    // Yeni kare yoksa null döner
    fun acquireFrame(): Image? = imageReader?.acquireLatestImage()

    fun samplePixel(image: Image, normX: Float, normY: Float): Int? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val px = ((normX.coerceIn(0f, 1000f) / 1000f) * (image.width - 1)).toInt()
        val py = ((normY.coerceIn(0f, 1000f) / 1000f) * (image.height - 1)).toInt()
        val offset = py * plane.rowStride + px * plane.pixelStride
        if (offset < 0 || offset + 2 >= buffer.limit()) return null
        val r = buffer.get(offset).toInt() and 0xFF
        val g = buffer.get(offset + 1).toInt() and 0xFF
        val b = buffer.get(offset + 2).toInt() and 0xFF
        return Color.rgb(r, g, b)
    }

    private fun releaseProjection() {
        virtualDisplay?.release()
        virtualDisplay = null
        mediaProjection?.stop()
        mediaProjection = null
        imageReader?.close()
        imageReader = null
    }

    private fun startForegroundNotification() {
        val channelId = "velmoria_capture_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Ekran Analizi Servisi",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("VELMORIA AUTO FARM")
            .setContentText("Can barı analizi aktif")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
        startForeground(1001, notification)
    }

    override fun onDestroy() {
        releaseProjection()
        if (instance == this) instance = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        var instance: ScreenCaptureService? = null
    }
}
