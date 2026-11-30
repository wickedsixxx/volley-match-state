package com.volleymatchstate.domain

private const val MIN_LEAD = 2
private const val DECIDING_SET_SWITCH_POINTS = 8

sealed interface EventResult {
    data class Accepted(val state: MatchState) : EventResult
    data class Rejected(val violation: RuleViolation) : EventResult
}

object MatchEngine {

    fun start(config: MatchConfig): MatchState = MatchState(
        config = config,
        setNumber = 1,
        points = PerTeam(0, 0),
        teams = PerTeam(
            TeamSetState(config.teamA.system),
            TeamSetState(config.teamB.system),
        ),
        firstServerOfSet = config.firstServer,
        servingTeam = config.firstServer,
        leftTeam = TeamId.A,
    )

    /** Rebuilds the state from stored events; events that are not legal are skipped. */
    fun replay(config: MatchConfig, events: List<MatchEvent>): MatchState =
        events.fold(start(config)) { state, event ->
            when (val result = apply(state, event)) {
                is EventResult.Accepted -> result.state
                is EventResult.Rejected -> state
            }
        }

    fun apply(state: MatchState, event: MatchEvent): EventResult {
        if (event == MatchEvent.NextSet) return nextSet(state)
        if (state.isSetFinished) {
            return rejected(
                if (state.isMatchFinished) RuleViolation.MatchAlreadyFinished
                else RuleViolation.SetAlreadyFinished,
            )
        }
        return when (event) {
            is MatchEvent.Point -> accepted(removeIllegalLiberos(point(state, event.team)))
            is MatchEvent.LiberoIn -> liberoIn(state, event)
            is MatchEvent.LiberoOut -> liberoOut(state, event.team)
            is MatchEvent.Substitution -> substitution(state, event)
            is MatchEvent.Lineup -> lineup(state, event)
            is MatchEvent.FirstServer -> firstServer(state, event.team)
            MatchEvent.SwapSides -> accepted(state.copy(leftTeam = state.rightTeam))
            MatchEvent.NextSet -> nextSet(state)
        }
    }

    private fun point(state: MatchState, scorer: TeamId): MatchState {
        val points = state.points.with(scorer, state.points[scorer] + 1)
        // The receiving team rotates when it wins the right to serve.
        val teams = if (scorer == state.servingTeam) {
            state.teams
        } else {
            val team = state.teams[scorer]
            state.teams.with(scorer, team.copy(rotations = (team.rotations + 1) % COURT_SIZE))
        }
        var next = state.copy(points = points, teams = teams, servingTeam = scorer)

        val isSetWon = points[scorer] >= state.targetPoints &&
            points[scorer] - points[scorer.opponent] >= MIN_LEAD
        if (isSetWon) {
            next = next.copy(
                isSetFinished = true,
                completedSets = state.completedSets + SetResult(state.setNumber, points.a, points.b),
            )
        } else if (state.isDecidingSet &&
            !state.courtSwitchedInDecidingSet &&
            points[scorer] == DECIDING_SET_SWITCH_POINTS
        ) {
            next = next.copy(leftTeam = state.rightTeam, courtSwitchedInDecidingSet = true)
        }
        return next
    }

    private fun substitution(state: MatchState, event: MatchEvent.Substitution): EventResult {
        val team = state.teams[event.team]
        val roster = state.config.team(event.team).roster
        SubstitutionRules.check(team, roster, event.slotIndex, event.incoming)
            ?.let { return rejected(it) }
        val updated = SubstitutionRules.apply(team, event.slotIndex, event.incoming)
        return accepted(state.copy(teams = state.teams.with(event.team, updated)))
    }

    private fun lineup(state: MatchState, event: MatchEvent.Lineup): EventResult {
        val team = state.teams[event.team]
        if (team.substitutionCount > 0) return rejected(RuleViolation.LineupLocked)
        if (event.setterStart !in 1..COURT_SIZE) {
            return rejected(RuleViolation.InvalidSetterPosition)
        }
        val starters = event.starters
        if (starters.isNotEmpty()) {
            if (starters.size != COURT_SIZE) return rejected(RuleViolation.LineupIncomplete)
            if (starters.distinct().size != COURT_SIZE) {
                return rejected(RuleViolation.DuplicateNumber)
            }
            val roster = state.config.team(event.team).roster
            starters.firstNotNullOfOrNull { SubstitutionRules.checkPlayer(roster, it) }
                ?.let { return rejected(it) }
        }
        // The line-up is described by starting positions, so rotations already played still apply.
        val updated = team.copy(
            system = event.system,
            setterStart = event.setterStart,
            slots = List(COURT_SIZE) { LineupSlot(starter = starters.getOrNull(it)) },
            libero = null,
        )
        return accepted(state.copy(teams = state.teams.with(event.team, updated)))
    }

    /** Only possible before the first rally of a set. */
    private fun firstServer(state: MatchState, team: TeamId): EventResult {
        if (state.points.a + state.points.b > 0) return accepted(state)
        return accepted(
            removeIllegalLiberos(state.copy(firstServerOfSet = team, servingTeam = team)),
        )
    }

    private fun nextSet(state: MatchState): EventResult {
        if (!state.isSetFinished) return rejected(RuleViolation.SetNotFinished)
        if (state.isMatchFinished) return rejected(RuleViolation.MatchAlreadyFinished)
        val server = state.firstServerOfSet.opponent
        return accepted(
            state.copy(
                setNumber = state.setNumber + 1,
                points = PerTeam(0, 0),
                teams = PerTeam(
                    TeamSetState(state.teams.a.system, state.teams.a.setterStart),
                    TeamSetState(state.teams.b.system, state.teams.b.setterStart),
                ),
                firstServerOfSet = server,
                servingTeam = server,
                leftTeam = state.rightTeam,
                isSetFinished = false,
                courtSwitchedInDecidingSet = false,
            ),
        )
    }

    private fun liberoIn(state: MatchState, event: MatchEvent.LiberoIn): EventResult {
        LiberoRules.checkEntry(state, event.team, event.number)?.let { return rejected(it) }
        val team = state.teams[event.team]
        val slotIndex = LiberoRules.backRowMiddle(team).slotIndex
        val updated = team.copy(
            libero = LiberoOnCourt(slotIndex, event.number),
            liberoReplacedAtRally = state.ralliesPlayed,
        )
        return accepted(withTeam(state, event.team, updated))
    }

    private fun liberoOut(state: MatchState, id: TeamId): EventResult {
        LiberoRules.checkExit(state, id)?.let { return rejected(it) }
        val updated = state.teams[id].copy(
            libero = null,
            liberoReplacedAtRally = state.ralliesPlayed,
        )
        return accepted(withTeam(state, id, updated))
    }

    /** Sends off a libero who has rotated to the front row or would have to serve. */
    private fun removeIllegalLiberos(state: MatchState): MatchState =
        TeamId.entries.fold(state) { current, id ->
            val team = current.teams[id]
            val libero = team.libero ?: return@fold current
            val position = Rotation.courtPositionOf(libero.slotIndex, team.rotations)
            if (LiberoRules.isAllowedAt(position, isServing = current.servingTeam == id)) {
                current
            } else {
                withTeam(current, id, team.copy(libero = null))
            }
        }

    private fun withTeam(state: MatchState, id: TeamId, team: TeamSetState): MatchState =
        state.copy(teams = state.teams.with(id, team))

    private fun accepted(state: MatchState): EventResult = EventResult.Accepted(state)

    private fun rejected(violation: RuleViolation): EventResult = EventResult.Rejected(violation)
}
