package com.velmoria.autofarm

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.nio.ByteBuffer

class ScreenCaptureService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    @Volatile
    private var latestBitmap: Bitmap? = null
    private val bitmapLock = Any()

    @Volatile
    var latestOcrText: String = ""
        private set

    @Volatile
    private var ocrBusy = false
    private var lastOcrMs = 0L

    private val frameListener = ImageReader.OnImageAvailableListener { imgReader ->
            val image = imgReader.acquireLatestImage() ?: return@OnImageAvailableListener
            try {
                val plane = image.planes.firstOrNull() ?: return@OnImageAvailableListener
                val buffer: ByteBuffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * image.width

                val bmpWidth = image.width + (rowPadding / pixelStride).coerceAtLeast(0)
                val tempBmp = Bitmap.createBitmap(bmpWidth, image.height, Bitmap.Config.ARGB_8888)
                buffer.rewind()
                tempBmp.copyPixelsFromBuffer(buffer)

                val cropped = if (bmpWidth != image.width) {
                    Bitmap.createBitmap(tempBmp, 0, 0, image.width, image.height).also {
                        tempBmp.recycle()
                    }
                } else {
                    tempBmp
                }

                synchronized(bitmapLock) {
                    latestBitmap?.recycle()
                    latestBitmap = cropped
                }
            } catch (_: Exception) {
            } finally {
                image.close()
            }
    }

    // Ekran döndüğünde yakalama boyutunu güncelle
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val display = virtualDisplay ?: return
        val metrics = screenMetrics()
        val reader = ImageReader.newInstance(metrics.widthPixels, metrics.heightPixels, PixelFormat.RGBA_8888, 2)
        reader.setOnImageAvailableListener(frameListener, null)
        display.resize(metrics.widthPixels, metrics.heightPixels, metrics.densityDpi)
        display.surface = reader.surface
        imageReader?.close()
        imageReader = reader
    }

    @Suppress("DEPRECATION")
    private fun screenMetrics(): android.util.DisplayMetrics {
        val wm = getSystemService(WINDOW_SERVICE) as android.view.WindowManager
        return android.util.DisplayMetrics().also { wm.defaultDisplay.getRealMetrics(it) }
    }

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

        val metrics = screenMetrics()
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader.setOnImageAvailableListener(frameListener, null)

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

    // Ekrandaki "[26] Yaratık Adı" etiketleri (ekran pikseli) ve karenin alındığı an
    @Volatile
    var mobLabels: List<Pair<String, android.graphics.Rect>> = emptyList()
        private set

    @Volatile
    var mobLabelsAt = 0L
        private set

    private val mobLabelPattern = Regex("""^\s*[\[({]\s*\d{1,3}\s*[\])}]\s*\p{L}.*""")

    fun maybeRunOcr(nowMs: Long) {
        if (ocrBusy || (nowMs - lastOcrMs) < 450L) return
        val copyBmp = synchronized(bitmapLock) {
            val bmp = latestBitmap ?: return
            if (bmp.isRecycled) return
            bmp.copy(Bitmap.Config.ARGB_8888, false)
        }
        ocrBusy = true
        lastOcrMs = nowMs

        val image = InputImage.fromBitmap(copyBmp, 0)
        textRecognizer.process(image)
            .addOnSuccessListener { result ->
                latestOcrText = result.text ?: ""
                mobLabels = result.textBlocks.flatMap { it.lines }.mapNotNull { line ->
                    val box = line.boundingBox
                    if (box != null && mobLabelPattern.matches(line.text)) line.text to box else null
                }
                mobLabelsAt = nowMs
            }
            .addOnCompleteListener {
                copyBmp.recycle()
                ocrBusy = false
            }
    }

    fun sampleNormalizedPixel(normX: Float, normY: Float): Int? {
        synchronized(bitmapLock) {
            val bmp = latestBitmap ?: return null
            if (bmp.isRecycled) return null
            val px = ((normX.coerceIn(0f, 1000f) / 1000f) * (bmp.width - 1)).toInt().coerceIn(0, bmp.width - 1)
            val py = ((normY.coerceIn(0f, 1000f) / 1000f) * (bmp.height - 1)).toInt().coerceIn(0, bmp.height - 1)
            return bmp.getPixel(px, py)
        }
    }

    fun sampleAverageNormalizedColor(normX: Float, normY: Float): Int? {
        synchronized(bitmapLock) {
            val bmp = latestBitmap ?: return null
            if (bmp.isRecycled) return null
            val cx = ((normX.coerceIn(0f, 1000f) / 1000f) * (bmp.width - 1)).toInt().coerceIn(0, bmp.width - 1)
            val cy = ((normY.coerceIn(0f, 1000f) / 1000f) * (bmp.height - 1)).toInt().coerceIn(0, bmp.height - 1)

            var sumR = 0
            var sumG = 0
            var sumB = 0
            var count = 0

            for (dx in -4..4 step 4) {
                for (dy in -4..4 step 4) {
                    val px = (cx + dx).coerceIn(0, bmp.width - 1)
                    val py = (cy + dy).coerceIn(0, bmp.height - 1)
                    val c = bmp.getPixel(px, py)
                    sumR += Color.red(c)
                    sumG += Color.green(c)
                    sumB += Color.blue(c)
                    count++
                }
            }
            if (count == 0) return null
            return Color.rgb(sumR / count, sumG / count, sumB / count)
        }
    }

    private fun releaseProjection() {
        virtualDisplay?.release()
        virtualDisplay = null
        mediaProjection?.stop()
        mediaProjection = null
        imageReader?.close()
        imageReader = null
        synchronized(bitmapLock) {
            latestBitmap?.recycle()
            latestBitmap = null
        }
    }

    private fun startForegroundNotification() {
        val channelId = "velmoria_capture_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Ekran Analizi ve OCR Servisi",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("LAND OF VELMORIA FARM")
            .setContentText("Can barı, hedef ve OCR metin okuma aktif")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
        startForeground(1001, notification)
    }

    override fun onDestroy() {
        releaseProjection()
        textRecognizer.close()
        if (instance == this) instance = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        var instance: ScreenCaptureService? = null
    }
}
