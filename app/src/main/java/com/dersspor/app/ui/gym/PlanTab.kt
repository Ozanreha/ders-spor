package com.dersspor.app.ui.gym

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.PlanExercise
import com.dersspor.app.data.Repository
import com.dersspor.app.data.WorkoutDayPlan
import com.dersspor.app.data.isRest
import com.dersspor.app.ui.AppCard
import com.dersspor.app.ui.EditDialog
import com.dersspor.app.ui.HintText
import com.dersspor.app.ui.IntField
import com.dersspor.app.ui.Tag
import com.dersspor.app.ui.dayName
import java.time.LocalDate

@Composable
fun PlanTab(repo: Repository, data: AppData) {
    var editDay by remember { mutableStateOf<Int?>(null) }
    val today = LocalDate.now().dayOfWeek.value

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "hint") { HintText(stringResource(R.string.plan_hint)) }
        items((1..7).toList(), key = { it }) { day ->
            val p = data.planFor(day)
            AppCard(onClick = { editDay = day }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        dayName(day),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (day == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (day == today) Tag(stringResource(R.string.today), MaterialTheme.colorScheme.primary)
                }
                if (p == null || p.isRest()) {
                    HintText(stringResource(R.string.rest_day))
                } else {
                    if (p.title.isNotBlank()) {
                        Text(p.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                    p.exercises.forEach { e ->
                        Text(
                            "• ${e.name} — ${e.sets}×${e.reps}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    editDay?.let { day ->
        PlanDayDialog(
            day = day,
            initial = data.planFor(day),
            onDismiss = { editDay = null },
            onSave = { p ->
                repo.update { d ->
                    val others = d.plan.filterNot { it.day == day }
                    d.copy(plan = if (p.isRest()) others else others + p)
                }
                editDay = null
            },
        )
    }
}

@Composable
private fun PlanDayDialog(day: Int, initial: WorkoutDayPlan?, onDismiss: () -> Unit, onSave: (WorkoutDayPlan) -> Unit) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    val exercises = remember { mutableStateListOf<PlanExercise>().apply { addAll(initial?.exercises ?: emptyList()) } }

    fun change(id: String, f: (PlanExercise) -> PlanExercise) {
        val i = exercises.indexOfFirst { it.id == id }
        if (i >= 0) exercises[i] = f(exercises[i])
    }

    EditDialog(
        title = dayName(day),
        onDismiss = onDismiss,
        onSave = {
            val clean = exercises.filter { it.name.isNotBlank() }.map { it.copy(name = it.name.trim()) }
            onSave(WorkoutDayPlan(day = day, title = title.trim(), exercises = clean))
        },
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.workout_title)) },
            placeholder = { Text(stringResource(R.string.workout_title_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        exercises.forEach { e ->
            key(e.id) {
                HorizontalDivider()
                OutlinedTextField(
                    value = e.name,
                    onValueChange = { v -> change(e.id) { it.copy(name = v) } },
                    label = { Text(stringResource(R.string.exercise)) },
                    placeholder = { Text(stringResource(R.string.exercise_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IntField(e.sets, { v -> change(e.id) { it.copy(sets = v) } }, stringResource(R.string.sets), Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    IntField(e.reps, { v -> change(e.id) { it.copy(reps = v) } }, stringResource(R.string.reps), Modifier.weight(1f))
                    IconButton(onClick = { exercises.removeAll { it.id == e.id } }) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.delete))
                    }
                }
            }
        }
        TextButton(onClick = { exercises.add(PlanExercise(name = "", sets = 3, reps = 10)) }) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.add_exercise))
        }
        if (exercises.isEmpty() && title.isBlank()) {
            HintText(stringResource(R.string.rest_day_info), Modifier.padding(top = 4.dp))
        }
    }
}
