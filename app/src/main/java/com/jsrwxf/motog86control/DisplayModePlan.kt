package com.jsrwxf.motog86control

internal object DisplayModePlan {
    const val MIN_DIMENSION = 480
    const val MAX_DIMENSION = 4096
    const val MIN_DENSITY = 120
    const val MAX_DENSITY = 800

    fun isValid(width: Int, height: Int, density: Int): Boolean =
        width in MIN_DIMENSION..MAX_DIMENSION &&
            height in MIN_DIMENSION..MAX_DIMENSION &&
            density in MIN_DENSITY..MAX_DENSITY

    fun applyScript(width: Int, height: Int, density: Int): String {
        require(isValid(width, height, density))

        return """
            if ! wm size ${width}x$height; then
              echo '[ERROR] No se pudo establecer el tamaño; se quitan los overrides.'
              wm size reset
              wm density reset
              exit 1
            fi
            if ! wm density $density; then
              echo '[ERROR] No se pudo establecer la densidad; se quitan los overrides.'
              wm size reset
              wm density reset
              exit 1
            fi
            result=${'$'}(wm size; wm density)
            printf '%s\n' "${'$'}result"
            case "${'$'}result" in
              *"Override size: ${width}x$height"*"Override density: $density"*)
                echo '[OK] Resolución aplicada y verificada.'
                ;;
              *)
                echo '[ERROR] La lectura no coincide; se quitan ambos overrides.'
                wm size reset
                wm density reset
                exit 1
                ;;
            esac
        """.trimIndent()
    }

    fun restoreScript(): String =
        """
            wm size reset || exit 1
            wm density reset || exit 1
            result=${'$'}(wm size; wm density)
            printf '%s\n' "${'$'}result"
            case "${'$'}result" in
              *"Override size:"*|*"Override density:"*)
                echo '[ERROR] Aún hay overrides activos.'
                exit 1
                ;;
              *)
                echo '[OK] Resolución nativa restaurada.'
                ;;
            esac
        """.trimIndent()
}
