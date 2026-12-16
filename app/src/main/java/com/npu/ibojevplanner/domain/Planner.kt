package com.npu.ibojevplanner.domain

import java.time.*

enum class EntryKind { EVENT, TASK, UNKNOWN }

data class EventDraft(
    val title: String = "",
    val description: String = "",
    val kind: EntryKind = EntryKind.UNKNOWN,
    val date: LocalDate? = null,
    val start: LocalTime? = null,
    val endDate: LocalDate? = null,
    val end: LocalTime? = null,
    val allDay: Boolean = false,
    val durationMinutes: Int = 60,
    val ambiguousTimes: List<LocalTime> = emptyList(),
    val notices: List<String> = emptyList(),
    val durationExplicit: Boolean = false,
    val suggestedTimes: List<LocalTime> = emptyList()
)

class RuleBasedParser {
    fun parse(text: String, now: ZonedDateTime): EventDraft {
        require(text.isNotBlank())
        val source = text.trim()
        val lower = source.lowercase().replace('ё', 'е')
        val notices = mutableListOf("Разбор по правилам, не языковая модель. Проверьте все поля.", "Название — фрагмент запроса, его можно сократить.")
        val today = now.toLocalDate()
        var date: LocalDate? = when {
            "послезавтра" in lower -> today.plusDays(2)
            "завтра" in lower -> today.plusDays(1)
            "сегодня" in lower -> today
            else -> null
        }
        val numeric = Regex("(?<!\\d)(\\d{1,2})\\.(\\d{1,2})(?:\\.(\\d{4}))?(?!\\d)").find(lower)
        val iso = Regex("\\b\\d{4}-\\d{2}-\\d{2}\\b").find(lower)
        if (numeric != null) date = runCatching {
            LocalDate.of(numeric.groupValues[3].toIntOrNull() ?: today.year, numeric.groupValues[2].toInt(), numeric.groupValues[1].toInt())
        }.getOrNull()
        if (iso != null) date = runCatching { LocalDate.parse(iso.value) }.getOrNull()
        val months = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")
        val named = Regex("(?<!\\d)(\\d{1,2})\\s+(${months.joinToString("|")})(?:\\s+(\\d{4}))?").find(lower)
        if (named != null) date = runCatching {
            LocalDate.of(named.groupValues[3].toIntOrNull() ?: today.year, months.indexOf(named.groupValues[2]) + 1, named.groupValues[1].toInt())
        }.getOrNull()
        val dateMentions = Regex("(?<![\\p{L}\\d])(?:сегодня|завтра|послезавтра)(?![\\p{L}\\d])").findAll(lower).count() +
            Regex("(?<!\\d)\\d{1,2}\\.\\d{1,2}(?:\\.\\d{4})?(?!\\d)").findAll(lower).count() +
            Regex("\\b\\d{4}-\\d{2}-\\d{2}\\b").findAll(lower).count() +
            Regex("(?<!\\d)\\d{1,2}\\s+(?:${months.joinToString("|")})").findAll(lower).count()
        if (dateMentions > 1) {
            date = null
            notices += "Найдено несколько дат. Выберите дату вручную; диапазоны дат автоматически не извлекаются."
        }
        val times = Regex("(?<![\\d:])(\\d{1,2}):(\\d{2})(?!\\d)").findAll(lower).toList()
        fun time(match: MatchResult?) = match?.let { runCatching { LocalTime.of(it.groupValues[1].toInt(), it.groupValues[2].toInt()) }.getOrNull() }
        var start = time(times.firstOrNull())
        val end = time(times.getOrNull(1))
        if (times.any { time(it) == null } || times.size > 2 ||
            (times.size == 2 && !Regex("(?:до|по|[-–—])\\s*\\d{1,2}:").containsMatchIn(lower))) {
            start = null
            notices += "Некорректное или неоднозначное время. Укажите начало и окончание вручную."
        }
        var ambiguous = emptyList<LocalTime>()
        if (times.isEmpty()) {
            val hour = Regex("(?<![\\p{L}\\d])в\\s+(\\d{1,2})(?![\\d:])(?:\\s*(утра|вечера|дня|ночи))?").find(lower)
            hour?.groupValues?.get(1)?.toIntOrNull()?.let { h ->
                val part = hour.groupValues[2]
                if (h in 1..11 && part.isEmpty()) ambiguous = listOf(LocalTime.of(h, 0), LocalTime.of(h + 12, 0))
                else start = runCatching { LocalTime.of(if (part in listOf("вечера", "дня") && h in 1..11) h + 12 else h, 0) }.getOrNull()
            }
        }
        val minutes = Regex("(?:на|длительность)\\s+(\\d+)\\s*мин").find(lower)?.groupValues?.get(1)?.toIntOrNull()
        val hours = Regex("(?:на|длительность)\\s+(\\d+)\\s*час").find(lower)?.groupValues?.get(1)?.toIntOrNull()
        val duration = minutes ?: hours?.takeIf { it <= 168 }?.times(60) ?: 60
        val allDay = "весь день" in lower || "на целый день" in lower
        if (end == null && !allDay) notices += "${duration} мин — предлагаемая длительность; измените при необходимости."
        if (times.size > 2) notices += "В запросе несколько времён. Уточните начало и окончание вручную."
        if (date == null) notices += "Дата не распознана. Выберите её вручную."
        if (ambiguous.isNotEmpty()) notices += "Время неоднозначно: выберите утро или вечер."
        val kind = when {
            Regex("задач|купить|сделать|позвонить|напомни|забрать|отправить").containsMatchIn(lower) -> EntryKind.TASK
            Regex("встреч|собеседован|прием|приём|совещан|лекци|трениров|концерт|запиши|событи").containsMatchIn(lower) -> EntryKind.EVENT
            else -> EntryKind.UNKNOWN
        }
        return EventDraft(
            title = source.split(Regex("\\s+")).take(10).joinToString(" "), kind = kind,
            date = date, start = start, end = end, allDay = allDay, durationMinutes = duration,
            ambiguousTimes = ambiguous, notices = notices,
            durationExplicit = minutes != null || hours != null || allDay || end != null
        )
    }
}

