package com.dersspor.app.ui.gym

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.isRest
import com.dersspor.app.data.weekStart
import com.dersspor.app.data.weightText
import com.dersspor.app.ui.AppCard
import com.dersspor.app.ui.BarChart
import com.dersspor.app.ui.HintText
import com.dersspor.app.ui.LineChart
import com.dersspor.app.ui.TextPicker
import com.dersspor.app.ui.shortDate
import java.time.LocalDate

@Composable
fun ProgressTab(data: AppData) {
    val thisWeek = weekStart()
    val planned = data.plan.count { !it.isRest() }
    val target = planned.coerceAtLeast(1)
    val workoutDays = data.logs.map { it.date }.toSet()

    fun countIn(start: LocalDate): Int {
        val s = start.toEpochDay()
        return workoutDays.count { it in s..(s + 6) }
    }

    val weeks = (7 downTo 0).map { thisWeek.minusWeeks(it.toLong()) }
    val counts = weeks.map { countIn(it) }
    val thisCount = counts.last()

    // Seri: hedefi tutturduğun art arda hafta sayısı (bu hafta henüz bitmediyse geçen haftadan sayılır).
    var streak = 0
    var w = if (thisCount >= target) thisWeek else thisWeek.minusWeeks(1)
    while (streak < 520 && countIn(w) >= target) {
        streak++
        w = w.minusWeeks(1)
    }

    val names = data.logs
        .flatMap { l -> l.exercises.map { it.name.trim() } }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
        .sorted()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val exName = selected?.takeIf { s -> names.any { it.equals(s, ignoreCase = true) } } ?: names.firstOrNull()
    val series: List<Pair<Long, Double>> = if (exName == null) emptyList() else data.logs
        .sortedBy { it.date }
        .mapNotNull { l ->
            val sets = l.exercises.filter { it.name.trim().equals(exName, ignoreCase = true) }.flatMap { it.sets }
            if (sets.isEmpty()) null else l.date to sets.maxOf { it.weight }
        }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "stats") {
            AppCard {
                Row {
                    StatBox(
                        stringResource(R.string.this_week),
                        if (planned > 0) "$thisCount / $planned" else "$thisCount",
                    )
                    StatBox(stringResource(R.string.streak), stringResource(R.string.weeks_n, streak))
                }
                if (planned > 0) {
                    Spacer(Modifier.height(6.dp))
                    HintText(stringResource(R.string.streak_info, planned))
                }
            }
        }
        item(key = "weeks") {
            AppCard {
                Text(stringResource(R.string.last_8_weeks), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                BarChart(
                    values = counts.map { it.toFloat() },
                    labels = weeks.map { "${it.dayOfMonth}/${it.monthValue}" },
                    valueLabels = counts.map { it.toString() },
                    highlightIndex = counts.size - 1,
                    height = 100.dp,
                )
            }
        }
        item(key = "exercise") {
            AppCard {
                Text(stringResource(R.string.exercise_progress), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                if (exName == null) {
                    HintText(stringResource(R.string.no_exercise_data))
                } else {
                    TextPicker(names, exName, { selected = it }, Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    LineChart(series.map { it.second.toFloat() })
                    if (series.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth()) {
                            Text(shortDate(series.first().first), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                            Text(shortDate(series.last().first), style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(10.dp))
                        val best = series.maxOf { it.second }
                        val change = series.last().second - series.first().second
                        Row {
                            StatBox(stringResource(R.string.best), stringResource(R.string.kg_value, weightText(best)))
                            StatBox(stringResource(R.string.last), stringResource(R.string.kg_value, weightText(series.last().second)))
                            StatBox(
                                stringResource(R.string.change),
                                (if (change >= 0) "+" else "-") + stringResource(R.string.kg_value, weightText(kotlin.math.abs(change))),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.StatBox(label: String, value: String) {
    Column(Modifier.weight(1f)) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
