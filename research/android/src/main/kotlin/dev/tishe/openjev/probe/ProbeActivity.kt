package dev.tishe.openjev.probe

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dev.tishe.openjev.OpenJevNli
import java.io.File
import java.util.concurrent.Executors

class ProbeActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val status = TextView(this).apply {
            text = "Локальная проверка OpenJev NLI. Модель и tokenizer.json должны находиться в filesDir."
            setPadding(24, 24, 24, 24)
        }
        val run = Button(this).apply { text = "Проверить JNI и логиты" }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(status)
            addView(run)
        }
        setContentView(layout)
        run.setOnClickListener {
            run.isEnabled = false
            status.text = "Загрузка FP32-модели и CPU-инференс…"
            worker.execute {
                val report = try {
                    val model = File(filesDir, "openjev-nli-fp32.tflite")
                    val tokenizer = File(filesDir, "tokenizer.json")
                    check(model.isFile && tokenizer.isFile) { "Нет модели или tokenizer.json в $filesDir" }
                    val start = System.nanoTime()
                    OpenJevNli(model.path, tokenizer.path).use { engine ->
                        val logits = engine.classify(
                            "Сегодня 2 декабря 2026 года. Europe/Moscow. Собеседование завтра в 6.",
                            "The answer to \"Какой тип записи запрошен?\" is event: Встреча или событие с участием пользователя.",
                        )
                        val actual = floatArrayOf(logits.contradiction, logits.entailment, logits.neutral)
                        val expected = floatArrayOf(3.2012756f, 0.680663f, -2.66617f)
                        val passed = actual.indices.all { i ->
                            kotlin.math.abs(actual[i] - expected[i]) <= 1e-4f + 1e-4f * kotlin.math.abs(expected[i])
                        }
                        val seconds = (System.nanoTime() - start) / 1e9
                        "${if (passed) "PASS" else "FAIL"}\n$logits\nЗагрузка + forward: ${seconds} с"
                    }
                } catch (failure: Throwable) {
                    "FAIL: ${failure.javaClass.simpleName}: ${failure.message}"
                }
                runOnUiThread {
                    status.text = report
                    run.isEnabled = true
                }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
