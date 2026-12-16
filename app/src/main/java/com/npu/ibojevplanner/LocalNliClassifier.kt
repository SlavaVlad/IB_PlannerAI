package com.npu.ibojevplanner

import android.content.Context
import com.npu.ibojevplanner.domain.NliClassifier
import com.npu.ibojevplanner.domain.NliScores
import dev.tishe.openjev.OpenJevNli
import java.io.File

class LocalNliClassifier(context: Context) : NliClassifier {
    private val directory = File(context.filesDir, "openjev")
    private val assets = ModelAssets(context.applicationContext)
    private var engine: OpenJevNli? = null

    override fun classify(premise: String, hypothesis: String): NliScores = synchronized(ModelAssets.lock) {
        val active = engine ?: run {
            assets.verify()
            val model = File(directory, "model-int8-512.tflite")
            val tokenizer = File(directory, "tokenizer.json")
            check(model.isFile && tokenizer.isFile) {
                "Модель OpenJev INT8 не установлена. Нужны model-int8-512.tflite и tokenizer.json в files/openjev."
            }
            OpenJevNli(model.absolutePath, tokenizer.absolutePath).also {
                engine = it
                ModelAssets.active = true
            }
        }
        try {
            val logits = active.classify(premise, hypothesis)
            check(listOf(logits.contradiction, logits.entailment, logits.neutral).all { it.isFinite() }) { "Модель вернула некорректные NLI-оценки." }
            NliScores(logits.contradiction, logits.entailment, logits.neutral)
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException("NLI не обработал запрос: проверьте длину (не более 512 токенов вместе с гипотезой). Текст не обрезается.", error)
        }
    }
}
