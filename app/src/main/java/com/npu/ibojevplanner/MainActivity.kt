package com.npu.ibojevplanner

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.npu.ibojevplanner.domain.EventDraft
import com.npu.ibojevplanner.domain.PlannerAnalyzer
import com.npu.ibojevplanner.ui.PlannerScreen
import com.npu.ibojevplanner.ui.theme.IBOJevPlannerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {
    private val analyzer: PlannerAnalyzer by inject()
    private val settings: PlannerSettings by inject()
    private val voice by lazy { HoldToTalk(applicationContext, model) }
    private var settingsOpen by mutableStateOf(false)
    private var preferences by mutableStateOf(com.npu.ibojevplanner.domain.PlannerPreferences())
    private val microphonePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        model.message = getString(if (granted) R.string.ui_voice_permission_granted else R.string.ui_voice_permission_denied)
    }
    private val store by lazy { CalendarStore(applicationContext) }
    private var calendars by mutableStateOf<List<WritableCalendar>?>(null)
    private var selectedCalendar by mutableStateOf<WritableCalendar?>(null)
    private var defaultCalendar by mutableStateOf<WritableCalendar?>(null)
    private var calendarReady by mutableStateOf(false)
    private var choosingDefault = true
    private var restoredDraftCalendarId: Long? = null
    private var restoringCalendar = false
    private var permissionExplanation by mutableStateOf(false)
    private val model: PlannerViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PlannerViewModel(analyzer) as T
        }
    }
    private val importer = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) model.importModel(applicationContext, uri)
    }
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.all { it } && hasCalendarPermissions()) loadCalendars()
        else model.message = "Доступ к календарю не предоставлен. Ничего не записано; карточку можно сохранить после выдачи разрешений."
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        restoredDraftCalendarId = savedInstanceState?.getLong("draft-calendar", -1L)?.takeIf { it >= 0L }
        preferences = settings.read()
        model.assetsMissing = !ModelAssets(applicationContext).isInstalled()
        enableEdgeToEdge()
        setContent {
            IBOJevPlannerTheme {
                if (settingsOpen) {
                    androidx.activity.compose.BackHandler { settingsOpen = false }
                    com.npu.ibojevplanner.ui.SettingsScreen(preferences, { preferences = it; settings.save(it) }, { settingsOpen = false },
                        defaultCalendar?.label, { chooseCalendar(true) })
                } else PlannerScreen(model, ::startVoice, ::saveConfirmed,
                    onImport = { importer.launch(arrayOf("*/*")) },
                    onChooseCalendar = { chooseCalendar(!calendarReady) }, calendarLabel = selectedCalendar?.label,
                    onSettings = { settingsOpen = true }, onVoiceRelease = voice::release, onVoiceCancel = voice::cancel,
                    onCreate = ::analyzeRequest, calendarReady = calendarReady,
                    onDownload = { model.downloadModel(applicationContext) })
                if (permissionExplanation) AlertDialog(
                    onDismissRequest = { permissionExplanation = false },
                    title = { Text(androidx.compose.ui.res.stringResource(R.string.ui_calendar_access)) },
                    text = { Text(androidx.compose.ui.res.stringResource(R.string.ui_calendar_access_body)) },
                    confirmButton = { TextButton(onClick = {
                        permissionExplanation = false
                        permissions.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                    }) { Text(androidx.compose.ui.res.stringResource(R.string.ui_allow)) } },
                    dismissButton = { TextButton(onClick = { permissionExplanation = false }) { Text(androidx.compose.ui.res.stringResource(R.string.ui_cancel)) } }
                )
                calendars?.let { available ->
                    AlertDialog(onDismissRequest = { calendars = null }, title = { Text(androidx.compose.ui.res.stringResource(R.string.ui_calendar)) },
                        text = { androidx.compose.foundation.lazy.LazyColumn {
                            items(available.size) { index ->
                                val calendar = available[index]
                                TextButton(onClick = {
                                    if (!choosingDefault || model.draft == null || selectedCalendar == null) selectedCalendar = calendar
                                    if (choosingDefault) {
                                        settings.setDefaultCalendar(calendar.id)
                                        defaultCalendar = calendar
                                        calendarReady = true
                                    }
                                    calendars = null
                                }) { Text(calendar.label) }
                            }
                        } }, confirmButton = { TextButton(onClick = { calendars = null }) { Text(androidx.compose.ui.res.stringResource(R.string.ui_cancel)) } })
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        restoreCalendar()
    }

    private fun chooseCalendar(asDefault: Boolean) {
        choosingDefault = asDefault
        if (hasCalendarPermissions()) loadCalendars() else permissionExplanation = true
    }

    private fun restoreCalendar() {
        if (restoringCalendar) return
        if (!hasCalendarPermissions()) {
            calendarReady = false
            selectedCalendar = null
            chooseCalendar(true)
            return
        }
        restoringCalendar = true
        lifecycleScope.launch {
            try {
                val available = withContext(Dispatchers.IO) { store.calendars() }
                val saved = available.firstOrNull { it.id == settings.defaultCalendarId() }
                defaultCalendar = saved
                calendarReady = saved != null
                val currentId = selectedCalendar?.id ?: restoredDraftCalendarId
                selectedCalendar = available.firstOrNull { it.id == currentId } ?: saved
                if (saved == null) {
                    settings.clearDefaultCalendar()
                    chooseCalendar(true)
                }
            } catch (_: Exception) {
                calendarReady = false
                model.message = "Не удалось прочитать календари. Проверьте разрешения."
            } finally { restoringCalendar = false }
        }
    }

    private fun analyzeRequest() {
        if (!calendarReady || !hasCalendarPermissions()) {
            chooseCalendar(true)
            return
        }
        selectedCalendar = defaultCalendar
        model.analyze()
    }

    private fun hasCalendarPermissions() = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        .all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    private fun loadCalendars() {
        lifecycleScope.launch {
            try {
                val available = withContext(Dispatchers.IO) { store.calendars() }
                if (available.isEmpty()) model.message = "Нет видимых календарей с правом записи. Добавьте календарь в системном приложении. Ничего не создано."
                else calendars = available
            } catch (_: Exception) { model.message = "Не удалось прочитать календари. Проверьте разрешения. Ничего не создано." }
        }
    }

    private fun saveConfirmed(draft: EventDraft) {
        val selected = selectedCalendar
        if (selected == null || !hasCalendarPermissions()) {
            model.message = "Сначала выберите доступный календарь и подтвердите карточку заново."
            return
        }
        model.saveCalendar(store, draft, selected.id)
    }

    private fun startVoice() {
        if (model.busy || model.speechPending || model.importing || model.saving) return
        if (!calendarReady || !hasCalendarPermissions()) {
            chooseCalendar(true)
            return
        }
        selectedCalendar = defaultCalendar
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
        } else voice.start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        selectedCalendar?.let { outState.putLong("draft-calendar", it.id) }
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        voice.cancel()
        super.onStop()
    }
}
