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

    @Test
    fun restorationPlanCoversPersistentBoostSettingsAndLeavesArtUntouched() {
        val commands = RestorationPlan.commands(clearAngle = false)
        val settings = commands.filter { it.startsWith("settings delete") }.toSet()
        val expectedSettings = setOf(
            "settings delete system peak_refresh_rate",
            "settings delete system min_refresh_rate",
            "settings delete global thermal_limit_refresh_rate",
            "settings delete global low_power",
            "settings delete global low_power_sticky",
            "settings delete global low_power_trigger_level",
            "settings delete global low_power_sticky_auto_disable_enabled",
            "settings delete global automatic_power_save_mode",
            "settings delete global adaptive_battery_management_enabled",
            "settings delete global app_auto_restriction_enabled",
            "settings delete global forced_app_standby_enabled",
            "settings delete global forced_app_standby_for_small_battery_enabled",
            "settings delete global power_saving_constants",
            "settings delete global settings_enable_monitor_phantom_procs",
            "settings delete global disable_window_blurs",
            "settings delete global accessibility_reduce_transparency",
            "settings delete global network_scoring_ui_enabled",
            "settings delete global perfetto_active",
            "settings delete global binder_calls_stats",
            "settings delete global looper_stats",
            "settings delete global app_standby_enabled",
            "settings delete global cached_apps_freezer",
            "settings delete global wifi_scan_always_enabled",
            "settings delete global ble_scan_always_enabled",
            "settings delete global wifi_sleep_policy",
            "settings delete global mobile_data_always_on",
            "settings delete global debug.hwui.renderer",
            "settings delete secure long_press_timeout",
            "settings delete secure multi_press_timeout",
            "settings delete secure tap_duration_threshold",
            "settings delete secure touch_blocking_period"
        )

        assertEquals(expectedSettings, settings)
        assertEquals(
            setOf(
                "device_config delete activity_manager max_phantom_processes",
                "device_config delete activity_manager bg_current_drain_monitor_enabled"
            ),
            commands.filter { it.startsWith("device_config delete") }.toSet()
        )
        assertTrue(commands.contains("setprop persist.traced.enable 1"))
        assertTrue(commands.contains("wm size reset"))
        assertTrue(commands.contains("wm density reset"))
        assertFalse(commands.any { it.contains("cmd package compile") })
        assertFalse(commands.any { it.contains("cmd game") })
    }

    @Test
    fun restorationPlanOnlyClearsAngleWhenRequested() {
        val commands = RestorationPlan.commands(clearAngle = true)

        assertTrue(commands.contains("settings delete global angle_gl_driver_selection_pkgs"))
        assertTrue(commands.contains("settings delete global angle_gl_driver_selection_values"))
    }

    @Test
    fun displayModeScriptVerifiesSizeAndDensityAndResetsPartialChanges() {
        val script = DisplayModePlan.apply1080Script()

        assertTrue(script.contains("wm size 1080x2400"))
        assertTrue(script.contains("wm density 400"))
        assertTrue(script.contains("Override size: 1080x2400"))
        assertTrue(script.contains("Override density: 400"))
        assertTrue(script.contains("wm size reset"))
        assertTrue(script.contains("wm density reset"))
        assertTrue(script.contains("exit 1"))
    }
}
