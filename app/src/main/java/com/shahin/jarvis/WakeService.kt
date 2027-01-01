package com.shahin.jarvis

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import org.json.JSONObject
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import org.vosk.android.StorageService

class WakeService : Service(), RecognitionListener {
    private var speech: SpeechService? = null
    private var started = false
    private var stopped = false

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

        StorageService.unpack(this, "model-en-us", "model",
            { model ->
                if (!stopped) {
                    try {
                        speech = SpeechService(Recognizer(model, 16000.0f), 16000.0f)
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

    override fun onResult(hypothesis: String?) {
        val heard = JSONObject(hypothesis ?: return).optString("text")
        if (heard.isEmpty()) return
        show("Heard: " + heard)

        val words = heard.split(" ")
        val wake = listOf("aether", "ether", "either")
        if (words.none { it in wake } || "open" !in words) return

        val text = heard.replace(" ", "").replace("'", "")
        val pkg = when {
            "youtube" in text -> "com.google.android.youtube"
            "whatsapp" in text || "whatsup" in text -> "com.whatsapp"
            "chrome" in text -> "com.android.chrome"
            "facebook" in text -> "com.facebook.katana"
            else -> return
        }
        val launch = packageManager.getLaunchIntentForPackage(pkg) ?: return
        startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun onPartialResult(hypothesis: String?) {}
    override fun onFinalResult(hypothesis: String?) {}
    override fun onTimeout() {}
    override fun onError(exception: Exception?) {
        show("Listening error")
    }

    override fun onDestroy() {
        stopped = true
        speech?.stop()
        speech?.shutdown()
        super.onDestroy()
    }
}
