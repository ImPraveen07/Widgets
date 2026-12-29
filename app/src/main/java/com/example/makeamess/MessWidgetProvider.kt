package com.example.makeamess

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import org.json.JSONArray
import org.json.JSONObject

class MessWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) {
            renderWidget(context, manager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action == ACTION_TOGGLE || action == ACTION_RESET) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_JSON, DEFAULT_JSON) ?: DEFAULT_JSON
            try {
                val obj = JSONObject(raw)
                val items = obj.optJSONArray("items") ?: JSONArray()
                if (action == ACTION_TOGGLE) {
                    val idx = intent.getIntExtra(EXTRA_INDEX, -1)
                    if (idx in 0 until items.length()) {
                        val item = items.getJSONObject(idx)
                        item.put("done", !item.optBoolean("done", false))
                    }
                } else {
                    for (i in 0 until items.length()) {
                        items.getJSONObject(i).put("done", false)
                    }
                }
                obj.put("items", items)
                prefs.edit().putString(KEY_JSON, obj.toString()).apply()
                refreshAll(context)
            } catch (_: Exception) {}
        }
    }

    companion object {
        const val PREFS = "makeamess_prefs"
        const val KEY_JSON = "widget_json"
        const val ACTION_TOGGLE = "com.example.makeamess.ACTION_TOGGLE"
        const val ACTION_RESET = "com.example.makeamess.ACTION_RESET"
        const val EXTRA_INDEX = "index"

        private val ROW_IDS = intArrayOf(
            R.id.row_0, R.id.row_1, R.id.row_2,
            R.id.row_3, R.id.row_4, R.id.row_5
        )

        const val DEFAULT_JSON = """{
  "title": "TODAY'S TOPICS",
  "items": [
    { "text": "Organic Reactions", "done": false },
    { "text": "Integration Practice", "done": false },
    { "text": "Electrostatics Notes", "done": false }
  ]
}"""

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MessWidgetProvider::class.java))
            for (id in ids) {
                renderWidget(context, manager, id)
            }
        }

        private fun renderWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val raw = prefs.getString(KEY_JSON, DEFAULT_JSON) ?: DEFAULT_JSON
            val views = RemoteViews(context.packageName, R.layout.widget_native)

            try {
                val obj = JSONObject(raw)
                val title = obj.optString("title", "MAKE-A-MESS").uppercase()
                val items = obj.optJSONArray("items") ?: JSONArray()
                var doneCount = 0
                val visibleCount = minOf(items.length(), ROW_IDS.size)

                for (i in ROW_IDS.indices) {
                    val rowId = ROW_IDS[i]
                    if (i < visibleCount) {
                        val item = items.getJSONObject(i)
                        val text = item.optString("text", "")
                        val done = item.optBoolean("done", false)
                        if (done) doneCount++

                        views.setViewVisibility(rowId, View.VISIBLE)
                        views.setTextViewText(rowId, (if (done) "■  " else "□  ") + text)
                        views.setTextColor(rowId, Color.parseColor(if (done) "#777777" else "#FFFFFF"))

                        val toggleIntent = Intent(context, MessWidgetProvider::class.java).apply {
                            action = ACTION_TOGGLE
                            putExtra(EXTRA_INDEX, i)
                        }
                        val pi = PendingIntent.getBroadcast(
                            context, 100 + i, toggleIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(rowId, pi)
                    } else {
                        views.setViewVisibility(rowId, View.GONE)
                    }
                }

                views.setTextViewText(R.id.w_title, title)
                views.setTextViewText(R.id.w_count, "$doneCount/$visibleCount")
            } catch (_: Exception) {
                views.setTextViewText(R.id.w_title, "INVALID JSON")
            }

            val resetIntent = Intent(context, MessWidgetProvider::class.java).apply {
                action = ACTION_RESET
            }
            val resetPi = PendingIntent.getBroadcast(
                context, 999, resetIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.w_reset, resetPi)

            manager.updateAppWidget(widgetId, views)
        }
    }
}
