package dev.kevin.kevpirogue.ui.proue

import kotlin.test.Test
import kotlin.test.assertEquals

class PaintedLinesTest {
    @Test
    fun `un retour a la ligne demande est respecte`() {
        assertEquals(listOf("Pirogues", "du fleuve"), paintedLines("Pirogues\ndu fleuve"))
    }

    @Test
    fun `un titre court tient sur une ligne`() {
        assertEquals(listOf("Bien mené !"), paintedLines("Bien mené !"))
        assertEquals(listOf("Imbattable !"), paintedLines("Imbattable !"))
    }

    @Test
    fun `un titre long est coupe a l'espace le plus proche du milieu`() {
        assertEquals(listOf("Premier au", "débarcadère !"), paintedLines("Premier au débarcadère !"))
        assertEquals(listOf("Champion du", "fleuve !"), paintedLines("Champion du fleuve !"))
    }

    @Test
    fun `un long mot sans espace reste entier`() {
        assertEquals(listOf("Débarcadèrement"), paintedLines("Débarcadèrement"))
    }
}
