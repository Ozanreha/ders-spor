package com.dersspor.app.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dersspor.app.MainActivity
import com.dersspor.app.R
import com.dersspor.app.data.TimerEvent

object Notifications {
    const val CH_CLASSES = "classes"
    const val CH_DEADLINES = "deadlines"
    const val CH_WORKOUT = "workout"
    const val CH_TIMER = "timer"

    private const val TIMER_ID = 4242

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CH_CLASSES, context.getString(R.string.ch_classes), NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(CH_DEADLINES, context.getString(R.string.ch_deadlines), NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(CH_WORKOUT, context.getString(R.string.ch_workout), NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CH_TIMER, context.getString(R.string.ch_timer), NotificationManager.IMPORTANCE_HIGH),
            )
        )
    }

    fun canPost(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun show(context: Context, e: Reminders.Event) = post(context, e.key.hashCode(), e.channel, e.title, e.text)

    fun showTimer(context: Context, event: TimerEvent) {
        val (title, text) = when (event) {
            TimerEvent.WORK_DONE -> context.getString(R.string.notif_work_done_title) to context.getString(R.string.notif_work_done_text)
            TimerEvent.BREAK_DONE -> context.getString(R.string.notif_break_done_title) to context.getString(R.string.notif_break_done_text)
        }
        post(context, TIMER_ID, CH_TIMER, title, text)
    }

    @SuppressLint("MissingPermission")
    fun post(context: Context, id: Int, channel: String, title: String, text: String) {
        if (!canPost(context)) return
        ensureChannels(context)
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
