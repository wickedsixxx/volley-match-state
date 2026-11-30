package com.volleymatchstate.domain

/** TVF / FIVB rules 15.5 and 15.6. */
object SubstitutionRules {

    /** Returns why [incoming] may not enter the slot, or null if the substitution is legal. */
    fun check(
        team: TeamSetState,
        roster: List<Player>,
        slotIndex: Int,
        incoming: Int,
    ): RuleViolation? {
        if (!team.hasCompleteLineup) return RuleViolation.LineupIncomplete
        if (team.substitutionCount >= MAX_SUBSTITUTIONS_PER_SET) {
            return RuleViolation.SubstitutionLimitReached
        }
        // The replaced player is off court, so the libero has to leave first.
        if (team.libero?.slotIndex == slotIndex) return RuleViolation.LiberoCoversPosition
        checkPlayer(roster, incoming)?.let { return it }

        val slot = team.slots[slotIndex]
        val starter = slot.starter ?: return RuleViolation.LineupIncomplete
        if (slot.isClosed) return RuleViolation.StarterAlreadyReturned(starter)

        val substitute = slot.substitute
        if (substitute != null) {
            return if (incoming == starter) null
            else RuleViolation.OnlyStarterMayReturn(starter, substitute)
        }
        if (team.slots.any { it.starter == incoming }) {
            return RuleViolation.StarterOnlyOwnPosition(incoming)
        }
        if (team.slots.any { it.substitute == incoming }) {
            return RuleViolation.SubstituteAlreadyUsed(incoming)
        }
        return null
    }

    /** Applies a substitution that has already passed [check]. */
    fun apply(team: TeamSetState, slotIndex: Int, incoming: Int): TeamSetState {
        val slot = team.slots[slotIndex]
        val updated = if (slot.substitute == null) {
            slot.copy(substitute = incoming)
        } else {
            slot.copy(starterReturned = true)
        }
        return team.copy(
            slots = team.slots.mapIndexed { index, old -> if (index == slotIndex) updated else old },
            substitutionCount = team.substitutionCount + 1,
        )
    }

    /** Validates a jersey number used in a line-up or substitution. An empty roster allows any. */
    fun checkPlayer(roster: List<Player>, number: Int): RuleViolation? {
        if (number !in JERSEY_NUMBERS) return RuleViolation.InvalidNumber(number)
        if (roster.isEmpty()) return null
        val player = roster.find { it.number == number }
            ?: return RuleViolation.NotInRoster(number)
        if (player.position == PlayerPosition.LIBERO) return RuleViolation.LiberoNotAllowed(number)
        return null
    }
}
