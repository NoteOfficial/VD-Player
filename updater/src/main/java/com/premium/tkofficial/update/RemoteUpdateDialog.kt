package com.premium.tkofficial.update

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** Remote JSON update notice for integration into the app that owns this module. */
object RemoteUpdateDialog {
    private val worker = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** Entry point intentionally named mrtk. Call from your own Activity. */
    @JvmStatic
    fun mrtk(activity: Activity, configUrl: String) {
        if (activity.isFinishing || activity.isDestroyed || !configUrl.startsWith("https://")) return
        worker.execute {
            val config = fetchJson(configUrl) ?: return@execute
            main.post {
                if (!activity.isFinishing && !activity.isDestroyed) render(activity, config)
            }
        }
    }

    private fun fetchJson(address: String): JSONObject? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
        } catch (_: Exception) {
            null // Network/JSON errors fail open: app remains usable.
        } finally {
            connection?.disconnect()
        }
    }

    private fun render(activity: Activity, json: JSONObject) {
        if (!json.optBoolean("enabled", false)) return
        val title = json.optString("title", "Update available")
        val appName = json.optString("appName", activity.applicationInfo.loadLabel(activity.packageManager).toString())
        val version = json.optString("newVersion", "")
        val button = json.optString("buttonText", "UPDATE NOW")
        val updateUrl = json.optString("updateUrl", "")
        if (!updateUrl.startsWith("https://")) return

        val bg = color(json.optJSONObject("theme")?.optString("background"), Color.rgb(10, 12, 16))
        val accent = color(json.optJSONObject("theme")?.optString("accent"), Color.rgb(39, 235, 140))
        val white = Color.WHITE
        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(activity, 20), dp(activity, 20), dp(activity, 20), dp(activity, 20))
            background = rounded(bg, dp(activity, 24), accent, dp(activity, 1))
        }
        val icon = ImageView(activity).apply {
            val appIcon = activity.packageManager.getApplicationIcon(activity.applicationInfo)
            setImageDrawable(appIcon)
            layoutParams = LinearLayout.LayoutParams(dp(activity, 76), dp(activity, 76)).apply { gravity = Gravity.CENTER }
        }
        root.addView(icon)
        ObjectAnimator.ofFloat(icon, View.TRANSLATION_Y, 0f, -dp(activity, 8).toFloat(), 0f).apply {
            duration = 1100L
            repeatCount = ValueAnimator.INFINITE
            start()
        }
        val badge = text(activity, "UPDATE AVAILABLE", 12f, accent, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(activity, 14), 0, dp(activity, 6)) }
        root.addView(badge)
        root.addView(text(activity, title, 22f, white, true).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(activity, 6)) })
        root.addView(text(activity, "$appName  ${if (version.isNotBlank()) "•  v$version" else ""}", 13f, Color.LTGRAY, false).apply { gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(activity, 14)) })

        val content = json.optJSONArray("content") ?: JSONArray()
        val contentBox = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(activity, 14), dp(activity, 12), dp(activity, 14), dp(activity, 12))
            background = rounded(Color.rgb(20, 24, 30), dp(activity, 16), Color.argb(90, accent), dp(activity, 1))
        }
        for (i in 0 until content.length()) {
            val item = content.optJSONObject(i) ?: continue
            val type = item.optString("type", "normal")
            val line = item.optString("text", "")
            if (line.isBlank()) continue
            val style = when (type) {
                "heading" -> Triple(16f, accent, true)
                "highlight" -> Triple(14f, accent, true)
                "warning" -> Triple(14f, Color.rgb(255, 190, 65), true)
                "success" -> Triple(14f, accent, true)
                "bullet" -> Triple(14f, white, false)
                "separator" -> Triple(1f, Color.TRANSPARENT, false)
                else -> Triple(14f, Color.rgb(225, 230, 235), false)
            }
            if (type == "separator") {
                val divider = View(activity).apply { setBackgroundColor(Color.argb(100, accent)) }
                contentBox.addView(divider, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1)).apply { setMargins(0, dp(activity, 8), 0, dp(activity, 8)) })
                continue
            }
            val prefix = if (type == "bullet") "•  " else ""
            val textView = text(activity, prefix + line, style.first, style.second, style.third)
            textView.setPadding(0, dp(activity, 5), 0, dp(activity, 5))
            contentBox.addView(textView)
        }
        val scroll = ScrollView(activity).apply { isFillViewport = false; addView(contentBox) }
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 190)))
        val action = TextView(activity).apply {
            text = button
            textSize = 15f
            setTextColor(Color.rgb(4, 20, 12))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(activity, 15), 0, dp(activity, 15))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Color.WHITE, accent, Color.argb(0, 0, 0, 0))).apply { cornerRadius = dp(activity, 14).toFloat() }
            setOnClickListener {
                try { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl))) } catch (_: Exception) { }
            }
        }
        root.addView(action, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 52)).apply { topMargin = dp(activity, 16) })

        AlertDialog.Builder(activity)
            .setView(root)
            .create()
            .apply {
                setOnShowListener { window?.setBackgroundDrawableResource(android.R.color.transparent) }
                setCanceledOnTouchOutside(true) // No Cancel/Later/Close button; Back/outside remains available.
                show()
            }
    }

    private fun text(activity: Activity, value: String, size: Float, tint: Int, bold: Boolean): TextView = TextView(activity).apply {
        text = value; textSize = size; setTextColor(tint); if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun rounded(color: Int, radius: Int, stroke: Int, strokeWidth: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius.toFloat(); setStroke(strokeWidth, stroke)
    }

    private fun color(value: String?, fallback: Int): Int = try {
        if (value.isNullOrBlank()) fallback else Color.parseColor(value)
    } catch (_: Exception) { fallback }

    private fun dp(activity: Activity, value: Int): Int = (value * activity.resources.displayMetrics.density).toInt()
}
