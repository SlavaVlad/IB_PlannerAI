package com.npu.ibojevplanner

import android.content.res.Configuration
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class UiResourcesTest {
    @Test fun primaryActionsHaveRussianAndEnglishTranslations() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fun translated(language: String, key: Int): String {
            val configuration = Configuration(context.resources.configuration)
            configuration.setLocale(Locale.forLanguageTag(language))
            return context.createConfigurationContext(configuration).getString(key)
        }
        assertEquals("Create", translated("en", R.string.ui_create))
        assertEquals("Создать", translated("ru", R.string.ui_create))
        assertEquals("Confirm", translated("en", R.string.ui_confirm))
        assertEquals("Подтвердить", translated("ru", R.string.ui_confirm))
        assertEquals("Settings", translated("en", R.string.ui_settings))
        assertEquals("Настройки", translated("ru", R.string.ui_settings))
    }
}
