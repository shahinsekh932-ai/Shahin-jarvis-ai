package com.shahin.jarvis

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import org.json.JSONObject
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService
import java.util.Locale

class WakeService : Service(), RecognitionListener {
    private var speech: SpeechService? = null
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var started = false
    private var stopped = false
    private var awakeUntil = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") {
            stopSelf()
            return START_NOT_STICKY
        }
        if (started) return START_NOT_STICKY
        started = true

        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(
            "wake", "Aether", NotificationManager.IMPORTANCE_LOW))
        val first = notice("Loading...")
        if (Build.VERSION.SDK_INT >= 30) {
            startForeground(1, first,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(1, first)
        }

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { resumeMic() }
                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) { resumeMic() }
                })
            }
        }

        StorageService.unpack(this, "model-en-us", "model",
            { model ->
                if (!stopped) {
                    try {
                        val list = """["ether","either","open","you tube","youtube","what's up","chrome","face book","facebook","[unk]"]"""
                        speech = SpeechService(Recognizer(model, 16000.0f, list), 16000.0f)
                        speech?.startListening(this)
                        show("Listening")
                    } catch (e: Exception) {
                        show("Mic error")
                    }
                }
            },
            { _ -> show("Model error") })
        return START_NOT_STICKY
    }

    private fun say(words: String) {
        speech?.setPause(true)
        val result = tts?.speak(words, TextToSpeech.QUEUE_FLUSH, null, "reply")
        if (result != TextToSpeech.SUCCESS) resumeMic()
    }

    private fun resumeMic() {
        handler.postDelayed({
            if (!stopped) {
                speech?.reset()
                speech?.setPause(false)
            }
        }, 400)
    }

    override fun onResult(hypothesis: String?) {
        val heard = JSONObject(hypothesis ?: return).optString("text")
        if (heard.isEmpty()) return
        show("Heard: " + heard)

        val words = heard.split(" ")
        val called = "ether" in words || "either" in words
        val awake = SystemClock.elapsedRealtime() < awakeUntil
        if (!called && !awake) return

        val rest = words.filter { it != "ether" && it != "either" }
        if (rest.isEmpty()) {
            awakeUntil = SystemClock.elapsedRealtime() + 8000
            say("Yes sir?")
            return
        }
        awakeUntil = 0L

        val text = heard.replace(" ", "").replace("'", "")
        val app = when {
            "open" !in words -> null
            "youtube" in text -> "YouTube" to "com.google.android.youtube"
            "whatsup" in text -> "WhatsApp" to "com.whatsapp"
            "chrome" in text -> "Chrome" to "com.android.chrome"
            "facebook" in text -> "Facebook" to "com.facebook.katana"
            else -> null
        }
        if (app == null) {
            say("Sorry sir, I did not understand")
            return
        }
        val launch = packageManager.getLaunchIntentForPackage(app.second)
        if (launch == null) {
            say("Sorry sir, I could not find " + app.first)
            return
        }
        say("Yes sir, opening " + app.first)
        startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun notice(message: String): Notification {
        val stop = PendingIntent.getService(this, 0,
            Intent(this, WakeService::class.java).setAction("STOP"),
            PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "wake")
            .setContentTitle("SHAHIN AETHER AI")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stop)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun show(message: String) {
        getSystemService(NotificationManager::class.java)
            .notify(1, notice(message))
    }

    override fun onPartialResult(hypothesis: String?) {}
    override fun onFinalResult(hypothesis: String?) {}
    override fun onTimeout() {}
    override fun onError(exception: Exception?) {
        show("Listening error")
    }

    override fun onDestroy() {
        stopped = true
        handler.removeCallbacksAndMessages(null)
        speech?.stop()
        speech?.shutdown()
        tts?.shutdown()
        super.onDestroy()
    }
}
