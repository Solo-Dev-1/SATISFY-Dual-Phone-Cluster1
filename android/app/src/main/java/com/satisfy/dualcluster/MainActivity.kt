package com.satisfy.dualcluster

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private val ink = 0xff172033.toInt()
    private val muted = 0xff5d687a.toInt()
    private val accent = 0xff2457d6.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showHome()
    }

    private fun baseLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(0xfff4f6fb.toInt())
        }
    }

    private fun heading(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 27f
        setTextColor(ink)
        typeface = Typeface.DEFAULT_BOLD
    }

    private fun body(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTextColor(muted)
        setLineSpacing(dp(3).toFloat(), 1f)
    }

    private fun action(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(0xffffffff.toInt())
            setBackgroundColor(accent)
            setOnClickListener { onClick() }
        }

    private fun showHome() {
        root = baseLayout()
        root.addView(heading("SATISFY Dual Cluster"))
        root.addView(body("Two-device task distribution prototype"), spaced())
        root.addView(body("Choose this device's role."), spaced())
        root.addView(action("Use as Master") { showRole("Master") }, spaced())
        root.addView(action("Use as Worker") { showRole("Worker") }, spaced())
        root.addView(body("Prototype UI • Network pairing is not connected yet."), spaced())
        setContentView(root)
    }

    private fun showRole(role: String) {
        root = baseLayout()
        root.addView(heading("$role device"), spaced())
        root.addView(body(
            if (role == "Master")
                "Master mode is selected. Device discovery and secure pairing are not implemented yet."
            else
                "Worker mode is selected. This device is not advertising or accepting connections yet."
        ), spaced())
        root.addView(body("Status: Not connected"), spaced())
        root.addView(body("No tasks can be sent or received in this build."), spaced())
        root.addView(action("Back") { showHome() }, spaced())
        setContentView(root)
    }

    private fun spaced(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(18) }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
