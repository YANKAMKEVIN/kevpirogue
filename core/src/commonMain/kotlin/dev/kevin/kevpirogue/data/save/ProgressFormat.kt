package dev.kevin.kevpirogue.data.save

import dev.kevin.kevpirogue.domain.campaign.FreeRace
import dev.kevin.kevpirogue.domain.model.DailyProgress
import dev.kevin.kevpirogue.domain.model.GameSettings
import dev.kevin.kevpirogue.domain.model.Opponent
import dev.kevin.kevpirogue.domain.model.Progress
import dev.kevin.kevpirogue.domain.model.RaceSetup
import dev.kevin.kevpirogue.domain.model.SavedRace
import dev.kevin.kevpirogue.domain.rules.Dice
import dev.kevin.kevpirogue.domain.session.ActionCodec
import dev.kevin.kevpirogue.domain.session.SavedRun
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Format de la sauvegarde (version 1). Chaque champ est relu avec tolérance : une valeur absente
 * ou abîmée reprend sa valeur par défaut, jamais de plantage.
 */
object ProgressFormat : SaveFormat<Progress> {
    override val version: Int = 1

    override val migrations: Map<Int, (JsonObject) -> JsonObject> = emptyMap()

    private const val MAX_LEVEL = 100_000L
    private const val MAX_ACTIONS = 4_000
    private const val MAX_COUNT = 999_999L
    private const val MAX_FACES = 1_000_000_000L
    private const val MAX_DAY = 1_000_000L
    private const val MAX_SEED = 1_000_000_000_000L
    private const val MAX_WRITES = 1_000_000_000_000L

    override fun default(): Progress = Progress()

    override fun sanitize(raw: JsonObject): Progress {
        val defaults = Progress()
        val level = Lenient.int(raw["level"], 1, MAX_LEVEL, 1).toInt()
        val stars =
            (raw["stars"] as? JsonArray)
                .orEmpty()
                .map { Lenient.int(it, 1, 3, 1).toInt() }
                .take(level - 1)
        val settings = raw["settings"] as? JsonObject
        val daily = raw["daily"] as? JsonObject
        val faces = (raw["faces"] as? JsonArray).orEmpty().map { Lenient.int(it, 0, MAX_FACES, 0) }
        val progress =
            Progress(
                level = level,
                // Les étoiles manquantes (sauvegarde tronquée) valent une étoile : le défi reste gagné.
                stars = stars + List(level - 1 - stars.size) { 1 },
                run = run(raw["run"]),
                daily =
                    DailyProgress(
                        runDay = Lenient.int(daily?.get("runDay"), 0, MAX_DAY, 0),
                        run = run(daily?.get("run")),
                        lastWin = Lenient.int(daily?.get("lastWin"), -1, MAX_DAY, -1),
                        streak = Lenient.int(daily?.get("streak"), 0, MAX_COUNT, 0).toInt(),
                        bestStreak = Lenient.int(daily?.get("bestStreak"), 0, MAX_COUNT, 0).toInt(),
                    ),
                race = race(raw["race"]),
                solo = setup(raw["solo"], defaults.solo),
                duo = setup(raw["duo"], defaults.duo),
                hull = Lenient.int(raw["hull"], 0, FreeRace.HULLS - 1L, 0).toInt(),
                raceWins = Lenient.int(raw["raceWins"], 0, MAX_COUNT, 0).toInt(),
                racePlayed = Lenient.int(raw["racePlayed"], 0, MAX_COUNT, 0).toInt(),
                faces = if (faces.size == Dice.FACES) faces else defaults.faces,
                settings =
                    GameSettings(
                        music = Lenient.num(settings?.get("music"), 0.0, 1.0, defaults.settings.music),
                        sfx = Lenient.num(settings?.get("sfx"), 0.0, 1.0, defaults.settings.sfx),
                        haptics = Lenient.bool(settings?.get("haptics"), defaults.settings.haptics),
                    ),
                writes = Lenient.int(raw["writes"], 0, MAX_WRITES, 0),
            )
        return progress.copy(
            raceWins = progress.raceWins.coerceAtMost(progress.racePlayed),
            hull = progress.hull.coerceAtMost(FreeRace.hullsOpen(progress.won) - 1),
        )
    }

