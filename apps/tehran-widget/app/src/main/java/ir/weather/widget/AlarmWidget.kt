package ir.weather.widget
import android.app.*
import android.appwidget.*
import android.content.*
import android.os.Bundle
import android.provider.AlarmClock
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class AlarmWidget : AppWidgetProvider() {
 override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){ ids.forEach { render(c,it) } }
 override fun onReceive(c:Context,i:Intent){ super.onReceive(c,i); if(i.action==AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED) AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c,AlarmWidget::class.java)).forEach { render(c,it) } }
 companion object {
 fun render(c:Context,id:Int){
 val a=c.getSystemService(AlarmManager::class.java).nextAlarmClock
 val v=RemoteViews(c.packageName,R.layout.alarm_widget)
 val time=if(a==null) "--:--" else SimpleDateFormat("HH:mm",Locale.US).format(Date(a.triggerTime))
 v.setTextViewText(R.id.alarm_time,time)
 val open=Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
 val pi=PendingIntent.getActivity(c,id,open,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
 v.setOnClickPendingIntent(R.id.alarm_root,pi)
 AppWidgetManager.getInstance(c).updateAppWidget(id,v)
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
