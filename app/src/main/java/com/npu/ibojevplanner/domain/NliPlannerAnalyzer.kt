package com.npu.ibojevplanner.domain

import java.time.ZonedDateTime

fun interface PlannerAnalyzer {
    fun analyze(text: String, now: ZonedDateTime): EventDraft
}

data class NliScores(val contradiction: Float, val entailment: Float, val neutral: Float) {
    fun supports() = entailment > contradiction && entailment > neutral
}

fun interface NliClassifier {
    fun classify(premise: String, hypothesis: String): NliScores
}

class NliPlannerAnalyzer(
    private val classifier: NliClassifier,
    private val extractor: RuleBasedParser,
    private val preferences: () -> PlannerPreferences = { PlannerPreferences() },
) : PlannerAnalyzer {
    override fun analyze(text: String, now: ZonedDateTime): EventDraft {
        require(text.isNotBlank())
        val event = classifier.classify(text, "Пользователь просит запланировать календарное событие.")
        val task = classifier.classify(text, "Пользователь просит выполнить задачу или напомнить о деле.")
        val durations = listOf(
            classifier.classify(text, "Пользователь просит запись длительностью 15 минут."),
            classifier.classify(text, "Пользователь просит запись длительностью 60 минут."),
            classifier.classify(text, "Пользователь просит запись на весь день."),
        )
        val eventMargin = event.entailment.toDouble() - maxOf(event.contradiction, event.neutral).toDouble()
        val taskMargin = task.entailment.toDouble() - maxOf(task.contradiction, task.neutral).toDouble()
        val kind = if (eventMargin >= taskMargin) EntryKind.EVENT else EntryKind.TASK
        val ambiguousType = event.supports() == task.supports() || eventMargin == taskMargin
        val extracted = extractor.parse(text, now)
        val settings = preferences()
        val hasTimeMention = Regex("\\d{1,2}:\\d{2}|(?<![\\p{L}\\d])(?:в|с|до)\\s+\\d|\\b(?:полдень|полночь)|(?<![\\p{L}])(?:в|к)\\s+(?:час|два|три|четыре|пять|шесть|семь|восемь|девять|десять|одиннадцать|двенадцать)(?![\\p{L}])").containsMatchIn(text.lowercase())
        val offerTimes = extracted.start == null && extracted.ambiguousTimes.isEmpty() && !extracted.allDay && !hasTimeMention
        val timeOptions = if (offerTimes) settings.times else emptyList()
        val timeScores = timeOptions.map { time ->
            val period = when (time) {
                settings.morning -> "утро, начало дня"
                settings.midday -> "середина дня"
                else -> "вечер"
            }
            classifier.classify(text, "Пользователю подходит $period; начало записи в $time.")
        }
        val selectedTime = timeScores.indices.maxByOrNull { index ->
            val score = timeScores[index]
            score.entailment.toDouble() - maxOf(score.contradiction, score.neutral).toDouble()
        }?.let { timeOptions[it] }
        val supportedDurations = durations.indices.filter { durations[it].supports() }
        val proposal = supportedDurations.singleOrNull()
        val notices = extracted.notices.filterNot { it.startsWith("Разбор по правилам") }.toMutableList()
        notices += "OpenJev INT8: тип и длительность оценены NLI. Оценки не являются вероятностями; качество экспериментальное."
        notices += "Дата и время извлечены правилами, название — фрагмент запроса, не генерация. Проверьте карточку."
        notices += "Тип предвыбран по относительным NLI-оценкам, даже при слабой поддержке. Его можно изменить."
        if (ambiguousType) notices += "Тип предвыбран по относительным NLI-оценкам."
        if (proposal == null) notices += "NLI не подтвердил единственную длительность; значение в карточке — изменяемое предложение, не факт."
        return extracted.copy(
            kind = kind,
            start = extracted.start ?: selectedTime,
            suggestedTimes = timeOptions,
            allDay = extracted.allDay || (!extracted.durationExplicit && extracted.start == null && proposal == 2),
            durationMinutes = if (!extracted.durationExplicit) {
                if (proposal == 0) 15 else if (proposal == 1) 60 else settings.durationMinutes
            } else extracted.durationMinutes,
            notices = notices,
        )
    }
}
