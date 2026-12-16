@file:OptIn(ExperimentalMaterial3Api::class)

package com.dersspor.app.ui.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.Course
import com.dersspor.app.data.Deadline
import com.dersspor.app.data.DeadlineType
import com.dersspor.app.data.Repository
import com.dersspor.app.data.hm
import com.dersspor.app.data.todayEpoch
import com.dersspor.app.data.upsert
import com.dersspor.app.ui.AppCard
import com.dersspor.app.ui.CourseDot
import com.dersspor.app.ui.CoursePicker
import com.dersspor.app.ui.DateField
import com.dersspor.app.ui.EditDialog
import com.dersspor.app.ui.HintText
import com.dersspor.app.ui.SectionTitle
import com.dersspor.app.ui.Tag
import com.dersspor.app.ui.TimeField
import com.dersspor.app.ui.dateText

private val ExamColor = Color(0xFFC0504D)
private val HomeworkColor = Color(0xFF3B5BA9)

@Composable
fun DeadlinesTab(repo: Repository, data: AppData) {
    var editing by remember { mutableStateOf<Deadline?>(null) }
    var showNew by remember { mutableStateOf(false) }
    val today = todayEpoch()
    val upcoming = data.deadlines.filter { !it.done }.sortedWith(compareBy<Deadline>({ it.date }, { it.time ?: 0 }))
    val done = data.deadlines.filter { it.done }.sortedByDescending { it.date }

    fun toggle(dl: Deadline, value: Boolean) =
        repo.update { d -> d.copy(deadlines = d.deadlines.map { if (it.id == dl.id) it.copy(done = value) else it }) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (data.deadlines.isEmpty()) {
                item(key = "empty") { HintText(stringResource(R.string.no_deadlines), Modifier.padding(top = 8.dp)) }
            }
            items(upcoming, key = { it.id }) { dl ->
                DeadlineCard(dl, data.course(dl.courseId), today, onToggle = { toggle(dl, it) }, onClick = { editing = dl })
            }
            if (done.isNotEmpty()) {
                item(key = "done-title") { SectionTitle(stringResource(R.string.completed)) }
                items(done, key = { it.id }) { dl ->
                    DeadlineCard(dl, data.course(dl.courseId), today, onToggle = { toggle(dl, it) }, onClick = { editing = dl })
                }
            }
        }
        FloatingActionButton(
            onClick = { showNew = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_deadline))
        }
    }

    if (showNew || editing != null) {
        val initial = editing
        DeadlineDialog(
            initial = initial,
            courses = data.courses,
            onDismiss = { showNew = false; editing = null },
            onSave = { dl ->
                repo.update { d -> d.copy(deadlines = d.deadlines.upsert(dl) { it.id }) }
                showNew = false
                editing = null
            },
            onDelete = if (initial == null) null else ({
                repo.update { d -> d.copy(deadlines = d.deadlines.filterNot { it.id == initial.id }) }
                editing = null
            }),
        )
    }
}

@Composable
private fun DeadlineCard(dl: Deadline, course: Course?, today: Long, onToggle: (Boolean) -> Unit, onClick: () -> Unit) {
    val days = dl.date - today
    val countdown = when {
        dl.done -> stringResource(R.string.done)
        days < 0 -> stringResource(R.string.overdue)
        days == 0L -> stringResource(R.string.today)
        days == 1L -> stringResource(R.string.tomorrow)
        else -> stringResource(R.string.days_left, days.toInt())
    }
    val urgent = !dl.done && days <= 3

    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = dl.done, onCheckedChange = onToggle)
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Tag(
                        stringResource(if (dl.type == DeadlineType.EXAM) R.string.exam else R.string.homework),
                        if (dl.type == DeadlineType.EXAM) ExamColor else HomeworkColor,
                    )
                    if (course != null) {
                        Spacer(Modifier.width(6.dp))
                        CourseDot(course.color, 10.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            course.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    dl.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (dl.done) TextDecoration.LineThrough else null,
                    modifier = Modifier.padding(top = 2.dp),
                )
                val time = dl.time?.let { " · " + hm(it) } ?: ""
                Text(
                    dateText(dl.date) + time,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                countdown,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DeadlineDialog(
    initial: Deadline?,
    courses: List<Course>,
    onDismiss: () -> Unit,
    onSave: (Deadline) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: DeadlineType.EXAM) }
    var courseId by remember { mutableStateOf(initial?.courseId) }
    var date by remember { mutableLongStateOf(initial?.date ?: (todayEpoch() + 7)) }
    var hasTime by remember { mutableStateOf(initial?.time != null) }
    var time by remember { mutableIntStateOf(initial?.time ?: (10 * 60)) }

    EditDialog(
        title = stringResource(if (initial == null) R.string.add_deadline else R.string.edit_deadline),
        onDismiss = onDismiss,
        saveEnabled = title.isNotBlank(),
        onDelete = onDelete,
        onSave = {
            val base = initial ?: Deadline(title = title.trim(), type = type, date = date)
            onSave(
                base.copy(
                    title = title.trim(),
                    type = type,
                    courseId = courseId,
                    date = date,
                    time = if (hasTime) time else null,
                )
            )
        },
    ) {
        val types = listOf(DeadlineType.EXAM to R.string.exam, DeadlineType.HOMEWORK to R.string.homework)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            types.forEachIndexed { i, (t, label) ->
                SegmentedButton(
                    selected = type == t,
                    onClick = { type = t },
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = types.size),
                ) { Text(stringResource(label)) }
            }
        }
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.title)) },
            placeholder = { Text(stringResource(R.string.deadline_title_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        CoursePicker(courses, courseId, { courseId = it }, Modifier.fillMaxWidth(), allowNone = true)
        DateField(stringResource(R.string.date), date, { date = it })
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = hasTime, onCheckedChange = { hasTime = it })
            Text(stringResource(R.string.add_time))
        }
        if (hasTime) TimeField(stringResource(R.string.time), time, { time = it })
    }
}
