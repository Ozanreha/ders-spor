@file:OptIn(ExperimentalLayoutApi::class)

package com.dersspor.app.ui.study

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.ClassSlot
import com.dersspor.app.data.Course
import com.dersspor.app.data.Repository
import com.dersspor.app.data.hm
import com.dersspor.app.data.upsert
import com.dersspor.app.ui.AppCard
import com.dersspor.app.ui.ColorChoice
import com.dersspor.app.ui.ConfirmDialog
import com.dersspor.app.ui.CourseColors
import com.dersspor.app.ui.CourseDot
import com.dersspor.app.ui.CoursePicker
import com.dersspor.app.ui.DayPicker
import com.dersspor.app.ui.EditDialog
import com.dersspor.app.ui.GRAY
import com.dersspor.app.ui.HintText
import com.dersspor.app.ui.SectionTitle
import com.dersspor.app.ui.Tag
import com.dersspor.app.ui.TimeField
import com.dersspor.app.ui.dayName
import java.time.LocalDate

@Composable
fun ScheduleTab(repo: Repository, data: AppData) {
    var editSlot by remember { mutableStateOf<ClassSlot?>(null) }
    var newSlot by remember { mutableStateOf(false) }
    var editCourse by remember { mutableStateOf<Course?>(null) }
    var newCourse by remember { mutableStateOf(false) }
    var deleteCourse by remember { mutableStateOf<Course?>(null) }
    val today = LocalDate.now().dayOfWeek.value

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "courses") {
                Column {
                    SectionTitle(stringResource(R.string.courses))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        data.courses.forEach { c ->
                            AssistChip(
                                onClick = { editCourse = c },
                                label = { Text(c.name) },
                                leadingIcon = { CourseDot(c.color) },
                            )
                        }
                        AssistChip(
                            onClick = { newCourse = true },
                            label = { Text(stringResource(R.string.add_course)) },
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        )
                    }
                    if (data.courses.isEmpty()) HintText(stringResource(R.string.hint_add_course_first))
                }
            }
            for (day in 1..7) {
                val slots = data.slots.filter { it.day == day }.sortedBy { it.start }
                item(key = "day-$day") { DayHeader(day, day == today) }
                if (slots.isEmpty()) {
                    item(key = "empty-$day") {
                        HintText(stringResource(R.string.no_classes), Modifier.padding(start = 4.dp))
                    }
                } else {
                    items(slots, key = { it.id }) { s ->
                        SlotCard(s, data.course(s.courseId)) { editSlot = s }
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = { if (data.courses.isEmpty()) newCourse = true else newSlot = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add_class))
        }
    }

    if (newSlot || editSlot != null) {
        val initial = editSlot
        SlotDialog(
            initial = initial,
            courses = data.courses,
            onDismiss = { newSlot = false; editSlot = null },
            onSave = { s ->
                repo.update { d -> d.copy(slots = d.slots.upsert(s) { it.id }) }
                newSlot = false
                editSlot = null
            },
            onDelete = if (initial == null) null else ({
                repo.update { d -> d.copy(slots = d.slots.filterNot { it.id == initial.id }) }
                editSlot = null
            }),
        )
    }

    if (newCourse || editCourse != null) {
        val initial = editCourse
        CourseDialog(
            initial = initial,
            usedColors = data.courses.map { it.color },
            onDismiss = { newCourse = false; editCourse = null },
            onSave = { c ->
                repo.update { d -> d.copy(courses = d.courses.upsert(c) { it.id }) }
                newCourse = false
                editCourse = null
            },
            onDelete = if (initial == null) null else ({
                deleteCourse = initial
                editCourse = null
            }),
        )
    }

    deleteCourse?.let { c ->
        ConfirmDialog(
            text = stringResource(R.string.confirm_delete_course, c.name),
            confirmLabel = stringResource(R.string.delete),
            onDismiss = { deleteCourse = null },
        ) {
            repo.update { d ->
                d.copy(
                    courses = d.courses.filterNot { it.id == c.id },
                    slots = d.slots.filterNot { it.courseId == c.id },
                )
            }
        }
    }
}

@Composable
private fun DayHeader(day: Int, isToday: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
        Text(
            dayName(day),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
        if (isToday) {
            Spacer(Modifier.width(8.dp))
            Tag(stringResource(R.string.today), MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SlotCard(slot: ClassSlot, course: Course?, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(course?.color ?: GRAY))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    course?.name ?: stringResource(R.string.deleted_course),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                val room = if (slot.room.isBlank()) "" else " · ${slot.room}"
                Text(
                    "${hm(slot.start)} – ${hm(slot.end)}$room",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SlotDialog(
    initial: ClassSlot?,
    courses: List<Course>,
    onDismiss: () -> Unit,
    onSave: (ClassSlot) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var courseId by remember { mutableStateOf(initial?.courseId ?: courses.first().id) }
    var day by remember { mutableIntStateOf(initial?.day ?: LocalDate.now().dayOfWeek.value) }
    var start by remember { mutableIntStateOf(initial?.start ?: (9 * 60)) }
    var end by remember { mutableIntStateOf(initial?.end ?: (10 * 60 + 50)) }
    var room by remember { mutableStateOf(initial?.room ?: "") }

    EditDialog(
        title = stringResource(if (initial == null) R.string.add_class else R.string.edit_class),
        onDismiss = onDismiss,
        saveEnabled = end > start,
        onDelete = onDelete,
        onSave = {
            val base = initial ?: ClassSlot(courseId = courseId, day = day, start = start, end = end)
            onSave(base.copy(courseId = courseId, day = day, start = start, end = end, room = room.trim()))
        },
    ) {
        CoursePicker(courses, courseId, { if (it != null) courseId = it }, Modifier.fillMaxWidth())
        DayPicker(day) { day = it }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TimeField(
                stringResource(R.string.start_time), start,
                { v -> start = v; if (end <= v) end = v + 50 },
                Modifier.weight(1f),
            )
            TimeField(stringResource(R.string.end_time), end, { end = it }, Modifier.weight(1f))
        }
        OutlinedTextField(
            value = room,
            onValueChange = { room = it },
            label = { Text(stringResource(R.string.room)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CourseDialog(
    initial: Course?,
    usedColors: List<Long>,
    onDismiss: () -> Unit,
    onSave: (Course) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var color by remember {
        mutableLongStateOf(initial?.color ?: (CourseColors.firstOrNull { it !in usedColors } ?: CourseColors.first()))
    }
    EditDialog(
        title = stringResource(if (initial == null) R.string.add_course else R.string.edit_course),
        onDismiss = onDismiss,
        saveEnabled = name.isNotBlank(),
        onDelete = onDelete,
        onSave = {
            val base = initial ?: Course(name = name.trim(), color = color)
            onSave(base.copy(name = name.trim(), color = color))
        },
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.course_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(stringResource(R.string.color), style = MaterialTheme.typography.labelMedium)
        ColorChoice(CourseColors, color) { color = it }
    }
}
