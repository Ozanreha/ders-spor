@file:OptIn(ExperimentalLayoutApi::class)

package com.dersspor.app.ui.gym

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.ExerciseLog
import com.dersspor.app.data.Repository
import com.dersspor.app.data.SetEntry
import com.dersspor.app.data.WorkoutDayPlan
import com.dersspor.app.data.WorkoutLog
import com.dersspor.app.data.isRest
import com.dersspor.app.data.todayEpoch
import com.dersspor.app.data.weightText
import com.dersspor.app.ui.AppCard
import com.dersspor.app.ui.ConfirmDialog
import com.dersspor.app.ui.DecimalField
import com.dersspor.app.ui.HintText
import com.dersspor.app.ui.IntField
import com.dersspor.app.ui.SectionTitle
import com.dersspor.app.ui.dateText
import java.time.LocalDate

/** Bu hareket en son hangi kiloyla yapıldı? (yeni antrenmana önceden doldurmak için) */
fun lastWeight(data: AppData, name: String): Double =
    data.logs.sortedByDescending { it.date }.firstNotNullOfOrNull { log ->
        log.exercises.firstOrNull { it.name.equals(name, ignoreCase = true) }?.sets?.lastOrNull()?.weight
    } ?: 0.0

fun logFromPlan(data: AppData, plan: WorkoutDayPlan): WorkoutLog =
    WorkoutLog(
        date = todayEpoch(),
        title = plan.title,
        exercises = plan.exercises.map { pe ->
            val w = lastWeight(data, pe.name)
            ExerciseLog(name = pe.name, sets = List(pe.sets.coerceAtLeast(1)) { SetEntry(reps = pe.reps, weight = w) })
        },
    )

@Composable
fun WorkoutTab(repo: Repository, data: AppData) {
    val today = todayEpoch()
    var openLogId by rememberSaveable { mutableStateOf<String?>(null) }
    val todayLog = data.logs.firstOrNull { it.date == today }
    val chosen = openLogId?.let { id -> data.logs.firstOrNull { it.id == id } }
    val openLog = chosen ?: todayLog
    val history = data.logs.filter { it.id != openLog?.id }.sortedByDescending { it.date }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "current") {
            if (openLog == null) {
                StartWorkoutCard(data) { log -> repo.update { d -> d.copy(logs = d.logs + log) } }
            } else {
                LogEditor(
                    log = openLog,
                    data = data,
                    repo = repo,
                    onClose = if (chosen != null) ({ openLogId = null }) else null,
                    onDeleted = { openLogId = null },
                )
            }
        }
        item(key = "history-title") { SectionTitle(stringResource(R.string.history)) }
        if (history.isEmpty()) {
            item(key = "no-history") { HintText(stringResource(R.string.no_history)) }
        }
        items(history, key = { it.id }) { log ->
            AppCard(onClick = { openLogId = log.id }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            log.title.ifBlank { stringResource(R.string.workout) },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            dateText(log.date),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        stringResource(R.string.sets_count, log.exercises.sumOf { it.sets.size }),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun StartWorkoutCard(data: AppData, onStart: (WorkoutLog) -> Unit) {
    val plan = data.planFor(LocalDate.now().dayOfWeek.value)
    val freeTitle = stringResource(R.string.free_workout)
    AppCard {
        Text(stringResource(R.string.todays_workout), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        if (plan == null || plan.isRest()) {
            HintText(stringResource(R.string.no_plan_today))
        } else {
            if (plan.title.isNotBlank()) Text(plan.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            plan.exercises.forEach { e ->
                Text(
                    "• ${e.name} — ${e.sets}×${e.reps}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        if (plan != null && plan.exercises.isNotEmpty()) {
            Button(onClick = { onStart(logFromPlan(data, plan)) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.start_workout))
            }
            Spacer(Modifier.height(6.dp))
        }
        OutlinedButton(
            onClick = { onStart(WorkoutLog(date = todayEpoch(), title = freeTitle)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.start_free_workout)) }
    }
}

@Composable
private fun LogEditor(
    log: WorkoutLog,
    data: AppData,
    repo: Repository,
    onClose: (() -> Unit)?,
    onDeleted: () -> Unit,
) {
    var showAdd by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun change(f: (WorkoutLog) -> WorkoutLog) =
        repo.update { d -> d.copy(logs = d.logs.map { if (it.id == log.id) f(it) else it }) }

    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    log.title.ifBlank { stringResource(R.string.workout) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    dateText(log.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_workout), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close))
                }
            }
        }
        if (log.exercises.isEmpty()) {
            HintText(stringResource(R.string.no_exercises_yet), Modifier.padding(top = 8.dp))
        }
        log.exercises.forEach { ex ->
            key(ex.id) {
                HorizontalDivider(Modifier.padding(top = 10.dp))
                ExerciseEditor(
                    ex = ex,
                    onChange = { newEx -> change { l -> l.copy(exercises = l.exercises.map { if (it.id == ex.id) newEx else it }) } },
                    onDelete = { change { l -> l.copy(exercises = l.exercises.filterNot { it.id == ex.id }) } },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.add_exercise))
        }
        val totalSets = log.exercises.sumOf { it.sets.size }
        val volume = log.exercises.sumOf { e -> e.sets.sumOf { it.reps * it.weight } }
        HintText(
            stringResource(R.string.summary_line, log.exercises.size, totalSets, weightText(volume)),
            Modifier.padding(top = 8.dp),
        )
    }

    if (showAdd) {
        val suggestions = (data.plan.flatMap { p -> p.exercises.map { it.name } } +
            data.logs.flatMap { l -> l.exercises.map { it.name } })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .filter { s -> log.exercises.none { it.name.equals(s, ignoreCase = true) } }
        AddExerciseDialog(suggestions, onDismiss = { showAdd = false }) { name ->
            change { l ->
                l.copy(exercises = l.exercises + ExerciseLog(name = name, sets = listOf(SetEntry(reps = 10, weight = lastWeight(data, name)))))
            }
            showAdd = false
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            text = stringResource(R.string.confirm_delete_workout),
            confirmLabel = stringResource(R.string.delete),
            onDismiss = { confirmDelete = false },
        ) {
            repo.update { d -> d.copy(logs = d.logs.filterNot { it.id == log.id }) }
            onDeleted()
        }
    }
}

