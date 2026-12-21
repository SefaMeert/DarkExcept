package com.sefameert.darkexcept.logic

/**
 * Validates Android package names before they are embedded in a root shell command.
 *
 * The rule is deliberately strict: a package name must contain at least two dot-separated
 * segments and every segment must start with a letter. This rejects any shell
 * metacharacter, whitespace or quote.
 */
object PackageNames {
    private const val MAX_LENGTH = 255
    private const val SEGMENT = "[A-Za-z][A-Za-z0-9_]*"
    private val PACKAGE = Regex("^$SEGMENT(\\.$SEGMENT)+$")

    fun isValid(value: String): Boolean =
        value.length <= MAX_LENGTH && PACKAGE.matches(value)
}
