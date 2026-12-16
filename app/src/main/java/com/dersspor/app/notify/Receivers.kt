package com.dersspor.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dersspor.app.data.Repository

/** Alarm çaldığında: pomodoro'yu ilerletir, zamanı gelen bildirimleri gösterir, sıradakini kurar. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = Repository.get(context)
        val now = System.currentTimeMillis()
        val trigger = intent.getLongExtra(Reminders.EXTRA_TIME, now)

        repo.advanceTimer(now).forEach { Notifications.showTimer(context, it) }

        // Telefon alarmı biraz geç verdiyse arada kalanları da göster (en fazla 2 saat geriye).
        val from = maxOf(trigger - 60_000L, now - 2 * 3600_000L)
        Reminders.events(context, repo.data.value, from, now).forEach { Notifications.show(context, it) }

        Reminders.schedule(context, repo.data.value)
    }
}

/** Telefon yeniden başlayınca, saat değişince ya da uygulama güncellenince alarmı yeniden kurar. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.schedule(context, Repository.get(context).data.value)
    }
}
