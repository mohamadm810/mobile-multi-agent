package ir.weather.widget
import android.accessibilityservice.AccessibilityService
import android.app.*
import android.appwidget.*
import android.content.*
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.provider.AlarmClock
import android.widget.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class AlarmWidget : AppWidgetProvider() {
 override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){ ids.forEach { render(c,it) } }
 override fun onReceive(c:Context,i:Intent){ super.onReceive(c,i); if(i.action==AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED) refresh(c) }
 companion object {
  fun refresh(c:Context){ AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,AlarmWidget::class.java)).forEach { render(c,it) } }
  fun render(c:Context,id:Int){
   val prefs=c.getSharedPreferences("samsung_alarm_cache",Context.MODE_PRIVATE)
   val cached=prefs.getString("times","").orEmpty().split(",").filter { it.matches(Regex("\\d{2}:\\d{2}")) }
   val next=c.getSystemService(AlarmManager::class.java).nextAlarmClock
   val fallback=next?.let { SimpleDateFormat("HH:mm",Locale.US).format(Date(it.triggerTime)) }
   val times=if(cached.isNotEmpty()) cached else listOfNotNull(fallback)
   val first=times.getOrNull(0) ?: "--:--"
   val second=times.getOrNull(1)
   val v=RemoteViews(c.packageName,R.layout.alarm_widget)
   v.setTextViewText(R.id.alarm_time,if(second!=null) "$first  •  $second" else first)
   v.setTextViewText(R.id.alarm_caption,if(times.isEmpty()) "آلارمی ثبت نشده" else if(cached.isNotEmpty()) "آلارم‌های ساعت سامسونگ" else "نزدیک‌ترین آلارم")
   val open=Intent(c,AlarmOpenActivity::class.java)
   val pi=PendingIntent.getActivity(c,id,open,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
   v.setOnClickPendingIntent(R.id.alarm_root,pi)
   AppWidgetManager.getInstance(c).updateAppWidget(id,v)
  }
 }
}
class AlarmOpenActivity:Activity(){
 override fun onCreate(s:Bundle?){super.onCreate(s)
  try {
   val samsung=Intent(AlarmClock.ACTION_SHOW_ALARMS).setPackage("com.sec.android.app.clockpackage")
   if(samsung.resolveActivity(packageManager)!=null) startActivity(samsung)
   else {
    val launch=packageManager.getLaunchIntentForPackage("com.sec.android.app.clockpackage")
    if(launch!=null) startActivity(launch) else startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))
   }
  } catch(_:Exception){ try{startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))}catch(_:Exception){} }
  finish()
 }
}
class SamsungAlarmAccessibilityService:AccessibilityService(){
 override fun onInterrupt(){}
 override fun onAccessibilityEvent(event:AccessibilityEvent?){
  if(event==null || event.packageName?.toString()!="com.sec.android.app.clockpackage") return
  if(event.eventType!=AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED && event.eventType!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && event.eventType!=AccessibilityEvent.TYPE_VIEW_SCROLLED) return
  val root=rootInActiveWindow ?: return
  val found=linkedSetOf<String>()
  fun visit(node:AccessibilityNodeInfo?){
   if(node==null)return
   val raw=listOfNotNull(node.text?.toString(),node.contentDescription?.toString()).joinToString(" ")
   val normalized=raw.map { ch -> when(ch){ in '۰'..'۹' -> ('0'.code+ch.code-'۰'.code).toChar(); in '٠'..'٩' -> ('0'.code+ch.code-'٠'.code).toChar(); else -> ch } }.joinToString("")
   Regex("(?<![0-9])(?:[01]?[0-9]|2[0-3]):[0-5][0-9](?![0-9])").findAll(normalized).forEach { m ->
    val parts=m.value.split(":"); found.add(parts[0].padStart(2,'0')+":"+parts[1])
   }
   for(i in 0 until node.childCount) visit(node.getChild(i))
  }
  visit(root)
  if(found.isNotEmpty()){
   val sorted=found.sortedBy { it.substring(0,2).toInt()*60+it.substring(3,5).toInt() }
   getSharedPreferences("samsung_alarm_cache",MODE_PRIVATE).edit().putString("times",sorted.joinToString(",")).apply()
   AlarmWidget.refresh(this)
  }
 }
}
class AlarmImportActivity:Activity(){
 private fun pin(raw:String){
  val j=JSONObject(raw)
  require(j.optString("format")=="widget-studio-v1" && j.optString("type")=="alarm" && j.optInt("width")==1 && j.optInt("height")==1)
  val m=AppWidgetManager.getInstance(this)
  if(m.isRequestPinAppWidgetSupported) m.requestPinAppWidget(ComponentName(this,AlarmWidget::class.java),null,null)
  else Toast.makeText(this,"از فهرست ویجت‌ها اضافه کنید",Toast.LENGTH_LONG).show()
 }
 override fun onCreate(s:Bundle?){super.onCreate(s)
  try {
   val rawExtra=intent.getStringExtra("raw")
   if(rawExtra!=null){ pin(rawExtra); finish(); return }
   val uri=intent.data
   if(uri!=null) { val raw=contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText().take(8192) }; pin(raw); finish(); return }
   val b=Button(this); b.text="انتخاب فایل ویجت آلارم"; b.setOnClickListener { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),42) }; setContentView(b)
  } catch(e:Exception){ Toast.makeText(this,"فایل نامعتبر",Toast.LENGTH_LONG).show(); finish() }
 }
 override fun onActivityResult(r:Int,code:Int,data:Intent?){super.onActivityResult(r,code,data); if(r==42 && code==RESULT_OK){try {val raw=contentResolver.openInputStream(data!!.data!!)!!.bufferedReader().use { it.readText().take(8192) }; pin(raw)} catch(e:Exception){Toast.makeText(this,"فایل نامعتبر",Toast.LENGTH_LONG).show()}; finish()} }
}