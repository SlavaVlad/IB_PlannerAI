package com.npu.ibojevplanner

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ApprovedModelImportTest {
    @Test fun importApprovedFixtures() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val assets = ModelAssets(context)
        val started = android.os.SystemClock.elapsedRealtime()
        for (name in listOf("model", "tokenizer")) {
            val fixture = File(context.cacheDir, "import-fixtures/$name")
            check(fixture.isFile) { "Stage approved import fixtures before running this explicit test." }
            assertTrue(assets.import(Uri.fromFile(fixture)).contains("SHA-256 совпадает"))
        }
        assets.verify()
        android.util.Log.i("OpenJevIntegration", "approved_import_and_verify_ms=${android.os.SystemClock.elapsedRealtime() - started}")
    }
}