    private fun run(e: JsonElement?): SavedRun? {
        val o = e as? JsonObject ?: return null
        val actions =
            (o["actions"] as? JsonArray)
                ?.mapNotNull { Lenient.integer(it)?.toInt()?.takeIf { code -> ActionCodec.decode(code) != null } }
                .orEmpty()
        val hints = Lenient.int(o["hints"], 0, MAX_COUNT, 0).toInt()
        if (actions.size > MAX_ACTIONS || (actions.isEmpty() && hints == 0)) return null
        return SavedRun(actions, hints)
    }

    private fun setup(
        e: JsonElement?,
        fallback: RaceSetup,
        free: Boolean = false,
    ): RaceSetup {
        val o = e as? JsonObject ?: return fallback
        val opponents =
            (o["opponents"] as? JsonArray)
                ?.mapNotNull { name -> Lenient.string(name)?.let { s -> Opponent.entries.firstOrNull { it.name == s } } }
                ?: fallback.opponents
        val raw =
            RaceSetup(
                opponents = opponents,
                // Les réglages « seul » et « à deux » gardent leur nature ; seule la course en cours dit la sienne.
                duo = if (free) Lenient.bool(o["duo"], fallback.duo) else fallback.duo,
                pirogues =
                    Lenient
                        .int(
                            o["pirogues"],
                            RaceSetup.SHORT.toLong(),
                            RaceSetup.LONG.toLong(),
                            fallback.pirogues.toLong(),
                        ).toInt(),
            )
        return FreeRace.normalize(raw)
    }

    private fun race(e: JsonElement?): SavedRace? {
        val o = e as? JsonObject ?: return null
        val run = run(o["run"]) ?: return null
        val setup = setup(o["setup"], RaceSetup(), free = true)
        val seed = Lenient.integer(o["seed"])?.takeIf { it in 0..MAX_SEED } ?: return null
        return SavedRace(setup, seed, run)
    }

    override fun encode(data: Progress): String =
        buildJsonObject {
            put("version", version)
            put("level", data.level)
            put("stars", JsonArray(data.stars.map { JsonPrimitive(it) }))
            data.run?.let { put("run", encodeRun(it)) }
            put(
                "daily",
                buildJsonObject {
                    put("runDay", data.daily.runDay)
                    data.daily.run?.let { put("run", encodeRun(it)) }
                    put("lastWin", data.daily.lastWin)
                    put("streak", data.daily.streak)
                    put("bestStreak", data.daily.bestStreak)
                },
            )
            data.race?.let { r ->
                put(
                    "race",
                    buildJsonObject {
                        put("setup", encodeSetup(r.setup))
                        put("seed", r.seed)
                        put("run", encodeRun(r.run))
                    },
                )
            }
            put("solo", encodeSetup(data.solo))
            put("duo", encodeSetup(data.duo))
            put("hull", data.hull)
            put("raceWins", data.raceWins)
            put("racePlayed", data.racePlayed)
            put("faces", buildJsonArray { data.faces.forEach { add(JsonPrimitive(it)) } })
            put(
                "settings",
                buildJsonObject {
                    put("music", data.settings.music)
                    put("sfx", data.settings.sfx)
                    put("haptics", data.settings.haptics)
                },
            )
            put("writes", data.writes)
        }.toString()

    private fun encodeRun(run: SavedRun): JsonObject =
        buildJsonObject {
            put("actions", buildJsonArray { run.actions.forEach { add(JsonPrimitive(it)) } })
            put("hints", run.hints)
        }

    private fun encodeSetup(setup: RaceSetup): JsonObject =
        buildJsonObject {
            put("opponents", buildJsonArray { setup.opponents.forEach { add(JsonPrimitive(it.name)) } })
            put("duo", setup.duo)
            put("pirogues", setup.pirogues)
        }
}
