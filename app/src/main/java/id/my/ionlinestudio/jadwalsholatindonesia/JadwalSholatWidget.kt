package id.my.ionlinestudio.jadwalsholatindonesia

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import id.my.ionlinestudio.jadwalsholatindonesia.data.LocationPreferences
import java.time.LocalDate
import java.util.TimeZone
import java.text.SimpleDateFormat
import java.util.Locale

class JadwalSholatWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val widgetComponent = ComponentName(context, JadwalSholatWidget::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(widgetComponent)
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
    }
}

internal fun updateAppWidget(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int
) {
    val views = RemoteViews(context.packageName, R.layout.jadwal_sholat_widget)

    val locationPrefs = LocationPreferences(context)
    val userLocation = locationPrefs.getLocation()

    val prayerTimes = locationPrefs.schedules.get(userLocation, locationPrefs.method, LocalDate.now(userLocation.zone))
    val formatter = SimpleDateFormat("HH:mm", Locale.US).apply {
        timeZone = TimeZone.getTimeZone(userLocation.zone)
    }
    fun display(date: java.util.Date?) = date?.let { formatter.format(it) } ?: "--:--"

    views.setTextViewText(R.id.tv_subuh, display(prayerTimes?.fajr))
    views.setTextViewText(R.id.tv_dzuhur, display(prayerTimes?.dhuhr))
    views.setTextViewText(R.id.tv_ashar, display(prayerTimes?.asr))
    views.setTextViewText(R.id.tv_maghrib, display(prayerTimes?.maghrib))
    views.setTextViewText(R.id.tv_isya, display(prayerTimes?.isha))

    appWidgetManager.updateAppWidget(appWidgetId, views)
}