package com.premium.tkofficial.demo

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import com.premium.tkofficial.update.RemoteUpdateDialog

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = TextView(this).apply {
            text = "Remote Update Dialog demo\n\nThe sample checks your configured JSON endpoint."
            textSize = 20f
            setPadding(32, 48, 32, 32)
        }
        setContentView(text)

        // Replace this sample URL with your own HTTPS raw JSON URL.
        RemoteUpdateDialog.mrtk(this, "https://example.com/update.json")
    }
}
