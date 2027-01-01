package com.shahin.jarvis

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.text.Normalizer
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var tts: TextToSpeech
    private lateinit var screen: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER

        screen = TextView(this)
        screen.text = "SHAHIN JARVIS AI V2"
        screen.textSize = 24f
        screen.gravity = Gravity.CENTER
        layout.addView(screen)

        val languages = listOf("বাংলা" to "bn-IN",
            "English" to "en-IN", "हिन्दी" to "hi-IN")
        for ((label, code) in languages) {
            val button = Button(this)
            button.text = label
            button.setOnClickListener { listen(code) }
            layout.addView(button)
        }
        setContentView(layout)
        tts = TextToSpeech(this) { }
    }

    private fun listen(code: String) {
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
        screen.text = "V2\n" + said
        openApp(clean(said))
    }

    private fun clean(s: String) =
        Normalizer.normalize(s, Normalizer.Form.NFC).lowercase(Locale.ROOT)

    private fun openApp(said: String) {
        val apps = mapOf(
            "com.google.android.youtube" to listOf("youtube", "ইউটিউব", "यूट्यूब"),
            "com.whatsapp" to listOf("whatsapp", "হোয়াটসঅ্যাপ", "व्हाट्सएप"),
            "com.android.chrome" to listOf("chrome", "ক্রোম", "क्रोम"),
            "com.facebook.katana" to listOf("facebook", "ফেসবুক", "फेसबुक"))
        val text = said.replace(" ", "")
        val match = apps.entries.firstOrNull { entry ->
            entry.value.any { text.contains(clean(it)) }
        }
        val launch = match?.let { packageManager.getLaunchIntentForPackage(it.key) }
        if (launch != null) {
            startActivity(launch)
        } else {
            tts.speak("App not found", TextToSpeech.QUEUE_FLUSH, null, "no")
        }
    }

    override fun onDestroy() {
        tts.shutdown()
        super.onDestroy()
    }
}
