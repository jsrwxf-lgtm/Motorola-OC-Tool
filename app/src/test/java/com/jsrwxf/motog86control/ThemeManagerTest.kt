package com.jsrwxf.motog86control

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThemeManagerTest {

    @Test
    fun coloresModoClaroYModoOscuroSonDiferentes() {
        val claro = ThemeManager.coloresPara(false)
        val oscuro = ThemeManager.coloresPara(true)
        assertNotEquals(claro.fondo, oscuro.fondo)
        assertNotEquals(claro.textoPrincipal, oscuro.textoPrincipal)
        assertNotEquals(claro.acento, oscuro.acento)
        assertNotEquals(claro.borde, oscuro.borde)
    }

    @Test
    fun coloresModoClaroTieneFondoClaro() {
        val colores = ThemeManager.coloresPara(false)
        assertEquals(ThemeManager.c(247, 249, 248), colores.fondo)
    }

    @Test
    fun coloresModoOscuroTieneFondoOscuro() {
        val colores = ThemeManager.coloresPara(true)
        assertEquals(ThemeManager.c(18, 24, 22), colores.fondo)
    }

    @Test
    fun coloresModoClaroTieneTextoPrincipalOscuro() {
        val colores = ThemeManager.coloresPara(false)
        assertEquals(ThemeManager.c(34, 58, 52), colores.textoPrincipal)
    }

    @Test
    fun coloresModoOscuroTieneTextoPrincipalClaro() {
        val colores = ThemeManager.coloresPara(true)
        assertEquals(ThemeManager.c(224, 244, 233), colores.textoPrincipal)
    }

    @Test
    fun coloresModoClaroTieneAcentoVerde() {
        val colores = ThemeManager.coloresPara(false)
        assertEquals(ThemeManager.c(0, 121, 101), colores.acento)
    }

    @Test
    fun coloresModoOscuroTieneAcentoVerdeClaro() {
        val colores = ThemeManager.coloresPara(true)
        assertEquals(ThemeManager.c(64, 192, 160), colores.acento)
    }

    @Test
    fun coloresModoClaroTieneBordeClaro() {
        val colores = ThemeManager.coloresPara(false)
        assertEquals(ThemeManager.c(222, 233, 228), colores.borde)
    }

    @Test
    fun coloresModoOscuroTieneBordeOscuro() {
        val colores = ThemeManager.coloresPara(true)
        assertEquals(ThemeManager.c(55, 70, 65), colores.borde)
    }
}
