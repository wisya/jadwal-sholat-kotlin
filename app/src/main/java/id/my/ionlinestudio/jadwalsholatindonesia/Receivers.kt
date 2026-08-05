package id.my.ionlinestudio.jadwalsholatindonesia

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import id.my.ionlinestudio.jadwalsholatindonesia.data.LocationPreferences
import id.my.ionlinestudio.jadwalsholatindonesia.data.PrayerCalculator
import java.util.Calendar
import java.util.Date

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra("PRAYER_NAME") ?: return
        val isReminder = intent.getBooleanExtra("IS_REMINDER", false)

        val title = if (isReminder) "Persiapan Sholat" else "Waktu Sholat"
        val message = if (isReminder) {
            "Waktu sholat $prayerName kurang 10 menit lagi. Segera bersiap!"
        } else {
            "Telah masuk waktu sholat $prayerName."
        }

        showNotification(context, title, message)
    }

    private fun showNotification(context: Context, title: String, message: String) {
        val channelId = "JADWAL_SHOLAT_CHANNEL"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Jadwal Sholat Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi adzan dan pengingat waktu sholat"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || 
            intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            intent.action == ACTION_DAILY_UPDATE) {
            // Restore alarms and update widgets
            AlarmScheduler.scheduleAllPrayers(context)
            JadwalSholatWidget.updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_DAILY_UPDATE = "id.my.ionlinestudio.jadwalsholatindonesia.ACTION_DAILY_UPDATE"
    }
}

object AlarmScheduler {
    private fun getBaseRequestCode(prayerName: String): Int {
        return when (prayerName.lowercase()) {
            "subuh", "fajr" -> 100
            "dzuhur", "dhuhr" -> 200
            "ashar", "asr" -> 300
            "maghrib" -> 400
            "isya", "isha" -> 500
            else -> 600
        }
    }

    fun scheduleAllPrayers(
        context: Context,
        lat: Double? = null,
        lng: Double? = null,
        elevation: Double? = null
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Check permission (Android 12+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) return
        }

        val locationPrefs = LocationPreferences(context)
        val userLocation = locationPrefs.getLocation()

        val finalLat = lat ?: userLocation.latitude
        val finalLng = lng ?: userLocation.longitude
        val finalElevation = elevation ?: userLocation.elevation

        val prayerTimes = PrayerCalculator.calculatePrayerTimes(
            latitude = finalLat,
            longitude = finalLng,
            elevation = finalElevation
        )

        val prayers = listOf(
            Pair("Subuh", prayerTimes.fajr),
            Pair("Dzuhur", prayerTimes.dhuhr),
            Pair("Ashar", prayerTimes.asr),
            Pair("Maghrib", prayerTimes.maghrib),
            Pair("Isya", prayerTimes.isha)
        )

        val now = Date()

        for ((name, time) in prayers) {
            val baseCode = getBaseRequestCode(name)
            val exactCode = baseCode
            val reminderCode = baseCode + 1

            // 1. Schedule exact alarm on prayer time
            if (time.after(now)) {
                scheduleExactAlarm(context, alarmManager, time.time, name, false, exactCode)
            }

            // 2. Schedule reminder 10 minutes before
            val reminderTime = Calendar.getInstance().apply {
                timeInMillis = time.time
                add(Calendar.MINUTE, -10)
            }.time

            if (reminderTime.after(now)) {
                scheduleExactAlarm(context, alarmManager, reminderTime.time, name, true, reminderCode)
            }
        }

        // 3. Schedule daily midnight update at 00:00:05 to refresh widget and schedule new day's alarms
        scheduleMidnightUpdate(context, alarmManager)
    }

    private fun scheduleMidnightUpdate(context: Context, alarmManager: AlarmManager) {
        val midnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 5)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val intent = Intent(context, BootReceiver::class.java).apply {
            action = BootReceiver.ACTION_DAILY_UPDATE
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            900,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, midnight, pendingIntent)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, midnight, pendingIntent)
        }
    }

    private fun scheduleExactAlarm(
        context: Context,
        alarmManager: AlarmManager,
        timeInMillis: Long,
        prayerName: String,
        isReminder: Boolean,
        requestCode: Int
    ) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("PRAYER_NAME", prayerName)
            putExtra("IS_REMINDER", isReminder)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, timeInMillis, pendingIntent)
        }
    }
}
