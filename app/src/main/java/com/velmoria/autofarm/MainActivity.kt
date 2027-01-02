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

        val spMacroProfile = findViewById<Spinner>(R.id.spMacroProfile)
        val swRandomJitter = findViewById<MaterialSwitch>(R.id.swRandomJitter)
        val etJitterMs = findViewById<EditText>(R.id.etJitterMs)
        val etSessionLimitMin = findViewById<EditText>(R.id.etSessionLimitMin)
        val swLootDuringWalk = findViewById<MaterialSwitch>(R.id.swLootDuringWalk)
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
        val swLootEnabled = findViewById<MaterialSwitch>(R.id.swLootEnabled)
        val swDetectLootButton = findViewById<MaterialSwitch>(R.id.swDetectLootButton)
        val etLootX = findViewById<EditText>(R.id.etLootX)
        val etLootY = findViewById<EditText>(R.id.etLootY)
        val etLootInterval = findViewById<EditText>(R.id.etLootInterval)
        val swAutoReviveEnabled = findViewById<MaterialSwitch>(R.id.swAutoReviveEnabled)
        val etReviveX = findViewById<EditText>(R.id.etReviveX)
        val etReviveY = findViewById<EditText>(R.id.etReviveY)
        val etReviveIntervalSec = findViewById<EditText>(R.id.etReviveIntervalSec)
        val etHpThresholdPct = findViewById<EditText>(R.id.etHpThresholdPct)
        val swAutoPotFallback = findViewById<MaterialSwitch>(R.id.swAutoPotFallback)
        val etHpColorMode = findViewById<EditText>(R.id.etHpColorMode)

        tvStatus = findViewById(R.id.tvStatus)

        val placeNames = TargetPlace.entries.map { it.displayName }
        spTargetPlace.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, placeNames)

        val profileNames = MacroProfile.entries.map { it.displayName }
        spMacroProfile.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, profileNames)

        val savedCfg = loadConfigFromPrefs()
        AutoTapService.config = savedCfg

        spMacroProfile.setSelection(MacroProfile.entries.indexOf(savedCfg.macroProfile).coerceAtLeast(0))
        swRandomJitter.isChecked = savedCfg.randomJitter
        etJitterMs.setText(savedCfg.jitterMs.toString())
        etSessionLimitMin.setText(savedCfg.sessionLimitMin.toString())
        swLootDuringWalk.isChecked = savedCfg.lootDuringWalk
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
        swLootEnabled.isChecked = savedCfg.lootEnabled
        swDetectLootButton.isChecked = savedCfg.detectLootButton
        etLootX.setText(savedCfg.lootX.toInt().toString())
        etLootY.setText(savedCfg.lootY.toInt().toString())
        etLootInterval.setText(savedCfg.lootIntervalMs.toString())
        swAutoReviveEnabled.isChecked = savedCfg.autoReviveEnabled
        etReviveX.setText(savedCfg.reviveX.toInt().toString())
        etReviveY.setText(savedCfg.reviveY.toInt().toString())
        etReviveIntervalSec.setText(savedCfg.reviveIntervalSec.toString())
        swAutoPotFallback.isChecked = savedCfg.autoPotFallback
        etHpColorMode.setText(savedCfg.hpColorMode.toString())

        var firstProfileTrigger = true
        spMacroProfile.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (firstProfileTrigger) {
                    firstProfileTrigger = false
                    return
                }
                when (MacroProfile.entries.getOrElse(position) { MacroProfile.CUSTOM }) {
                    MacroProfile.AGGRESSIVE_FARM -> {
                        swWalkEnabled.isChecked = true
                        swContinuousWalk.isChecked = true
                        swCircleWalkMode.isChecked = true
                        etAttackInterval.setText("350")
                        etUltiInterval.setText("2800")
                        etHpThresholdPct.setText("65")
                    }
                    MacroProfile.SAFE_SURVIVAL -> {
                        swWalkEnabled.isChecked = true
                        swContinuousWalk.isChecked = false
                        swCircleWalkMode.isChecked = true
                        etAttackInterval.setText("600")
                        etUltiInterval.setText("4500")
                        etHpThresholdPct.setText("80")
                        swAutoPotFallback.isChecked = true
                    }
                    MacroProfile.PATROL_ONLY -> {
                        swWalkEnabled.isChecked = true
                        swContinuousWalk.isChecked = true
                        swCircleWalkMode.isChecked = true
                        swUltiEnabled.isChecked = false
                        etAttackInterval.setText("999999")
                    }
                    MacroProfile.CUSTOM -> Unit
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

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

            val startX = (etHpStartX.text.toString().toFloatOrNull() ?: 370f).coerceIn(0f, 1000f)
            val endX = (etHpEndX.text.toString().toFloatOrNull() ?: 629f).coerceIn(0f, 1000f)
            val selectedPlace = TargetPlace.entries.getOrElse(spTargetPlace.selectedItemPosition) {
                TargetPlace.MURKMIRE
            }

            val selectedProfile = MacroProfile.entries.getOrElse(spMacroProfile.selectedItemPosition) {
                MacroProfile.CUSTOM
            }
            val cfg = FarmConfig(
                macroProfile = selectedProfile,
                randomJitter = swRandomJitter.isChecked,
                jitterMs = (etJitterMs.text.toString().toLongOrNull() ?: 140L).coerceIn(0L, 1500L),
                sessionLimitMin = (etSessionLimitMin.text.toString().toIntOrNull() ?: 0).coerceIn(0, 1440),
                lootDuringWalk = swLootDuringWalk.isChecked,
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
                ultiX = (etUltiX.text.toString().toFloatOrNull() ?: 774f).coerceIn(0f, 1000f),
                ultiY = (etUltiY.text.toString().toFloatOrNull() ?: 629f).coerceIn(0f, 1000f),
                ultiIntervalMs = (etUltiInterval.text.toString().toLongOrNull() ?: 4000L).coerceAtLeast(500L),

                smallPotX = (etSmallPotX.text.toString().toFloatOrNull() ?: 400f).coerceIn(0f, 1000f),
                smallPotY = (etSmallPotY.text.toString().toFloatOrNull() ?: 913f).coerceIn(0f, 1000f),
                potCooldownMs = (etPotCooldown.text.toString().toLongOrNull() ?: 1800L).coerceAtLeast(600L),

                hpBarStartX = minOf(startX, endX),
                hpBarEndX = maxOf(startX, endX),
                hpBarY = (etHpBarY.text.toString().toFloatOrNull() ?: 757f).coerceIn(0f, 1000f),
                lootEnabled = swLootEnabled.isChecked,
                detectLootButton = swDetectLootButton.isChecked,
                lootX = (etLootX.text.toString().toFloatOrNull() ?: 860f).coerceIn(0f, 1000f),
                lootY = (etLootY.text.toString().toFloatOrNull() ?: 690f).coerceIn(0f, 1000f),
                lootIntervalMs = (etLootInterval.text.toString().toLongOrNull() ?: 1400L).coerceAtLeast(300L),
                autoReviveEnabled = swAutoReviveEnabled.isChecked,
                reviveX = (etReviveX.text.toString().toFloatOrNull() ?: 500f).coerceIn(0f, 1000f),
                reviveY = (etReviveY.text.toString().toFloatOrNull() ?: 740f).coerceIn(0f, 1000f),
                reviveIntervalSec = (etReviveIntervalSec.text.toString().toIntOrNull() ?: 25).coerceIn(5, 3600),
                hpThresholdPct = (etHpThresholdPct.text.toString().toIntOrNull() ?: 65).coerceIn(5, 95),
                hpColorMode = (etHpColorMode.text.toString().toIntOrNull() ?: 0).coerceIn(0, 2),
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
            .putFloat("smallPotX", cfg.smallPotX)
            .putFloat("smallPotY", cfg.smallPotY)
            .putLong("potCooldownMs", cfg.potCooldownMs)
            .putFloat("hpBarStartX", cfg.hpBarStartX)
            .putFloat("hpBarEndX", cfg.hpBarEndX)
            .putFloat("hpBarY", cfg.hpBarY)
            .putBoolean("lootEnabled", cfg.lootEnabled)
            .putBoolean("detectLootButton", cfg.detectLootButton)
            .putFloat("lootX", cfg.lootX)
            .putFloat("lootY", cfg.lootY)
            .putLong("lootIntervalMs", cfg.lootIntervalMs)
            .putBoolean("autoReviveEnabled", cfg.autoReviveEnabled)
            .putFloat("reviveX", cfg.reviveX)
            .putFloat("reviveY", cfg.reviveY)
            .putInt("reviveIntervalSec", cfg.reviveIntervalSec)
            .putInt("hpThresholdPct", cfg.hpThresholdPct)
            .putInt("hpColorMode", cfg.hpColorMode)
            .putBoolean("autoPotFallback", cfg.autoPotFallback)
            .apply()
    }

    private fun loadConfigFromPrefs(): FarmConfig {
        val placeName = prefs.getString("targetPlace", TargetPlace.MURKMIRE.name)
        val place = TargetPlace.entries.firstOrNull { it.name == placeName } ?: TargetPlace.MURKMIRE
        val profileName = prefs.getString("macroProfile", MacroProfile.CUSTOM.name)
        val profile = MacroProfile.entries.firstOrNull { it.name == profileName } ?: MacroProfile.CUSTOM
        return FarmConfig(
            macroProfile = profile,
            randomJitter = prefs.getBoolean("randomJitter", true),
            jitterMs = prefs.getLong("jitterMs", 140L).coerceIn(0L, 1500L),
            sessionLimitMin = prefs.getInt("sessionLimitMin", 0).coerceIn(0, 1440),
            lootDuringWalk = prefs.getBoolean("lootDuringWalk", true),
            walkEnabled = prefs.getBoolean("walkEnabled", true),
            continuousWalk = prefs.getBoolean("continuousWalk", true),
            circleWalkMode = prefs.getBoolean("circleWalkMode", true),
            targetPlace = place,
            walkX = prefs.getFloat("walkX", 145f).coerceIn(0f, 1000f),
            walkY = prefs.getFloat("walkY", 760f).coerceIn(0f, 1000f),
            walkIntervalMs = prefs.getLong("walkIntervalMs", place.defaultIntervalMs).coerceAtLeast(350L),
            ocrEnabled = prefs.getBoolean("ocrEnabled", true),
            stopWalkOnMobMatch = prefs.getBoolean("stopWalkOnMobMatch", false),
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
            ultiX = prefs.getFloat("ultiX", 774f).coerceIn(0f, 1000f),
            ultiY = prefs.getFloat("ultiY", 629f).coerceIn(0f, 1000f),
            ultiIntervalMs = prefs.getLong("ultiIntervalMs", 4000L).coerceAtLeast(500L),
            smallPotX = prefs.getFloat("smallPotX", 400f).coerceIn(0f, 1000f),
            smallPotY = prefs.getFloat("smallPotY", 913f).coerceIn(0f, 1000f),
            potCooldownMs = prefs.getLong("potCooldownMs", 1800L).coerceAtLeast(600L),
            hpBarStartX = prefs.getFloat("hpBarStartX", 370f).coerceIn(0f, 1000f),
            hpBarEndX = prefs.getFloat("hpBarEndX", 629f).coerceIn(0f, 1000f),
            hpBarY = prefs.getFloat("hpBarY", 757f).coerceIn(0f, 1000f),
            lootEnabled = prefs.getBoolean("lootEnabled", true),
            detectLootButton = prefs.getBoolean("detectLootButton", true),
            lootX = prefs.getFloat("lootX", 860f).coerceIn(0f, 1000f),
            lootY = prefs.getFloat("lootY", 690f).coerceIn(0f, 1000f),
            lootIntervalMs = prefs.getLong("lootIntervalMs", 1400L).coerceAtLeast(300L),
            autoReviveEnabled = prefs.getBoolean("autoReviveEnabled", false),
            reviveX = prefs.getFloat("reviveX", 500f).coerceIn(0f, 1000f),
            reviveY = prefs.getFloat("reviveY", 740f).coerceIn(0f, 1000f),
            reviveIntervalSec = prefs.getInt("reviveIntervalSec", 25).coerceIn(5, 3600),
            hpThresholdPct = prefs.getInt("hpThresholdPct", 65).coerceIn(5, 95),
            hpColorMode = prefs.getInt("hpColorMode", 0).coerceIn(0, 2),
            autoPotFallback = prefs.getBoolean("autoPotFallback", false)
        )
    }
}
