package com.npu.ibojevplanner

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.npu.ibojevplanner.domain.NliPlannerAnalyzer
import com.npu.ibojevplanner.domain.RuleBasedParser
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class OpenJevIntegrationTest {
    @Test fun realInt8TextPipelineAndOverflow() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val classifier = LocalNliClassifier(context)
        val analyzer = NliPlannerAnalyzer(classifier, RuleBasedParser())
        val started = android.os.SystemClock.elapsedRealtime()
        val draft = analyzer.analyze("Запиши встречу с коллегами завтра с 14:00 до 15:00.", ZonedDateTime.parse("2026-12-02T12:00:00+03:00"))
        val elapsed = android.os.SystemClock.elapsedRealtime() - started
        assertEquals(java.time.LocalDate.of(2026, 12, 3), draft.date)
        assertEquals(java.time.LocalTime.of(14, 0), draft.start)
        assertEquals(java.time.LocalTime.of(15, 0), draft.end)
        assertTrue(draft.notices.any { it.contains("NLI") })
        android.util.Log.i("OpenJevIntegration", "five_text_calls_ms=$elapsed kind=${draft.kind}; calendar_not_written")
        val suggestionStarted = android.os.SystemClock.elapsedRealtime()
        val suggested = analyzer.analyze("Запиши встречу с коллегами завтра вечером.", ZonedDateTime.parse("2026-12-02T12:00:00+03:00"))
        assertEquals(listOf(java.time.LocalTime.of(10, 0), java.time.LocalTime.of(15, 0), java.time.LocalTime.of(19, 0)), suggested.suggestedTimes)
        assertTrue(suggested.start in suggested.suggestedTimes)
        android.util.Log.i("OpenJevIntegration", "eight_text_calls_ms=${android.os.SystemClock.elapsedRealtime() - suggestionStarted} selected=${suggested.start}; calendar_not_written")
        assertThrows(IllegalArgumentException::class.java) {
            classifier.classify("Очень длинный запрос. ".repeat(1000), "Пользователь просит встречу.")
        }
    }
}
