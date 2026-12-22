package com.jsrwxf.motog86control

internal object DisplayModePlan {
    fun apply1080Script(): String =
        """
            wm size 1080x2400 || exit 1
            if ! wm density 400; then
              echo '[ERROR] No se pudo establecer la densidad; se quitan los overrides.'
              wm size reset
              wm density reset
              exit 1
            fi
            result=${'$'}(wm size; wm density)
            printf '%s\n' "${'$'}result"
            case "${'$'}result" in
              *"Override size: 1080x2400"*"Override density: 400"*)
                echo '[OK] Modo 1080p aplicado y verificado.'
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
