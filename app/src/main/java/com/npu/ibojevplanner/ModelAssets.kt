package com.npu.ibojevplanner

import android.content.Context
import android.net.Uri
import android.system.Os
import java.io.File
import java.security.MessageDigest

class ModelAssets(private val context: Context) {
    private val directory = File(context.filesDir, "openjev")
    fun isInstalled(): Boolean = specs.all { File(directory, it.name).length() == it.size }
    fun status(): String = if (isInstalled())
        "Файлы установлены; SHA-256 проверяется перед первым запуском." else "Выберите модель INT8 (735 МиБ) и tokenizer.json по очереди."

    fun import(uri: Uri): String = synchronized(lock) {
        check(!active) { "Модель уже загружена. Перезапустите приложение перед заменой файлов." }
        check(directory.isDirectory || directory.mkdirs()) { "Не удалось создать каталог модели." }
        val stage = File.createTempFile("import-", ".part", directory)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var size = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                stage.outputStream().use { output ->
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        size += count
                        check(size <= specs.maxOf { it.size }) { "Файл превышает размер поддерживаемой модели." }
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            } ?: error("Не удалось открыть выбранный файл.")
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            val spec = specs.singleOrNull { it.size == size && it.sha == hash }
                ?: error("Размер или SHA-256 не совпадает с проверенной моделью/tokenizer. Старые файлы сохранены.")
            Os.rename(stage.absolutePath, File(directory, spec.name).absolutePath)
            "Установлен ${spec.name}; SHA-256 совпадает. ${status()}"
        } finally { stage.delete() }
    }

    fun verify() {
        specs.forEach { spec ->
            val file = File(directory, spec.name)
            check(file.isFile && file.length() == spec.size) { "Установите ${spec.name} через «Импорт модели / tokenizer»." }
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(1024 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            check(digest.digest().joinToString("") { "%02x".format(it) } == spec.sha) { "Повреждён ${spec.name}. Импортируйте проверенный файл заново." }
        }
    }

    companion object {
        val lock = Any()
        var active = false
            internal set
        internal data class Spec(val name: String, val size: Long, val sha: String)
        internal val specs = listOf(
            Spec("model-int8-512.tflite", 770598048, "18c3f45607b4faa192aaf159d2a0a4c1e1d25a37404bb2960277d023804923cf"),
            Spec("tokenizer.json", 19989424, "d73c2c5f7aa0ed522c8d96ef3524739eb61e3c78e74839a2ce4a1c56ea340a20"),
        )
    }
}
