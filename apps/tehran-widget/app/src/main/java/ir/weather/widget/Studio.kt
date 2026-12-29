package ir.weather.widget

import android.app.*
import android.appwidget.*
import android.app.job.*
import android.content.*
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.net.URL
import java.util.concurrent.Executors

private const val PIN = "ir.weather.widget.PIN"
private fun prefs(c: Context) = c.getSharedPreferences("studio", 0)
private fun config(c: Context, id: Int) = try { JSONObject(prefs(c).getString("widget_$id", "{}") ?: "{}") } catch (_: Exception) { JSONObject() }
private fun save(c: Context, id: Int, data: JSONObject) { prefs(c).edit().putString("widget_$id", data.toString()).apply() }
private fun color(s: String, fallback: Int) = try { Color.parseColor(s) } catch (_: Exception) { fallback }

class StudioActivity : Activity() {
    override fun onCreate(state: Bundle?) { super.onCreate(state); show() }
    private fun show() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32,48,32,32) }
        box.addView(TextView(this).apply { text = "Widget Studio"; textSize = 28f })
        box.addView(TextView(this).apply { text = "ساخت و نصب ویجت روی صفحه اصلی"; textSize = 18f })
        box.addView(Button(this).apply { text = "ساخت ویجت جدید"; setOnClickListener { startActivity(Intent(this@StudioActivity, EditorActivity::class.java)) } })
        box.addView(Button(this).apply { text = "افزودن طرح از متن کپی‌شده"; setOnClickListener {
            val clip = getSystemService(android.content.ClipboardManager::class.java).primaryClip
            val raw = clip?.getItemAt(0)?.coerceToText(this@StudioActivity)?.toString() ?: ""
            try {
                val obj = JSONObject(raw)
                require(obj.optString("format") == "widget-studio-v1")
                if(obj.optString("type")=="alarm") startActivity(Intent(this@StudioActivity, AlarmImportActivity::class.java).putExtra("raw",obj.toString())) else startActivity(Intent(this@StudioActivity, EditorActivity::class.java).putExtra("template",obj.toString()))
            } catch (_: Exception) { Toast.makeText(this@StudioActivity,"قالب معتبر نیست",Toast.LENGTH_LONG).show() }
        } })
        box.addView(Button(this).apply { text="وارد کردن فایل ویجت آلارم"; setOnClickListener { startActivity(Intent(this@StudioActivity,AlarmImportActivity::class.java)) } })
        box.addView(Button(this).apply { text="تنظیمات آب‌وهوای زنده تهران"; setOnClickListener { startActivity(Intent(this@StudioActivity,ConfigActivity::class.java)) } })
        val ids = AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, StudioWidget::class.java))
        ids.forEach { id ->
            val cfg = config(this, id)
            box.addView(Button(this).apply {
                text = "ویرایش: " + cfg.optString("title", "ویجت") + " (#$id)"
                setOnClickListener { startActivity(Intent(this@StudioActivity, EditorActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)) }
            })
        }
        setContentView(ScrollView(this).apply { addView(box) })
    }
    override fun onResume() { super.onResume(); show() }
}

class EditorActivity : Activity() {
    private var id = AppWidgetManager.INVALID_APPWIDGET_ID
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) setResult(RESULT_CANCELED)
        val cfg = if (id != AppWidgetManager.INVALID_APPWIDGET_ID) config(this,id) else try { JSONObject(intent.getStringExtra("template") ?: "{}") } catch (_: Exception) { JSONObject() }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28,36,28,28) }
        box.addView(TextView(this).apply { text = "ویرایشگر ویجت • 4×1"; textSize = 24f })
        val types = listOf("متن دلخواه", "ساعت", "آب‌وهوا")
        val type = Spinner(this).apply { adapter = ArrayAdapter(this@EditorActivity,android.R.layout.simple_spinner_dropdown_item,types); setSelection(cfg.optInt("type",0).coerceIn(0,2)) }
        box.addView(type)
        fun field(label: String, value: String): EditText {
            box.addView(TextView(this).apply { text = label })
            return EditText(this).apply { setText(value); box.addView(this) }
        }
        val title = field("عنوان",cfg.optString("title","تهران"))
        val body = field("متن (برای نوع متن)",cfg.optString("body","سلام"))
        val bg = field("رنگ پس‌زمینه (مثلاً #263238)",cfg.optString("bg","#263238"))
        val fg = field("رنگ متن",cfg.optString("fg","#FFFFFF"))
        val lat = field("عرض جغرافیایی آب‌وهوا",cfg.optString("lat","35.6892"))
        val lon = field("طول جغرافیایی آب‌وهوا",cfg.optString("lon","51.3890"))
        val preview = TextView(this).apply { textSize=20f; setPadding(16,16,16,16) }
        box.addView(preview)
        fun data(): JSONObject = JSONObject().put("type",type.selectedItemPosition).put("title",title.text.toString()).put("body",body.text.toString()).put("bg",bg.text.toString()).put("fg",fg.text.toString()).put("lat",lat.text.toString()).put("lon",lon.text.toString())
        fun update() { preview.text = title.text.toString()+"   "+body.text.toString(); preview.setBackgroundColor(color(bg.text.toString(),Color.DKGRAY)); preview.setTextColor(color(fg.text.toString(),Color.WHITE)) }
        box.addView(Button(this).apply { text="پیش‌نمایش"; setOnClickListener { update() } })
        box.addView(Button(this).apply { text=if(id == AppWidgetManager.INVALID_APPWIDGET_ID) "نصب روی صفحه اصلی" else "ذخیره تغییرات"; setOnClickListener {
            val d=data()
            if(id != AppWidgetManager.INVALID_APPWIDGET_ID) { save(this@EditorActivity,id,d); StudioWidget.refresh(this@EditorActivity,id); setResult(RESULT_OK,Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)); finish() }
            else {
                val manager=AppWidgetManager.getInstance(this@EditorActivity)
                if(!manager.isRequestPinAppWidgetSupported) { Toast.makeText(this@EditorActivity,"لانچر پشتیبانی نمی‌کند؛ از فهرست ویجت‌ها اضافه کنید",Toast.LENGTH_LONG).show() }
                else {
                    val callback=Intent(this@EditorActivity,StudioWidget::class.java).setAction(PIN).putExtra("config",d.toString())
                    val pi=PendingIntent.getBroadcast(this@EditorActivity, (System.currentTimeMillis()%Int.MAX_VALUE).toInt(),callback,PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_MUTABLE)
                    manager.requestPinAppWidget(ComponentName(this@EditorActivity,StudioWidget::class.java),null,pi)
                    finish()
                }
            }
        } })
        update(); setContentView(ScrollView(this).apply { addView(box) })
    }
}

class StudioWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context,intent)
        if(intent.action == PIN) {
            val id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID)
            if(id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                try { save(context,id,JSONObject(intent.getStringExtra("config") ?: "{}")); refresh(context,id) } catch (_: Exception) {}
            }
        }
    }
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) { ids.forEach { refresh(context,it) } }
    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { id -> prefs(context).edit().remove("widget_$id").apply(); context.getSystemService(JobScheduler::class.java).cancel(id) }
    }
    companion object {
        fun refresh(c: Context,id: Int) {
            val cfg=config(c,id)
            val views=RemoteViews(c.packageName,R.layout.studio_widget)
            val type=cfg.optInt("type",0)
            val fg=color(cfg.optString("fg"),Color.WHITE)
            views.setInt(R.id.studio_root,"setBackgroundColor",color(cfg.optString("bg"),Color.rgb(38,50,56)))
            views.setTextColor(R.id.studio_title,fg); views.setTextColor(R.id.studio_body,fg); views.setTextColor(R.id.studio_clock,fg)
            views.setTextViewText(R.id.studio_title,cfg.optString("title","ویجت"))
            views.setViewVisibility(R.id.studio_clock,if(type==1) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.studio_body,if(type==1) View.GONE else View.VISIBLE)
            views.setTextViewText(R.id.studio_body,if(type==2) cfg.optString("weather","--°") else cfg.optString("body","سلام"))
            val edit=Intent(c,EditorActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
            views.setOnClickPendingIntent(R.id.studio_root,PendingIntent.getActivity(c,id,edit,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            AppWidgetManager.getInstance(c).updateAppWidget(id,views)
            val jobs=c.getSystemService(JobScheduler::class.java)
            if(type==2) {
                val service=ComponentName(c,StudioJob::class.java)
                if(jobs.getPendingJob(id)==null) jobs.schedule(JobInfo.Builder(id,service).setPeriodic(900000L).setPersisted(true).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build())
                jobs.schedule(JobInfo.Builder(id+1000000,service).setMinimumLatency(0).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build())
            } else { jobs.cancel(id); jobs.cancel(id+1000000) }
        }
        fun displayWeather(c: Context,id: Int) {
            val cfg=config(c,id)
            val views=RemoteViews(c.packageName,R.layout.studio_widget)
            views.setTextViewText(R.id.studio_body,cfg.optString("weather","--°"))
            AppWidgetManager.getInstance(c).partiallyUpdateAppWidget(id,views)
        }
    }
}
class StudioJob : JobService() {
    private val pool=Executors.newSingleThreadExecutor()
    override fun onStartJob(p: JobParameters): Boolean {
        val id=if(p.jobId>=1000000) p.jobId-1000000 else p.jobId
        pool.execute {
            try {
                val cfg=config(this,id)
                if(cfg.optInt("type",0)==2) {
                    val lat=cfg.optString("lat","35.6892").toDouble()
                    val lon=cfg.optString("lon","51.3890").toDouble()
                    require(lat in -90.0..90.0 && lon in -180.0..180.0)
                    val conn=URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m").openConnection()
                    conn.connectTimeout=10000; conn.readTimeout=10000
                    val obj=conn.getInputStream().bufferedReader().use { JSONObject(it.readText()) }
                    cfg.put("weather",obj.getJSONObject("current").getDouble("temperature_2m").toInt().toString()+"°C")
                    save(this,id,cfg); StudioWidget.displayWeather(this,id)
                }
            } catch (_: Exception) {} finally { jobFinished(p,false) }
        }
        return true
    }
    override fun onStopJob(p: JobParameters) = true
}
