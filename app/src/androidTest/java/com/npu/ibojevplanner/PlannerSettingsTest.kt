package com.npu.ibojevplanner

import android.speech.SpeechRecognizer
import androidx.test.platform.app.InstrumentationRegistry
import com.npu.ibojevplanner.domain.PlannerPreferences
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class PlannerSettingsTest {
    @Test fun defaultCalendarPersistsAndCanBeCleared() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = PlannerSettings(context)
        val original = store.defaultCalendarId()
        try {
            store.setDefaultCalendar(123L)
            assertEquals(123L, PlannerSettings(context).defaultCalendarId())
            store.clearDefaultCalendar()
            assertEquals(null, PlannerSettings(context).defaultCalendarId())
        } finally {
            if (original != null) store.setDefaultCalendar(original) else store.clearDefaultCalendar()
        }
    }

    @Test fun preferencesPersistAcrossStoreInstances() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = PlannerSettings(context)
        val original = store.read()
        try {
            val changed = PlannerPreferences(LocalTime.of(8, 30), LocalTime.of(13, 45), LocalTime.of(20, 15), 30)
            store.save(changed)
            assertEquals(changed, PlannerSettings(context).read())
        } finally { store.save(original) }
        android.util.Log.i("OpenJevIntegration", "on_device_speech_available=${SpeechRecognizer.isOnDeviceRecognitionAvailable(context)}")
    }
}
