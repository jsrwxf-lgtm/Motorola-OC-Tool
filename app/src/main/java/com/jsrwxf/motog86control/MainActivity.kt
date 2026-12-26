package com.jsrwxf.motog86control

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.text.InputType
import android.util.Log
import android.view.Gravity
import android.view.WindowInsets
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import rikka.shizuku.Shizuku
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var page: LinearLayout
    private lateinit var status: TextView
    private val worker = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var shellService: IShellService? = null
    private var shellServiceBinding = false
    private var shellServiceBound = false
    private val shellServiceCallbacks = mutableListOf<() -> Unit>()
    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        shellServiceBinding = false
        shellServiceBound = false
        shellServiceCallbacks.clear()
        refreshStatus()
    }
    private val shellServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(BuildConfig.APPLICATION_ID, ShellUserService::class.java.name))
            .daemon(false)
            .processNameSuffix("shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }
    private val shellServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
            shellService = IShellService.Stub.asInterface(binder)
            shellServiceBinding = false
            val callbacks = shellServiceCallbacks.toList()
            shellServiceCallbacks.clear()
            callbacks.forEach { it() }
        }

        override fun onServiceDisconnected(name: ComponentName) {
            shellService = null
            shellServiceBinding = false
        }
    }
    private var monitorText: TextView? = null
    private var monitoring = false
    private var pendingReportExport: String? = null
    private var pendingReportPath: String? = null

    private fun tema() = ThemeManager.colores(this)

    private val permissionListener = object : Shizuku.OnRequestPermissionResultListener {
        override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
            runOnUiThread {
                val message = if (requestCode == PERMISSION_REQUEST &&
                    grantResult == PackageManager.PERMISSION_GRANTED
                ) {
                    "Permiso concedido. Vuelve a tocar la acción que querías ejecutar."
                } else {
                    "Permiso Shizuku no concedido."
                }
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                refreshStatus()
            }
        }
    }

    private fun ensureShellService(onReady: () -> Unit) {
        if (shellService != null) {
            onReady()
            return
        }
        shellServiceCallbacks += onReady
        if (shellServiceBinding) return
        shellServiceBinding = true
        try {
            Shizuku.bindUserService(shellServiceArgs, shellServiceConnection)
            shellServiceBound = true
            handler.postDelayed({
                if (shellServiceBinding && shellService == null) {
                    shellServiceBinding = false
                    shellServiceCallbacks.clear()
                    showOutput("Tiempo de espera", "Shizuku no inició el servicio ADB shell. Verifica que siga activo e inténtalo de nuevo.", 124)
                }
            }, SERVICE_BIND_TIMEOUT_MILLIS)
        } catch (error: Exception) {
            shellServiceBinding = false
            shellServiceCallbacks.clear()
            showOutput("No se pudo iniciar el servicio shell", error.message ?: error.javaClass.simpleName, 1)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 35) {
            window.decorView.setOnApplyWindowInsetsListener { view, insets ->
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
        }
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListener(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        showHome()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        monitoring = false
        shellServiceCallbacks.clear()
        if (shellServiceBound) {
            try {
                Shizuku.unbindUserService(shellServiceArgs, shellServiceConnection, true)
            } catch (error: RuntimeException) {
                Log.w(TAG, "Unable to unbind Shizuku user service during activity shutdown", error)
            }
            shellServiceBound = false
        }
        worker.shutdownNow()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        showHome()
    }

    @Deprecated("Use the system document picker result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REPORT_EXPORT_REQUEST) return
        val report = pendingReportExport
        val localPath = pendingReportPath
        val uri = data?.data
        pendingReportExport = null
        pendingReportPath = null
        if (resultCode != RESULT_OK || uri == null || report == null) {
            showOutput("Reporte guardado localmente", "El reporte permanece en el almacenamiento privado de la app:\n${localPath ?: "(ruta no disponible)"}", 0)
            return
        }
        try {
            contentResolver.openOutputStream(uri)?.use { it.write(report.toByteArray(Charsets.UTF_8)) }
                ?: throw IllegalStateException("El proveedor de documentos no abrió el archivo.")
            showOutput("Reporte exportado", "El reporte se guardó en la ubicación que seleccionaste.", 0)
        } catch (error: Exception) {
            showOutput("No se pudo exportar el reporte", error.message ?: error.javaClass.simpleName, 1)
        }
    }

    private data class MenuAction(val title: String, val action: () -> Unit)
    private data class ShellResult(val exitCode: Int, val output: String)

    private fun showHome() {
        showPage(
            "Moto G86\nControl Center",
            listOf(
                MenuAction("1  ·  Full OC / Boost Extremo", ::showBoostWarning),
                MenuAction("2  ·  Menú de compilación ART", ::showArtMenu),
                MenuAction("3  ·  Resolución de pantalla", ::showDisplayMenu),
                MenuAction("4  ·  Game Mode nativo por juego (downscale / FPS / ANGLE)", ::askGamePackage),
                MenuAction("5  ·  Verificar estado real", { runRead("Verificación", verifyScript()) }),
                MenuAction("6  ·  Monitor térmico / battery en tiempo real", ::showThermalMonitor),
                MenuAction("7  ·  Restaurar configuraciones normales (sin ART)", ::factoryReset),
                MenuAction("8  ·  Escaneo ADB completo y reporte timestamped", ::scanDevice),
                MenuAction("9  ·  Gestión de juegos, caché y suspensión", ::showPackagesMenu),

                MenuAction("0  ·  Salir", { finish() })
            )
        )
    }

    private fun showPage(title: String, actions: List<MenuAction>, back: (() -> Unit)? = null) {
        val scroll = ScrollView(this)
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(24))
            setBackgroundColor(tema().fondo)
        }
        scroll.addView(page)
        setContentView(scroll)
        scroll.alpha = 0f
        scroll.translationY = dp(12).toFloat()
        scroll.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(220L)
            .start()

        if (title.contains("\n")) {
            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, dp(18))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    ThemeManager.toggleDarkMode(this@MainActivity)
                    showHome()
                }
            }
            val iconTile = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                background = roundedBackground(tema().acento, dp(20).toFloat())
            }
            val iconSize = dp(72)
            val icon = ImageView(this).apply {
                setImageResource(R.drawable.ic_launcher_foreground)
                contentDescription = if (ThemeManager.isDarkMode(this@MainActivity)) "Modo oscuro activado" else "Modo claro activado"
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }
            iconTile.addView(icon, LinearLayout.LayoutParams(iconSize, iconSize))
            header.addView(
                iconTile,
                LinearLayout.LayoutParams(dp(80), dp(80)).apply { marginEnd = dp(16) }
            )
            val titleText = TextView(this).apply {
                text = title
                textSize = 27f
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setTextColor(tema().textoPrincipal)
                setLineSpacing(0f, 0.95f)
            }
            header.addView(titleText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val darkModeIndicator = TextView(this).apply {
                text = if (ThemeManager.isDarkMode(this@MainActivity)) "● Modo oscuro" else "○ Modo claro"
                textSize = 12f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(tema().textoSuave)
                setPadding(dp(8), 0, 0, 0)
            }
            header.addView(darkModeIndicator)
            page.addView(header)
            page.addView(TextView(this).apply {
                text = "HERRAMIENTAS DEL DISPOSITIVO"
                textSize = 11f
                letterSpacing = 0.12f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(tema().textoSuave)
                setPadding(0, 0, 0, dp(8))
            })
        } else {
            page.addView(TextView(this).apply {
                text = title
                textSize = 22f
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setTextColor(Color.rgb(24, 55, 49))
                setPadding(0, 0, 0, dp(14))
            })
        }
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(tema().textoSecundario)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = roundedBackground(tema().superficie, dp(16).toFloat(), tema().borde)
            isClickable = true
            isFocusable = true
            contentDescription = "Estado de Shizuku. Toca para volver a comprobar."
            setOnClickListener { onStatusTapped() }
        }
        page.addView(status, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(18) })
        refreshStatus()
        actions.forEachIndexed { index, item ->
            val separator = item.title.indexOf('·')
            val number = if (separator > 0) item.title.substring(0, separator).trim() else ">"
            val label = if (separator > 0) item.title.substring(separator + 1).trim() else item.title
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = roundedBackground(tema().superficie, dp(16).toFloat(), tema().borde)
                isClickable = true
                isFocusable = true
                foreground = getDrawable(android.R.drawable.list_selector_background)
                contentDescription = label
                alpha = 0f
                translationY = dp(10).toFloat()
                setOnClickListener {
                    animate()
                        .scaleX(0.97f)
                        .scaleY(0.97f)
                        .setDuration(70L)
                        .withEndAction {
                            animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(100L)
                                .withEndAction { item.action() }
                                .start()
                        }
                        .start()
                }
            }
            val numberBadge = TextView(this).apply {
                text = number
                textSize = 13f
                typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                gravity = Gravity.CENTER
                setTextColor(Color.rgb(0, 105, 87))
                background = roundedBackground(tema().superficieSecundario, dp(12).toFloat())
            }
            card.addView(numberBadge, LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(12) })
            val labelText = TextView(this).apply {
                text = label
                textSize = 14f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(tema().textoPrincipal)
            }
            card.addView(labelText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            card.addView(TextView(this).apply {
                text = "›"
                textSize = 25f
                setTextColor(tema().textoSuave)
            })
            page.addView(card, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(9) })
            card.postDelayed({
                card.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setDuration(180L)
                    .start()
            }, index * 24L)
        }
        if (back != null) {
            page.addView(TextView(this).apply {
                text = "‹   Volver al menú principal"
                textSize = 15f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                gravity = Gravity.CENTER
                setTextColor(tema().acentoSuave)
                setPadding(dp(12), dp(16), dp(12), dp(16))
                isClickable = true
                isFocusable = true
                setOnClickListener { back() }
            })
        }
    }

    private fun refreshStatus() {
        if (!::status.isInitialized) return
        val connected = Shizuku.pingBinder()
        val granted = connected && hasShizukuPermission()
        val uid = if (granted) shizukuUidOrUnknown() else -1
        val (text, color, backgroundColor) = when {
            !connected -> Triple(
                "Shizuku no detectado · toca para actualizar\nSi sigue así, verifica que el provider de la app esté instalado y vuelve a abrirla.",
                Color.rgb(137, 68, 25),
                Color.rgb(255, 244, 224)
            )
            !granted -> Triple(
                "Shizuku activo · falta autorizar Moto G86 Control\nToca aquí para solicitar el permiso y apruébalo en Shizuku.",
                Color.rgb(137, 86, 19),
                Color.rgb(255, 247, 222)
            )
            uid != SHELL_UID -> Triple(
                "Shizuku activo con UID $uid · se requiere UID shell 2000\nInicia Shizuku mediante depuración inalámbrica, no como root.",
                Color.rgb(137, 68, 25),
                Color.rgb(255, 244, 224)
            )
            else -> Triple(
                "Shizuku conectado · permiso concedido · ADB shell (UID 2000)",
                Color.rgb(20, 102, 74),
                Color.rgb(224, 244, 233)
            )
        }
        status.text =
            "Device: ${Build.MODEL} | Android ${Build.VERSION.RELEASE} | ${Build.DISPLAY}\n" +
                "$text\nNo se ejecutan comandos al iniciar. Cada cambio requiere confirmación."
        status.setTextColor(color)
        status.background = roundedBackground(backgroundColor, dp(16).toFloat())
    }

    private fun onStatusTapped() {
        if (!Shizuku.pingBinder()) {
            refreshStatus()
            return
        }
        if (hasShizukuPermission()) {
            refreshStatus()
            return
        }
        try {
            Shizuku.requestPermission(PERMISSION_REQUEST)
        } catch (error: RuntimeException) {
            showOutput("No se pudo solicitar permiso", error.message ?: error.javaClass.simpleName, 1)
        }
    }

    private fun roundedBackground(
        color: Int,
        radius: Float,
        stroke: Int? = null
    ): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun showShizukuHelp() {
        AlertDialog.Builder(this)
            .setTitle("Requisito: Shizuku")
            .setMessage(
                "Esta app no puede elevar privilegios por sí sola. Instala e inicia Shizuku en este mismo teléfono usando depuración inalámbrica, de modo que el servicio opere como ADB shell (UID 2000). El modo root no se acepta. Concede permiso a Moto G86 Control y vuelve a tocar la acción. Android puede requerir reiniciar Shizuku después de reiniciar el teléfono. No se ejecuta ni autoriza ningún comando automáticamente."
            )
            .setPositiveButton("Entendido", null)
            .show()
    }

    private fun ensureAuthorized(onReady: () -> Unit) {
        if (!Shizuku.pingBinder()) {
            AlertDialog.Builder(this)
                .setTitle("Shizuku no está conectado")
                .setMessage(
                    "Instala e inicia Shizuku en este teléfono y vuelve a intentarlo. En Android sin root, inicia el servicio desde la notificación de depuración inalámbrica. La app nunca fingirá que tiene permisos."
                )
                .setPositiveButton("Requisitos") { _, _ -> showShizukuHelp() }
                .setNegativeButton("Cancelar", null)
                .show()
            return
        }
        if (hasShizukuPermission()) {
            if (shizukuUidOrUnknown() != SHELL_UID) {
                AlertDialog.Builder(this)
                    .setTitle("Se requiere identidad ADB shell")
                    .setMessage("Moto G86 Control solo permite comandos mediante el UID shell 2000. Inicia Shizuku desde depuración inalámbrica; el modo root se rechaza para evitar ejecutar operaciones con más privilegios de los solicitados.")
                    .setPositiveButton("Requisitos") { _, _ -> showShizukuHelp() }
                    .setNegativeButton("Cancelar", null)
                    .show()
                return
            }
            onReady()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Autorizar acceso ADB shell")
            .setMessage("Shizuku solicita permiso para esta app. No se ejecutará la acción actual todavía; después de autorizar, vuelve a tocarla.")
            .setPositiveButton("Solicitar permiso") { _, _ ->
                try {
                    Shizuku.requestPermission(PERMISSION_REQUEST)
                } catch (error: RuntimeException) {
                    showOutput("No se pudo solicitar permiso", error.message ?: error.javaClass.simpleName, 1)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun runRead(
        title: String,
        script: String,
        onComplete: ((ShellResult) -> Unit)? = null
    ) {
        ensureAuthorized {
            ensureShellService {
                setStatus("Ejecutando consulta de solo lectura…")
                worker.execute {
                    val result = try {
                        executeShell(script)
                    } catch (error: Exception) {
                        ShellResult(1, error.message ?: error.javaClass.simpleName)
                    }
                    runOnUiThread {
                        setStatus(if (result.exitCode == 0) "Consulta terminada." else "La consulta terminó con código ${result.exitCode}.")
                        onComplete?.invoke(result) ?: showOutput(title, result.output, result.exitCode)
                    }
                }
            }
        }
    }

    private fun runWrite(
        title: String,
        script: String,
        warning: String,
        confirmed: Boolean = false
    ) {
        val execute = {
            ensureAuthorized {
                ensureShellService {
                    setStatus("Preparando cambio…")
                    worker.execute {
                        try {
                            val result = executeShell(script)
                            runOnUiThread {
                                setStatus(if (result.exitCode == 0) "Acción terminada; revisa la salida." else "Acción fallida (código ${result.exitCode}).")
                                showOutput(title, result.output, result.exitCode)
                            }
                        } catch (error: Exception) {
                            runOnUiThread {
                                setStatus("Acción cancelada por error.")
                                showOutput(title, error.message ?: error.javaClass.simpleName, 1)
                            }
                        }
                    }
                }
            }
        }
        if (confirmed) {
            execute()
        } else {
            AlertDialog.Builder(this)
                .setTitle("Confirmar: $title")
                .setMessage("$warning\n\nSe requiere Shizuku y permiso ADB shell.")
                .setPositiveButton("Continuar") { _, _ -> execute() }
                .setNegativeButton("Cancelar", null)
                .show()
        }
    }

    private fun executeShell(script: String): ShellResult {
        val response = shellService?.execute(script)
            ?: throw IllegalStateException("El servicio Shizuku shell se desconectó.")
        val json = JSONObject(response)
        return ShellResult(json.getInt("exitCode"), json.getString("output"))
    }

    private fun showOutput(title: String, output: String, exitCode: Int) {
        val body = "Código de salida: $exitCode\n\n$output"
        val text = TextView(this).apply {
            setTextIsSelectable(true)
            textSize = 13f
            setTextColor(Color.rgb(33, 40, 43))
            text = body
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        val scroll = ScrollView(this).apply { addView(text) }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton("Cerrar", null)
            .show()
    }

    private fun setStatus(message: String) {
        if (::status.isInitialized) status.text = message
    }

    private fun promptText(
        title: String,
        hint: String,
        inputType: Int = InputType.TYPE_CLASS_TEXT,
        onValue: (String) -> Unit
    ) {
        val input = EditText(this).apply {
            this.hint = hint
            this.inputType = inputType
            setSingleLine(true)
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(input)
            .setPositiveButton("Continuar") { _, _ -> onValue(input.text.toString().trim()) }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun requirePackage(value: String, onValid: (String) -> Unit) {
        if (!ShellSafety.isValidPackageName(value)) {
            showOutput("Paquete inválido", "Usa únicamente letras, números, guion bajo y puntos.", 1)
        } else {
            onValid(value)
        }
    }

    private fun showArtMenu() {
        showPage(
            "MENÚ DE COMPILACIÓN ART",
            listOf(
                MenuAction("1  ·  Compilar todos los paquetes en speed", {
                    confirmArt("Compilar todas las apps en modo speed puede usar almacenamiento adicional.", "cmd package compile -m speed -a")
                }),
                MenuAction("2  ·  Compilación pendiente / perfilada (speed-profile)", {
                    confirmArt("Solicita compilación basada en perfiles disponibles; no enumera pendientes de forma portable.", "cmd package compile -m speed-profile -a")
                }),
                MenuAction("3  ·  Compilar un paquete/juego en speed", {
                    promptText("Paquete a compilar", "com.ejemplo.juego") { value ->
                        requirePackage(value) { pkg ->
                            confirmArt(
                                "Se forzará compilación de código primario y dex secundario para $pkg.",
                                checkedShellScript(
                                    listOf(
                                        "cmd package compile -m speed -f ${ShellSafety.quote(pkg)}",
                                        "cmd package compile -m speed -f --secondary-dex ${ShellSafety.quote(pkg)}"
                                    )
                                )
                            )
                        }
                    }
                }),
                MenuAction("4  ·  Restaurar compilación perfilada (speed-profile)", {
                    confirmArt("Solicita al sistema una compilación basada en perfiles para todos los paquetes.", "cmd package compile -m speed-profile -a")
                })
            ),
            ::showHome
        )
    }

    private fun confirmArt(warning: String, script: String) {
        runWrite("Compilación ART", script, warning)
    }

    private fun showBoostWarning() {
        val actions = listOf(
            "thermalservice override-status y fixed performance mode",
            "ajustes GPU / SkiaVK y propiedades debug",
            "refresh rate hasta 120 Hz, red y freezer de apps",
            "ahorro de energía, procesos de fondo y UI",
            "estadísticas y trazas de sistema",
            "Doze / App Standby / VSync / backpressure",
            "trim de cachés y fstrim"
        )
        val script = bestEffortScript(
            """
                if dumpsys display 2>/dev/null | grep -qi 120; then
                  settings put system peak_refresh_rate 120.0 &&
                  settings put system min_refresh_rate 120.0
                else
                  echo '[omitido] El display no anunció 120 Hz'
                fi
            """.trimIndent(),
            "cmd thermalservice override-status 0",
            "cmd power set-fixed-performance-mode-enabled true",
            "settings put global thermal_limit_refresh_rate 0",
            "settings put global debug.hwui.renderer skiavk",
            "setprop debug.hwui.renderer skiavk",
            "setprop debug.renderengine.backend skiavkthreaded",
            "setprop debug.hwui.use_vulkan true",
            "settings delete global gpu_debug_app",
            "settings delete global gpu_debug_layers",
            "settings delete global gpu_debug_layers_gles",
            "settings delete global enable_gpu_debug_layers",
            "setprop debug.egl.profiler 0",
            "setprop debug.hwui.profile false",
            "settings put global cached_apps_freezer enabled",
            "settings put global wifi_scan_always_enabled 0",
            "settings put global ble_scan_always_enabled 0",
            "settings put global wifi_sleep_policy 2",
            "settings put global mobile_data_always_on 0",
            "settings put global low_power 0",
            "settings put global low_power_sticky 0",
            "settings put global low_power_trigger_level 0",
            "settings put global low_power_sticky_auto_disable_enabled 0",
            "settings put global automatic_power_save_mode 0",
            "cmd power set-adaptive-power-saver-enabled false",
            "cmd power set-mode 0",
            "settings put global adaptive_battery_management_enabled 0",
            "settings put global app_auto_restriction_enabled false",
            "settings put global forced_app_standby_enabled 0",
            "settings put global forced_app_standby_for_small_battery_enabled 0",
            "settings put global power_saving_constants 'forced_app_standby_for_small_battery_enabled=false'",
            "device_config put activity_manager max_phantom_processes 2147483647",
            "settings put global settings_enable_monitor_phantom_procs false",
            "device_config put activity_manager bg_current_drain_monitor_enabled false",
            "settings put global disable_window_blurs 1",
            "settings put global accessibility_reduce_transparency 1",
            "settings put global network_scoring_ui_enabled 0",
            "settings put secure long_press_timeout 250",
            "settings put secure multi_press_timeout 250",
            "settings put secure tap_duration_threshold 0.0",
            "settings put secure touch_blocking_period 0.0",
            "settings put global perfetto_active 0",
            "setprop persist.traced.enable 0",
            "settings put global binder_calls_stats 'enabled=false'",
            "settings put global looper_stats 'enabled=false'",
            "dumpsys binder_calls_stats --disable-detailed-tracking",
            "cmd deviceidle disable",
            "settings put global app_standby_enabled 0",
            "setprop debug.hwui.disable_vsync true",
            "setprop debug.cpurend.vsync false",
            "setprop debug.egl.swapinterval 0",
            "setprop debug.sf.latch_unsignaled 1",
            "setprop debug.sf.auto_latch_unsignaled 1",
            "setprop debug.sf.disable_backpressure 1",
            "setprop debug.sf.enable_gl_backpressure 0",
            "pm trim-caches 999999999999",
            "sm fstrim"
        )
        AlertDialog.Builder(this)
            .setTitle("Full OC / Boost Extremo")
            .setMessage(
                "Esto no realiza overclock de CPU/GPU. Intenta modificar ajustes de usuario y propiedades debug; muchos pueden ser ignorados o no estar soportados. Puede aumentar consumo/temperatura y alterar ahorro de energía, Doze, límites reportados, procesos, sincronización y red. No guarda una copia de tus valores anteriores ni revierte automáticamente si falla un paso. La opción 7 restablece los ajustes persistentes administrados por este perfil y los overrides de resolución, pero no recupera valores personalizados previos ni garantiza revertir propiedades temporales. No recomendado para uso diario.\n\nPasos incluidos:\n• ${actions.joinToString("\n• ")}"
            )
            .setPositiveButton("Aplicar perfil") { _, _ ->
                runWrite(
                    "Full OC / Boost Extremo",
                    script,
                    "Perfil experimental solicitado explícitamente.",
                    confirmed = true
                )
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun bestEffortScript(vararg commands: String): String {
        return ShellSafety.bestEffortScript(commands.toList())
    }

    private fun showDisplayMenu() {
        showPage(
            "RESOLUCIÓN DE PANTALLA",
            listOf(
                MenuAction("1  ·  1080p — 1080×2400 @ 400 dpi") {
                    applyDisplayMode(1080, 2400, 400)
                },
                MenuAction("2  ·  900×2000 @ 360 dpi") {
                    applyDisplayMode(900, 2000, 360)
                },
                MenuAction("3  ·  720×1600 @ 320 dpi") {
                    applyDisplayMode(720, 1600, 320)
                },
                MenuAction("4  ·  Resolución personalizada") {
                    askCustomDisplayWidth()
                },
                MenuAction("5  ·  Restaurar resolución nativa", ::restoreResolution)
            ),
            ::showHome
        )
    }

    private fun applyDisplayMode(width: Int, height: Int, density: Int) {
        runWrite(
            title = "Resolución ${width}×$height @ $density dpi",
            script = DisplayModePlan.applyScript(width, height, density),
            warning = "Aplica el tamaño y la densidad elegidos y verifica ambos valores. Si no se aplican correctamente, intenta quitar los overrides. Puedes restaurar la resolución nativa desde este menú."
        )
    }

    private fun askCustomDisplayWidth() {
        promptText("Ancho en píxeles", "480–4096", InputType.TYPE_CLASS_NUMBER) { value ->
            parseDisplayValue("Ancho", value, DisplayModePlan.MIN_DIMENSION, DisplayModePlan.MAX_DIMENSION) { width ->
                promptText("Alto en píxeles", "480–4096", InputType.TYPE_CLASS_NUMBER) { heightValue ->
                    parseDisplayValue("Alto", heightValue, DisplayModePlan.MIN_DIMENSION, DisplayModePlan.MAX_DIMENSION) { height ->
                        promptText("Densidad (dpi)", "120–800", InputType.TYPE_CLASS_NUMBER) { densityValue ->
                            parseDisplayValue("Densidad", densityValue, DisplayModePlan.MIN_DENSITY, DisplayModePlan.MAX_DENSITY) { density ->
                                applyDisplayMode(width, height, density)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun parseDisplayValue(
        label: String,
        value: String,
        min: Int,
        max: Int,
        onValid: (Int) -> Unit
    ) {
        val parsed = value.toIntOrNull()
        if (parsed == null || parsed !in min..max) {
            showOutput("$label inválido", "Ingresa un número entre $min y $max.", 1)
        } else {
            onValid(parsed)
        }
    }

    private fun restoreResolution() {
        runWrite(
            title = "Restaurar resolución nativa",
            script = DisplayModePlan.restoreScript(),
            warning = "Elimina los overrides de tamaño y densidad administrados y comprueba que el sistema volvió a los valores físicos."
        )
    }

    private fun askGamePackage() {
        promptText("Nombre exacto del paquete", "com.ejemplo.juego") { value ->
            requirePackage(value, ::showGameMenu)
        }
    }

    private fun showGameMenu(pkg: String) {
        showPage(
            "GAME MODE / ANGLE · $pkg",
            listOf(
                MenuAction("1  ·  Game Mode performance", {
                    runWrite("Game Mode performance", "cmd game mode performance ${ShellSafety.quote(pkg)}", "Solicita el modo de rendimiento; el GameManager puede rechazarlo.")
                }),
                MenuAction("2  ·  Game Mode battery", {
                    runWrite("Game Mode battery", "cmd game mode battery ${ShellSafety.quote(pkg)}", "Solicita el modo de batería para este paquete.")
                }),
                MenuAction("3  ·  Reset Game Mode de este paquete", {
                    runWrite("Reset Game Mode", "cmd game reset ${ShellSafety.quote(pkg)}", "Restablece el modo al comportamiento predeterminado.")
                }),
                MenuAction("4  ·  Custom downscale + FPS", { askGameCustom(pkg) }),
                MenuAction("5  ·  Asignar ANGLE al juego (conserva otras entradas)", {
                    runWrite("Asignar ANGLE", angleMutationScript(pkg, "angle", false), "Actualiza solo la entrada de ANGLE de $pkg; el driver puede no ser compatible.")
                }),
                MenuAction("6  ·  Asignar driver OpenGL nativo", {
                    runWrite("Asignar driver nativo", angleMutationScript(pkg, "native", false), "Actualiza solo la entrada de $pkg; el sistema puede ignorarla.")
                }),
                MenuAction("7  ·  Quitar solo este paquete de la lista ANGLE", {
                    runWrite("Quitar entrada ANGLE", angleMutationScript(pkg, null, false), "Elimina solo la entrada de $pkg y conserva las demás.")
                }),
                MenuAction("8  ·  Limpiar toda la lista ANGLE", {
                    runWrite(
                        "Limpiar listas ANGLE",
                        "settings delete global angle_gl_driver_selection_pkgs; settings delete global angle_gl_driver_selection_values",
                        "Elimina las dos listas globales ANGLE/Native de todos los paquetes."
                    )
                }),
                MenuAction("9  ·  Ver modos / configuraciones del paquete", {
                    runRead("Game service: $pkg", "cmd game list-modes ${ShellSafety.quote(pkg)}; cmd game list-configs ${ShellSafety.quote(pkg)}; echo; settings get global angle_gl_driver_selection_pkgs; settings get global angle_gl_driver_selection_values")
                }),
                MenuAction("10  ·  Cerrar el paquete ahora", {
                    runWrite("Forzar cierre", "am force-stop ${ShellSafety.quote(pkg)}", "Cierra el proceso seleccionado. El paquete puede perder trabajo no guardado.")
                }),
                MenuAction("Ayuda de Game Mode y listas ANGLE actuales", {
                    runRead(
                        "Ayuda Game Mode / ANGLE",
                        "cmd game help 2>&1; echo; settings get global angle_gl_driver_selection_pkgs; settings get global angle_gl_driver_selection_values"
                    )
                })
            ),
            ::showHome
        )
    }

    private fun askGameCustom(pkg: String) {
        promptText("Downscale", "0.75 / 0.80 / 0.85 / 1.00", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL) { scale ->
            if (scale !in setOf("0.75", "0.80", "0.85", "1.00")) {
                showOutput("Escala inválida", "Opciones: 0.75, 0.80, 0.85 o 1.00.", 1)
                return@promptText
            }
            promptText("FPS (opcional)", "30 / 40 / 45 / 60 / 90 / 120", InputType.TYPE_CLASS_NUMBER) { fps ->
                val validFps = setOf("", "30", "40", "45", "60", "90", "120")
                if (fps !in validFps) {
                    showOutput("FPS inválido", "Opciones: 30, 40, 45, 60, 90 o 120; vacío para no solicitar.", 1)
                    return@promptText
                }
                val overlay = "device_config get game_overlay ${ShellSafety.quote(pkg)}"
                runRead("Comprobar soporte Game Overlay", overlay) { probe ->
                    val output = probe.output.trim()
                    if (probe.exitCode != 0 || output.contains("unknown command", true) ||
                        output.contains("not found", true) || output.isBlank()
                    ) {
                        showOutput("No se aplicó", "No se pudo leer game_overlay; se cancela porque no se pudo comprobar que el sistema expone esta configuración.", probe.exitCode)
                    } else {
                        val args = if (fps.isBlank()) "--downscale $scale" else "--downscale $scale --fps $fps"
                        runWrite(
                            "Downscale / FPS",
                            "cmd game set $args ${ShellSafety.quote(pkg)}",
                            "Solicita un overlay específico del sistema para $pkg; el comando depende de la versión Android/OEM."
                        )
                    }
                }
            }
        }
    }

    private fun angleMutationScript(pkg: String, driver: String?, clear: Boolean): String {
        if (clear) return "settings delete global angle_gl_driver_selection_pkgs; settings delete global angle_gl_driver_selection_values"
        val packageLiteral = ShellSafety.quote(pkg)
        val driverLiteral = ShellSafety.quote(driver ?: "")
        val update = driver != null
        return """
            pkg=$packageLiteral
            drv=$driverLiteral
            p=${'$'}(settings get global angle_gl_driver_selection_pkgs 2>/dev/null)
            v=${'$'}(settings get global angle_gl_driver_selection_values 2>/dev/null)
            [ "${'$'}p" = null ] && p=''
            [ "${'$'}v" = null ] && v=''
            awk -v pk="${'$'}pkg" -v dv="${'$'}drv" -v ps="${'$'}p" -v vs="${'$'}v" '
            BEGIN {
              n=split(ps,pa,","); m=split(vs,va,","); found=0; np=""; nv="";
              for(i=1;i<=n;i++) {
                if(pa[i]=="") continue;
                x=(i<=m && va[i]!="")?va[i]:"default";
                if(pa[i]==pk) {
                  found=1;
                  ${if (update) "x=dv;" else "continue;"}
                }
                np=(np==""?pa[i]:np "," pa[i]);
                nv=(nv==""?x:nv "," x);
              }
              ${if (update) "if(!found) { np=(np==\"\"?pk:np \",\" pk); nv=(nv==\"\"?dv:nv \",\" dv); }" else ""}
              print np; print nv;
            }' | {
              IFS= read -r op
              IFS= read -r ov
              if [ -z "${'$'}op" ]; then
                settings delete global angle_gl_driver_selection_pkgs &&
                settings delete global angle_gl_driver_selection_values
              else
                settings put global angle_gl_driver_selection_pkgs "${'$'}op" &&
                settings put global angle_gl_driver_selection_values "${'$'}ov"
              fi
            }
        """.trimIndent()
    }

    private fun showPackagesMenu() {
        showPage(
            "PAQUETES DE TERCEROS / JUEGOS",
            listOf(
                MenuAction("Mostrar apps de terceros y candidatos a juego", {
                    runRead(
                        "Paquetes instalados",
                        "echo '--- Paquetes de terceros ---'; pm list packages -3; echo; echo '--- Candidatos (heurística) ---'; pm list packages -3 | grep -iE 'game|unity|unreal|freefire|pubg|genshin|minecraft|activision|tencent' || true"
                    )
                }),
                MenuAction("1  ·  Trim caches", {
                    runWrite("Trim caches", "cmd package trim-caches 1073741824", "Solicita a Android liberar hasta 1 GiB de cachés; no borra datos personales.")
                }),
                MenuAction("2  ·  Suspender un paquete", { askPackageOperation(true) }),
                MenuAction("3  ·  Reanudar paquete suspendido", { askPackageOperation(false) }),
                MenuAction("4  ·  Game Mode performance por lote (heurística)", ::batchGameMode)
            ),
            ::showHome
        )
    }

    private fun askPackageOperation(shouldSuspend: Boolean) {
        promptText(if (shouldSuspend) "Paquete a suspender" else "Paquete a reanudar", "com.ejemplo.app") { value ->
            requirePackage(value) { pkg ->
                val command = if (shouldSuspend) "cmd package suspend --user 0 ${ShellSafety.quote(pkg)}" else "cmd package unsuspend --user 0 ${ShellSafety.quote(pkg)}"
                val warning = if (shouldSuspend) "Puede dejar de recibir alarmas y notificaciones. Se afecta únicamente a $pkg." else "Reanuda únicamente el paquete $pkg."
                runWrite(if (shouldSuspend) "Suspender paquete" else "Reanudar paquete", command, warning)
            }
        }
    }

    private fun batchGameMode() {
        val query = "pm list packages -3 | grep -iE 'game|unity|unreal|freefire|pubg|genshin|minecraft|activision|tencent' | cut -d: -f2"
        runRead("Revisar candidatos a juego", query) { result ->
            val packages = result.output.lineSequence()
                .map { it.trim() }
                .filter { ShellSafety.isValidPackageName(it) }
                .distinct()
                .toList()
            if (packages.isEmpty()) {
                showOutput("Sin candidatos", "La heurística no encontró paquetes. No se cambió nada.", 0)
            } else {
                AlertDialog.Builder(this)
                    .setTitle("Confirmar Game Mode por lote")
                    .setMessage(
                        "La búsqueda por nombre puede omitir juegos o incluir apps que no lo son. No se guarda el modo previo; si un paso falla, cmd game reset intenta quitar overrides de los paquetes ya procesados, pero no restaura necesariamente su estado anterior.\n\n${packages.joinToString("\n")}"
                    )
                    .setPositiveButton("Aplicar a la lista") { _, _ ->
                        val commands = buildString {
                            appendLine("applied=''")
                            packages.forEach { pkg ->
                                val quoted = ShellSafety.quote(pkg)
                                appendLine("cmd game mode performance $quoted || { for rollback in ${'$'}applied; do cmd game reset \"${'$'}rollback\"; done; exit 1; }")
                                appendLine("applied=\"${'$'}applied $pkg\"")
                            }
                        }
                        runWrite(
                            "Game Mode por lote",
                            commands,
                            "Se aplicará solo a la lista mostrada. Si falla el lote, se intentará quitar los overrides de los paquetes procesados; no se restaura necesariamente el modo previo."
                        )
                    }
                    .setNegativeButton("Cancelar", null)
                    .show()
            }
        }
    }

    private fun verifyScript(): String {
        val failureMarker = "status=1"
        fun settingCheck(namespace: String, key: String, expected: String): String {
            val expectedValue = ShellSafety.quote(expected)
            return """
                actual=${'$'}(settings get $namespace $key 2>/dev/null)
                if [ "${'$'}actual" = $expectedValue ]; then
                  echo '[OK] $namespace/$key = ' "${'$'}actual"
                else
                  echo '[NO] $namespace/$key = ' "${'$'}actual" '(esperado: $expected)'
                  $failureMarker
                fi
            """.trimIndent()
        }
        fun missingSettingCheck(namespace: String, key: String): String =
            """
                actual=${'$'}(settings get $namespace $key 2>/dev/null)
                if [ -z "${'$'}actual" ] || [ "${'$'}actual" = null ]; then
                  echo '[OK] $namespace/$key = eliminado'
                else
                  echo '[NO] $namespace/$key = ' "${'$'}actual" '(esperado: null)'
                  $failureMarker
                fi
            """.trimIndent()
        fun propertyCheck(key: String, expected: String): String =
            """
                actual=${'$'}(getprop $key)
                if [ "${'$'}actual" = '$expected' ]; then echo '[OK] prop $key = ' "${'$'}actual"; else echo '[NO] prop $key = ' "${'$'}actual" '(esperado: $expected)'; $failureMarker; fi
            """.trimIndent()
        fun deviceConfigCheck(namespace: String, key: String, expected: String): String =
            """
                actual=${'$'}(device_config get $namespace $key 2>/dev/null)
                if [ "${'$'}actual" = '$expected' ]; then echo '[OK] device_config $namespace/$key = ' "${'$'}actual"; else echo '[NO] device_config $namespace/$key = ' "${'$'}actual" '(esperado: $expected)'; $failureMarker; fi
            """.trimIndent()
        fun dumpCheck(description: String, command: String, needle: String): String =
            "if $command 2>/dev/null | grep -Fqi -- '${needle.replace("'", "'\\''")}'; then echo '[OK] $description'; else echo '[NO] $description'; $failureMarker; fi"

        val energySettings = listOf(
            "low_power" to "0",
            "low_power_sticky" to "0",
            "low_power_trigger_level" to "0",
            "low_power_sticky_auto_disable_enabled" to "0",
            "automatic_power_save_mode" to "0",
            "adaptive_battery_management_enabled" to "0",
            "app_auto_restriction_enabled" to "false",
            "forced_app_standby_enabled" to "0",
            "forced_app_standby_for_small_battery_enabled" to "0",
            "power_saving_constants" to "forced_app_standby_for_small_battery_enabled=false",
            "settings_enable_monitor_phantom_procs" to "false",
            "disable_window_blurs" to "1",
            "accessibility_reduce_transparency" to "1",
            "network_scoring_ui_enabled" to "0",
            "perfetto_active" to "0",
            "binder_calls_stats" to "enabled=false",
            "looper_stats" to "enabled=false",
            "app_standby_enabled" to "0",
            "cached_apps_freezer" to "enabled",
            "wifi_scan_always_enabled" to "0",
            "ble_scan_always_enabled" to "0",
            "wifi_sleep_policy" to "2",
            "mobile_data_always_on" to "0"
        )
        return """
            status=0
            echo '--- [1/7] Control térmico y rendimiento ---'
            ${dumpCheck("override térmico activo", "dumpsys thermalservice", "IsStatusOverride: true")}
            echo '[INFO] La ROM no expone una consulta para leer fixed performance mode.'
            ${settingCheck("global", "thermal_limit_refresh_rate", "0")}
            echo '--- [2/7] GPU / SkiaVK ---'
            ${settingCheck("global", "debug.hwui.renderer", "skiavk")}
            ${propertyCheck("debug.hwui.renderer", "skiavk")}
            ${propertyCheck("debug.renderengine.backend", "skiavkthreaded")}
            ${propertyCheck("debug.hwui.use_vulkan", "true")}
            ${missingSettingCheck("global", "gpu_debug_app")}
            ${missingSettingCheck("global", "gpu_debug_layers")}
            ${missingSettingCheck("global", "gpu_debug_layers_gles")}
            ${missingSettingCheck("global", "enable_gpu_debug_layers")}
            ${propertyCheck("debug.egl.profiler", "0")}
            ${propertyCheck("debug.hwui.profile", "false")}
            echo '--- [3/7] Display / red / freezer ---'
            ${settingCheck("system", "peak_refresh_rate", "120.0")}
            ${settingCheck("system", "min_refresh_rate", "120.0")}
            ${settingCheck("global", "cached_apps_freezer", "enabled")}
            ${settingCheck("global", "wifi_scan_always_enabled", "0")}
            ${settingCheck("global", "ble_scan_always_enabled", "0")}
            ${settingCheck("global", "wifi_sleep_policy", "2")}
            ${settingCheck("global", "mobile_data_always_on", "0")}
            echo '--- [4/7] Energía / procesos / UI ---'
            ${energySettings.joinToString("\n") { (key, expected) -> settingCheck("global", key, expected) }}
            ${deviceConfigCheck("activity_manager", "max_phantom_processes", "2147483647")}
            ${deviceConfigCheck("activity_manager", "bg_current_drain_monitor_enabled", "false")}
            ${settingCheck("secure", "long_press_timeout", "250")}
            ${settingCheck("secure", "multi_press_timeout", "250")}
            ${settingCheck("secure", "tap_duration_threshold", "0.0")}
            ${settingCheck("secure", "touch_blocking_period", "0.0")}
            echo '--- [5/7] Trazas y estadísticas ---'
            ${propertyCheck("persist.traced.enable", "0")}
            echo '--- [6/7] Doze / App Standby / VSync ---'
            ${dumpCheck("deviceidle deep mode disabled", "dumpsys deviceidle", "mDeepEnabled=false")}
            ${dumpCheck("deviceidle light mode disabled", "dumpsys deviceidle", "mLightEnabled=false")}
            ${settingCheck("global", "app_standby_enabled", "0")}
            ${propertyCheck("debug.hwui.disable_vsync", "true")}
            ${propertyCheck("debug.cpurend.vsync", "false")}
            ${propertyCheck("debug.egl.swapinterval", "0")}
            ${propertyCheck("debug.sf.latch_unsignaled", "1")}
            ${propertyCheck("debug.sf.auto_latch_unsignaled", "1")}
            ${propertyCheck("debug.sf.disable_backpressure", "1")}
            ${propertyCheck("debug.sf.enable_gl_backpressure", "0")}
            echo '--- [7/7] Estado actual ---'
            wm size
            wm density
            ${thermalSummaryScript()}
            dumpsys battery | grep -iE 'level:|temperature:|status:' || true
            angle_pkgs=${'$'}(settings get global angle_gl_driver_selection_pkgs 2>/dev/null)
            if [ -z "${'$'}angle_pkgs" ] || [ "${'$'}angle_pkgs" = null ]; then
              echo '[INFO] ANGLE: sin paquetes configurados'
            else
              angle_count=${'$'}(printf '%s' "${'$'}angle_pkgs" | tr ',' '\n' | grep -c . || true)
              echo '[INFO] ANGLE: configuración en ' "${'$'}angle_count" 'paquete(s)'
            fi
            echo '[INFO] trim-caches / fstrim son acciones puntuales, sin flag persistente.'
            exit ${'$'}status
        """.trimIndent()
    }

    private fun thermalSummaryScript(): String =
        """
            thermal_dump=${'$'}(dumpsys thermalservice 2>/dev/null)
            printf '%s\n' "${'$'}thermal_dump" | grep -E 'Thermal Status:|IsStatusOverride:' || true
            cached_count=${'$'}(printf '%s\n' "${'$'}thermal_dump" | grep -c 'Temperature{' || true)
            echo '[INFO] Entradas térmicas en caché:' "${'$'}cached_count"
        """.trimIndent()

    private fun showThermalMonitor() {
        val text = TextView(this).apply {
            text = "Leyendo estado térmico…"
            textSize = 13f
            setTextIsSelectable(true)
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        monitorText = text
        val dialog = AlertDialog.Builder(this)
            .setTitle("Monitor térmico (solo lectura)")
            .setView(ScrollView(this).apply { addView(text) })
            .setPositiveButton("Detener", null)
            .create()
        dialog.setOnDismissListener {
            monitoring = false
            monitorText = null
        }
        ensureAuthorized {
            ensureShellService {
                monitoring = true
                dialog.show()
                pollThermals()
            }
        }
    }

    private fun pollThermals() {
        if (!monitoring) return
        worker.execute {
            val result = try {
                executeShell("date; ${thermalSummaryScript()}; dumpsys battery | grep -iE 'level:|temperature:|status:' || true")
            } catch (error: Exception) {
                ShellResult(1, error.message ?: error.javaClass.simpleName)
            }
            runOnUiThread {
                if (monitoring) {
                    monitorText?.text = result.output + "\n\nActualiza cada 3 segundos. Los valores dependen del OEM."
                    handler.postDelayed({ pollThermals() }, 3_000)
                }
            }
        }
    }

    private fun factoryReset() {
        AlertDialog.Builder(this)
            .setTitle("Restaurar configuraciones normales (sin ART)")
            .setMessage("Restablece los ajustes persistentes inyectados por la opción 1, la resolución/densidad y los modos térmico, potencia y Doze. ART y Game Mode no se modifican. No guarda el estado anterior: elimina ajustes settings/device_config y fija persist.traced.enable en 1. Puedes elegir por separado si también elimina las listas ANGLE.")
            .setPositiveButton("Continuar") { _, _ ->
                AlertDialog.Builder(this)
                    .setTitle("¿Limpiar también las listas ANGLE?")
                    .setMessage("Esto elimina las listas ANGLE/Native globales de todos los paquetes.")
                    .setPositiveButton("Sí, incluir ANGLE") { _, _ -> applyFactoryReset(true) }
                    .setNegativeButton("No, conservar ANGLE") { _, _ -> applyFactoryReset(false) }
                    .show()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun applyFactoryReset(clearAngle: Boolean) {
        val commands = mutableListOf(
            "cmd thermalservice reset",
            "cmd power set-fixed-performance-mode-enabled false",
            "cmd deviceidle enable"
        )
        commands += RestorationPlan.commands(clearAngle)
        runWrite(
            "Restaurar configuraciones normales",
            checkedShellScript(commands),
            "Restablece al valor predeterminado del sistema los ajustes persistentes administrados por la opción 1, elimina los overrides de tamaño/densidad y devuelve persist.traced.enable a 1. No recupera valores personalizados previos ni modifica ART o Game Mode; ANGLE se limpia solo si lo elegiste.",
            confirmed = true
        )
    }

    private fun scanDevice() {
        val scanScript = """
            echo 'Moto G86 Power capability scan'
            date
            echo '--- getprop ---'; getprop
            echo '--- settings system ---'; settings list system
            echo '--- settings secure ---'; settings list secure
            echo '--- settings global ---'; settings list global
            echo '--- candidate settings ---'
            for n in system secure global; do
              echo "--- ${'$'}n ---"
              settings list "${'$'}n" | grep -iE 'refresh|game|anim|wifi|bluetooth|ble|power|thermal|angle|gpu|freezer|latency|frame' || true
            done
            echo '--- display ---'; dumpsys display
            echo '--- SurfaceFlinger ---'; dumpsys SurfaceFlinger
            echo '--- GameManagerService ---'; cmd game help 2>&1; dumpsys game
            echo '--- Package manager / ART ---'; cmd package help 2>&1 | grep -A 12 -i 'compile' || true
            echo '--- device_config / pm help ---'; device_config help 2>&1; pm help 2>&1
            echo '--- third-party packages ---'; pm list packages -3
            echo '--- thermal ---'; dumpsys thermalservice
            echo '--- thermal sysfs (read-only) ---'
            for d in /sys/class/thermal/thermal_zone*; do
              echo "--- ${'$'}d ---"
              for f in type temp mode policy; do
                if [ -r "${'$'}d/${'$'}f" ]; then echo "${'$'}f:"; cat "${'$'}d/${'$'}f" 2>&1; fi
              done
            done
            echo '--- gfxinfo / GPU ---'; dumpsys gfxinfo ${ShellSafety.quote(BuildConfig.APPLICATION_ID)}; getprop ro.hardware.vulkan; getprop debug.hwui.renderer; getprop vendor.gpu.type
            echo '--- SELinux ---'; getenforce
            echo 'Read-only scan: no write probes were run.'
        """.trimIndent()
        AlertDialog.Builder(this)
            .setTitle("Escaneo ADB de solo lectura")
            .setMessage("El reporte puede incluir propiedades del dispositivo, ajustes del sistema y nombres de paquetes instalados. Se guarda localmente; no se envía por red.")
            .setPositiveButton("Continuar") { _, _ ->
                runRead("Escaneo ADB (solo lectura)", scanScript) { result ->
                    try {
                        val folder = getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS) ?: filesDir
                        val report = File(folder, "scan_moto_g86_${System.currentTimeMillis()}.txt")
                        report.writeText(result.output, Charsets.UTF_8)
                        pendingReportExport = result.output
                        pendingReportPath = report.absolutePath
                        val exportIntent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TITLE, report.name)
                        }
                        startActivityForResult(exportIntent, REPORT_EXPORT_REQUEST)
                    } catch (error: Exception) {
                        showOutput("No se pudo exportar el reporte", error.message ?: error.javaClass.simpleName, 1)
                    }
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun checkedShellScript(commands: List<String>): String =
        "failed=0\n" +
            commands.mapIndexed { index, command ->
                val number = index + 1
                "if $command; then echo '[OK] Command $number'; else echo '[ERROR] Command $number'; failed=1; fi"
            }.joinToString("\n") +
            "\nexit ${'$'}failed"

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun shizukuUidOrUnknown(): Int =
        try {
            Shizuku.getUid()
        } catch (_: RuntimeException) {
            -1
        }

    private fun hasShizukuPermission(): Boolean =
        try {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (_: RuntimeException) {
            false
        }

    companion object {
        private const val PERMISSION_REQUEST = 7421
        private const val SHELL_UID = 2000
        private const val OUTPUT_LIMIT = 180_000
        private const val SERVICE_BIND_TIMEOUT_MILLIS = 15_000L
        private const val REPORT_EXPORT_REQUEST = 7422
        private const val TAG = "MotoG86Control"

    }
}