object EventValidator {
    fun errors(draft: EventDraft, zone: ZoneId): List<String> = buildList {
        if (draft.title.isBlank()) add("Введите название.")
        if (draft.date == null) add("Выберите дату.")
        if (!draft.allDay) {
            if (draft.start == null) add("Выберите время начала.")
            if (draft.ambiguousTimes.isNotEmpty()) add("Уточните неоднозначное время.")
            if (draft.end == null && draft.durationMinutes !in 1..10080) add("Длительность должна быть от 1 до 10080 минут.")
        }
        if (draft.date != null && (draft.allDay || draft.start != null)) {
            runCatching { interval(draft, zone) }.onFailure { add(it.message ?: "Некорректный интервал.") }
        }
    }

    fun interval(draft: EventDraft, zone: ZoneId): Pair<Long, Long> {
        val date = requireNotNull(draft.date) { "Выберите дату." }
        if (draft.allDay) {
            val end = draft.endDate?.plusDays(1) ?: date.plusDays(1)
            require(end > date) { "Окончание должно быть позже начала." }
            return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() to end.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val start = date.atTime(requireNotNull(draft.start) { "Выберите время начала." })
        val end = if (draft.end != null) (draft.endDate ?: date).atTime(draft.end) else {
            require(draft.durationMinutes in 1..10080) { "Некорректная длительность." }
            start.plusMinutes(draft.durationMinutes.toLong())
        }
        fun instant(value: LocalDateTime): Long {
            val offsets = zone.rules.getValidOffsets(value)
            require(offsets.size == 1) { "Время попадает на перевод часов. Выберите другое время." }
            return value.toInstant(offsets.single()).toEpochMilli()
        }
        val from = instant(start)
        val until = instant(end)
        require(until > from) { "Окончание должно быть позже начала. Для следующего дня измените дату окончания." }
        return from to until
    }
}
