package com.sefameert.darkexcept.data

data class ShellResult(
    val exitCode: Int,
    val output: String,
) {
    val succeeded: Boolean get() = exitCode == 0
    val trimmedOutput: String get() = output.trim()
}

fun interface CommandRunner {
    fun run(command: String): ShellResult
}
