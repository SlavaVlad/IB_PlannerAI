package com.npu.ibojevplanner.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.*

class PlannerTest {
    private val parser = RuleBasedParser()
    private val zone = ZoneId.of("Europe/Moscow")
    private val now = ZonedDateTime.of(2026, 12, 2, 12, 0, 0, 0, zone)
    private fun valid() = EventDraft(title = "Встреча", kind = EntryKind.EVENT, date = now.toLocalDate(), start = LocalTime.of(14, 0))

    @Test fun tomorrowAndAmbiguity() {
        val draft = parser.parse("Собеседование завтра в 6", now)
        assertEquals(LocalDate.of(2026, 12, 3), draft.date)
        assertEquals(EntryKind.EVENT, draft.kind)
        assertNull(draft.start)
        assertEquals(listOf(LocalTime.of(6, 0), LocalTime.of(18, 0)), draft.ambiguousTimes)
        assertTrue(EventValidator.errors(draft, zone).isNotEmpty())
    }
    @Test fun explicitRangeHasPriority() {
        val draft = parser.parse("Встреча сегодня с 14:00 до 15:30 на 15 минут", now)
        val (begin, end) = EventValidator.interval(draft, zone)
        assertEquals(90 * 60000L, end - begin)
    }
    @Test fun invalidRangeIsRejected() {
        val draft = parser.parse("Встреча сегодня с 15:00 до 14:00", now)
        assertTrue(EventValidator.errors(draft, zone).any { it.contains("позже") })
    }
    @Test fun nextDayEndSupported() {
        val draft = valid().copy(start = LocalTime.of(23, 0), end = LocalTime.of(1, 0), endDate = now.toLocalDate().plusDays(1))
        val (begin, end) = EventValidator.interval(draft, zone)
        assertEquals(120 * 60000L, end - begin)
    }
    @Test fun allDayIsUtcExclusive() {
        val draft = valid().copy(allDay = true)
        val (begin, end) = EventValidator.interval(draft, zone)
        assertEquals(now.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), begin)
        assertEquals(86400000L, end - begin)
    }
    @Test fun missingMandatoryFieldsRequireInput() {
        val draft = parser.parse("Как дела", now)
        assertNull(draft.date)
        assertNull(draft.start)
        assertEquals(EntryKind.UNKNOWN, draft.kind)
        assertTrue(EventValidator.errors(draft, zone).containsAll(listOf("Выберите дату.", "Выберите время начала.")))
    }
    @Test fun typeNeverRequiresClarificationOrSeparateConsent() {
        for (kind in EntryKind.entries) {
            assertTrue(EventValidator.errors(valid().copy(kind = kind), zone).isEmpty())
        }
    }
    @Test fun namedAndNumericDates() {
        assertEquals(LocalDate.of(2027, 1, 5), parser.parse("Встреча 5 января 2027 в 14:00", now).date)
        assertEquals(LocalDate.of(2026, 12, 20), parser.parse("Встреча 20.12 в 14:00", now).date)
        assertEquals(LocalDate.of(2027, 1, 1), parser.parse("Встреча 2027-01-01 в 14:00", now).date)
    }
    @Test fun invalidDateIsNotInvented() {
        assertNull(parser.parse("Встреча 31.02.2026 в 14:00", now).date)
    }
    @Test fun dayAfterTomorrow() {
        assertEquals(now.toLocalDate().plusDays(2), parser.parse("Тренировка послезавтра в 19:00", now).date)
    }
    @Test fun dstGapAndOverlapRejected() {
        val berlin = ZoneId.of("Europe/Berlin")
        listOf(LocalDate.of(2026, 3, 29), LocalDate.of(2026, 10, 25)).forEach { date ->
            assertTrue(EventValidator.errors(valid().copy(date = date, start = LocalTime.of(2, 30)), berlin).any { it.contains("перевод") })
        }
    }
    @Test fun customDurationValidation() {
        assertTrue(EventValidator.errors(valid().copy(durationMinutes = 0), zone).isNotEmpty())
        assertTrue(EventValidator.errors(valid().copy(durationMinutes = 25), zone).isEmpty())
    }
    @Test fun titleOnlyContainsSourceWords() {
        val source = "Встреча завтра в 18:00"
        assertEquals(source, parser.parse(source, now).title)
    }
    @Test fun invalidEndRequiresManualTime() {
        val draft = parser.parse("Встреча сегодня с 14:00 до 29:99", now)
        assertTrue(EventValidator.errors(draft, zone).isNotEmpty())
    }
    @Test fun multipleDatesRequireManualDate() {
        val draft = parser.parse("Встреча 05.12.2026 или 06.12.2026 в 14:00", now)
        assertNull(draft.date)
    }
}
