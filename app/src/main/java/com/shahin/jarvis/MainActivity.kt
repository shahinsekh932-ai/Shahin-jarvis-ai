package com.shahin.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.text.Normalizer
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var screen: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER

        screen = TextView(this)
        screen.text = "SHAHIN AETHER AI V3"
        screen.textSize = 24f
        screen.gravity = Gravity.CENTER
        layout.addView(screen)

        add(layout, "▶ Start Aether") { startAether() }
        add(layout, "⏹ Stop Aether") {
            stopService(Intent(this, WakeService::class.java))
            screen.text = "Aether stopped"
        }
        add(layout, "বাংলা") { listen("bn-IN") }
        add(layout, "English") { listen("en-IN") }
        add(layout, "हिन्दी") { listen("hi-IN") }
        setContentView(layout)
    }

    private fun add(layout: LinearLayout, label: String, action: () -> Unit) {
        val button = Button(this)
        button.text = label
        button.setOnClickListener { action() }
        layout.addView(button)
    }

    private fun startAether() {
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = needed.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            screen.text = "Allow korun, tarpor abar Start chapun"
            requestPermissions(missing.toTypedArray(), 2)
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            screen.text = "Display over other apps on korun, tarpor Start"
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + packageName)))
            return
        }
        startForegroundService(Intent(this, WakeService::class.java))
        screen.text = "Aether chalu hochhe..."
    }

    private fun listen(code: String) {
        stopService(Intent(this, WakeService::class.java))
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, code)
        try {
            startActivityForResult(intent, 1)
        } catch (e: Exception) {
            screen.text = "Voice pawa jayni"
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 1 || resultCode != RESULT_OK) return
        val said = data?.getStringArrayListExtra(
            RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
        screen.text = said
        openApp(clean(said).replace(" ", ""))
    }

    private fun clean(s: String) =
        Normalizer.normalize(s, Normalizer.Form.NFC).lowercase(Locale.ROOT)

    private fun openApp(text: String) {
        val apps = mapOf(
            "com.google.android.youtube" to listOf("youtube", "ইউটিউব", "यूट्यूब"),
            "com.whatsapp" to listOf("whatsapp", "হোয়াটসঅ্যাপ", "व्हाट्सएप"),
            "com.android.chrome" to listOf("chrome", "ক্রোম", "क्रोम"),
            "com.facebook.katana" to listOf("facebook", "ফেসবুক", "फेसबुक"))
        val match = apps.entries.firstOrNull { entry ->
            entry.value.any { text.contains(clean(it)) }
        } ?: return
        packageManager.getLaunchIntentForPackage(match.key)?.let { startActivity(it) }
    }
}
