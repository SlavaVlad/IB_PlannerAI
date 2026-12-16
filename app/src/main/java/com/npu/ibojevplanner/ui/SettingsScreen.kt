package com.npu.ibojevplanner.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.npu.ibojevplanner.R
import com.npu.ibojevplanner.domain.PlannerPreferences
import com.npu.ibojevplanner.uikit.*
import java.time.LocalTime

@Composable
fun SettingsScreen(value: PlannerPreferences, onChange: (PlannerPreferences) -> Unit, onBack: () -> Unit,
    calendarLabel: String? = null, onChooseCalendar: () -> Unit = {}) {
    val context = LocalContext.current
    AppScreen(stringResource(R.string.ui_settings)) {
        AppSelectionField(stringResource(R.string.ui_default_calendar), calendarLabel ?: stringResource(R.string.ui_calendar), onChooseCalendar)
        Text(stringResource(R.string.ui_schedule), style = MaterialTheme.typography.titleMedium)
        listOf(R.string.ui_morning to value.morning, R.string.ui_midday to value.midday, R.string.ui_evening to value.evening)
            .forEachIndexed { index, (label, time) ->
                AppSettingRow(stringResource(label), time.toString()) {
                    TimePickerDialog(context, { _, h, m ->
                        val selected = LocalTime.of(h, m)
                        onChange(when (index) {
                            0 -> value.copy(morning = selected)
                            1 -> value.copy(midday = selected)
                            else -> value.copy(evening = selected)
                        })
                    }, time.hour, time.minute, android.text.format.DateFormat.is24HourFormat(context)).show()
                }
            }
        AppCard {
            Text(stringResource(R.string.ui_duration), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60, 90).forEach { minutes ->
                    FilterChip(value.durationMinutes == minutes, { onChange(value.copy(durationMinutes = minutes)) },
                        label = { Text(stringResource(R.string.ui_minutes_value, minutes)) })
                }
            }
        }
        AppPrimaryButton(stringResource(R.string.ui_done), onBack)
    }
}
