package com.jsrwxf.motog86control

internal object ShellSafety {
    private val packageName = Regex("[A-Za-z0-9_][A-Za-z0-9_.]*")

    fun isValidPackageName(value: String): Boolean = packageName.matches(value)

    fun quote(value: String): String = "'" + value.replace("'", "'\\''") + "'"

    fun bestEffortScript(commands: List<String>): String = buildString {
        appendLine("failed=0")
        commands.forEach { command ->
            appendLine("echo ${quote("> $command")}")
            appendLine("$command 2>&1")
            appendLine("rc=${'$'}?")
            appendLine("echo \"[exit:${'$'}rc]\"")
            appendLine("[ \"${'$'}rc\" -eq 0 ] || failed=1")
        }
        appendLine("if [ \"${'$'}failed\" -eq 0 ]; then echo 'Todos los comandos terminaron correctamente.'; else echo 'Uno o más comandos fallaron; revisa cada código y restaura manualmente si es necesario.'; fi")
        append("exit ${'$'}failed")
    }
}
