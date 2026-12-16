package com.dersspor.app.ui.settings

import android.Manifest
import android.app.LocaleManager
import android.content.Intent
import android.net.Uri
import android.os.LocaleList
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.AppSettings
import com.dersspor.app.data.Repository
import com.dersspor.app.notify.Notifications
import com.dersspor.app.ui.AppCard
import com.dersspor.app.ui.ConfirmDialog
import com.dersspor.app.ui.HintText
import com.dersspor.app.ui.OptionChips
import com.dersspor.app.ui.ScreenHeader
import com.dersspor.app.ui.SwitchRow
import com.dersspor.app.ui.TimeField
import java.time.LocalDate

@Composable
fun SettingsScreen(repo: Repository, data: AppData) {
    val context = LocalContext.current
    val s = data.settings

    fun edit(f: (AppSettings) -> AppSettings) = repo.update { d -> d.copy(settings = f(d.settings)) }

    // ---- Dil ----
    val localeManager = remember { context.getSystemService(LocaleManager::class.java) }
    var lang by remember {
        val tag = localeManager?.applicationLocales?.toLanguageTags().orEmpty()
        mutableStateOf(if (tag.isBlank()) "system" else tag.substringBefore('-').substringBefore(','))
    }
    fun setLang(tag: String) {
        lang = tag
        localeManager?.applicationLocales =
            if (tag == "system") LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
    }

    // ---- Bildirim izni ----
    var granted by remember { mutableStateOf(Notifications.canPost(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val openAppSettings = {
        context.startActivity(
            Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    // ---- Yedekleme ----
    var importUri by remember { mutableStateOf<Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { it.write(repo.exportJson().toByteArray()) }
            }.isSuccess
            Toast.makeText(context, if (ok) R.string.export_ok else R.string.error_generic, Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importUri = uri
    }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.nav_settings))
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Dil
            AppCard {
                CardTitle(stringResource(R.string.language))
                listOf(
                    "system" to R.string.lang_system,
                    "tr" to R.string.lang_tr,
                    "en" to R.string.lang_en,
                ).forEach { (tag, label) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { setLang(tag) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = lang == tag, onClick = { setLang(tag) })
                        Text(stringResource(label))
                    }
                }
            }

            // Bildirimler
            AppCard {
                CardTitle(stringResource(R.string.notifications))
                if (!granted) {
                    HintText(stringResource(R.string.notif_permission_missing))
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text(stringResource(R.string.grant_permission))
                        }
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = openAppSettings) { Text(stringResource(R.string.app_settings)) }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                SwitchRow(stringResource(R.string.class_reminders), s.notifyClasses) { v -> edit { it.copy(notifyClasses = v) } }
                if (s.notifyClasses) {
                    OptionChips(listOf(5, 10, 15, 30, 60), s.classLeadMin, { stringResource(R.string.minutes_before, it) }) { v ->
                        edit { it.copy(classLeadMin = v) }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                SwitchRow(stringResource(R.string.deadline_reminders), s.notifyDeadlines) { v -> edit { it.copy(notifyDeadlines = v) } }
                if (s.notifyDeadlines) {
                    OptionChips(listOf(2, 3, 5, 7), s.deadlineLeadDays, { stringResource(R.string.days_before, it) }) { v ->
                        edit { it.copy(deadlineLeadDays = v) }
                    }
                    HintText(stringResource(R.string.deadline_reminder_info, s.deadlineLeadDays))
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                SwitchRow(stringResource(R.string.workout_reminders), s.notifyWorkout) { v -> edit { it.copy(notifyWorkout = v) } }
                if (s.notifyWorkout) {
                    TimeField(stringResource(R.string.reminder_time), s.workoutTime, { v -> edit { it.copy(workoutTime = v) } })
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                OutlinedButton(
                    onClick = {
                        Notifications.post(
                            context, 999, Notifications.CH_CLASSES,
                            context.getString(R.string.test_title), context.getString(R.string.test_text),
                        )
                    },
                    enabled = granted,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.send_test)) }
                Spacer(Modifier.height(8.dp))
                HintText(stringResource(R.string.battery_tip))
                TextButton(onClick = openAppSettings) { Text(stringResource(R.string.app_settings)) }
            }

            // Pomodoro
            AppCard {
                CardTitle(stringResource(R.string.pomodoro_settings))
                Text(stringResource(R.string.work_duration), style = MaterialTheme.typography.labelLarge)
                OptionChips(listOf(25, 30, 45, 50), s.pomodoroWork, { stringResource(R.string.dur_m, it) }) { v ->
                    edit { it.copy(pomodoroWork = v) }
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.break_duration), style = MaterialTheme.typography.labelLarge)
                OptionChips(listOf(5, 10, 15), s.pomodoroBreak, { stringResource(R.string.dur_m, it) }) { v ->
                    edit { it.copy(pomodoroBreak = v) }
                }
            }

            // Yedekleme
            AppCard {
                CardTitle(stringResource(R.string.backup))
                HintText(stringResource(R.string.backup_info))
                Spacer(Modifier.height(8.dp))
                Row {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("ders-spor-yedek-${LocalDate.now()}.json") },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.export_data)) }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.import_data)) }
                }
            }

            Text(
                stringResource(R.string.version_line, version),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    importUri?.let { uri ->
        ConfirmDialog(
            text = stringResource(R.string.confirm_import),
            confirmLabel = stringResource(R.string.import_data),
            onDismiss = { importUri = null },
        ) {
            val ok = runCatching {
                val text = context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
                repo.importJson(text)
            }.isSuccess
            Toast.makeText(context, if (ok) R.string.import_ok else R.string.error_generic, Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun CardTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}
