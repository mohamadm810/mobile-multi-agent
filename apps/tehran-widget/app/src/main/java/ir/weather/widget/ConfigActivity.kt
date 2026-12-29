package ir.weather.widget
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.*
class ConfigActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val prefs = getSharedPreferences("s", 0)
        val choices = listOf(15, 30, 60)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 96, 48, 48) }
        box.addView(TextView(this).apply { text = "Update every (minutes)"; textSize = 18f })
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, choices)
        spinner.setSelection(choices.indexOf(prefs.getInt("minutes", 15)).coerceAtLeast(0))
        box.addView(spinner)
        val animate = CheckBox(this).apply { text = "Animate (uses more battery)"; isChecked = prefs.getBoolean("animate", true) }
        box.addView(animate)
        box.addView(Button(this).apply {
            text = "Save and refresh now"
            setOnClickListener {
                prefs.edit().putInt("minutes", choices[spinner.selectedItemPosition]).putBoolean("animate", animate.isChecked).apply()
                WeatherWidget.schedule(applicationContext)
                val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
                setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                finish()
            }
        })
        setContentView(box)
    }
}
