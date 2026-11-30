package com.volleymatchstate.domain

private const val SERVING_POSITION = 1
private val BACK_ROW = setOf(1, 5, 6)

/** Libero replacements (rule 19). They do not count as substitutions. */
object LiberoRules {

    /** The libero plays in the back row only and does not serve. */
    fun isAllowedAt(courtPosition: Int, isServing: Boolean): Boolean =
        courtPosition in BACK_ROW && !(isServing && courtPosition == SERVING_POSITION)

    /** The two middle blockers are opposite each other, so one is always in the back row. */
    fun backRowMiddle(team: TeamSetState): CourtPlayer =
        Rotation.court(team).single { it.role.isMiddle && !it.isFrontRow }

    /** Returns why the libero may not come in now, or null if allowed. */
    fun checkEntry(state: MatchState, id: TeamId, number: Int?): RuleViolation? {
        val team = state.teams[id]
        if (team.libero != null) return RuleViolation.LiberoAlreadyOnCourt
        checkNumber(state.config.team(id).roster, number)?.let { return it }
        if (team.liberoReplacedAtRally == state.ralliesPlayed) {
            return RuleViolation.LiberoNeedsRally
        }
        val position = backRowMiddle(team).courtPosition
        if (!isAllowedAt(position, isServing = state.servingTeam == id)) {
            return RuleViolation.LiberoCannotServe
        }
        return null
    }

    /** Returns why the libero may not leave now, or null if allowed. */
    fun checkExit(state: MatchState, id: TeamId): RuleViolation? {
        val team = state.teams[id]
        if (team.libero == null) return RuleViolation.LiberoNotOnCourt
        if (team.liberoReplacedAtRally == state.ralliesPlayed) {
            return RuleViolation.LiberoNeedsRally
        }
        return null
    }

    /** With liberos in the roster, one of their numbers is required. */
    private fun checkNumber(roster: List<Player>, number: Int?): RuleViolation? {
        val liberos = roster.filter { it.position == PlayerPosition.LIBERO }
        return when {
            number == null -> if (liberos.isEmpty()) null else RuleViolation.LiberoNumberRequired
            liberos.any { it.number == number } -> null
            else -> RuleViolation.NotALibero(number)
        }
    }
}
