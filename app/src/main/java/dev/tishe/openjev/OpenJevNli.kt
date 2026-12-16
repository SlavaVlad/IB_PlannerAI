package dev.tishe.openjev

import java.io.Closeable

internal object NativeNli {
    init {
        System.loadLibrary("openjev_nli_jni")
    }

    external fun create(modelPath: ByteArray, tokenizerPath: ByteArray): Long
    external fun classify(handle: Long, premise: ByteArray, hypothesis: ByteArray): FloatArray
    external fun close(handle: Long)
}

class OpenJevNli(modelPath: String, tokenizerPath: String) : Closeable {
    private var handle = NativeNli.create(
        modelPath.toByteArray(Charsets.UTF_8),
        tokenizerPath.toByteArray(Charsets.UTF_8),
    ).also { check(it != 0L) { "Failed to create OpenJev engine" } }

    /** Blocking CPU inference; call on a background dispatcher, not the main thread. */
    @Synchronized
    fun classify(premise: String, hypothesis: String): NliLogits {
        check(handle != 0L) { "OpenJev engine is closed" }
        val values = NativeNli.classify(
            handle,
            premise.toByteArray(Charsets.UTF_8),
            hypothesis.toByteArray(Charsets.UTF_8),
        )
        check(values.size == 3 && values.all { it.isFinite() })
        return NliLogits(values[0], values[1], values[2])
    }

    @Synchronized
    override fun close() {
        if (handle != 0L) {
            NativeNli.close(handle)
            handle = 0L
        }
    }
}

data class NliLogits(val contradiction: Float, val entailment: Float, val neutral: Float)
