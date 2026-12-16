package com.npu.ibojevplanner

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class ModelDownloadTest {
    @Test fun downloadFromPublishedReleaseAndVerify() = runBlocking {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val root = File(base.cacheDir, "download-test-${System.nanoTime()}")
        val context = object : ContextWrapper(base) {
            override fun getFilesDir(): File = root
        }
        var finished = 0L
        try {
            ModelDownloader(context).download { bytes, _ -> finished = bytes }
            ModelAssets(context).verify()
            assertEquals(ModelAssets.specs.sumOf { it.size }, finished)
            ModelDownloader(context).download { bytes, _ -> finished = bytes }
            assertFalse(File(root, "openjev").listFiles()!!.any { it.extension == "part" })
        } finally { root.deleteRecursively() }
    }
}
