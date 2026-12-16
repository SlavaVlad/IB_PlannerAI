package com.npu.ibojevplanner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.npu.ibojevplanner.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime

class PlannerViewModel(private val analyzer: PlannerAnalyzer) : ViewModel() {
    var request by mutableStateOf("")
    var draft by mutableStateOf<EventDraft?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
    var externalCalendarOpened by mutableStateOf(false)
    var speechPending by mutableStateOf(false)
    var saving by mutableStateOf(false)
        private set
    var saveAttempted by mutableStateOf(false)
        private set
    var assetsMissing by mutableStateOf(false)
    var modelStatus by mutableStateOf("")
    var importing by mutableStateOf(false)
        private set

    private var downloadJob: kotlinx.coroutines.Job? = null
    var downloadProgress by mutableStateOf(0f)
        private set
    var downloading by mutableStateOf(false)
        private set

    fun downloadModel(context: android.content.Context) {
        if (busy || importing || saving) return
        importing = true
        downloading = true
        downloadProgress = 0f
        message = null
        downloadJob = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    ModelDownloader(context).download { downloaded, total ->
                        val fraction = downloaded.toFloat() / total
                        withContext(Dispatchers.Main) { downloadProgress = fraction }
                    }
                }
                assetsMissing = !ModelAssets(context).isInstalled()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = context.getString(R.string.download_failed)
            } finally {
                importing = false
                downloading = false
            }
        }
    }

    fun cancelDownload() { downloadJob?.cancel() }

    fun importModel(context: android.content.Context, uri: android.net.Uri) {
        if (busy || importing || saving) return
        importing = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { ModelAssets(context).import(uri) }
                assetsMissing = !ModelAssets(context).isInstalled()
                message = if (assetsMissing) "Выберите второй файл." else null
            } catch (error: Exception) { message = error.message ?: "Ошибка импорта." }
            finally { importing = false }
        }
    }

    fun saveCalendar(store: CalendarStore, event: EventDraft, calendarId: Long) {
        if (saving || saveAttempted || draft != event) return
        saving = true
        saveAttempted = true
        viewModelScope.launch {
            try {
                message = withContext(Dispatchers.IO) { store.save(event, calendarId, java.time.ZoneId.systemDefault()) }
            } catch (error: Exception) {
                message = "${error.message ?: "Ошибка календаря."} Сохранение не подтверждено; проверьте календарь перед новым запросом."
            } finally { saving = false }
        }
    }

    fun analyze() {
        if (request.isBlank() || busy || speechPending || importing || saving) return
        val input = request
        val now = ZonedDateTime.now()
        viewModelScope.launch {
            busy = true
            message = null
            try {
                draft = withContext(Dispatchers.Default) {
                    try { analyzer.analyze(input, now) }
                    catch (error: UnsatisfiedLinkError) { throw IllegalStateException("Native backend доступен только для поддерживаемого ARM64-устройства.", error) }
                    catch (error: OutOfMemoryError) { throw IllegalStateException("Недостаточно памяти для OpenJev. Закройте другие приложения или заполните карточку вручную.", error) }
                }
                message = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                message = error.message ?: "Не удалось запустить OpenJev. Доступно ручное заполнение."
                draft = null
            } finally {
                busy = false
            }
        }
    }

    fun update(value: EventDraft) { if (!saving && !saveAttempted) draft = value }
    fun cancel() { if (!saving && !saveAttempted) draft = null }
    fun reset() {
        if (saving || busy || importing) return
        saveAttempted = false
        draft = null
        request = ""
        message = null
    }
}
