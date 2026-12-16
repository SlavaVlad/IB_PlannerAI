package com.npu.ibojevplanner

import android.content.Context
import android.system.Os
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class ModelDownloader(private val context: Context) {
    suspend fun download(progress: suspend (Long, Long) -> Unit) {
        val directory = File(context.filesDir, "openjev")
        check(directory.isDirectory || directory.mkdirs())
        val total = ModelAssets.specs.sumOf { it.size }
        var completed = 0L
        for (spec in ModelAssets.specs) {
            currentCoroutineContext().ensureActive()
            val target = File(directory, spec.name)
            if (target.length() == spec.size && hash(target) == spec.sha) {
                completed += spec.size
                progress(completed, total)
                continue
            }
            check(directory.usableSpace > spec.size + 64L * 1024 * 1024) { context.getString(R.string.download_space) }
            synchronized(ModelAssets.lock) { check(!ModelAssets.active) }
            val stage = File.createTempFile("download-", ".part", directory)
            try {
                val connection = connect(URL("https://github.com/SlavaVlad/IB_PlannerAI/releases/download/model-v1/${spec.name}"))
                try {
                    check(connection.responseCode == 200) { "HTTP ${connection.responseCode}" }
                    val digest = MessageDigest.getInstance("SHA-256")
                    var count = 0L
                    connection.inputStream.use { input ->
                        stage.outputStream().use { output ->
                            val buffer = ByteArray(256 * 1024)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                val size = input.read(buffer)
                                if (size < 0) break
                                count += size
                                check(count <= spec.size) { context.getString(R.string.download_invalid) }
                                output.write(buffer, 0, size)
                                digest.update(buffer, 0, size)
                                progress(completed + count, total)
                            }
                            output.fd.sync()
                        }
                    }
                    check(count == spec.size && digest.digest().hex() == spec.sha) { context.getString(R.string.download_invalid) }
                    currentCoroutineContext().ensureActive()
                    synchronized(ModelAssets.lock) {
                        check(!ModelAssets.active)
                        Os.rename(stage.absolutePath, target.absolutePath)
                    }
                } finally { connection.disconnect() }
            } finally { stage.delete() }
            completed += spec.size
        }
    }

    private suspend fun hash(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(256 * 1024)
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().hex()
    }

    private fun connect(initial: URL): HttpURLConnection {
        var url = initial
        repeat(8) {
            check(url.protocol == "https")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/octet-stream")
            }
            try {
                if (connection.responseCode !in listOf(301, 302, 303, 307, 308)) return connection
                val location = connection.getHeaderField("Location") ?: error("Missing redirect")
                url = URL(url, location)
            } catch (error: Exception) {
                connection.disconnect()
                throw error
            }
            connection.disconnect()
        }
        error("Too many redirects")
    }

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
}
