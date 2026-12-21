package com.sefameert.darkexcept.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ShellQuoteTest {

    @Test
    fun `plain values are wrapped in single quotes`() {
        assertEquals("'com.a,com.b'", ShellQuote.quote("com.a,com.b"))
    }

    @Test
    fun `single quotes are escaped`() {
        assertEquals("'a'\\''b'", ShellQuote.quote("a'b"))
    }

    @Test
    fun `empty value stays a valid empty argument`() {
        assertEquals("''", ShellQuote.quote(""))
    }
}
