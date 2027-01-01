package com.velmoria.autofarm

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etAttackX = findViewById<EditText>(R.id.etAttackX)
        val etAttackY = findViewById<EditText>(R.id.etAttackY)
        val etPotX = findViewById<EditText>(R.id.etPotX)
        val etPotY = findViewById<EditText>(R.id.etPotY)
        val etAttackInterval = findViewById<EditText>(R.id.etAttackInterval)
        val etPotInterval = findViewById<EditText>(R.id.etPotInterval)
        val tvStatus = findViewById<TextView>(R.id.tvStatus)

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

        findViewById<Button>(R.id.btnShowMenu).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                tvStatus.text = "Durum: Önce üstte gösterme iznini verin."
                return@setOnClickListener
            }
            val ax = etAttackX.text.toString().toFloatOrNull() ?: 900f
            val ay = etAttackY.text.toString().toFloatOrNull() ?: 800f
            val px = etPotX.text.toString().toFloatOrNull() ?: 800f
            val py = etPotY.text.toString().toFloatOrNull() ?: 900f
            val aInt = etAttackInterval.text.toString().toLongOrNull() ?: 500L
            val pInt = etPotInterval.text.toString().toLongOrNull() ?: 10000L

            AutoTapService.updateTargets(ax, ay, aInt, px, py, pInt)
            startService(Intent(this, FloatingControlService::class.java))
            tvStatus.text = "Durum: Yüzen menü açıldı. Oyuna geçip başlatabilirsiniz."
        }

        findViewById<Button>(R.id.btnHideMenu).setOnClickListener {
            AutoTapService.instance?.stopLoop()
            stopService(Intent(this, FloatingControlService::class.java))
            tvStatus.text = "Durum: Durduruldu"
        }
    }
}
