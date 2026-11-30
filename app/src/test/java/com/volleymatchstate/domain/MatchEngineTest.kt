package com.volleymatchstate.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchEngineTest {
    private val config = MatchConfig(TeamSetup("A"), TeamSetup("B"))
    private val starters = listOf(1, 2, 3, 4, 5, 6)

    private fun MatchState.send(event: MatchEvent): MatchState =
        when (val result = MatchEngine.apply(this, event)) {
            is EventResult.Accepted -> result.state
            is EventResult.Rejected -> throw AssertionError(result.violation.message)
        }

    private fun MatchState.violation(event: MatchEvent): RuleViolation =
        (MatchEngine.apply(this, event) as EventResult.Rejected).violation

    private fun MatchState.score(team: TeamId, count: Int): MatchState =
        (1..count).fold(this) { state, _ -> state.send(MatchEvent.Point(team)) }

    private fun withLineup(config: MatchConfig = this.config): MatchState =
        MatchEngine.start(config).send(
            MatchEvent.Lineup(TeamId.A, RotationSystem.FIVE_ONE, 1, starters),
        )

    private fun substitution(slot: Int, incoming: Int) =
        MatchEvent.Substitution(TeamId.A, slot, incoming)

    @Test
    fun receivingTeamRotatesOnlyWhenItWinsTheServe() {
        val sideOut = MatchEngine.start(config).score(TeamId.B, 1)
        assertEquals(TeamId.B, sideOut.servingTeam)
        assertEquals(1, sideOut.teams.b.rotations)

        val kept = sideOut.score(TeamId.B, 1)
        assertEquals(1, kept.teams.b.rotations)
        assertEquals(0, kept.teams.a.rotations)
    }

    @Test
    fun playerInPositionTwoMovesToPositionOne() {
        val team = withLineup().teams.a
        val rotated = Rotation.court(team.copy(rotations = 1))
        assertEquals(2, rotated.first { it.courtPosition == 1 }.slot.starter)
        assertEquals(1, rotated.first { it.courtPosition == 6 }.slot.starter)
        assertEquals(6, Rotation.courtPositionOf(0, 1))
    }

    @Test
    fun settersAreOppositeInFourTwo() {
        val first = Rotation.roleAtStart(RotationSystem.FOUR_TWO, 3, 3)
        val second = Rotation.roleAtStart(RotationSystem.FOUR_TWO, 3, 6)
        assertEquals(CourtRole.SETTER_1, first)
        assertEquals(CourtRole.SETTER_2, second)
    }

    @Test
    fun setNeedsTwoPointLead() {
        val deuce = MatchEngine.start(config)
            .score(TeamId.A, 24).score(TeamId.B, 24).score(TeamId.A, 1)
        assertFalse(deuce.isSetFinished)
        val won = deuce.score(TeamId.A, 1)
        assertTrue(won.isSetFinished)
        assertEquals(SetResult(1, 26, 24), won.completedSets.single())
        assertEquals(RuleViolation.SetAlreadyFinished, won.violation(MatchEvent.Point(TeamId.A)))
    }

    @Test
    fun nextSetSwapsSidesAndFirstServerAndResetsTeams() {
        val second = withLineup()
            .send(substitution(0, 7))
            .score(TeamId.A, 25)
            .send(MatchEvent.NextSet)
        assertEquals(2, second.setNumber)
        assertEquals(TeamId.B, second.leftTeam)
        assertEquals(TeamId.B, second.servingTeam)
        assertEquals(PerTeam(0, 0), second.points)
        assertEquals(1, second.setsWon(TeamId.A))
        assertEquals(0, second.teams.a.substitutionCount)
        assertFalse(second.teams.a.hasCompleteLineup)
    }

    @Test
    fun decidingSetGoesToFifteenAndSwitchesCourtsOnceAtEight() {
        var state = MatchEngine.start(config.copy(bestOf = 3))
        state = state.score(TeamId.A, 25).send(MatchEvent.NextSet)
        state = state.score(TeamId.B, 25).send(MatchEvent.NextSet)
        assertEquals(15, state.targetPoints)
        val before = state.score(TeamId.A, 7)
        val switched = before.score(TeamId.A, 1)
        assertEquals(before.rightTeam, switched.leftTeam)
        assertEquals(switched.leftTeam, switched.score(TeamId.B, 8).leftTeam)

        val finished = switched.score(TeamId.A, 7)
        assertTrue(finished.isMatchFinished)
        assertEquals(RuleViolation.MatchAlreadyFinished, finished.violation(MatchEvent.NextSet))
    }

    @Test
    fun starterMayLeaveAndReturnOnlyOnce() {
        val returned = withLineup().send(substitution(0, 7)).send(substitution(0, 1))
        assertEquals(1, returned.teams.a.slots[0].playerOnCourt)
        assertEquals(
            RuleViolation.StarterAlreadyReturned(1),
            returned.violation(substitution(0, 8)),
        )
        assertEquals(
            RuleViolation.StarterAlreadyReturned(1),
            returned.violation(substitution(0, 7)),
        )
    }

    @Test
    fun substituteMayOnlyBeReplacedByTheSameStarter() {
        val state = withLineup().send(substitution(0, 7))
        assertEquals(
            RuleViolation.OnlyStarterMayReturn(1, 7),
            state.violation(substitution(0, 8)),
        )
        assertEquals(
            RuleViolation.OnlyStarterMayReturn(1, 7),
            state.violation(substitution(0, 2)),
        )
    }

    @Test
    fun substituteCannotEnterTwice() {
        val onCourt = withLineup().send(substitution(0, 7))
        assertEquals(
            RuleViolation.SubstituteAlreadyUsed(7),
            onCourt.violation(substitution(1, 7)),
        )
        val offCourt = onCourt.send(substitution(0, 1))
        assertEquals(
            RuleViolation.SubstituteAlreadyUsed(7),
            offCourt.violation(substitution(1, 7)),
        )
    }

    @Test
    fun starterCannotEnterAnotherPosition() {
        val state = withLineup().send(substitution(0, 7))
        assertEquals(
            RuleViolation.StarterOnlyOwnPosition(1),
            state.violation(substitution(1, 1)),
        )
        assertEquals(
            RuleViolation.StarterOnlyOwnPosition(3),
            state.violation(substitution(1, 3)),
        )
    }

    @Test
    fun onlySixSubstitutionsPerSet() {
        var state = withLineup()
        for (slot in 0..2) {
            state = state.send(substitution(slot, 7 + slot)).send(substitution(slot, slot + 1))
        }
        assertEquals(
            RuleViolation.SubstitutionLimitReached,
            state.violation(substitution(3, 20)),
        )
    }

    @Test
    fun substitutionNeedsStartingSix() {
        val state = MatchEngine.start(config)
        assertEquals(RuleViolation.LineupIncomplete, state.violation(substitution(0, 7)))
    }

    @Test
    fun lineupCannotBeRewrittenAfterSubstitution() {
        val state = withLineup().send(substitution(0, 7))
        val edit = MatchEvent.Lineup(TeamId.A, RotationSystem.FIVE_ONE, 1, starters)
        assertEquals(RuleViolation.LineupLocked, state.violation(edit))
    }

    @Test
    fun rosterAndLiberoAreEnforced() {
        val roster = (1..7).map { Player(it) } + Player(10, PlayerPosition.LIBERO)
        val state = withLineup(config.copy(teamA = TeamSetup("A", roster = roster)))
        assertEquals(RuleViolation.NotInRoster(9), state.violation(substitution(0, 9)))
        assertEquals(RuleViolation.LiberoNotAllowed(10), state.violation(substitution(0, 10)))
        assertEquals(RuleViolation.InvalidNumber(0), state.violation(substitution(0, 0)))
    }

    @Test
    fun duplicateStartersAreRejected() {
        val event = MatchEvent.Lineup(
            TeamId.A, RotationSystem.FIVE_ONE, 1, listOf(1, 1, 3, 4, 5, 6),
        )
        assertEquals(RuleViolation.DuplicateNumber, MatchEngine.start(config).violation(event))
    }

    @Test
    fun replayWithoutLastEventUndoesIt() {
        val events = listOf(MatchEvent.Point(TeamId.B), MatchEvent.Point(TeamId.A))
        val undone = MatchEngine.replay(config, events.dropLast(1))
        assertEquals(PerTeam(0, 1), undone.points)
        assertEquals(TeamId.B, undone.servingTeam)
    }
}
