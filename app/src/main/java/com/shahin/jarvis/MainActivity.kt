package com.shahin.jarvis

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val text = TextView(this)
        text.text = "SHAHIN JARVIS AI\n\nHello Shahin!"
        text.textSize = 24f
        text.gravity = Gravity.CENTER

        setContentView(text)
    }
}
