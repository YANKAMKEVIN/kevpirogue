package dev.kevin.kevpirogue.style

import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.style.ColorScience.Vision
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaletteTest {
    private fun assertContrast(
        fg: Long,
        bg: Long,
        min: Double = 4.5,
    ) {
        val c = ColorScience.contrast(fg, bg)
        assertTrue(c >= min, "contraste ${fg.toString(16)} sur ${bg.toString(16)} : $c")
    }

    @Test
    fun `l'encre brune se lit sur le creme et le papier`() {
        for (bg in listOf(Palette.SAND, Palette.SAND_DEEP, Palette.PAPER, Palette.ISLAND)) {
            assertContrast(Palette.INK, bg)
            assertContrast(Palette.INK_SOFT, bg)
        }
    }

    @Test
    fun `le blanc se lit sur la couleur d'action et l'action sur le creme`() {
        assertContrast(Palette.WHITE, Palette.ACTION)
        assertContrast(Palette.WHITE, Palette.ACTION_DEEP)
        assertContrast(Palette.ACTION, Palette.SAND)
        assertContrast(Palette.WHITE, Palette.DANGER)
    }

    @Test
    fun `la nuance sombre de chaque camp se lit sur le papier et sur sa coque`() {
        for (camp in Camp.entries) {
            assertContrast(Palette.deep(camp), Palette.PAPER)
            assertContrast(Palette.deep(camp), Palette.hull(camp), 1.5)
        }
    }

    @Test
    fun `les camps et l'action restent distincts pour tous les regards`() {
        val colors = Camp.entries.map { Palette.hull(it) } + Palette.ACTION
        for (vision in Vision.entries) {
            for (i in colors.indices) {
                for (j in i + 1 until colors.size) {
                    val d = ColorScience.distance(colors[i], colors[j], vision)
                    assertTrue(d >= 10.0, "$vision : ${colors[i].toString(16)} / ${colors[j].toString(16)} = $d")
                }
            }
        }
    }

    @Test
    fun `les coques se detachent de l'eau`() {
        for (camp in Camp.entries) {
            assertTrue(ColorScience.distance(Palette.hull(camp), Palette.WATER) >= 20.0, camp.name)
        }
    }

    @Test
    fun `les mesures de couleur sont justes aux bornes`() {
        assertEquals(21.0, ColorScience.contrast(0xFF000000L, 0xFFFFFFFFL), 0.01)
        assertEquals(1.0, ColorScience.contrast(Palette.SAND, Palette.SAND), 1e-9)
        assertEquals(0.0, ColorScience.distance(Palette.ACTION, Palette.ACTION, Vision.TRITAN), 1e-9)
        assertEquals(1.0, ColorScience.luminance(0xFFFFFFFFL), 1e-6)
    }
}
