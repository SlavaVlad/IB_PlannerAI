package com.npu.ibojevplanner.domain

import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime

class NliPlannerAnalyzerTest {
    private val now = ZonedDateTime.parse("2026-12-02T12:00:00+03:00")
    private val yes = NliScores(0f, 3f, -1f)
    private val no = NliScores(3f, 0f, -1f)

    @Test fun usesFiveRealClassifierDecisionsAndPreservesExplicitDuration() {
        val answers = ArrayDeque(listOf(yes, no, yes, no, no))
        var calls = 0
        val analyzer = NliPlannerAnalyzer(NliClassifier { _, _ -> calls++; answers.removeFirstOrNull() ?: no }, RuleBasedParser())
        val result = analyzer.analyze("Встреча завтра в 14:00 на 30 минут", now)
        assertEquals(5, calls)
        assertEquals(EntryKind.EVENT, result.kind)
        assertEquals(30, result.durationMinutes)
        assertEquals(now.toLocalDate().plusDays(1), result.date)
    }

    @Test fun tiedTypeDefaultsToEventWithWarning() {
        val analyzer = NliPlannerAnalyzer(NliClassifier { _, _ -> yes }, RuleBasedParser())
        val result = analyzer.analyze("Встреча завтра", now)
        assertEquals(EntryKind.EVENT, result.kind)
        assertTrue(result.notices.any { it.contains("Тип предвыбран") })
    }

    @Test fun weakSupportStillSelectsTaskByRelativeMarginWithoutTaskConsent() {
        val answers = ArrayDeque(listOf(NliScores(5f, 0f, 6f), NliScores(2f, 0f, 1f), no, no, no))
        val analyzer = NliPlannerAnalyzer(NliClassifier { _, _ -> answers.removeFirstOrNull() ?: no }, RuleBasedParser())
        val result = analyzer.analyze("Нужно купить молоко завтра", now)
        assertEquals(EntryKind.TASK, result.kind)
        assertTrue(result.notices.any { it.contains("Тип предвыбран") })
    }

    @Test fun conflictingSupportedTypesUseRelativeMarginNotRawEntailment() {
        val answers = ArrayDeque(listOf(NliScores(9f, 10f, 8f), NliScores(0f, 3f, 1f), no, no, no))
        val analyzer = NliPlannerAnalyzer(NliClassifier { _, _ -> answers.removeFirstOrNull() ?: no }, RuleBasedParser())
        assertEquals(EntryKind.TASK, analyzer.analyze("Запрос завтра", now).kind)
    }

    @Test fun neutralTieAlsoSelectsEvent() {
        val analyzer = NliPlannerAnalyzer(NliClassifier { _, _ -> NliScores(0f, 0f, 3f) }, RuleBasedParser())
        assertEquals(EntryKind.EVENT, analyzer.analyze("Просто текст", now).kind)
    }

    @Test fun modelFailureIsNotReplacedByRules() {
        val analyzer = NliPlannerAnalyzer(NliClassifier { _, _ -> error("missing model") }, RuleBasedParser())
        assertThrows(IllegalStateException::class.java) { analyzer.analyze("Встреча завтра в 14:00", now) }
    }

    @Test fun missingTimeUsesConfiguredCandidatesAndModelRanking() {
        val settings = PlannerPreferences(java.time.LocalTime.of(9, 0), java.time.LocalTime.of(14, 30), java.time.LocalTime.of(20, 0), 30)
        val answers = ArrayDeque(listOf(yes, no, no, no, no, no, yes, no))
        var calls = 0
        val analyzer = NliPlannerAnalyzer(NliClassifier { _, _ -> calls++; answers.removeFirst() }, RuleBasedParser(), { settings })
        val result = analyzer.analyze("Встреча завтра", now)
        assertEquals(8, calls)
        assertEquals(settings.midday, result.start)
        assertEquals(settings.times, result.suggestedTimes)
        assertEquals(30, result.durationMinutes)
    }

    @Test fun invalidExplicitTimeDoesNotBecomeSuggestedTime() {
        var calls = 0
        val analyzer = NliPlannerAnalyzer(NliClassifier { _, _ -> calls++; no }, RuleBasedParser())
        val result = analyzer.analyze("Встреча завтра в 25:00", now)
        assertEquals(5, calls)
        assertNull(result.start)
        assertTrue(result.suggestedTimes.isEmpty())
    }

    @Test fun inferredAllDayDoesNotOverwriteExplicitStart() {
        val answers = ArrayDeque(listOf(yes, no, no, no, yes))
        val analyzer = NliPlannerAnalyzer(NliClassifier { _, _ -> answers.removeFirstOrNull() ?: no }, RuleBasedParser())
        assertFalse(analyzer.analyze("Встреча завтра в 14:00", now).allDay)
    }
}
