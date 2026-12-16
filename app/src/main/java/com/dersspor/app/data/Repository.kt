package com.dersspor.app.data

import android.content.Context
import com.dersspor.app.notify.Reminders
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File

enum class TimerEvent { WORK_DONE, BREAK_DONE }

/**
 * Tüm veriyi telefonda tek bir JSON dosyasında tutar.
 * Ekranlar [data]'yı izler, değişiklikler [update] ile yapılır.
 * Her değişiklikten sonra bildirim alarmları yeniden kurulur.
 */
class Repository private constructor(private val context: Context) {

    private val file = File(context.filesDir, "data.json")
    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private fun load(): AppData {
        if (!file.exists()) return AppData()
        return try {
            json.decodeFromString(AppData.serializer(), file.readText())
        } catch (e: Exception) {
            // Bozuk dosyayı silmek yerine kenara kaydet.
            file.renameTo(File(context.filesDir, "data-broken-${System.currentTimeMillis()}.json"))
            AppData()
        }
    }

    private fun save(d: AppData) {
        val tmp = File(context.filesDir, "data.json.tmp")
        tmp.writeText(json.encodeToString(AppData.serializer(), d))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    fun update(block: (AppData) -> AppData) {
        val result = synchronized(lock) {
            val old = _data.value
            val new = block(old)
            if (new != old) {
                _data.value = new
                save(new)
            }
            new
        }
        Reminders.schedule(context, result)
    }

    fun exportJson(): String = json.encodeToString(AppData.serializer(), _data.value)

    fun importJson(text: String) {
        val imported = json.decodeFromString(AppData.serializer(), text)
        update { imported }
    }

    // ---------- Zamanlayıcı ----------

    fun startTimer(courseId: String, mode: TimerMode) = update { d ->
        val now = System.currentTimeMillis()
        val end = if (mode == TimerMode.POMODORO) now + d.settings.pomodoroWork * 60_000L else null
        d.copy(timer = TimerState(courseId, mode, TimerPhase.WORK, now, end))
    }

    /** Zamanlayıcıyı durdurur; çalışma aşamasındaysa geçen süreyi oturum olarak kaydeder. */
    fun stopTimer() = update { d ->
        val t = d.timer ?: return@update d
        val now = System.currentTimeMillis()
        var sessions = d.sessions
        if (t.phase == TimerPhase.WORK) {
            val minutes = ((now - t.startedAt) / 60_000L).toInt()
            if (minutes >= 1) {
                sessions = sessions + StudySession(courseId = t.courseId, date = epochDayOf(now), minutes = minutes)
            }
        }
        d.copy(timer = null, sessions = sessions)
    }

    /**
     * Süresi dolan pomodoro aşamalarını ilerletir: çalışma bitince oturumu kaydedip molaya geçer,
     * mola bitince zamanlayıcıyı kapatır. Hem ekran hem alarm bunu çağırır; aynı geçiş iki kez olmaz.
     */
    fun advanceTimer(now: Long): List<TimerEvent> {
        val events = mutableListOf<TimerEvent>()
        update { d ->
            events.clear()
            var t = d.timer
            var sessions = d.sessions
            while (true) {
                val cur = t ?: break
                val end = cur.phaseEndsAt ?: break
                if (cur.mode != TimerMode.POMODORO || end > now) break
                if (cur.phase == TimerPhase.WORK) {
                    val minutes = ((end - cur.startedAt) / 60_000L).toInt().coerceAtLeast(1)
                    sessions = sessions + StudySession(courseId = cur.courseId, date = epochDayOf(end), minutes = minutes)
                    t = cur.copy(
                        phase = TimerPhase.BREAK,
                        startedAt = end,
                        phaseEndsAt = end + d.settings.pomodoroBreak * 60_000L,
                    )
                    events += TimerEvent.WORK_DONE
                } else {
                    t = null
                    events += TimerEvent.BREAK_DONE
                }
            }
            d.copy(timer = t, sessions = sessions)
        }
        return events
    }

    companion object {
        @Volatile
        private var instance: Repository? = null

        fun get(context: Context): Repository =
            instance ?: synchronized(this) {
                instance ?: Repository(context.applicationContext).also { instance = it }
            }
    }
}
