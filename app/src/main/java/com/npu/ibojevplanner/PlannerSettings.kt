package com.npu.ibojevplanner

import android.content.Context
import com.npu.ibojevplanner.domain.PlannerPreferences
import java.time.LocalTime

class PlannerSettings(context: Context) {
    private val store = context.applicationContext.getSharedPreferences("planner-settings", Context.MODE_PRIVATE)
    fun defaultCalendarId(): Long? = store.getLong("calendar-id", -1L).takeIf { it >= 0L }
    fun setDefaultCalendar(id: Long) { store.edit().putLong("calendar-id", id).apply() }
    fun clearDefaultCalendar() { store.edit().remove("calendar-id").apply() }
    fun read() = PlannerPreferences(
        time("morning", 600), time("midday", 900), time("evening", 1140),
        store.getInt("duration", 60).coerceIn(1, 10080),
    )
    private fun time(key: String, default: Int) = LocalTime.ofSecondOfDay(store.getInt(key, default).coerceIn(0, 1439) * 60L)
    fun save(value: PlannerPreferences) {
        store.edit().putInt("morning", value.morning.toSecondOfDay() / 60)
            .putInt("midday", value.midday.toSecondOfDay() / 60)
            .putInt("evening", value.evening.toSecondOfDay() / 60)
            .putInt("duration", value.durationMinutes.coerceIn(1, 10080)).apply()
    }
}
