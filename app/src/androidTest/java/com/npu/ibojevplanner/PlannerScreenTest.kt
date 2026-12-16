package com.npu.ibojevplanner

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.npu.ibojevplanner.domain.*
import com.npu.ibojevplanner.ui.PlannerScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class PlannerScreenTest {
    @get:Rule val compose = createComposeRule()
    private fun model() = PlannerViewModel(PlannerAnalyzer { _, _ -> EventDraft() })
    private fun draft() = EventDraft(title = "Тест", kind = EntryKind.EVENT,
        date = LocalDate.of(2026, 12, 17), start = LocalTime.of(14, 0))

    @Test fun emptyRequestCannotBeCreated() {
        val model = model()
        compose.setContent { MaterialTheme { PlannerScreen(model, {}, {}) } }
        compose.onNodeWithText("Создать").assertIsNotEnabled()
        compose.onNodeWithText("Что запланировать?").performTextInput("Встреча завтра в 14:00")
        compose.onNodeWithText("Создать").assertIsEnabled()
        compose.onNodeWithText("OpenJev", substring = true).assertDoesNotExist()
    }

    @Test fun draftRequiresConfirmationAndCancelDoesNotSave() {
        var saves = 0
        val model = model().apply { update(draft()) }
        compose.setContent { MaterialTheme { PlannerScreen(model, {}, { saves++ }) } }
        assertEquals(0, saves)
        compose.onNodeWithText("Отмена").performClick()
        assertEquals(0, saves)
        compose.runOnIdle { model.update(draft()) }
        compose.onNodeWithText("Подтвердить").performClick()
        assertEquals(1, saves)
    }

    @Test fun calendarMustBeSelectedBeforeConfirmation() {
        val model = model().apply { update(draft()) }
        compose.setContent { MaterialTheme { PlannerScreen(model, {}, {}, onChooseCalendar = {}) } }
        compose.onNodeWithText("Подтвердить").assertIsNotEnabled()
        compose.onNodeWithText("Выбрать календарь").assertExists()
    }

    @Test fun missingTimeOffersThreeSelectableOptions() {
        val times = listOf(LocalTime.of(10, 0), LocalTime.of(15, 0), LocalTime.of(19, 0))
        val model = model().apply { update(draft().copy(start = times[0], suggestedTimes = times)) }
        compose.setContent { MaterialTheme { PlannerScreen(model, {}, {}) } }
        compose.onNodeWithText("15:00").performClick()
        compose.runOnIdle { assertEquals(times[1], model.draft?.start) }
    }

    @Test fun microphonePressAndReleaseHaveSeparateCallbacks() {
        var starts = 0
        var releases = 0
        val model = model()
        compose.setContent { MaterialTheme { PlannerScreen(model, { starts++ }, {}, onVoiceRelease = { releases++ }) } }
        compose.onNodeWithContentDescription("Удерживайте, чтобы говорить").performTouchInput { down(center); advanceEventTime(500); up() }
        compose.runOnIdle {
            assertEquals(1, starts)
            assertEquals(1, releases)
        }
    }

    @Test fun taskCanBeConfirmedWithoutExtraConsentOrTypeQuestion() {
        var saves = 0
        val model = model().apply { update(draft().copy(kind = EntryKind.TASK)) }
        compose.setContent { MaterialTheme { PlannerScreen(model, {}, { saves++ }) } }
        compose.onNodeWithText("Создать событие вместо задачи").assertDoesNotExist()
        compose.onNodeWithText("Подтвердить").assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(1, saves) }
    }

    @Test fun calendarSetupBlocksTextAndVoiceBeforeAnalysis() {
        var calls = 0
        val model = model().apply { request = "Встреча завтра" }
        compose.setContent { MaterialTheme { PlannerScreen(model, { calls++ }, {}, calendarReady = false, onCreate = { calls++ }) } }
        compose.onNodeWithText("Создать").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Удерживайте, чтобы говорить").performTouchInput { down(center); up() }
        compose.runOnIdle { assertEquals(0, calls) }
    }

    @Test fun missingDetailsBlockConfirmation() {
        val model = model().apply { update(EventDraft()) }
        compose.setContent { MaterialTheme { PlannerScreen(model, {}, {}) } }
        compose.onNodeWithText("Подтвердить").performScrollTo().assertIsNotEnabled()
    }
}
