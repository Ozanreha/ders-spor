package com.dersspor.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.DeadlineType
import com.dersspor.app.data.hm
import com.dersspor.app.data.isRest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Hatırlatmaları hesaplar ve telefonun alarm sistemine sıradaki hatırlatmayı kurar.
 * Tek bir alarm kullanılır: çaldığında bildirimler gösterilir ve bir sonraki kurulur.
 */
object Reminders {
    const val ACTION = "com.dersspor.app.REMIND"
    const val EXTRA_TIME = "trigger_time"

    data class Event(
        val time: Long,
        val key: String,
        val channel: String,
        val title: String,
        val text: String,
    )

    /** (from, to] aralığındaki hatırlatmalar. */
    fun events(context: Context, d: AppData, from: Long, to: Long): List<Event> {
        val zone = ZoneId.systemDefault()
        val s = d.settings
        val out = mutableListOf<Event>()

        fun at(date: LocalDate, minutes: Int): Long =
            date.atStartOfDay(zone).plusMinutes(minutes.toLong()).toInstant().toEpochMilli()

        // Haftalık tekrar edenler (dersler, antrenman): en fazla 9 günlük pencere yeterli.
        val firstDate = Instant.ofEpochMilli(from).atZone(zone).toLocalDate().minusDays(1)
        val toDate = Instant.ofEpochMilli(to).atZone(zone).toLocalDate().plusDays(1)
        val maxDate = firstDate.plusDays(9)
        val lastDate = if (toDate.isBefore(maxDate)) toDate else maxDate
        var date = firstDate
        while (!date.isAfter(lastDate)) {
            val dow = date.dayOfWeek.value

            if (s.notifyClasses) {
                for (slot in d.slots) {
                    if (slot.day != dow) continue
                    val course = d.course(slot.courseId) ?: continue
                    val text = if (slot.room.isBlank()) {
                        context.getString(R.string.notif_class_text, hm(slot.start), s.classLeadMin)
                    } else {
                        context.getString(R.string.notif_class_text_room, hm(slot.start), slot.room, s.classLeadMin)
                    }
                    out += Event(
                        time = at(date, slot.start) - s.classLeadMin * 60_000L,
                        key = "class-${slot.id}-$date",
                        channel = Notifications.CH_CLASSES,
                        title = course.name,
                        text = text,
                    )
                }
            }

            if (s.notifyWorkout) {
                val plan = d.planFor(dow)
                val alreadyDone = d.logs.any { it.date == date.toEpochDay() }
                if (!plan.isRest() && plan != null && !alreadyDone) {
                    out += Event(
                        time = at(date, s.workoutTime),
                        key = "workout-$date",
                        channel = Notifications.CH_WORKOUT,
                        title = context.getString(R.string.notif_workout_title),
                        text = plan.title.ifBlank { context.getString(R.string.notif_workout_text) },
                    )
                }
            }
            date = date.plusDays(1)
        }

        // Sınav ve ödevler: X gün önce ve 1 gün önce 09:00'da, o gün 08:00'de.
        if (s.notifyDeadlines) {
            for (dl in d.deadlines) {
                if (dl.done) continue
                val due = LocalDate.ofEpochDay(dl.date)
                val label = context.getString(if (dl.type == DeadlineType.EXAM) R.string.exam else R.string.homework)
                val courseName = d.course(dl.courseId)?.name
                val title = if (courseName != null) "$label: ${dl.title} ($courseName)" else "$label: ${dl.title}"
                for (lead in sortedSetOf(s.deadlineLeadDays, 1, 0)) {
                    val text = when (lead) {
                        0 -> context.getString(R.string.notif_deadline_today)
                        1 -> context.getString(R.string.notif_deadline_tomorrow)
                        else -> context.getString(R.string.notif_deadline_days, lead)
                    }
                    out += Event(
                        time = at(due.minusDays(lead.toLong()), if (lead == 0) 8 * 60 else 9 * 60),
                        key = "deadline-${dl.id}-$lead",
                        channel = Notifications.CH_DEADLINES,
                        title = title,
                        text = text,
                    )
                }
            }
        }

        return out.filter { it.time > from && it.time <= to }
    }

    /** Sıradaki hatırlatma (ya da pomodoro bitişi) için alarm kurar. */
    fun schedule(context: Context, d: AppData) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val candidates = events(context, d, now, now + 366L * 24 * 3600 * 1000).map { it.time }.toMutableList()
        d.timer?.phaseEndsAt?.let { if (it > now) candidates += it }
        val next = candidates.minOrNull()

        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION)
            .putExtra(EXTRA_TIME, next ?: 0L)
        val pending = PendingIntent.getBroadcast(
            context, 1, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.cancel(pending)
        if (next == null) return

        try {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
        }
    }
}
