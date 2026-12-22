package com.jsrwxf.motog86control

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShellSafetyTest {
    @Test
    fun acceptsPackageNamesAndRejectsShellSyntax() {
        assertTrue(ShellSafety.isValidPackageName("com.example.game_2"))
        assertFalse(ShellSafety.isValidPackageName(""))
        assertFalse(ShellSafety.isValidPackageName("com.example;id"))
        assertFalse(ShellSafety.isValidPackageName("$(id)"))
    }

    @Test
    fun quotesShellValuesWithoutExecutingEmbeddedQuotes() {
        assertEquals("'simple value'", ShellSafety.quote("simple value"))
        assertEquals("'a'\\'';id;'\\'''", ShellSafety.quote("a';id;'"))
    }
}
