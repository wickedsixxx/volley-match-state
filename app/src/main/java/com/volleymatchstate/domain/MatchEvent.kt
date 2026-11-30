package com.volleymatchstate.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Everything the scorer can do. A match is stored as its config plus the list of events. */
@Serializable
sealed interface MatchEvent {
    @Serializable
    @SerialName("point")
    data class Point(val team: TeamId) : MatchEvent

    @Serializable
    @SerialName("substitution")
    data class Substitution(val team: TeamId, val slotIndex: Int, val incoming: Int) : MatchEvent

    /** The libero replaces the back-row middle blocker. */
    @Serializable
    @SerialName("liberoIn")
    data class LiberoIn(val team: TeamId, val number: Int? = null) : MatchEvent

    @Serializable
    @SerialName("liberoOut")
    data class LiberoOut(val team: TeamId) : MatchEvent

    /** [starters] is empty (positions only) or holds six numbers for court positions 1..6. */
    @Serializable
    @SerialName("lineup")
    data class Lineup(
        val team: TeamId,
        val system: RotationSystem,
        val setterStart: Int,
        val starters: List<Int> = emptyList(),
    ) : MatchEvent

    @Serializable
    @SerialName("firstServer")
    data class FirstServer(val team: TeamId) : MatchEvent

    @Serializable
    @SerialName("swapSides")
    data object SwapSides : MatchEvent

    @Serializable
    @SerialName("nextSet")
    data object NextSet : MatchEvent
}
