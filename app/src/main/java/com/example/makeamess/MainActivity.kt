package com.example.makeamess

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject

class MainActivity : Activity() {

    private val aiPrompt = """
Return ONLY valid JSON (no markdown, no explanation) for a Make-A-Mess Android home screen widget.
Rules:
1. Format: { "title": "SHORT TITLE", "items": [ { "text": "Item name", "done": false } ] }
2. Maximum 6 items.
3. My widget idea is: [TYPE YOUR IDEA HERE]
""".trimIndent()

    private val habitSample = """{
  "title": "DAILY HABITS",
  "items": [
    { "text": "Drink 2L Water", "done": false },
    { "text": "30m Workout", "done": false },
    { "text": "Read 20 Pages", "done": false },
    { "text": "Sleep Before 11", "done": false }
  ]
}"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(MessWidgetProvider.PREFS, Context.MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0A0A0A"))
            setPadding(40, 80, 40, 40)
        }

        val header = TextView(this).apply {
            text = "● MAKE-A-MESS"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 28)
        }
        root.addView(header)

        val editor = EditText(this).apply {
            setBackgroundColor(Color.parseColor("#141414"))
            setTextColor(Color.parseColor("#F5F5F5"))
            typeface = Typeface.MONOSPACE
            textSize = 13f
            gravity = Gravity.TOP or Gravity.START
            minLines = 10
            setPadding(28, 28, 28, 28)
            setText(prefs.getString(MessWidgetProvider.KEY_JSON, MessWidgetProvider.DEFAULT_JSON))
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 20)
        }

        val studyBtn = Button(this).apply {
            text = "Study Sample"
            setOnClickListener { editor.setText(MessWidgetProvider.DEFAULT_JSON) }
        }
        val habitBtn = Button(this).apply {
            text = "Habit Sample"
            setOnClickListener { editor.setText(habitSample) }
        }
        val promptBtn = Button(this).apply {
            text = "Copy AI Prompt"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("AI Prompt", aiPrompt))
                Toast.makeText(this@MainActivity, "AI Prompt copied!", Toast.LENGTH_SHORT).show()
            }
        }
        btnRow.addView(studyBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        btnRow.addView(habitBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        btnRow.addView(promptBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(btnRow)

        root.addView(editor, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val applyBtn = Button(this).apply {
            text = "APPLY TO HOME SCREEN WIDGET"
            setBackgroundColor(Color.parseColor("#D71920"))
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            setOnClickListener {
                val text = editor.text.toString().trim()
                try {
                    JSONObject(text) // Validate JSON
                    prefs.edit().putString(MessWidgetProvider.KEY_JSON, text).apply()
                    MessWidgetProvider.refreshAll(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Widget updated!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "Invalid JSON format", Toast.LENGTH_SHORT).show()
                }
            }
        }
        val applyLp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 28 }
        root.addView(applyBtn, applyLp)

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }
}