@Composable
private fun ExerciseEditor(ex: ExerciseLog, onChange: (ExerciseLog) -> Unit, onDelete: () -> Unit) {
    Column(Modifier.padding(top = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ex.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.delete), modifier = Modifier.size(18.dp))
            }
        }
        ex.sets.forEachIndexed { i, s ->
            key(s.id) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 2.dp),
                ) {
                    Text(
                        "${i + 1}.",
                        modifier = Modifier.width(24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IntField(
                        s.reps,
                        { v -> onChange(ex.copy(sets = ex.sets.map { if (it.id == s.id) it.copy(reps = v) else it })) },
                        stringResource(R.string.reps),
                        Modifier.weight(1f),
                    )
                    DecimalField(
                        s.weight,
                        { v -> onChange(ex.copy(sets = ex.sets.map { if (it.id == s.id) it.copy(weight = v) else it })) },
                        stringResource(R.string.kg),
                        Modifier.weight(1f),
                    )
                    IconButton(onClick = { onChange(ex.copy(sets = ex.sets.filterNot { it.id == s.id })) }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.delete_set),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        TextButton(onClick = {
            val last = ex.sets.lastOrNull()
            onChange(ex.copy(sets = ex.sets + SetEntry(reps = last?.reps ?: 10, weight = last?.weight ?: 0.0)))
        }) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.add_set))
        }
    }
}

@Composable
private fun AddExerciseDialog(suggestions: List<String>, onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    val filtered = suggestions.filter { it.contains(name.trim(), ignoreCase = true) }.take(12)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_exercise)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.exercise)) },
                    placeholder = { Text(stringResource(R.string.exercise_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filtered.forEach { s -> SuggestionChip(onClick = { onAdd(s) }, label = { Text(s) }) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(name.trim()) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
