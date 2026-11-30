package com.volleymatchstate.domain

import kotlinx.serialization.Serializable

const val COURT_SIZE = 6
const val MAX_SUBSTITUTIONS_PER_SET = 6
val JERSEY_NUMBERS = 1..99

@Serializable
enum class TeamId {
    A, B;

    val opponent: TeamId get() = if (this == A) B else A
}

@Serializable
enum class RotationSystem(val label: String) {
    FIVE_ONE("5-1"),
    FOUR_TWO("4-2"),
}

@Serializable
enum class PlayerPosition {
    SETTER,
    OUTSIDE,
    MIDDLE,
    OPPOSITE,
    LIBERO,
}

@Serializable
data class Player(val number: Int, val position: PlayerPosition? = null)

@Serializable
data class TeamSetup(
    val name: String,
    val system: RotationSystem = RotationSystem.FIVE_ONE,
    val roster: List<Player> = emptyList(),
)

@Serializable
data class MatchConfig(
    val teamA: TeamSetup,
    val teamB: TeamSetup,
    val bestOf: Int = 5,
    val firstServer: TeamId = TeamId.A,
) {
    val setsToWin: Int get() = bestOf / 2 + 1

    fun team(id: TeamId): TeamSetup = if (id == TeamId.A) teamA else teamB

    /** Replaces blank team names. */
    fun withDefaultNames(nameA: String, nameB: String): MatchConfig = copy(
        teamA = teamA.copy(name = teamA.name.trim().ifEmpty { nameA }),
        teamB = teamB.copy(name = teamB.name.trim().ifEmpty { nameB }),
    )
}

/** Values for both teams, addressed by [TeamId]. */
data class PerTeam<T>(val a: T, val b: T) {
    operator fun get(id: TeamId): T = if (id == TeamId.A) a else b

    fun with(id: TeamId, value: T): PerTeam<T> =
        if (id == TeamId.A) copy(a = value) else copy(b = value)
}

/**
 * One starting position of a set. The slot follows its players through all rotations.
 *
 * [starter] is the player of the starting line-up, [substitute] the only player
 * who has been paired with that starter in this set.
 */
data class LineupSlot(
    val starter: Int? = null,
    val substitute: Int? = null,
    val starterReturned: Boolean = false,
) {
    val isSubstituteOnCourt: Boolean get() = substitute != null && !starterReturned
    val playerOnCourt: Int? get() = if (isSubstituteOnCourt) substitute else starter

    /** No further substitution is possible once the starter has come back. */
    val isClosed: Boolean get() = starterReturned
}

/** A libero standing in for the player of [slotIndex]; [number] is null without a roster. */
data class LiberoOnCourt(val slotIndex: Int, val number: Int? = null)

data class TeamSetState(
    val system: RotationSystem,
    /** Court position (1..6) of the (first) setter in the starting line-up. */
    val setterStart: Int = 1,
    /** Index 0 is the player who starts in court position 1. */
    val slots: List<LineupSlot> = List(COURT_SIZE) { LineupSlot() },
    val rotations: Int = 0,
    val substitutionCount: Int = 0,
    val libero: LiberoOnCourt? = null,
    /** Rallies played in the set when the scorer last brought the libero in or out. */
    val liberoReplacedAtRally: Int? = null,
) {
    val hasCompleteLineup: Boolean get() = slots.all { it.starter != null }
}

data class SetResult(val setNumber: Int, val pointsA: Int, val pointsB: Int) {
    val winner: TeamId get() = if (pointsA > pointsB) TeamId.A else TeamId.B
}

data class MatchState(
    val config: MatchConfig,
    val setNumber: Int,
    val points: PerTeam<Int>,
    val teams: PerTeam<TeamSetState>,
    val firstServerOfSet: TeamId,
    val servingTeam: TeamId,
    val leftTeam: TeamId,
    val completedSets: List<SetResult> = emptyList(),
    val isSetFinished: Boolean = false,
    val courtSwitchedInDecidingSet: Boolean = false,
) {
    val ralliesPlayed: Int get() = points.a + points.b
    val rightTeam: TeamId get() = leftTeam.opponent
    val isDecidingSet: Boolean get() = setNumber == config.bestOf
    val targetPoints: Int get() = if (isDecidingSet) 15 else 25
    val isMatchFinished: Boolean
        get() = TeamId.entries.any { setsWon(it) >= config.setsToWin }

    fun setsWon(id: TeamId): Int = completedSets.count { it.winner == id }
}
