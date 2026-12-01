package dev.kevin.kevpirogue.data

import dev.kevin.kevpirogue.data.repository.ProgressRepositoryImpl
import dev.kevin.kevpirogue.data.repository.SAVE_KEY
import dev.kevin.kevpirogue.data.save.ProgressFormat
import dev.kevin.kevpirogue.data.time.SystemCalendar
import dev.kevin.kevpirogue.data.time.SystemWallClock
import dev.kevin.kevpirogue.domain.model.DailyProgress
import dev.kevin.kevpirogue.domain.model.GameSettings
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.model.SavedRace
import dev.kevin.kevpirogue.domain.session.SavedRun
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.SaveSource
import dev.kevin.kit.save.VersionedSave
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SaveTest {
    private val full =
        Progress(
            level = 14,
            stars = List(13) { 1 + it % 3 },
            run = SavedRun(listOf(0, 1, 0, 2), hints = 2),
            daily = DailyProgress(runDay = 20_800, run = SavedRun(listOf(0)), lastWin = 20_799, streak = 4, bestStreak = 9),
            race = SavedRace(RaceSetup(listOf(Opponent.FATOU), duo = true, pirogues = 4), 123_456, SavedRun(listOf(0, 3))),
            solo = RaceSetup(listOf(Opponent.SEKOU, Opponent.ADJOA), pirogues = 4),
            duo = RaceSetup(listOf(Opponent.YAYA), duo = true),
            hull = 1,
            raceWins = 3,
            racePlayed = 7,
            faces = listOf(10L, 11L, 12L, 13L, 14L, 15L),
            settings = GameSettings(music = 0.0, sfx = 0.5, haptics = false),
            writes = 12,
        )

    private fun parse(json: String): JsonObject = VersionedSave.JSON.parseToJsonElement(json).jsonObject

    private fun read(json: String): Progress = ProgressFormat.sanitize(parse(json))

    @Test
    fun `l'aller retour conserve tout`() {
        assertEquals(full, read(ProgressFormat.encode(full)))
        assertEquals(Progress(), read(ProgressFormat.encode(Progress())))
    }

    @Test
    fun `le format est stable octet pour octet`() {
        assertEquals(
            """{"version":1,"level":1,"stars":[],"daily":{"runDay":0,"lastWin":-1,"streak":0,"bestStreak":0},""" +
                """"solo":{"opponents":["YAYA"],"duo":false,"pirogues":2},"duo":{"opponents":[],"duo":true,"pirogues":2},""" +
                """"hull":0,"raceWins":0,"racePlayed":0,"faces":[0,0,0,0,0,0],""" +
                """"settings":{"music":0.45,"sfx":0.8,"haptics":true},"writes":0}""",
            ProgressFormat.encode(Progress()),
        )
    }

    @Test
    fun `une sauvegarde abimee reprend les valeurs par defaut champ par champ`() {
        val p =
            read(
                """{"level":"x","stars":[3,9,"a"],"run":{"actions":[1,"z",99,2.5,0],"hints":-4},"daily":7,""" +
                    """"solo":{"opponents":["KOFI",3,"ADJOA"],"duo":true,"pirogues":9},"duo":"x","hull":99,""" +
                    """"raceWins":12,"racePlayed":5,"faces":[1,2],""" +
                    """"settings":{"music":3,"sfx":"fort","haptics":"oui"},"writes":-1}""",
            )
        assertEquals(1, p.level)
        assertEquals(emptyList(), p.stars)
        assertEquals(SavedRun(listOf(1, 0), 0), p.run)
        assertEquals(DailyProgress(), p.daily)
        assertEquals(RaceSetup(listOf(Opponent.ADJOA), duo = false, pirogues = RaceSetup.LONG), p.solo)
        assertEquals(RaceSetup.DUO, p.duo)
        assertEquals(0, p.hull)
        assertEquals(5, p.raceWins)
        assertEquals(Progress().faces, p.faces)
        assertEquals(GameSettings(music = 1.0), p.settings)
        assertEquals(0, p.writes)
    }

    @Test
    fun `les etoiles suivent toujours le nombre de defis gagnes`() {
        val missing = read("""{"level":5,"stars":[3]}""")
        assertEquals(listOf(3, 1, 1, 1), missing.stars)
        val extra = read("""{"level":2,"stars":[2,3,3]}""")
        assertEquals(listOf(2), extra.stars)
        assertEquals(1, extra.won)
        assertEquals(2, extra.totalStars)
    }

    @Test
    fun `une partie en cours vide ou trop longue est ignoree`() {
        assertNull(read("""{"run":{"actions":[]}}""").run)
        assertNull(read("""{"run":{"actions":[${List(4_001) { 0 }.joinToString(",")}]}}""").run)
        assertNull(read("""{"run":[1,2]}""").run)
        assertEquals(SavedRun(emptyList(), 1), read("""{"run":{"actions":[],"hints":1}}""").run)
    }

    @Test
    fun `une course libre abimee est oubliee`() {
        assertNull(read("""{"race":{"setup":{},"seed":5}}""").race)
        assertNull(read("""{"race":{"setup":{},"seed":-5,"run":{"actions":[0]}}}""").race)
        assertNull(read("""{"race":{"setup":{},"seed":1.5,"run":{"actions":[0]}}}""").race)
        assertNull(read("""{"race":3}""").race)
        val race = read("""{"race":{"setup":{"opponents":[],"duo":true},"seed":5,"run":{"actions":[0]}}}""").race
        assertEquals(SavedRace(RaceSetup.DUO, 5, SavedRun(listOf(0))), race)
    }

    @Test
    fun `le motif de coque reste parmi ceux ouverts`() {
        assertEquals(0, read("""{"level":3,"hull":2}""").hull)
        assertEquals(2, read("""{"level":21,"hull":2}""").hull)
    }

    @Test
    fun `le depot ecrit a chaque changement et relit au demarrage`() {
        val store = MemoryStore()
        val repo = ProgressRepositoryImpl(store)
        assertEquals(SaveSource.FRESH, repo.source)
        assertTrue(repo.update { it.copy(level = 7, stars = List(6) { 3 }) })
        assertEquals(1, repo.progress.value.writes)
        val again = ProgressRepositoryImpl(store)
        assertEquals(SaveSource.MAIN, again.source)
        assertEquals(7, again.progress.value.level)
        assertEquals(18, again.progress.value.totalStars)
    }

    @Test
    fun `une sauvegarde corrompue retombe sur la copie de secours`() {
        val store = MemoryStore()
        val repo = ProgressRepositoryImpl(store)
        repo.update { it.copy(level = 3, stars = listOf(3, 3)) }
        repo.update { it.copy(level = 4, stars = listOf(3, 3, 2)) }
        store.write(SAVE_KEY, """{"sum":"00000000","data":"{}"}""")
        val again = ProgressRepositoryImpl(store)
        assertEquals(SaveSource.BACKUP, again.source)
        assertEquals(3, again.progress.value.level)
    }

    @Test
    fun `une sauvegarde d'une version plus recente n'est pas lue`() {
        val store = MemoryStore()
        store.write(SAVE_KEY, VersionedSave.envelope("""{"version":9,"level":30}"""))
        val repo = ProgressRepositoryImpl(store)
        assertEquals(SaveSource.FRESH, repo.source)
        assertEquals(1, repo.progress.value.level)
        store.write(SAVE_KEY, "pas du json")
        assertEquals(SaveSource.FRESH, ProgressRepositoryImpl(store).source)
    }

    @Test
    fun `effacer repart de zero`() {
        val store = MemoryStore()
        val repo = ProgressRepositoryImpl(store)
        repo.update { it.copy(level = 3, stars = listOf(3, 3)) }
        repo.reset()
        assertEquals(Progress(), repo.progress.value)
        assertEquals(SaveSource.FRESH, ProgressRepositoryImpl(store).source)
    }

    @Test
    fun `le calendrier et l'horloge du telephone donnent des valeurs plausibles`() {
        // Entre 2025 et 2100, en jours puis en millisecondes depuis 1970.
        assertTrue(SystemCalendar().today() in 20_089L..47_482L)
        assertTrue(SystemWallClock().millis() in 1_735_689_600_000L..4_102_444_800_000L)
    }
}
