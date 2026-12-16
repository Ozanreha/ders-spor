package com.dersspor.app.ui.study

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.Course
import com.dersspor.app.data.Repository
import com.dersspor.app.data.Todo
import com.dersspor.app.data.todayEpoch
import com.dersspor.app.ui.AppCard
import com.dersspor.app.ui.CourseDot
import com.dersspor.app.ui.CoursePicker
import com.dersspor.app.ui.HintText
import com.dersspor.app.ui.dateText
import com.dersspor.app.ui.dayName
import java.time.LocalDate

@Composable
fun TodosTab(repo: Repository, data: AppData) {
    var day by rememberSaveable { mutableLongStateOf(todayEpoch()) }
    var text by rememberSaveable { mutableStateOf("") }
    var courseId by rememberSaveable { mutableStateOf<String?>(null) }
    val today = todayEpoch()
    val list = data.todos.filter { it.date == day }.sortedBy { it.done }
    val hasUndone = list.any { !it.done }

    val add: () -> Unit = {
        val t = text.trim()
        if (t.isNotEmpty()) {
            repo.update { d -> d.copy(todos = d.todos + Todo(text = t, date = day, courseId = courseId)) }
            text = ""
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "nav") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { day -= 1 }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.previous_day))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    val label = when (day - today) {
                        0L -> stringResource(R.string.today)
                        1L -> stringResource(R.string.tomorrow)
                        -1L -> stringResource(R.string.yesterday)
                        else -> dayName(LocalDate.ofEpochDay(day).dayOfWeek.value)
                    }
                    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(dateText(day), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { day += 1 }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.next_day))
                }
            }
        }
        item(key = "input") {
            AppCard {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(stringResource(R.string.todo_placeholder)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoursePicker(data.courses, courseId, { courseId = it }, Modifier.weight(1f), allowNone = true)
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = add, enabled = text.isNotBlank()) { Text(stringResource(R.string.add)) }
                }
            }
        }
        if (list.isEmpty()) {
            item(key = "empty") { HintText(stringResource(R.string.no_todos)) }
        }
        items(list, key = { it.id }) { t ->
            TodoRow(
                t, data.course(t.courseId),
                onToggle = { v -> repo.update { d -> d.copy(todos = d.todos.map { if (it.id == t.id) it.copy(done = v) else it }) } },
                onDelete = { repo.update { d -> d.copy(todos = d.todos.filterNot { it.id == t.id }) } },
            )
        }
        if (hasUndone && day <= today) {
            item(key = "move") {
                TextButton(onClick = {
                    repo.update { d ->
                        d.copy(todos = d.todos.map { if (it.date == day && !it.done) it.copy(date = day + 1) else it })
                    }
                }) { Text(stringResource(R.string.move_to_next_day)) }
            }
        }
    }
}

@Composable
private fun TodoRow(t: Todo, course: Course?, onToggle: (Boolean) -> Unit, onDelete: () -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = t.done, onCheckedChange = onToggle)
            Column(Modifier.weight(1f)) {
                Text(
                    t.text,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (t.done) TextDecoration.LineThrough else null,
                    color = if (t.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                if (course != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CourseDot(course.color, 8.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(course.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
