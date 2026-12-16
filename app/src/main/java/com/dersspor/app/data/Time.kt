package com.dersspor.app.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Locale

fun todayEpoch(): Long = LocalDate.now().toEpochDay()

fun epochDayOf(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

/** 545 -> "09:05" */
fun hm(minutes: Int): String = String.format(Locale.US, "%02d:%02d", minutes / 60, minutes % 60)

fun weekStart(date: LocalDate = LocalDate.now()): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** Milisaniyeyi "12:34" ya da "1:02:03" biçimine çevirir. */
fun clockText(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

/** 80.0 -> "80", 22.5 -> "22.5" */
fun weightText(w: Double): String {
    if (w % 1.0 == 0.0) return w.toLong().toString()
    return String.format(Locale.US, "%.2f", w).trimEnd('0').trimEnd('.')
}
