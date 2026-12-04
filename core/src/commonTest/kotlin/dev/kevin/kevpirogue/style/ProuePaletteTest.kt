package dev.kevin.kevpirogue.style

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** L'habillage « Proue peinte » est vérifié, pas supposé : chaque texte se lit sur le fond qui le porte. */
class ProuePaletteTest {
    private fun assertContrast(
        name: String,
        fg: Long,
        bg: Long,
        min: Double = TEXT,
    ) {
        val c = ColorScience.contrast(fg, bg)
        assertTrue(c >= min, "$name : $c")
    }

    @Test
    fun `la chaux se lit sur le fleuve, le bois et la coque`() {
        for (bg in listOf(ProuePalette.RIVER, ProuePalette.RIVER_DEEP, ProuePalette.WOOD, ProuePalette.WOOD_RAISED)) {
            assertContrast("chaux sur ${bg.toString(16)}", ProuePalette.LIME, bg)
            assertContrast("chaux passée sur ${bg.toString(16)}", ProuePalette.LIME_SOFT, bg)
        }
        assertContrast("chaux sur la coque", ProuePalette.LIME, ProuePalette.HULL)
        assertContrast("chaux sur l'ombre de la coque", ProuePalette.LIME, ProuePalette.HULL_SHADE)
    }

    @Test
    fun `le bois sombre se lit sur le jaune des frises et sur le bois brut des pagaies`() {
        assertContrast("bois sur jaune", ProuePalette.WOOD, ProuePalette.FRIEZE)
        assertContrast("bois sur bois brut", ProuePalette.WOOD, ProuePalette.RAW_WOOD)
    }

    @Test
    fun `le blanc se lit sur le rouge des alertes`() {
        assertContrast("blanc sur rouge", ProuePalette.WHITE, ProuePalette.RED)
    }

    @Test
    fun `le jaune des titres se lit sur le fleuve et sur le bois`() {
        assertContrast("jaune sur le fleuve", ProuePalette.FRIEZE, ProuePalette.RIVER)
        assertContrast("jaune sur le bas du fleuve", ProuePalette.FRIEZE, ProuePalette.RIVER_DEEP)
        assertContrast("jaune sur le bois", ProuePalette.FRIEZE, ProuePalette.WOOD)
        assertContrast("jaune sur la planche", ProuePalette.FRIEZE, ProuePalette.WOOD_RAISED)
    }

    @Test
    fun `les quatre couleurs de la planche sont celles de la direction artistique`() {
        assertEquals(0xFF0E6BA8L, ProuePalette.HULL)
        assertEquals(0xFFF2C230L, ProuePalette.FRIEZE)
        assertEquals(0xFFD7392FL, ProuePalette.RED)
        assertEquals(0xFF3A2A1CL, ProuePalette.WOOD)
    }

    private companion object {
        const val TEXT = 4.5
    }
}
