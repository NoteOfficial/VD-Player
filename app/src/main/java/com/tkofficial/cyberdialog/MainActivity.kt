package com.tkofficial.cyberdialog

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.DecelerateInterpolator
import android.animation.ObjectAnimator
import android.animation.AnimatorSet
import android.animation.ValueAnimator
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts

/** Standalone showcase app for the TK OFFICIAL Cyber Dialog UI. */
class MainActivity : Activity() {
    private var dialog: Dialog? = null
    private var currentFileTarget: String? = null
    private var ambientAnimator: ValueAnimator? = null

    private val filePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let { selected ->
            val label = selected.lastPathSegment?.substringAfterLast('/') ?: "Selected file"
            Toast.makeText(this, "$currentFileTarget selected: $label", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 9, 13)
        window.navigationBarColor = Color.rgb(8, 9, 13)
        showCyberDialog()
    }

    private fun showCyberDialog() {
        val d = Dialog(this)
        dialog = d
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        d.setContentView(buildDialogContent(d))
        d.setCancelable(true)
        d.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            setDimAmount(0.78f)
            setLayout((resources.displayMetrics.widthPixels * 0.91f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        d.setOnShowListener {
            val root = d.findViewById<View>(ROOT_ID)
            root?.alpha = 0f
            root?.scaleX = 0.93f
            root?.scaleY = 0.93f
            root?.translationY = dp(18).toFloat()
            root?.animate()?.alpha(1f)?.scaleX(1f)?.scaleY(1f)?.translationY(0f)
                ?.setDuration(420)?.setInterpolator(DecelerateInterpolator(1.6f))?.start()
            // Lightweight repeating status pulse; cancelled when the dialog is dismissed.
            val pulse = d.findViewById<View>(STATUS_ID)
            ambientAnimator = ObjectAnimator.ofFloat(pulse, View.ALPHA, 1f, 0.62f, 1f).apply {
                duration = 1900L; repeatCount = ValueAnimator.INFINITE; start()
            }
            // Stagger the three component cards for a more polished entrance.
            val cards = listOf(CARD1_ID, CARD2_ID, CARD3_ID)
            cards.forEachIndexed { index, cardId ->
                d.findViewById<View>(cardId)?.apply {
                    alpha = 0f; translationY = dp(10).toFloat()
                    animate().alpha(1f).translationY(0f).setStartDelay(170L + index * 85L)
                        .setDuration(260L).setInterpolator(DecelerateInterpolator()).start()
                }
            }
        }
        d.setOnDismissListener { ambientAnimator?.cancel(); ambientAnimator = null }
        d.show()
        d.window?.setLayout((resources.displayMetrics.widthPixels * 0.91f).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun buildDialogContent(d: Dialog): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(16))
            background = panelBackground()
            id = ROOT_ID
        }
        // Accent rail
        val rail = View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(RED, RED_DARK)).apply { cornerRadius = dp(3).toFloat() }
        }
        root.addView(rail, LinearLayout.LayoutParams(dp(48), dp(4)).apply { bottomMargin = dp(14) })

        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = TextView(this).apply {
            text = "TK"; textSize = 19f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = rounded(RED, 14); setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        header.addView(logo)
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        titleCol.addView(text("TK OFFICIAL", 18f, Color.WHITE, true))
        titleCol.addView(text("ANDROID MODDING LAB", 10f, MUTED, false))
        header.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val status = TextView(this).apply {
            text = "● READY"; textSize = 10f; typeface = Typeface.DEFAULT_BOLD; setTextColor(GREEN)
            background = rounded(Color.rgb(20, 42, 34), 50); setPadding(dp(10), dp(7), dp(10), dp(7)); id = STATUS_ID
        }
        header.addView(status)
        root.addView(header)

        val scan = View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Color.TRANSPARENT, RED, Color.TRANSPARENT))
            alpha = 0.7f
        }
        root.addView(scan, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)).apply { topMargin = dp(14); bottomMargin = dp(14) })

        root.addView(text("SELECT COMPONENT", 11f, MUTED, true).apply { letterSpacing = 0.12f }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        root.addView(fileCard("ACCESS", "Access configuration file", "▣", RED, CARD1_ID) { pickFile("ACCESS") })
        root.addView(fileCard("CLASSES.DEX", "DEX file selection", "⌘", CYAN, CARD2_ID) { pickFile("CLASSES.DEX") })
        root.addView(fileCard("HOOK", "Hook settings · UI only", "⌁", RED, CARD3_ID) { showInfo("HOOK section is a configuration-only showcase. It does not execute hooks or inject code.") })

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0) }
        buttons.addView(actionButton("✕  CANCEL", RED) { d.dismiss() }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginEnd = dp(6) })
        buttons.addView(actionButton("↗  CONTACT", CYAN) { showInfo("Set your contact link in your own integration before release.") }, LinearLayout.LayoutParams(0, dp(46), 1f).apply { marginStart = dp(6) })
        root.addView(buttons)
        root.addView(text("CUSTOM CYBER UI  •  TK OFFICIAL", 9f, MUTED, false).apply { gravity = Gravity.CENTER; letterSpacing = 0.08f }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        return root
    }

    private fun fileCard(title: String, subtitle: String, icon: String, accent: Int, viewId: Int, action: () -> Unit): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(13), dp(12), dp(12), dp(12))
            background = rounded(Color.rgb(22, 26, 35), 15, Color.rgb(51, 57, 69), dp(1))
            isClickable = true; isFocusable = true; id = viewId
        }
        val iconBox = TextView(this).apply {
            text = icon; textSize = 19f; gravity = Gravity.CENTER; typeface = Typeface.DEFAULT_BOLD; setTextColor(accent)
            background = rounded(Color.rgb(39, 23, 31), 12); setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        card.addView(iconBox)
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(11), 0, 0, 0) }
        column.addView(text(title, 14f, Color.WHITE, true))
        column.addView(text(subtitle, 11f, MUTED, false).apply { setPadding(0, dp(3), 0, 0) })
        card.addView(column, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(text("›", 25f, accent, false))
        card.setOnClickListener {
            card.animate().scaleX(0.975f).scaleY(0.975f).setDuration(90).withEndAction {
                card.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
            }.start()
            action()
        }
        return card.also { }
    }

    private fun actionButton(label: String, accent: Int, action: () -> Unit): View = TextView(this).apply {
        text = label; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(accent)
        background = rounded(Color.rgb(22, 26, 35), 13, accent, dp(1))
        isClickable = true; isFocusable = true
        setOnClickListener {
            animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).withEndAction {
                animate().scaleX(1f).scaleY(1f).setDuration(140).start(); action()
            }.start()
        }
    }

    private fun pickFile(target: String) {
        currentFileTarget = target
        filePicker.launch(arrayOf("*/*"))
    }

    private fun showInfo(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun panelBackground(): GradientDrawable = GradientDrawable().apply {
        setColor(Color.rgb(12, 14, 19)); cornerRadius = dp(22).toFloat(); setStroke(dp(1), RED_DARK)
    }

    private fun rounded(color: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 0): GradientDrawable = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radiusDp).toFloat(); if (strokeColor != null) setStroke(strokeDp, strokeColor)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        dialog?.dismiss(); dialog = null
        super.onDestroy()
    }

    companion object {
        private const val ROOT_ID = 0x544B01
        private const val STATUS_ID = 0x544B02
        private const val CARD1_ID = 0x544B03
        private const val CARD2_ID = 0x544B04
        private const val CARD3_ID = 0x544B05
        private const val RED = 0xFFFF1744.toInt()
        private const val RED_DARK = 0xFF7D1029.toInt()
        private const val CYAN = 0xFF00E5FF.toInt()
        private const val GREEN = 0xFF00FF9C.toInt()
        private const val MUTED = 0xFF9299A8.toInt()
    }
}
