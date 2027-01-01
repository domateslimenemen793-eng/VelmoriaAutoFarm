package com.velmoria.autofarm

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView

    private val screenCaptureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                    putExtra("RESULT_CODE", result.resultCode)
                    putExtra("DATA", result.data)
                }
                startForegroundService(serviceIntent)
                tvStatus.text = "Durum: Ekran analizi aktif (can barı okuma hazır)."
            } else {
                tvStatus.text = "Durum: Ekran analizi izni verilmedi."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etAttackX = findViewById<EditText>(R.id.etAttackX)
        val etAttackY = findViewById<EditText>(R.id.etAttackY)
        val etAttackInterval = findViewById<EditText>(R.id.etAttackInterval)

        val etWalkX = findViewById<EditText>(R.id.etWalkX)
        val etWalkY = findViewById<EditText>(R.id.etWalkY)
        val etWalkInterval = findViewById<EditText>(R.id.etWalkInterval)

        val etUltiX = findViewById<EditText>(R.id.etUltiX)
        val etUltiY = findViewById<EditText>(R.id.etUltiY)
        val etUltiInterval = findViewById<EditText>(R.id.etUltiInterval)

        val etSmallPotX = findViewById<EditText>(R.id.etSmallPotX)
        val etSmallPotY = findViewById<EditText>(R.id.etSmallPotY)
        val etPotCooldown = findViewById<EditText>(R.id.etPotCooldown)

        val etHpStartX = findViewById<EditText>(R.id.etHpStartX)
        val etHpEndX = findViewById<EditText>(R.id.etHpEndX)
        val etHpBarY = findViewById<EditText>(R.id.etHpBarY)
        val etHpThresholdPct = findViewById<EditText>(R.id.etHpThresholdPct)

        tvStatus = findViewById(R.id.tvStatus)

        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                tvStatus.text = "Durum: Üstte gösterme izni zaten açık."
            }
        }

        findViewById<Button>(R.id.btnScreenCapture).setOnClickListener {
            val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            screenCaptureLauncher.launch(mgr.createScreenCaptureIntent())
        }

        findViewById<Button>(R.id.btnShowMenu).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                tvStatus.text = "Durum: Önce 2. adımda üstte gösterme iznini verin."
                return@setOnClickListener
            }

            val startX = (etHpStartX.text.toString().toFloatOrNull() ?: 438f).coerceIn(0f, 1000f)
            val endX = (etHpEndX.text.toString().toFloatOrNull() ?: 562f).coerceIn(0f, 1000f)

            AutoTapService.config = FarmConfig(
                attackX = (etAttackX.text.toString().toFloatOrNull() ?: 910f).coerceIn(0f, 1000f),
                attackY = (etAttackY.text.toString().toFloatOrNull() ?: 780f).coerceIn(0f, 1000f),
                attackIntervalMs = (etAttackInterval.text.toString().toLongOrNull() ?: 450L).coerceAtLeast(150L),

                walkX = (etWalkX.text.toString().toFloatOrNull() ?: 145f).coerceIn(0f, 1000f),
                walkY = (etWalkY.text.toString().toFloatOrNull() ?: 760f).coerceIn(0f, 1000f),
                walkIntervalMs = (etWalkInterval.text.toString().toLongOrNull() ?: 1600L).coerceAtLeast(400L),

                ultiX = (etUltiX.text.toString().toFloatOrNull() ?: 760f).coerceIn(0f, 1000f),
                ultiY = (etUltiY.text.toString().toFloatOrNull() ?: 560f).coerceIn(0f, 1000f),
                ultiIntervalMs = (etUltiInterval.text.toString().toLongOrNull() ?: 3500L).coerceAtLeast(500L),

                smallPotX = (etSmallPotX.text.toString().toFloatOrNull() ?: 430f).coerceIn(0f, 1000f),
                smallPotY = (etSmallPotY.text.toString().toFloatOrNull() ?: 885f).coerceIn(0f, 1000f),
                potCooldownMs = (etPotCooldown.text.toString().toLongOrNull() ?: 2200L).coerceAtLeast(600L),

                hpBarStartX = minOf(startX, endX),
                hpBarEndX = maxOf(startX, endX),
                hpBarY = (etHpBarY.text.toString().toFloatOrNull() ?: 682f).coerceIn(0f, 1000f),
                hpThresholdPct = (etHpThresholdPct.text.toString().toIntOrNull() ?: 60).coerceIn(5, 95)
            )

            startService(Intent(this, FloatingControlService::class.java))
            tvStatus.text = "Durum: Yüzen menü açıldı. Oyunda BAŞLAT'a basabilirsiniz."
        }

        findViewById<Button>(R.id.btnHideMenu).setOnClickListener {
            AutoTapService.instance?.stopLoop()
            stopService(Intent(this, FloatingControlService::class.java))
            stopService(Intent(this, ScreenCaptureService::class.java))
            tvStatus.text = "Durum: Durduruldu."
        }
    }
}
