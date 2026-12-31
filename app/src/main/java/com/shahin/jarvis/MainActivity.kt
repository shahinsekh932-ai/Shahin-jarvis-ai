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
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var tts: TextToSpeech
    private lateinit var text: TextView
    private var lang = "bn-IN"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER

        text = TextView(this)
        text.text = "SHAHIN JARVIS AI\n\nHello Shahin!"
        text.textSize = 24f
        text.gravity = Gravity.CENTER
        layout.addView(text)

        addButton(layout, "🎤 বাংলা", "bn-IN")
        addButton(layout, "🎤 English", "en-IN")
        addButton(layout, "🎤 हिन्दी", "hi-IN")
        setContentView(layout)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = Locale.US
                tts.speak("Hello Shahin", TextToSpeech.QUEUE_FLUSH, null, "hello")
            }
        }
    }

    private fun addButton(layout: LinearLayout, label: String, code: String) {
        val button = Button(this)
        button.text = label
        button.textSize = 20f
        button.setOnClickListener { listen(code) }
        layout.addView(button)
    }

    private fun listen(code: String) {
        lang = code
        tts.stop()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, code)
        try {
            startActivityForResult(intent, 1)
        } catch (e: Exception) {
            text.text = "Voice recognition pawa jayni"
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1 && resultCode == RESULT_OK) {
            val said = data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            text.text = said
            tts.language = Locale.forLanguageTag(lang)
            tts.speak(said, TextToSpeech.QUEUE_FLUSH, null, "reply")
        }
    }

    override fun onDestroy() {
        tts.shutdown()
        super.onDestroy()
    }
}
