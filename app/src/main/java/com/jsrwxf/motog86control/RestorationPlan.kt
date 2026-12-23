package com.jsrwxf.motog86control

internal object RestorationPlan {
    private val managedSettings = listOf(
        "system" to "peak_refresh_rate",
        "system" to "min_refresh_rate",
        "global" to "thermal_limit_refresh_rate",
        "global" to "low_power",
        "global" to "low_power_sticky",
        "global" to "low_power_trigger_level",
        "global" to "low_power_sticky_auto_disable_enabled",
        "global" to "automatic_power_save_mode",
        "global" to "adaptive_battery_management_enabled",
        "global" to "app_auto_restriction_enabled",
        "global" to "forced_app_standby_enabled",
        "global" to "forced_app_standby_for_small_battery_enabled",
        "global" to "power_saving_constants",
        "global" to "settings_enable_monitor_phantom_procs",
        "global" to "disable_window_blurs",
        "global" to "accessibility_reduce_transparency",
        "global" to "network_scoring_ui_enabled",
        "global" to "perfetto_active",
        "global" to "binder_calls_stats",
        "global" to "looper_stats",
        "global" to "app_standby_enabled",
        "global" to "cached_apps_freezer",
        "global" to "wifi_scan_always_enabled",
        "global" to "ble_scan_always_enabled",
        "global" to "wifi_sleep_policy",
        "global" to "mobile_data_always_on",
        "global" to "debug.hwui.renderer",
        "secure" to "long_press_timeout",
        "secure" to "multi_press_timeout",
        "secure" to "tap_duration_threshold",
        "secure" to "touch_blocking_period"
    )

    private val managedDeviceConfig = listOf(
        "activity_manager" to "max_phantom_processes",
        "activity_manager" to "bg_current_drain_monitor_enabled"
    )

    private val managedRuntimeProperties = listOf(
        "debug.hwui.renderer",
        "debug.renderengine.backend",
        "debug.hwui.use_vulkan",
        "debug.egl.profiler",
        "debug.hwui.profile",
        "debug.hwui.disable_vsync",
        "debug.cpurend.vsync",
        "debug.egl.swapinterval",
        "debug.sf.latch_unsignaled",
        "debug.sf.auto_latch_unsignaled",
        "debug.sf.disable_backpressure",
        "debug.sf.enable_gl_backpressure"
    )

    fun commands(clearAngle: Boolean): List<String> = buildList {
        addAll(
            managedSettings
                .map { (namespace, key) -> "settings delete $namespace $key" }
        )
        addAll(managedDeviceConfig.map { (namespace, key) -> "device_config delete $namespace $key" })
        addAll(managedRuntimeProperties.map { "setprop $it ''" })
        add("setprop persist.traced.enable 1")
        add("wm size reset")
        add("wm density reset")
        if (clearAngle) {
            add("settings delete global angle_gl_driver_selection_pkgs")
            add("settings delete global angle_gl_driver_selection_values")
        }
    }
}
