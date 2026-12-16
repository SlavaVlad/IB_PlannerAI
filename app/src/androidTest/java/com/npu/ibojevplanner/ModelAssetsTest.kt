package com.npu.ibojevplanner

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ModelAssetsTest {
    @Test fun invalidImportPreservesInstalledAssets() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.filesDir, "openjev")
        val model = File(directory, "model-int8-512.tflite")
        val tokenizer = File(directory, "tokenizer.json")
        val before = listOf(model.length(), model.lastModified(), tokenizer.length(), tokenizer.lastModified())
        val invalid = File(context.cacheDir, "invalid-model-test").apply { writeText("not a model") }
        try {
            assertThrows(IllegalStateException::class.java) { ModelAssets(context).import(Uri.fromFile(invalid)) }
            assertEquals(before, listOf(model.length(), model.lastModified(), tokenizer.length(), tokenizer.lastModified()))
            assertTrue(directory.listFiles().orEmpty().none { it.name.endsWith(".part") })
        } finally { invalid.delete() }
    }
}
