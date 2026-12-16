package com.npu.ibojevplanner.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.npu.ibojevplanner.PlannerViewModel
import com.npu.ibojevplanner.R
import com.npu.ibojevplanner.domain.*
import com.npu.ibojevplanner.uikit.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun PlannerScreen(model: PlannerViewModel, onVoice: () -> Unit, onCalendar: (EventDraft) -> Unit,
    onImport: () -> Unit = {}, onChooseCalendar: (() -> Unit)? = null, calendarLabel: String? = null,
    onSettings: () -> Unit = {}, onVoiceRelease: () -> Unit = {}, onVoiceCancel: () -> Unit = {},
    onDownload: () -> Unit = {}, onCreate: () -> Unit = model::analyze, calendarReady: Boolean = true) {
    val draft = model.draft
    var editing by remember(draft == null) { mutableStateOf(false) }
    val context = LocalContext.current
    val editable = !model.saving && !model.saveAttempted
    AppScreen(stringResource(if (draft == null) R.string.ui_planner else R.string.ui_review), actions = {
        if (draft == null) TextButton(onSettings, enabled = !model.busy && !model.speechPending && !model.importing) {
            Text(stringResource(R.string.ui_settings))
        }
    }) {
        if (draft == null) {
            if (!calendarReady) onChooseCalendar?.let { choose ->
                OutlinedButton(choose, Modifier.fillMaxWidth()) { Text(stringResource(R.string.ui_calendar)) }
            }
            AppTextField(model.request, { model.request = it }, stringResource(R.string.ui_request),
                enabled = !model.busy && !model.importing && !model.speechPending, minLines = 5)
            AppPrimaryButton(stringResource(R.string.ui_create), onCreate,
                calendarReady && !model.assetsMissing && model.request.isNotBlank() && !model.busy && !model.importing && !model.speechPending)
            AppHoldButton(stringResource(R.string.ui_voice), stringResource(R.string.ui_listening),
                model.speechPending, calendarReady && !model.assetsMissing && !model.busy && !model.importing, onVoice, onVoiceRelease, onVoiceCancel)
            if (model.busy || model.importing) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (model.assetsMissing) {
                AppCard {
                    Text(stringResource(R.string.download_title), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.download_body))
                    if (model.downloading) {
                        LinearProgressIndicator(progress = { model.downloadProgress }, modifier = Modifier.fillMaxWidth())
                        Text("${(model.downloadProgress * 100).toInt()}%")
                        TextButton(model::cancelDownload) { Text(stringResource(R.string.ui_cancel)) }
                    } else {
                        AppPrimaryButton(stringResource(R.string.download_start), onDownload, calendarReady && !model.importing)
                        TextButton(onImport, enabled = !model.importing && calendarReady) { Text(stringResource(R.string.ui_import)) }
                    }
                }
            }
        } else {
            val errors = EventValidator.errors(draft, ZoneId.systemDefault())
            AppCard {
                Text(draft.title, style = MaterialTheme.typography.titleLarge)
                Text(draft.date?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                    ?: stringResource(R.string.ui_no_date), style = MaterialTheme.typography.bodyLarge)
                Text(if (draft.allDay) stringResource(R.string.ui_all_day)
                    else "${draft.start ?: stringResource(R.string.ui_no_time)} — ${draft.end?.toString() ?: stringResource(R.string.ui_minutes_value, draft.durationMinutes)}",
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (draft.description.isNotBlank()) Text(draft.description)
            }
            if (draft.suggestedTimes.isNotEmpty() && !draft.allDay && editable) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    draft.suggestedTimes.forEach { time ->
                        FilterChip(draft.start == time, { model.update(draft.copy(start = time)) }, label = { Text(time.toString()) })
                    }
                }
            }
            if (!model.saveAttempted) {
                if (editing || errors.isNotEmpty()) {
                    AppTextField(draft.title, { model.update(draft.copy(title = it)) }, stringResource(R.string.ui_title), editable)
                    AppTextField(draft.description, { model.update(draft.copy(description = it)) }, stringResource(R.string.ui_description), editable)
                    OutlinedButton(onClick = {
                        val date = draft.date ?: LocalDate.now()
                        DatePickerDialog(context, { _, y, m, d -> model.update(draft.copy(date = LocalDate.of(y, m + 1, d))) }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                    }, enabled = editable) { Text(stringResource(R.string.ui_date)) }
                    if (!draft.allDay) {
                        OutlinedButton(onClick = {
                            val time = draft.start ?: LocalTime.NOON
                            TimePickerDialog(context, { _, h, m -> model.update(draft.copy(start = LocalTime.of(h, m), ambiguousTimes = emptyList())) }, time.hour, time.minute, android.text.format.DateFormat.is24HourFormat(context)).show()
                        }, enabled = editable) { Text(stringResource(R.string.ui_time)) }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            draft.ambiguousTimes.forEach { time ->
                                OutlinedButton({ model.update(draft.copy(start = time, ambiguousTimes = emptyList())) }, enabled = editable) { Text(time.toString()) }
                            }
                        }
                        AppTextField(draft.durationMinutes.toString(), { model.update(draft.copy(durationMinutes = it.toIntOrNull() ?: 0)) }, stringResource(R.string.ui_minutes), editable, numeric = true)
                    }
                    FilterChip(draft.allDay, { model.update(draft.copy(allDay = !draft.allDay)) },
                        label = { Text(stringResource(R.string.ui_all_day)) }, enabled = editable)
                }
                if (errors.isNotEmpty()) Text(errors.distinct().joinToString("\n"), color = MaterialTheme.colorScheme.error)
                onChooseCalendar?.let { choose ->
                    OutlinedButton(choose, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = editable) {
                        Text(calendarLabel ?: stringResource(R.string.ui_calendar))
                    }
                }
                AppPrimaryButton(stringResource(R.string.ui_confirm), { onCalendar(draft) },
                    errors.isEmpty() && editable && (onChooseCalendar == null || calendarLabel != null))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ editing = !editing }, enabled = editable) { Text(stringResource(if (editing) R.string.ui_done else R.string.ui_edit)) }
                    TextButton(model::cancel, enabled = editable) { Text(stringResource(R.string.ui_cancel)) }
                }
            } else if (!model.saving) AppPrimaryButton(stringResource(R.string.ui_new_event), model::reset)
            if (model.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        model.message?.let { message -> AppCard { Text(message, style = MaterialTheme.typography.bodyMedium) } }
    }
}
