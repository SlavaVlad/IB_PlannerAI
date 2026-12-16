package com.npu.ibojevplanner

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class HoldToTalk(context: Context, private val model: PlannerViewModel) : RecognitionListener {
    private val context = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var held = false
    private var released = false
    private var finalText: String? = null

    fun start() {
        if (model.busy || model.speechPending || model.importing || model.saving || model.draft != null) return
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            model.message = "Распознавание речи недоступно."
            return
        }
        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            model.message = "Локальное распознавание речи недоступно. Проверьте офлайн-пакет русского языка в настройках распознавания речи."
            return
        }
        recognizer?.destroy()
        held = true
        released = false
        finalText = null
        model.message = null
        model.speechPending = true
        try {
            recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                .also { it.setRecognitionListener(this) }
            recognizer?.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            })
        } catch (_: Exception) {
            cancel()
            model.message = "Не удалось включить микрофон."
        }
    }

    fun release() {
        if (!held) return
        held = false
        released = true
        if (finalText != null) submit() else recognizer?.stopListening()
    }

    private fun submit() {
        val text = finalText
        released = false
        model.speechPending = false
        if (!text.isNullOrBlank()) {
            model.request = text
            model.analyze()
        } else model.message = "Речь не распознана. Попробуйте ещё раз."
    }

    fun cancel() {
        held = false
        released = false
        finalText = null
        recognizer?.cancel()
        recognizer?.destroy()
        recognizer = null
        model.speechPending = false
    }

    override fun onResults(results: Bundle?) {
        if (!held && !released) return
        finalText = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
        if (released) submit()
    }
    override fun onError(error: Int) {
        if (!held && !released) return
        held = false
        released = false
        model.speechPending = false
        model.message = when (error) {
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Разрешите доступ к микрофону."
            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Речь не распознана. Попробуйте ещё раз."
            else -> "Не удалось распознать речь. Попробуйте ещё раз."
        }
    }
    override fun onPartialResults(results: Bundle?) {
        if (held || released) results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { model.request = it }
    }
    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onEvent(eventType: Int, params: Bundle?) {}
}
