package com.volleymatchstate.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LiberoTest {
    private val config = MatchConfig(TeamSetup("A"), TeamSetup("B"))

    /** Team A serves, so team B receives with its back-row middle in position 6. */
    private val start = MatchEngine.start(config)

    private fun MatchState.send(event: MatchEvent): MatchState =
        when (val result = MatchEngine.apply(this, event)) {
            is EventResult.Accepted -> result.state
            is EventResult.Rejected -> throw AssertionError("${result.violation}")
        }

    private fun MatchState.violation(event: MatchEvent): RuleViolation =
        (MatchEngine.apply(this, event) as EventResult.Rejected).violation

    private fun MatchState.point(team: TeamId) = send(MatchEvent.Point(team))

    private fun MatchState.liberoPosition(id: TeamId): Int? =
        Rotation.court(teams[id]).find { it.isLibero }?.courtPosition

    @Test
    fun liberoReplacesTheBackRowMiddle() {
        val state = start.send(MatchEvent.LiberoIn(TeamId.B))
        assertEquals(6, state.liberoPosition(TeamId.B))
        val replaced = Rotation.court(state.teams.b).single { it.isLibero }
        assertEquals(CourtRole.MIDDLE_1, replaced.role)
        assertEquals(0, state.teams.b.substitutionCount)
    }

    @Test
    fun aBackRowMiddleExistsInEveryRotation() {
        for (system in RotationSystem.entries) {
            for (setter in 1..COURT_SIZE) {
                for (rotation in 0 until COURT_SIZE) {
                    val team = TeamSetState(system, setter, rotations = rotation)
                    assertNotNull(LiberoRules.backRowMiddle(team))
                }
            }
        }
    }

    @Test
    fun liberoLeavesWhenRotatingToTheFrontRow() {
        val entered = start.send(MatchEvent.LiberoIn(TeamId.B)).point(TeamId.B)
        assertEquals(5, entered.liberoPosition(TeamId.B))
        val rotated = entered.point(TeamId.A).point(TeamId.B)
        assertNull(rotated.teams.b.libero)
    }

    @Test
    fun liberoCannotReplaceTheServer() {
        // After one rotation of A, its middle blocker stands in position 1 for the next serve.
        var state = start.point(TeamId.B).point(TeamId.A)
        while (LiberoRules.backRowMiddle(state.teams.a).courtPosition != 1) {
            state = state.point(TeamId.B).point(TeamId.A)
        }
        assertEquals(
            RuleViolation.LiberoCannotServe,
            state.violation(MatchEvent.LiberoIn(TeamId.A)),
        )
        val receiving = state.point(TeamId.B).send(MatchEvent.LiberoIn(TeamId.A))
        assertEquals(1, receiving.liberoPosition(TeamId.A))
    }

    @Test
    fun liberoLeavesWhenFirstServeChangesWhileInPositionOne() {
        // With the setter in position 5, a middle blocker starts in position 1.
        val state = start
            .send(MatchEvent.Lineup(TeamId.B, RotationSystem.FIVE_ONE, 5))
            .send(MatchEvent.LiberoIn(TeamId.B))
        assertEquals(1, state.liberoPosition(TeamId.B))
        assertNull(state.send(MatchEvent.FirstServer(TeamId.B)).teams.b.libero)
    }

    @Test
    fun rallyIsNeededBetweenReplacements() {
        val entered = start.send(MatchEvent.LiberoIn(TeamId.B))
        assertEquals(
            RuleViolation.LiberoNeedsRally,
            entered.violation(MatchEvent.LiberoOut(TeamId.B)),
        )
        val left = entered.point(TeamId.A).send(MatchEvent.LiberoOut(TeamId.B))
        assertNull(left.teams.b.libero)
        assertEquals(
            RuleViolation.LiberoNeedsRally,
            left.violation(MatchEvent.LiberoIn(TeamId.B)),
        )
    }

    @Test
    fun replacedPlayerCannotBeSubstituted() {
        val state = start
            .send(MatchEvent.Lineup(TeamId.B, RotationSystem.FIVE_ONE, 1, (1..6).toList()))
            .send(MatchEvent.LiberoIn(TeamId.B))
        val slot = requireNotNull(state.teams.b.libero).slotIndex
        assertEquals(
            RuleViolation.LiberoCoversPosition,
            state.violation(MatchEvent.Substitution(TeamId.B, slot, 9)),
        )
    }

    @Test
    fun rosterLiberoNumberIsEnforced() {
        val roster = listOf(Player(4), Player(10, PlayerPosition.LIBERO))
        val state = MatchEngine.start(config.copy(teamB = TeamSetup("B", roster = roster)))
        assertEquals(
            RuleViolation.LiberoNumberRequired,
            state.violation(MatchEvent.LiberoIn(TeamId.B)),
        )
        assertEquals(
            RuleViolation.NotALibero(4),
            state.violation(MatchEvent.LiberoIn(TeamId.B, 4)),
        )
        assertNotNull(state.send(MatchEvent.LiberoIn(TeamId.B, 10)).teams.b.libero)
    }
}
