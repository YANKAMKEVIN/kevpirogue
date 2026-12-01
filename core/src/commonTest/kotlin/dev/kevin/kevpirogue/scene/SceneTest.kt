package dev.kevin.kevpirogue.scene

import dev.kevin.kevpirogue.domain.model.Camp
import dev.kevin.kevpirogue.domain.model.RaceEvent
import dev.kevin.kevpirogue.domain.rules.Track
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SceneTest {
    private val timing = Timing(rollMs = 500, stepMs = 100, launchMs = 300, backMs = 400, flashMs = 800)

    @Test
    fun `le de roule puis la pirogue glisse case apres case`() {
        val scene = RaceScene(timing)
        assertNull(scene.die(0))
        val cues = scene.apply(listOf(RaceEvent.Rolled(0, 3, 0), RaceEvent.Moved(0, 1, 5, 8)), now = 1_000)
        assertEquals(listOf(CueKind.ROLL, CueKind.STEP, CueKind.STEP, CueKind.STEP), cues.map { it.kind })
        assertEquals(listOf(1_000L, 1_500L, 1_600L, 1_700L), cues.map { it.at })
        assertEquals(listOf(0, 0, 1, 2), cues.map { it.step })
        assertEquals(1_800, scene.settleAt)
        assertTrue(scene.animating(1_799))
        assertFalse(scene.animating(1_800))
        val rolling = scene.die(1_200)!!
        assertTrue(rolling.rolling)
        assertTrue(rolling.face in 1..6)
        assertEquals(DieView(3, 0, false, 1f), scene.die(1_600))
        // La pirogue attend au départ que le dé soit posé, glisse, puis se repose.
        assertEquals(Pose.At(5), scene.pose(0, 1, 8, 1_100))
        assertEquals(Pose.Gliding(5, 8, 0.5f), scene.pose(0, 1, 8, 1_650))
        assertEquals(Pose.At(8), scene.pose(0, 1, 8, 2_000))
        assertEquals(Pose.At(2), scene.pose(1, 0, 2, 1_650))
    }

    @Test
    fun `une sortie - une prise et une arrivee s'enchainent`() {
        val scene = RaceScene(timing)
        val cues =
            scene.apply(
                listOf(
                    RaceEvent.Moved(0, 0, Track.HOME, 0),
                    RaceEvent.Captured(1, 0, 20, 0),
                    RaceEvent.Arrived(0, 0),
                    RaceEvent.Won(0),
                ),
                now = 0,
            )
        assertEquals(listOf(CueKind.LAUNCH, CueKind.CAPTURE, CueKind.ARRIVE), cues.map { it.kind })
        assertEquals(listOf(0L, 300L, 500L), cues.map { it.at })
        assertEquals(Pose.Gliding(Track.HOME, 0, 0.5f), scene.pose(0, 0, 0, 150))
        assertEquals(Pose.At(20), scene.pose(1, 0, Track.HOME, 100))
        assertEquals(Pose.Sinking(20, 0.5f), scene.pose(1, 0, Track.HOME, 500))
        assertEquals(700, scene.settleAt)
    }

    @Test
    fun `les bulles se montrent puis s'effacent et les gestes font la queue`() {
        val scene = RaceScene(timing)
        scene.apply(listOf(RaceEvent.Rolled(0, 6, 0), RaceEvent.NoMove(0, 6), RaceEvent.Again(0)), now = 0)
        assertEquals(Flash(FlashKind.AGAIN, 0, 0f), scene.flash(900))
        assertNull(scene.flash(1_700))
        assertEquals(1_300, scene.settleAt)
        val later = scene.apply(listOf(RaceEvent.Rolled(0, 6, 1), RaceEvent.ThirdSix(0)), now = 100)
        assertEquals(1_300, later.first().at)
        assertEquals(CueKind.THIRD_SIX, later.last().kind)
        assertEquals(FlashKind.THIRD_SIX, scene.flash(1_900)?.kind)
        scene.reset()
        assertNull(scene.die(5_000))
        assertNull(scene.flash(1_900))
        assertFalse(scene.animating(0))
    }

    @Test
    fun `en mode rapide tout est deja pose`() {
        val scene = RaceScene(Timing.INSTANT)
        scene.apply(listOf(RaceEvent.Rolled(0, 2, 0), RaceEvent.Moved(0, 0, 3, 5)), now = 10)
        assertFalse(scene.animating(10))
        assertEquals(DieView(2, 0, false, 1f), scene.die(10))
        assertEquals(Pose.At(5), scene.pose(0, 0, 5, 10))
    }

    @Test
    fun `la boucle fait le tour du plateau sans saut`() {
        val g = BoardGeometry(400f, 600f, minTarget = 50f)
        var previous = g.loop(0f).at
        var longest = 0f
        for (k in 1..400) {
            val p = g.loop(k / 10f).at
            longest = maxOf(longest, (p - previous).length)
            assertTrue(p.x in 0f..400f && p.y in 0f..600f)
            previous = p
        }
        assertTrue(longest < g.step * 0.3f, "saut de $longest")
        assertTrue(abs((g.loop(40f).at - g.loop(0f).at).length) < 0.01f)
        assertTrue(abs((g.loop(-1f).at - g.loop(39f).at).length) < 0.01f)
    }

    @Test
    fun `chaque camp part de son coin et le joueur est en bas a gauche`() {
        val g = BoardGeometry(400f, 600f)
        val etoile = g.startCorner(Camp.ETOILE)
        assertTrue(etoile.x < g.center.x && etoile.y > g.center.y)
        val poisson = g.startCorner(Camp.POISSON)
        assertTrue(poisson.x > g.center.x && poisson.y < g.center.y)
        val lune = g.startCorner(Camp.LUNE)
        assertTrue(lune.x > g.center.x && lune.y > g.center.y)
        // Le joueur part vers la droite, le long du bas.
        assertTrue(g.loop(1f).at.x > etoile.x)
        for (camp in Camp.entries) {
            assertTrue((g.village(camp) - g.center).length < (g.startCorner(camp) - g.center).length)
            val slots = (0 until 4).map { g.villageSlot(camp, it, 4).at }
            assertEquals(4, slots.distinct().size)
        }
    }

    @Test
    fun `la remontee mene du coin a l'ile`() {
        val g = BoardGeometry(400f, 600f)
        for (camp in Camp.entries) {
            val distances = (1..Track.CHANNEL).map { (g.channel(camp, it).at - g.center).length }
            assertEquals(distances.sortedDescending(), distances)
            assertTrue(distances.last() > g.island)
            val finish = g.path(camp, Track.FINISH.toFloat(), 0, 2).at
            assertTrue((finish - g.center).length < distances.last())
            assertEquals(g.channel(camp, 1).at, g.path(camp, (Track.LAST_LOOP + 1).toFloat()).at)
            val between = g.path(camp, Track.LAST_LOOP + 1.5f).at
            assertTrue((between - g.center).length < distances.first())
            assertEquals(g.loop(Track.startSquare(camp) + 12f), g.path(camp, 12f))
            assertEquals(g.loop(Track.startSquare(camp).toFloat()), g.path(camp, -1f))
        }
    }

    @Test
    fun `les cibles tactiles ne sont jamais trop petites`() {
        val g = BoardGeometry(300f, 400f, minTarget = 132f)
        val area = g.target(Pt(50f, 50f))
        assertEquals(132f, area.w)
        assertTrue(area.contains(Pt(50f, 50f)))
        assertFalse(area.contains(Pt(200f, 50f)))
        assertEquals(Pt(50f, 50f), area.center)
        assertTrue(g.dieArea.w >= 132f)
        assertTrue(g.dieArea.contains(g.center))
        assertTrue(g.pirogue > 0f && g.die > 0f && g.river > 0f)
    }

    @Test
    fun `un toucher entre deux cibles qui se chevauchent va a la plus proche`() {
        // Deux pirogues sur des cases voisines (défi 4) : le centre de l'une est dans la cible de l'autre.
        val g = BoardGeometry(360f, 556f, minTarget = 46f)
        val a = g.target(Pt(71.4f, 521.9f))
        val b = g.target(Pt(48.5f, 507.5f))
        val targets = listOf("a" to a, "b" to b, "de" to g.dieArea)
        assertTrue(b.contains(a.center))
        assertEquals("a", Area.nearest(a.center, targets))
        assertEquals("b", Area.nearest(b.center, targets))
        assertEquals("de", Area.nearest(g.center, targets))
        assertNull(Area.nearest(Pt(0f, 0f), targets))
    }

    @Test
    fun `les pirogues posees ensemble s'ecartent`() {
        val g = BoardGeometry(400f, 600f)
        val b = g.loop(5f)
        assertEquals(b, g.spread(b, 0, 1))
        val a = g.spread(b, 0, 2).at
        val c = g.spread(b, 1, 2).at
        assertTrue((a - c).length > 0f)
        assertTrue((b.at - Pt.lerp(a, c, 0.5f)).length < 1e-3f)
    }

    @Test
    fun `outils de trace`() {
        assertEquals(0f, Pt.heading(Pt(1f, 0f)))
        assertEquals(90f, Pt.heading(Pt(0f, 1f)))
        assertEquals(Pt(0f, 0f), Pt(0f, 0f).unit())
        assertEquals(1f, Pt(3f, 4f).unit().length, 1e-5f)
        assertEquals(0f, BoardGeometry.easeOut(0f))
        assertEquals(1f, BoardGeometry.easeOut(1f))
        assertEquals(0.5f, BoardGeometry.easeInOut(0.5f))
        assertEquals(1f, BoardGeometry.easeInOut(1f))
        assertTrue(abs(BoardGeometry.headingVector(90f).y - 1f) < 1e-5f)
        val line = Segment.Line(Pt(0f, 0f), Pt(0f, 0f))
        assertEquals(Pt(0f, 0f), line.at(3f).at)
        val arc = Segment.Arc(Pt(0f, 0f), 0f, 0.0, 1.0)
        assertEquals(0f, arc.length)
        assertEquals(Pt(0f, 0f), arc.at(1f).at)
        val poly = Polyline(listOf(Segment.Line(Pt(0f, 0f), Pt(10f, 0f))))
        assertEquals(Pt(10f, 0f), poly.at(99f).at)
    }
}
