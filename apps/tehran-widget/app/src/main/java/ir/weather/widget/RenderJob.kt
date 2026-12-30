package ir.weather.widget
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.job.JobParameters
import android.app.job.JobService
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.RemoteViews
import org.json.JSONArray
class RenderJob : JobService() {
    private val main = Handler(Looper.getMainLooper())
    private val active = mutableMapOf<Int, Pair<WebView, Runnable>>()
    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    override fun onStartJob(params: JobParameters): Boolean {
        val id = params.jobId
        close(id)
        val web = WebView(applicationContext)
        val timeout = Runnable { finish(params) }
        active[id] = web to timeout
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        val count = if (getSharedPreferences("s", 0).getBoolean("animate", true)) 10 else 1
        web.addJavascriptInterface(object {
            @JavascriptInterface
            fun request(url: String, requestId: Int) {
                val allowed = url.startsWith("https://api.open-meteo.com/v1/forecast?") || url.startsWith("https://api.met.no/weatherapi/locationforecast/2.0/compact?")
                Thread {
                    var body: String? = null
                    if (allowed) {
                        try {
                            val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                            conn.connectTimeout = 8000
                            conn.readTimeout = 8000
                            conn.setRequestProperty("User-Agent", "TehranWeatherWidget/1.0")
                            conn.setRequestProperty("Accept", "application/json")
                            conn.instanceFollowRedirects = true
                            try {
                                val status = conn.responseCode
                                body = if (status in 200..299) {
                                    conn.inputStream.bufferedReader().use { it.readText() }
                                } else {
                                    org.json.JSONObject().put("_http_error", status).toString()
                                }
                            } finally { conn.disconnect() }
                        } catch (e: Exception) {
                            body = org.json.JSONObject().put("_error", e.javaClass.simpleName).toString()
                        }
                    } else {
                        body = org.json.JSONObject().put("_error", "Blocked URL").toString()
                    }
                    val result = org.json.JSONObject.quote(body ?: "")
                    main.post {
                        if (active[params.jobId]?.first === web) web.evaluateJavascript("window.nativeResult($requestId,$result)", null)
                    }
                }.start()
            }
            @JavascriptInterface
            fun frames(json: String) {
                main.post {
                    if (active[id]?.first === web) {
                        show(JSONArray(json))
                        finish(params)
                    }
                }
            }
        }, "Android")
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                val js = assets.open("export.js").bufferedReader().use { it.readText() }
                view.evaluateJavascript(js.replace("__COUNT__", count.toString()), null)
            }
        }
        web.layout(0, 0, 900, 300)
        web.loadUrl("file:///android_asset/widget.html")
        main.postDelayed(timeout, 30_000)
        return true
    }
    private fun show(frames: JSONArray) {
        val views = RemoteViews(packageName, R.layout.widget)
        views.removeAllViews(R.id.flipper)
        for (i in 0 until frames.length()) {
            val bytes = Base64.decode(frames.getString(i).substringAfter(','), Base64.DEFAULT)
            val frame = RemoteViews(packageName, R.layout.frame)
            frame.setImageViewBitmap(R.id.image, BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
            views.addView(R.id.flipper, frame)
        }
        val intent = packageManager.getLaunchIntentForPackage("com.sec.android.daemonapp")
            ?: Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://weather.com/"))
        views.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        AppWidgetManager.getInstance(this).updateAppWidget(ComponentName(this, WeatherWidget::class.java), views)
    }
    private fun close(id: Int) {
        active.remove(id)?.let { (web, timeout) -> main.removeCallbacks(timeout); web.destroy() }
    }
    private fun finish(params: JobParameters) {
        close(params.jobId)
        jobFinished(params, false)
    }
    override fun onStopJob(params: JobParameters): Boolean {
        close(params.jobId)
        return true
    }
}
