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
import id.my.ionlinestudio.jadwalsholatindonesia.data.Prayer
import java.time.LocalDate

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
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            intent.action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ||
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

    fun scheduleAllPrayers(context: Context) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val prefs = LocationPreferences(context)
        val place = prefs.getLocation()
        val day = LocalDate.now(place.zone)
        val times = prefs.schedules.get(place, prefs.method, day)
        val now = System.currentTimeMillis()
        for (prayer in Prayer.entries) {
            if (prayer == Prayer.SUNRISE) continue
            val base = getBaseRequestCode(prayer.label)
            for (reminder in listOf(false, true)) {
                val code = if (reminder) base + 1 else base
                val intent = Intent(context, AlarmReceiver::class.java).apply {
                    putExtra("PRAYER_NAME", prayer.label)
                    putExtra("IS_REMINDER", reminder)
                }
                val pending = PendingIntent.getBroadcast(context, code, intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                manager.cancel(pending)
                val time = times?.get(prayer)?.time ?: continue
                val at = if (reminder) time - 600000L else time
                if (at > now) schedule(manager, at, pending)
            }
        }
        val midnight = day.plusDays(1).atStartOfDay(place.zone).plusSeconds(5)
        val intent = Intent(context, BootReceiver::class.java).apply {
            action = BootReceiver.ACTION_DAILY_UPDATE
        }
        val pending = PendingIntent.getBroadcast(context, 900, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        schedule(manager, midnight.toInstant().toEpochMilli(), pending)
    }

    private fun schedule(manager: AlarmManager, at: Long, pending: PendingIntent) {
        // Exact-alarm access can change between the permission check and scheduling.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()) {
            try {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
                return
            } catch (_: SecurityException) {
                // Keep an inexact reminder when access has just been revoked.
            }
        }
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }
}
