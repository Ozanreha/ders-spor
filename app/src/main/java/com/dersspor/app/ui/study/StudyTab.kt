@file:OptIn(ExperimentalMaterial3Api::class)

package com.dersspor.app.ui.study

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.Course
import com.dersspor.app.data.Repository
import com.dersspor.app.data.StudySession
import com.dersspor.app.data.TimerMode
import com.dersspor.app.data.TimerPhase
import com.dersspor.app.data.clockText
import com.dersspor.app.data.todayEpoch
import com.dersspor.app.data.weekStart
import com.dersspor.app.notify.Notifications
import com.dersspor.app.ui.AppCard
import com.dersspor.app.ui.BarChart
import com.dersspor.app.ui.CourseDot
import com.dersspor.app.ui.CoursePicker
import com.dersspor.app.ui.DateField
import com.dersspor.app.ui.EditDialog
import com.dersspor.app.ui.GRAY
import com.dersspor.app.ui.HintText
import com.dersspor.app.ui.IntField
import com.dersspor.app.ui.OptionChips
import com.dersspor.app.ui.SectionTitle
import com.dersspor.app.ui.dayName
import com.dersspor.app.ui.durationText
import com.dersspor.app.ui.shortDate
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun StudyTab(repo: Repository, data: AppData) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val timer = data.timer

    // Zamanlayıcı çalışırken her saniye ekranı yenile; pomodoro aşaması bitince ilerlet.
    LaunchedEffect(timer) {
        if (timer == null) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            val end = timer.phaseEndsAt
            if (end != null && now >= end) {
                repo.advanceTimer(now).forEach { Notifications.showTimer(context, it) }
                break
            }
            delay(1000)
        }
    }

    var showManual by remember { mutableStateOf(false) }
    val monday = weekStart()
    val mondayEpoch = monday.toEpochDay()
    val weekSessions = data.sessions.filter { it.date in mondayEpoch..(mondayEpoch + 6) }
    val recent = data.sessions.reversed().sortedByDescending { it.date }.take(30)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "timer") { TimerCard(repo, data, now) }
        item(key = "week-title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(R.string.this_week), Modifier.weight(1f))
                TextButton(onClick = { showManual = true }, enabled = data.courses.isNotEmpty()) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.add_manually))
                }
            }
        }
        item(key = "week") { WeekSummary(data, weekSessions, monday) }
        item(key = "recent-title") { SectionTitle(stringResource(R.string.recent_sessions)) }
        if (recent.isEmpty()) {
            item(key = "no-sessions") { HintText(stringResource(R.string.no_sessions)) }
        }
        items(recent, key = { it.id }) { s ->
            SessionRow(s, data.course(s.courseId)) {
                repo.update { d -> d.copy(sessions = d.sessions.filterNot { it.id == s.id }) }
            }
        }
    }

    if (showManual && data.courses.isNotEmpty()) {
        ManualSessionDialog(data.courses, onDismiss = { showManual = false }) { s ->
            repo.update { d -> d.copy(sessions = d.sessions + s) }
            showManual = false
        }
    }
}

