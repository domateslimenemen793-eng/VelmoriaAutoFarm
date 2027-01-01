package com.velmoria.autofarm

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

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
                tvStatus.text = "Durum: Ekran analizi aktif (can barı ve giriş butonu algılama hazır)."
            } else {
                tvStatus.text = "Durum: Ekran analizi izni verilmedi."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val swWalkEnabled = findViewById<SwitchCompat>(R.id.swWalkEnabled)
        val spTargetPlace = findViewById<Spinner>(R.id.spTargetPlace)
        val etWalkX = findViewById<EditText>(R.id.etWalkX)
        val etWalkY = findViewById<EditText>(R.id.etWalkY)
        val etWalkInterval = findViewById<EditText>(R.id.etWalkInterval)

        val swEnterCaveEnabled = findViewById<SwitchCompat>(R.id.swEnterCaveEnabled)
        val etEnterX = findViewById<EditText>(R.id.etEnterX)
        val etEnterY = findViewById<EditText>(R.id.etEnterY)
        val etEnterCooldown = findViewById<EditText>(R.id.etEnterCooldown)

        val etAttackX = findViewById<EditText>(R.id.etAttackX)
        val etAttackY = findViewById<EditText>(R.id.etAttackY)
        val etAttackInterval = findViewById<EditText>(R.id.etAttackInterval)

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

        val placeNames = TargetPlace.entries.map { it.displayName }
        spTargetPlace.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, placeNames)

        val initialIndex = TargetPlace.entries.indexOf(AutoTapService.config.targetPlace).coerceAtLeast(0)
        spTargetPlace.setSelection(initialIndex)

        spTargetPlace.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selected = TargetPlace.entries.getOrElse(position) { TargetPlace.THE_KEEPERS }
                if (selected != TargetPlace.CUSTOM) {
                    etWalkInterval.setText(selected.defaultIntervalMs.toString())
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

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
            val selectedPlace = TargetPlace.entries.getOrElse(spTargetPlace.selectedItemPosition) {
                TargetPlace.THE_KEEPERS
            }

            AutoTapService.config = FarmConfig(
                walkEnabled = swWalkEnabled.isChecked,
                targetPlace = selectedPlace,
                walkX = (etWalkX.text.toString().toFloatOrNull() ?: 145f).coerceIn(0f, 1000f),
                walkY = (etWalkY.text.toString().toFloatOrNull() ?: 760f).coerceIn(0f, 1000f),
                walkIntervalMs = (etWalkInterval.text.toString().toLongOrNull() ?: selectedPlace.defaultIntervalMs).coerceAtLeast(600L),

                enterCaveEnabled = swEnterCaveEnabled.isChecked,
                enterCaveX = (etEnterX.text.toString().toFloatOrNull() ?: 820f).coerceIn(0f, 1000f),
                enterCaveY = (etEnterY.text.toString().toFloatOrNull() ?: 650f).coerceIn(0f, 1000f),
                enterCaveCooldownMs = (etEnterCooldown.text.toString().toLongOrNull() ?: 2500L).coerceAtLeast(800L),

                attackX = (etAttackX.text.toString().toFloatOrNull() ?: 910f).coerceIn(0f, 1000f),
                attackY = (etAttackY.text.toString().toFloatOrNull() ?: 780f).coerceIn(0f, 1000f),
                attackIntervalMs = (etAttackInterval.text.toString().toLongOrNull() ?: 450L).coerceAtLeast(180L),

                ultiX = (etUltiX.text.toString().toFloatOrNull() ?: 760f).coerceIn(0f, 1000f),
                ultiY = (etUltiY.text.toString().toFloatOrNull() ?: 560f).coerceIn(0f, 1000f),
                ultiIntervalMs = (etUltiInterval.text.toString().toLongOrNull() ?: 3200L).coerceAtLeast(600L),

                smallPotX = (etSmallPotX.text.toString().toFloatOrNull() ?: 430f).coerceIn(0f, 1000f),
                smallPotY = (etSmallPotY.text.toString().toFloatOrNull() ?: 885f).coerceIn(0f, 1000f),
                potCooldownMs = (etPotCooldown.text.toString().toLongOrNull() ?: 1800L).coerceAtLeast(600L),

                hpBarStartX = minOf(startX, endX),
                hpBarEndX = maxOf(startX, endX),
                hpBarY = (etHpBarY.text.toString().toFloatOrNull() ?: 682f).coerceIn(0f, 1000f),
                hpThresholdPct = (etHpThresholdPct.text.toString().toIntOrNull() ?: 65).coerceIn(5, 95)
            )

            startService(Intent(this, FloatingControlService::class.java))
            tvStatus.text = "Durum: Yüzen menü açıldı. Hedef yer: ${selectedPlace.displayName}"
        }

        findViewById<Button>(R.id.btnHideMenu).setOnClickListener {
            AutoTapService.instance?.stopLoop()
            stopService(Intent(this, FloatingControlService::class.java))
            stopService(Intent(this, ScreenCaptureService::class.java))
            tvStatus.text = "Durum: Durduruldu."
        }
    }
}
