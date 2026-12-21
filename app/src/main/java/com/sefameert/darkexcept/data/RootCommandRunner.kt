package com.sefameert.darkexcept.data

import java.util.concurrent.TimeUnit

/**
 * Runs commands through `su -c`. Output is drained on a separate thread so that a command
 * with large output (for example `settings list`) cannot block on a full pipe.
 */
class RootCommandRunner(
    private val timeoutSeconds: Long = 30,
) : CommandRunner {
    override fun run(command: String): ShellResult {
        return try {
            val process = ProcessBuilder("su", "-c", command)
                .redirectErrorStream(true)
                .start()

            process.outputStream.close()

            val output = StringBuilder()
            val reader = Thread {
                runCatching {
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            synchronized(output) { output.appendLine(line) }
                        }
                    }
                }
            }
            reader.isDaemon = true
            reader.start()

            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                reader.join(1_000)
                return ShellResult(-1, synchronized(output) { output.toString() })
            }

            reader.join(1_000)
            ShellResult(process.exitValue(), synchronized(output) { output.toString() })
        } catch (t: Throwable) {
            ShellResult(-1, t.message.orEmpty())
        }
    }
}
