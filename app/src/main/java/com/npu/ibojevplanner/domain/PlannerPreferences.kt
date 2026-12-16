package com.npu.ibojevplanner.domain

import java.time.LocalTime

data class PlannerPreferences(
    val morning: LocalTime = LocalTime.of(10, 0),
    val midday: LocalTime = LocalTime.of(15, 0),
    val evening: LocalTime = LocalTime.of(19, 0),
    val durationMinutes: Int = 60,
) {
    val times get() = listOf(morning, midday, evening).distinct()
}
