package com.sefameert.darkexcept.privilege

import com.sefameert.darkexcept.data.CommandRunner
import com.sefameert.darkexcept.data.SettingsKeys
import com.sefameert.darkexcept.data.ShellResult

/**
 * Adapts the narrow Shizuku settings service to the existing [CommandRunner] contract, so
 * [com.sefameert.darkexcept.data.ForceInvertRepository] stays unchanged.
 *
 * Only the commands the repository actually issues are accepted. There is no generic
 * command execution and no fallback to root.
 */
class ShizukuSettingsRunner(
    private val service: SettingsService,
) : CommandRunner {

    override fun run(command: String): ShellResult {
        return try {
            when {
                command == "id" -> {
                    val uid = service.getUid()
                    ShellResult(0, "uid=$uid(${if (uid == 0) "root" else "shell"}) gid=$uid")
                }

                command.startsWith("settings get ") -> {
                    val (namespace, key) = parseGet(command)
                        ?: return unsupported(command)
                    val value = service.getSetting(namespace, key)
                    ShellResult(0, value ?: "null")
                }

                command.startsWith("settings put ") -> {
                    val write = parsePut(command)
                        ?: return unsupported(command)
                    val success = service.putSetting(write.namespace, write.key, write.value)
                    ShellResult(if (success) 0 else 1, if (success) "" else "write failed")
                }

                command.startsWith("settings list ") -> {
                    val namespace = command.removePrefix("settings list ").trim()
                    val keys = when (namespace) {
                        "secure" -> SettingsKeys.secure
                        "system" -> SettingsKeys.system
                        else -> return unsupported(command)
                    }
                    val lines = keys.mapNotNull { key ->
                        val value = service.getSetting(namespace, key)
                        if (value == null || value == "null") null else "$key=$value"
                    }
                    ShellResult(0, lines.joinToString("\n"))
                }

                else -> unsupported(command)
            }
        } catch (t: Throwable) {
            ShellResult(1, t.message ?: t.javaClass.simpleName)
        }
    }

    private fun parseGet(command: String): Pair<String, String>? {
        val parts = command.removePrefix("settings get ").split(' ', limit = 2)
        if (parts.size != 2) return null
        return parts[0] to parts[1]
    }

    private fun parsePut(command: String): PutCommand? {
        val parts = command.removePrefix("settings put ").split(' ', limit = 3)
        if (parts.size != 3) return null
        return PutCommand(parts[0], parts[1], unquote(parts[2]))
    }

    private fun unquote(value: String): String {
        if (value.length >= 2 && value.startsWith("'") && value.endsWith("'")) {
            return value.substring(1, value.length - 1).replace("'\\''", "'")
        }
        return value
    }

    private fun unsupported(command: String): ShellResult =
        ShellResult(1, "unsupported command: $command")

    private data class PutCommand(
        val namespace: String,
        val key: String,
        val value: String,
    )
}
