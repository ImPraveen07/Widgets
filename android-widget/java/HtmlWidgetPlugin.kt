package com.example.makeamess

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import com.getcapacitor.Plugin
import com.getcapacitor.PluginCall
import com.getcapacitor.PluginMethod
import com.getcapacitor.annotation.CapacitorPlugin
import java.io.File
import java.io.FileOutputStream

@CapacitorPlugin(name = "HtmlWidget")
class HtmlWidgetPlugin : Plugin() {

    @PluginMethod
    fun updateWidget(call: PluginCall) {
        val html = call.getString("html") ?: ""
        val size = call.getString("size") ?: "4x2"

        val (widthPx, heightPx) = when (size) {
            "2x2" -> Pair(450, 450)
            "4x4" -> Pair(900, 840)
            else -> Pair(900, 420)
        }

        Handler(Looper.getMainLooper()).post {
            try {
                val webView = WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    layout(0, 0, widthPx, heightPx)
                }

                webView.webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        Handler(Looper.getMainLooper()).postDelayed({
                            try {
                                webView.measure(
                                    View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
                                    View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY)
                                )
                                webView.layout(0, 0, widthPx, heightPx)

                                val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(bitmap)
                                webView.draw(canvas)

                                val file = File(context.filesDir, "widget_snapshot.png")
                                FileOutputStream(file).use { out ->
                                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                                }

                                val manager = AppWidgetManager.getInstance(context)
                                val component = ComponentName(context, HtmlWidgetProvider::class.java)
                                val ids = manager.getAppWidgetIds(component)
                                for (id in ids) {
                                    HtmlWidgetProvider.updateAppWidget(context, manager, id)
                                }

                                webView.destroy()
                                call.resolve()
                            } catch (e: Exception) {
                                call.reject("Render failed: ${e.message}")
                            }
                        }, 300)
                    }
                }

                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            } catch (e: Exception) {
                call.reject("WebView failed: ${e.message}")
            }
        }
    }
}
