package com.dersspor.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

/** Bir ders (örn. Diferansiyel Denklemler) ve rengi. */
@Serializable
data class Course(
    val id: String = newId(),
    val name: String,
    val color: Long,
)

/** Haftalık programdaki tek bir ders saati. day: 1 = Pazartesi ... 7 = Pazar, saatler gece yarısından itibaren dakika. */
@Serializable
data class ClassSlot(
    val id: String = newId(),
    val courseId: String,
    val day: Int,
    val start: Int,
    val end: Int,
    val room: String = "",
)

/** Bir çalışma oturumu. date: epochDay (LocalDate.toEpochDay). */
@Serializable
data class StudySession(
    val id: String = newId(),
    val courseId: String,
    val date: Long,
    val minutes: Int,
)

@Serializable
enum class DeadlineType { EXAM, HOMEWORK }

/** Sınav ya da ödev. time: gün içindeki dakika, isteğe bağlı. */
@Serializable
data class Deadline(
    val id: String = newId(),
    val title: String,
    val type: DeadlineType,
    val date: Long,
    val time: Int? = null,
    val courseId: String? = null,
    val done: Boolean = false,
)

/** Günlük yapılacak (örn. "Laplace dönüşümü çalış"). */
@Serializable
data class Todo(
    val id: String = newId(),
    val text: String,
    val date: Long,
    val courseId: String? = null,
    val done: Boolean = false,
)

/** Antrenman planındaki bir hareket: hedef set ve tekrar. */
@Serializable
data class PlanExercise(
    val id: String = newId(),
    val name: String,
    val sets: Int,
    val reps: Int,
)

/** Haftanın bir gününün antrenman planı. */
@Serializable
data class WorkoutDayPlan(
    val day: Int,
    val title: String,
    val exercises: List<PlanExercise> = emptyList(),
)

@Serializable
data class SetEntry(
    val id: String = newId(),
    val reps: Int,
    val weight: Double,
)

@Serializable
data class ExerciseLog(
    val id: String = newId(),
    val name: String,
    val sets: List<SetEntry> = emptyList(),
)

/** Yapılmış bir antrenmanın kaydı. */
@Serializable
data class WorkoutLog(
    val id: String = newId(),
    val date: Long,
    val title: String,
    val exercises: List<ExerciseLog> = emptyList(),
)

@Serializable
enum class TimerMode { STOPWATCH, POMODORO }

@Serializable
enum class TimerPhase { WORK, BREAK }

/** Çalışan zamanlayıcı. startedAt: bu aşamanın başladığı an; phaseEndsAt: pomodoro aşamasının biteceği an. */
@Serializable
data class TimerState(
    val courseId: String,
    val mode: TimerMode,
    val phase: TimerPhase,
    val startedAt: Long,
    val phaseEndsAt: Long? = null,
)

@Serializable
data class AppSettings(
    val notifyClasses: Boolean = true,
    val classLeadMin: Int = 15,
    val notifyDeadlines: Boolean = true,
    val deadlineLeadDays: Int = 3,
    val notifyWorkout: Boolean = true,
    val workoutTime: Int = 8 * 60,
    val pomodoroWork: Int = 25,
    val pomodoroBreak: Int = 5,
)

/** Uygulamanın tüm verisi; telefonda tek bir JSON dosyasında saklanır. */
@Serializable
data class AppData(
    val courses: List<Course> = emptyList(),
    val slots: List<ClassSlot> = emptyList(),
    val sessions: List<StudySession> = emptyList(),
    val deadlines: List<Deadline> = emptyList(),
    val todos: List<Todo> = emptyList(),
    val plan: List<WorkoutDayPlan> = emptyList(),
    val logs: List<WorkoutLog> = emptyList(),
    val timer: TimerState? = null,
    val settings: AppSettings = AppSettings(),
) {
    fun course(id: String?): Course? = if (id == null) null else courses.firstOrNull { it.id == id }
    fun planFor(day: Int): WorkoutDayPlan? = plan.firstOrNull { it.day == day }
}

fun WorkoutDayPlan?.isRest(): Boolean = this == null || (this.title.isBlank() && this.exercises.isEmpty())

/** Listede aynı kimlikli öğe varsa değiştirir, yoksa sona ekler. */
inline fun <T> List<T>.upsert(item: T, id: (T) -> String): List<T> {
    val key = id(item)
    val index = indexOfFirst { id(it) == key }
    return if (index >= 0) toMutableList().also { it[index] = item } else this + item
}
