package com.velmoria.autofarm

import android.app.Activity
import android.content.Context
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
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private val prefs by lazy { getSharedPreferences("velmoria_farm_prefs", Context.MODE_PRIVATE) }

    private val screenCaptureLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                    putExtra("RESULT_CODE", result.resultCode)
                    putExtra("DATA", result.data)
                }
                startForegroundService(serviceIntent)
                tvStatus.text = "Durum: Ekran analizi ve OCR aktif."
            } else {
                tvStatus.text = "Durum: Ekran analizi izni verilmedi."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val swWalkEnabled = findViewById<MaterialSwitch>(R.id.swWalkEnabled)
        val swContinuousWalk = findViewById<MaterialSwitch>(R.id.swContinuousWalk)
        val swCircleWalkMode = findViewById<MaterialSwitch>(R.id.swCircleWalkMode)
        val spTargetPlace = findViewById<Spinner>(R.id.spTargetPlace)
        val etWalkX = findViewById<EditText>(R.id.etWalkX)
        val etWalkY = findViewById<EditText>(R.id.etWalkY)
        val etWalkInterval = findViewById<EditText>(R.id.etWalkInterval)

        val swOcrEnabled = findViewById<MaterialSwitch>(R.id.swOcrEnabled)
        val swStopWalkOnMobMatch = findViewById<MaterialSwitch>(R.id.swStopWalkOnMobMatch)
        val etTargetMobName = findViewById<EditText>(R.id.etTargetMobName)

        val swTargetCheckEnabled = findViewById<MaterialSwitch>(R.id.swTargetCheckEnabled)
        val etMobX = findViewById<EditText>(R.id.etMobX)
        val etMobY = findViewById<EditText>(R.id.etMobY)
        val etMobMode = findViewById<EditText>(R.id.etMobMode)

        val swEnterCaveEnabled = findViewById<MaterialSwitch>(R.id.swEnterCaveEnabled)
        val etEnterX = findViewById<EditText>(R.id.etEnterX)
        val etEnterY = findViewById<EditText>(R.id.etEnterY)
        val etEnterCooldown = findViewById<EditText>(R.id.etEnterCooldown)

        val etAttackX = findViewById<EditText>(R.id.etAttackX)
        val etAttackY = findViewById<EditText>(R.id.etAttackY)
        val etAttackInterval = findViewById<EditText>(R.id.etAttackInterval)

        val swUltiEnabled = findViewById<MaterialSwitch>(R.id.swUltiEnabled)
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
        val swAutoPotFallback = findViewById<MaterialSwitch>(R.id.swAutoPotFallback)

        tvStatus = findViewById(R.id.tvStatus)

        val placeNames = TargetPlace.entries.map { it.displayName }
        spTargetPlace.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, placeNames)

        val savedCfg = loadConfigFromPrefs()
        AutoTapService.config = savedCfg

        swWalkEnabled.isChecked = savedCfg.walkEnabled
        swContinuousWalk.isChecked = savedCfg.continuousWalk
        swCircleWalkMode.isChecked = savedCfg.circleWalkMode
        spTargetPlace.setSelection(TargetPlace.entries.indexOf(savedCfg.targetPlace).coerceAtLeast(0))
        etWalkX.setText(savedCfg.walkX.toInt().toString())
        etWalkY.setText(savedCfg.walkY.toInt().toString())
        etWalkInterval.setText(savedCfg.walkIntervalMs.toString())

        swOcrEnabled.isChecked = savedCfg.ocrEnabled
        swStopWalkOnMobMatch.isChecked = savedCfg.stopWalkOnMobMatch
        etTargetMobName.setText(savedCfg.targetMobNames)

        swTargetCheckEnabled.isChecked = savedCfg.mobCheckEnabled
        etMobX.setText(savedCfg.mobSampleX.toInt().toString())
        etMobY.setText(savedCfg.mobSampleY.toInt().toString())
        etMobMode.setText(savedCfg.mobMode.toString())

        swEnterCaveEnabled.isChecked = savedCfg.enterCaveEnabled
        etEnterX.setText(savedCfg.enterCaveX.toInt().toString())
        etEnterY.setText(savedCfg.enterCaveY.toInt().toString())
        etEnterCooldown.setText(savedCfg.enterCaveCooldownMs.toString())

        etAttackX.setText(savedCfg.attackX.toInt().toString())
        etAttackY.setText(savedCfg.attackY.toInt().toString())
        etAttackInterval.setText(savedCfg.attackIntervalMs.toString())

        swUltiEnabled.isChecked = savedCfg.ultiEnabled
        etUltiX.setText(savedCfg.ultiX.toInt().toString())
        etUltiY.setText(savedCfg.ultiY.toInt().toString())
        etUltiInterval.setText(savedCfg.ultiIntervalMs.toString())

        etSmallPotX.setText(savedCfg.smallPotX.toInt().toString())
        etSmallPotY.setText(savedCfg.smallPotY.toInt().toString())
        etPotCooldown.setText(savedCfg.potCooldownMs.toString())

        etHpStartX.setText(savedCfg.hpBarStartX.toInt().toString())
        etHpEndX.setText(savedCfg.hpBarEndX.toInt().toString())
        etHpBarY.setText(savedCfg.hpBarY.toInt().toString())
        etHpThresholdPct.setText(savedCfg.hpThresholdPct.toString())
        swAutoPotFallback.isChecked = savedCfg.autoPotFallback

        var firstSpinnerTrigger = true
        spTargetPlace.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (firstSpinnerTrigger) {
                    firstSpinnerTrigger = false
                    return
                }
                val selected = TargetPlace.entries.getOrElse(position) { TargetPlace.MURKMIRE }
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
                TargetPlace.MURKMIRE
            }

            val cfg = FarmConfig(
                walkEnabled = swWalkEnabled.isChecked,
                continuousWalk = swContinuousWalk.isChecked,
                circleWalkMode = swCircleWalkMode.isChecked,
                targetPlace = selectedPlace,
                walkX = (etWalkX.text.toString().toFloatOrNull() ?: 145f).coerceIn(0f, 1000f),
                walkY = (etWalkY.text.toString().toFloatOrNull() ?: 760f).coerceIn(0f, 1000f),
                walkIntervalMs = (etWalkInterval.text.toString().toLongOrNull() ?: selectedPlace.defaultIntervalMs).coerceAtLeast(350L),

                ocrEnabled = swOcrEnabled.isChecked,
                stopWalkOnMobMatch = swStopWalkOnMobMatch.isChecked,
                targetMobNames = etTargetMobName.text.toString().trim(),

                mobCheckEnabled = swTargetCheckEnabled.isChecked,
                mobSampleX = (etMobX.text.toString().toFloatOrNull() ?: 500f).coerceIn(0f, 1000f),
                mobSampleY = (etMobY.text.toString().toFloatOrNull() ?: 220f).coerceIn(0f, 1000f),
                mobMode = (etMobMode.text.toString().toIntOrNull() ?: 0).coerceIn(0, 1),

                enterCaveEnabled = swEnterCaveEnabled.isChecked,
                enterCaveX = (etEnterX.text.toString().toFloatOrNull() ?: 820f).coerceIn(0f, 1000f),
                enterCaveY = (etEnterY.text.toString().toFloatOrNull() ?: 650f).coerceIn(0f, 1000f),
                enterCaveCooldownMs = (etEnterCooldown.text.toString().toLongOrNull() ?: 2500L).coerceAtLeast(800L),

                attackX = (etAttackX.text.toString().toFloatOrNull() ?: 910f).coerceIn(0f, 1000f),
                attackY = (etAttackY.text.toString().toFloatOrNull() ?: 780f).coerceIn(0f, 1000f),
                attackIntervalMs = (etAttackInterval.text.toString().toLongOrNull() ?: 500L).coerceAtLeast(220L),

                ultiEnabled = swUltiEnabled.isChecked,
                ultiX = (etUltiX.text.toString().toFloatOrNull() ?: 760f).coerceIn(0f, 1000f),
                ultiY = (etUltiY.text.toString().toFloatOrNull() ?: 560f).coerceIn(0f, 1000f),
                ultiIntervalMs = (etUltiInterval.text.toString().toLongOrNull() ?: 2200L).coerceAtLeast(500L),

                smallPotX = (etSmallPotX.text.toString().toFloatOrNull() ?: 430f).coerceIn(0f, 1000f),
                smallPotY = (etSmallPotY.text.toString().toFloatOrNull() ?: 885f).coerceIn(0f, 1000f),
                potCooldownMs = (etPotCooldown.text.toString().toLongOrNull() ?: 1800L).coerceAtLeast(600L),

                hpBarStartX = minOf(startX, endX),
                hpBarEndX = maxOf(startX, endX),
                hpBarY = (etHpBarY.text.toString().toFloatOrNull() ?: 682f).coerceIn(0f, 1000f),
                hpThresholdPct = (etHpThresholdPct.text.toString().toIntOrNull() ?: 65).coerceIn(5, 95),
                autoPotFallback = swAutoPotFallback.isChecked
            )

            saveConfigToPrefs(cfg)
            AutoTapService.config = cfg
            startService(Intent(this, FloatingControlService::class.java))
            tvStatus.text = "Durum: Ayarlar kaydedildi ve yüzen menü açıldı."
        }

        findViewById<Button>(R.id.btnHideMenu).setOnClickListener {
            AutoTapService.instance?.stopLoop()
            stopService(Intent(this, FloatingControlService::class.java))
            stopService(Intent(this, ScreenCaptureService::class.java))
            tvStatus.text = "Durum: Durduruldu."
        }
    }

    private fun saveConfigToPrefs(cfg: FarmConfig) {
        prefs.edit()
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
            .putFloat("smallPotX", cfg.smallPotX)
            .putFloat("smallPotY", cfg.smallPotY)
            .putLong("potCooldownMs", cfg.potCooldownMs)
            .putFloat("hpBarStartX", cfg.hpBarStartX)
            .putFloat("hpBarEndX", cfg.hpBarEndX)
            .putFloat("hpBarY", cfg.hpBarY)
            .putInt("hpThresholdPct", cfg.hpThresholdPct)
            .putBoolean("autoPotFallback", cfg.autoPotFallback)
            .apply()
    }

    private fun loadConfigFromPrefs(): FarmConfig {
        val placeName = prefs.getString("targetPlace", TargetPlace.MURKMIRE.name)
        val place = TargetPlace.entries.firstOrNull { it.name == placeName } ?: TargetPlace.MURKMIRE
        return FarmConfig(
            walkEnabled = prefs.getBoolean("walkEnabled", true),
            continuousWalk = prefs.getBoolean("continuousWalk", true),
            circleWalkMode = prefs.getBoolean("circleWalkMode", true),
            targetPlace = place,
            walkX = prefs.getFloat("walkX", 145f).coerceIn(0f, 1000f),
            walkY = prefs.getFloat("walkY", 760f).coerceIn(0f, 1000f),
            walkIntervalMs = prefs.getLong("walkIntervalMs", place.defaultIntervalMs).coerceAtLeast(350L),
            ocrEnabled = prefs.getBoolean("ocrEnabled", true),
            stopWalkOnMobMatch = prefs.getBoolean("stopWalkOnMobMatch", true),
            targetMobNames = prefs.getString("targetMobNames", "Giant Rat") ?: "Giant Rat",
            mobCheckEnabled = prefs.getBoolean("mobCheckEnabled", false),
            mobSampleX = prefs.getFloat("mobSampleX", 500f).coerceIn(0f, 1000f),
            mobSampleY = prefs.getFloat("mobSampleY", 220f).coerceIn(0f, 1000f),
            mobMode = prefs.getInt("mobMode", 0).coerceIn(0, 1),
            enterCaveEnabled = prefs.getBoolean("enterCaveEnabled", true),
            enterCaveX = prefs.getFloat("enterCaveX", 820f).coerceIn(0f, 1000f),
            enterCaveY = prefs.getFloat("enterCaveY", 650f).coerceIn(0f, 1000f),
            enterCaveCooldownMs = prefs.getLong("enterCaveCooldownMs", 2500L).coerceAtLeast(800L),
            attackX = prefs.getFloat("attackX", 910f).coerceIn(0f, 1000f),
            attackY = prefs.getFloat("attackY", 780f).coerceIn(0f, 1000f),
            attackIntervalMs = prefs.getLong("attackIntervalMs", 500L).coerceAtLeast(220L),
            ultiEnabled = prefs.getBoolean("ultiEnabled", true),
            ultiX = prefs.getFloat("ultiX", 760f).coerceIn(0f, 1000f),
            ultiY = prefs.getFloat("ultiY", 560f).coerceIn(0f, 1000f),
            ultiIntervalMs = prefs.getLong("ultiIntervalMs", 2200L).coerceAtLeast(500L),
            smallPotX = prefs.getFloat("smallPotX", 430f).coerceIn(0f, 1000f),
            smallPotY = prefs.getFloat("smallPotY", 885f).coerceIn(0f, 1000f),
            potCooldownMs = prefs.getLong("potCooldownMs", 1800L).coerceAtLeast(600L),
            hpBarStartX = prefs.getFloat("hpBarStartX", 438f).coerceIn(0f, 1000f),
            hpBarEndX = prefs.getFloat("hpBarEndX", 562f).coerceIn(0f, 1000f),
            hpBarY = prefs.getFloat("hpBarY", 682f).coerceIn(0f, 1000f),
            hpThresholdPct = prefs.getInt("hpThresholdPct", 65).coerceIn(5, 95),
            autoPotFallback = prefs.getBoolean("autoPotFallback", true)
        )
    }
}