@Composable
private fun TimerCard(repo: Repository, data: AppData, now: Long) {
    val timer = data.timer
    var courseId by rememberSaveable { mutableStateOf(data.courses.firstOrNull()?.id) }
    var mode by rememberSaveable { mutableStateOf(TimerMode.POMODORO) }

    AppCard {
        if (timer == null) {
            Text(stringResource(R.string.study_timer), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            if (data.courses.isEmpty()) {
                HintText(stringResource(R.string.hint_add_course_first))
            } else {
                CoursePicker(data.courses, courseId, { courseId = it }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                val modes = listOf(
                    TimerMode.POMODORO to stringResource(R.string.pomodoro_label, data.settings.pomodoroWork),
                    TimerMode.STOPWATCH to stringResource(R.string.stopwatch),
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { i, (m, label) ->
                        SegmentedButton(
                            selected = mode == m,
                            onClick = { mode = m },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = modes.size),
                        ) { Text(label, maxLines = 1) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val id = courseId?.takeIf { c -> data.courses.any { it.id == c } } ?: data.courses.first().id
                        repo.startTimer(id, mode)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.start))
                }
            }
        } else {
            val course = data.course(timer.courseId)
            Row(verticalAlignment = Alignment.CenterVertically) {
                CourseDot(course?.color ?: GRAY)
                Spacer(Modifier.width(8.dp))
                Text(
                    course?.name ?: stringResource(R.string.deleted_course),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            val isBreak = timer.phase == TimerPhase.BREAK
            val phaseLabel = when {
                timer.mode == TimerMode.STOPWATCH -> stringResource(R.string.stopwatch)
                isBreak -> stringResource(R.string.phase_break)
                else -> stringResource(R.string.phase_work)
            }
            Text(
                phaseLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (isBreak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
            )
            val endsAt = timer.phaseEndsAt
            val shown = if (endsAt != null) endsAt - now else now - timer.startedAt
            Text(
                clockText(shown),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            )
            OutlinedButton(onClick = { repo.stopTimer() }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (isBreak) R.string.skip_break else R.string.finish_and_save))
            }
            if (timer.mode == TimerMode.POMODORO && !isBreak) {
                Spacer(Modifier.height(6.dp))
                HintText(stringResource(R.string.pomodoro_hint))
            }
        }
    }
}

@Composable
private fun WeekSummary(data: AppData, weekSessions: List<StudySession>, monday: LocalDate) {
    val total = weekSessions.sumOf { it.minutes }
    val mondayEpoch = monday.toEpochDay()
    val perDay = (0..6).map { i -> weekSessions.filter { it.date == mondayEpoch + i }.sumOf { it.minutes }.toFloat() }
    val todayIndex = (todayEpoch() - mondayEpoch).toInt()
    val perCourse = weekSessions
        .groupBy { it.courseId }
        .map { (id, list) -> id to list.sumOf { it.minutes } }
        .sortedByDescending { it.second }

    AppCard {
        Text(
            stringResource(R.string.total_this_week, durationText(total)),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(12.dp))
        BarChart(
            values = perDay,
            labels = (1..7).map { dayName(it, short = true) },
            highlightIndex = todayIndex,
            height = 100.dp,
        )
        if (perCourse.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            val max = perCourse.first().second.coerceAtLeast(1)
            perCourse.forEach { (id, minutes) ->
                val c = data.course(id)
                val color = Color(c?.color ?: GRAY)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    CourseDot(c?.color ?: GRAY)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        c?.name ?: stringResource(R.string.deleted_course),
                        modifier = Modifier.width(110.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(minutes.toFloat() / max)
                                .clip(RoundedCornerShape(5.dp))
                                .background(color)
                        )
                    }
                    Text(
                        durationText(minutes),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(76.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionRow(s: StudySession, course: Course?, onDelete: () -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CourseDot(course?.color ?: GRAY)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    course?.name ?: stringResource(R.string.deleted_course),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    shortDate(s.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(durationText(s.minutes), style = MaterialTheme.typography.labelLarge)
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ManualSessionDialog(courses: List<Course>, onDismiss: () -> Unit, onSave: (StudySession) -> Unit) {
    var courseId by remember { mutableStateOf(courses.first().id) }
    var minutes by remember { mutableIntStateOf(60) }
    var date by remember { mutableLongStateOf(todayEpoch()) }
    EditDialog(
        title = stringResource(R.string.add_session),
        onDismiss = onDismiss,
        saveEnabled = minutes > 0,
        onSave = { onSave(StudySession(courseId = courseId, date = date, minutes = minutes)) },
    ) {
        CoursePicker(courses, courseId, { if (it != null) courseId = it }, Modifier.fillMaxWidth())
        IntField(minutes, { minutes = it }, stringResource(R.string.minutes), Modifier.fillMaxWidth())
        OptionChips(listOf(30, 45, 60, 90, 120), minutes, { durationText(it) }) { minutes = it }
        DateField(stringResource(R.string.date), date, { date = it })
    }
}
