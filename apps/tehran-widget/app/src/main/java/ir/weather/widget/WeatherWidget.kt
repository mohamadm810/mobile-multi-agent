package ir.weather.widget
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
const val REFRESH = "ir.weather.widget.REFRESH"
class WeatherWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == REFRESH) schedule(context)
    }
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = schedule(context)
    override fun onDisabled(context: Context) = context.getSystemService(JobScheduler::class.java).cancelAll()
    companion object {
        fun schedule(context: Context) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            val service = ComponentName(context, RenderJob::class.java)
            val minutes = context.getSharedPreferences("s", 0).getInt("minutes", 15)
            val period = minutes * 60_000L
            if (jobs.getPendingJob(1)?.intervalMillis != period) {
                jobs.schedule(JobInfo.Builder(1, service).setPeriodic(period).setPersisted(true).build())
            }
            jobs.schedule(JobInfo.Builder(2, service).setOverrideDeadline(0).build())
        }
    }
}
