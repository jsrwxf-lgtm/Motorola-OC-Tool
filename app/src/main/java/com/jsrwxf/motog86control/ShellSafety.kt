package com.jsrwxf.motog86control

internal object ShellSafety {
    private val packageName = Regex("[A-Za-z0-9_][A-Za-z0-9_.]*")

    fun isValidPackageName(value: String): Boolean = packageName.matches(value)

    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
