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

    @Test
    fun bestEffortScriptRunsEveryCommandAndReturnsFailureIfAnyCommandFails() {
        val script = ShellSafety.bestEffortScript(listOf("false", "echo after-failure"))

        assertTrue(script.contains("false 2>&1"))
        assertTrue(script.contains("echo after-failure 2>&1"))
        assertTrue(script.contains("[ \"${'$'}rc\" -eq 0 ] || failed=1"))
        assertTrue(script.endsWith("exit ${'$'}failed"))
        assertFalse(script.endsWith("exit 0"))
    }
}
