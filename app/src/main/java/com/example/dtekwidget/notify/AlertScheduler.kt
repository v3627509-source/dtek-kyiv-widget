package com.example.dtekwidget.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.dtekwidget.sync.ScheduleResponse
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object AlertScheduler {
    private const val CHANNEL_ID = "dtek_alerts"

    fun scheduleNext15mAlert(context: Context, schedule: ScheduleResponse) {
        val zone = ZoneId.of("Europe/Kyiv")
        val now = ZonedDateTime.now(zone)
        val nextOutage = schedule.slots
            .filter { it.state == "off" }
            .mapNotNull { slot ->
                runCatching {
                    val parts = slot.start.split(":")
                    val t = LocalTime.of(parts[0].toInt(), parts[1].toInt())
                    var candidate = now.with(t).withSecond(0).withNano(0)
                    if (candidate.isBefore(now)) candidate = candidate.plusDays(1)
                    candidate.minusMinutes(15)
                }.getOrNull()
            }
            .filter { it.isAfter(now) }
            .minOrNull() ?: return

        val intent = Intent(context, AlertReceiver::class.java).apply {
            putExtra("title", "ДТЕК: відключення через 15 хв")
            putExtra("text", "Черга ${schedule.queue} — підготуйтесь до знеструмлення")
        }
        val pi = PendingIntent.getBroadcast(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = nextOutage.toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }
}

class AlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                "dtek_alerts",
                "Сповіщення ДТЕК",
                NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(ch)
        }

        val notification = NotificationCompat.Builder(context, "dtek_alerts")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(intent.getStringExtra("title") ?: "ДТЕК")
            .setContentText(intent.getStringExtra("text") ?: "Скоро відключення")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        nm.notify(2001, notification)
    }
}
