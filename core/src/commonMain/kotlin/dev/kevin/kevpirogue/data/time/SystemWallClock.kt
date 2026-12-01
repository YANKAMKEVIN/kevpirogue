package dev.kevin.kevpirogue.data.time

import dev.kevin.kevpirogue.domain.repository.WallClock
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Heure du téléphone. */
class SystemWallClock : WallClock {
    @OptIn(ExperimentalTime::class)
    override fun millis(): Long = Clock.System.now().toEpochMilliseconds()
}
