package com.jsrwxf.motog86control

import android.content.Context
import android.content.SharedPreferences

object ThemeManager {
    private const val PREFS_NAME = "moto_g86_control_prefs"
    private const val KEY_DARK_MODE = "pref_dark_mode"

    internal fun c(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    // —— Colores tema claro ——
    private val CLARO = ColoresTema(
        fondo = c(247, 249, 248),
        superficie = c(255, 255, 255),
        superficieSecundario = c(226, 235, 231),
        textoPrincipal = c(34, 58, 52),
        textoSecundario = c(43, 74, 66),
        textoSuave = c(93, 119, 111),
        acento = c(0, 121, 101),
        acentoSuave = c(0, 105, 87),
        borde = c(222, 233, 228),
        advertencia = c(137, 68, 25),
        exito = c(20, 102, 74),
    )

    // —— Colores tema oscuro ——
    private val OSCURO = ColoresTema(
        fondo = c(18, 24, 22),
        superficie = c(28, 36, 33),
        superficieSecundario = c(38, 48, 44),
        textoPrincipal = c(224, 244, 233),
        textoSecundario = c(180, 200, 190),
        textoSuave = c(110, 130, 122),
        acento = c(64, 192, 160),
        acentoSuave = c(90, 160, 135),
        borde = c(55, 70, 65),
        advertencia = c(210, 110, 60),
        exito = c(80, 160, 120),
    )

    internal data class ColoresTema(
        val fondo: Int,
        val superficie: Int,
        val superficieSecundario: Int,
        val textoPrincipal: Int,
        val textoSecundario: Int,
        val textoSuave: Int,
        val acento: Int,
        val acentoSuave: Int,
        val borde: Int,
        val advertencia: Int,
        val exito: Int,
    )

    fun isDarkMode(context: Context): Boolean {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DARK_MODE, false)
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    fun toggleDarkMode(context: Context): Boolean {
        val current = isDarkMode(context)
        setDarkMode(context, !current)
        return !current
    }

    internal fun coloresPara(oscuro: Boolean): ColoresTema = if (oscuro) OSCURO else CLARO

    internal fun colores(context: Context): ColoresTema = coloresPara(isDarkMode(context))
}
