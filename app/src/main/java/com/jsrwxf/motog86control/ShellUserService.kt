package com.jsrwxf.motog86control

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

class ShellUserService : IShellService.Stub() {
    override fun destroy() {
        System.exit(0)
    }

    override fun execute(script: String): String {
        val process = ProcessBuilder("sh", "-c", "exec 2>&1\n$script").start()
        process.outputStream.close()
        val output = ByteArrayOutputStream()
        val readerThread = Thread {
            process.inputStream.use { input ->
                val buffer = ByteArray(8_192)
                var count: Int
                while (input.read(buffer).also { count = it } != -1) {
                    synchronized(output) {
                        if (output.size() < OUTPUT_LIMIT) {
                            output.write(buffer, 0, minOf(count, OUTPUT_LIMIT - output.size()))
                        }
                    }
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
        val completed = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        if (!completed) process.destroyForcibly()
        readerThread.join(2_000)
        val (text, truncated) = synchronized(output) {
            output.toString(Charsets.UTF_8.name()) to (output.size() >= OUTPUT_LIMIT)
        }
        val result = if (truncated) "$text\n[Salida truncada]" else text.ifBlank { "(sin salida)" }
        val exitCode = if (completed) process.exitValue() else 124
        return JSONObject()
            .put("exitCode", exitCode)
            .put(
                "output",
                if (completed) result else "$result\n[Tiempo de espera agotado tras $TIMEOUT_SECONDS segundos]"
            )
            .toString()
    }

    companion object {
        private const val OUTPUT_LIMIT = 180_000
        private const val TIMEOUT_SECONDS = 60L
    }
}
