package com.volleymatchstate.domain

enum class CourtRole {
    SETTER,
    SETTER_1,
    SETTER_2,
    OUTSIDE_1,
    OUTSIDE_2,
    MIDDLE_1,
    MIDDLE_2,
    OPPOSITE;

    val isSetter: Boolean get() = this == SETTER || this == SETTER_1 || this == SETTER_2
    val isMiddle: Boolean get() = this == MIDDLE_1 || this == MIDDLE_2
}

data class CourtPlayer(
    val courtPosition: Int,
    val slotIndex: Int,
    val role: CourtRole,
    val slot: LineupSlot,
    val libero: LiberoOnCourt? = null,
) {
    val isFrontRow: Boolean get() = courtPosition in 2..4
    val isLibero: Boolean get() = libero != null

    /** Jersey number of whoever is physically on court, if known. */
    val number: Int? get() = if (libero != null) libero.number else slot.playerOnCourt
}

object Rotation {
    /** Roles in court position order 1..6, with the (first) setter in position 1. */
    private val fiveOne = listOf(
        CourtRole.SETTER, CourtRole.OUTSIDE_1, CourtRole.MIDDLE_2,
        CourtRole.OPPOSITE, CourtRole.OUTSIDE_2, CourtRole.MIDDLE_1,
    )
    private val fourTwo = listOf(
        CourtRole.SETTER_1, CourtRole.OUTSIDE_1, CourtRole.MIDDLE_2,
        CourtRole.SETTER_2, CourtRole.OUTSIDE_2, CourtRole.MIDDLE_1,
    )

    /** Role of the player who starts the set in [startPosition]. */
    fun roleAtStart(system: RotationSystem, setterStart: Int, startPosition: Int): CourtRole {
        val pattern = if (system == RotationSystem.FIVE_ONE) fiveOne else fourTwo
        return pattern[Math.floorMod(startPosition - setterStart, COURT_SIZE)]
    }

    /** Slot index currently standing in [courtPosition]; players move 2 -> 1 -> 6 -> 5. */
    fun slotIndexAt(courtPosition: Int, rotations: Int): Int =
        (courtPosition - 1 + rotations) % COURT_SIZE

    fun courtPositionOf(slotIndex: Int, rotations: Int): Int =
        Math.floorMod(slotIndex - rotations, COURT_SIZE) + 1

    /** Players currently on court, ordered by court position 1..6. */
    fun court(team: TeamSetState): List<CourtPlayer> = (1..COURT_SIZE).map { position ->
        val index = slotIndexAt(position, team.rotations)
        CourtPlayer(
            courtPosition = position,
            slotIndex = index,
            role = roleAtStart(team.system, team.setterStart, index + 1),
            slot = team.slots[index],
            libero = team.libero?.takeIf { it.slotIndex == index },
        )
    }
}
