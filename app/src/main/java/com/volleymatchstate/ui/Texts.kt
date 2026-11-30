package com.volleymatchstate.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.volleymatchstate.R
import com.volleymatchstate.domain.CourtRole
import com.volleymatchstate.domain.MAX_SUBSTITUTIONS_PER_SET
import com.volleymatchstate.domain.PlayerPosition
import com.volleymatchstate.domain.RuleViolation
import com.volleymatchstate.domain.TeamId

@get:StringRes
val TeamId.defaultNameRes: Int
    get() = if (this == TeamId.A) R.string.team_a else R.string.team_b

@Composable
fun PlayerPosition.label(): String = stringResource(
    when (this) {
        PlayerPosition.SETTER -> R.string.position_setter
        PlayerPosition.OUTSIDE -> R.string.position_outside
        PlayerPosition.MIDDLE -> R.string.position_middle
        PlayerPosition.OPPOSITE -> R.string.position_opposite
        PlayerPosition.LIBERO -> R.string.position_libero
    },
)

@Composable
fun CourtRole.code(): String = stringResource(
    when (this) {
        CourtRole.SETTER -> R.string.role_setter
        CourtRole.SETTER_1 -> R.string.role_setter_1
        CourtRole.SETTER_2 -> R.string.role_setter_2
        CourtRole.OUTSIDE_1 -> R.string.role_outside_1
        CourtRole.OUTSIDE_2 -> R.string.role_outside_2
        CourtRole.MIDDLE_1 -> R.string.role_middle_1
        CourtRole.MIDDLE_2 -> R.string.role_middle_2
        CourtRole.OPPOSITE -> R.string.role_opposite
    },
)

@Composable
fun RuleViolation.message(): String = when (this) {
    RuleViolation.SetAlreadyFinished -> stringResource(R.string.error_set_finished)
    RuleViolation.SetNotFinished -> stringResource(R.string.error_set_not_finished)
    RuleViolation.MatchAlreadyFinished -> stringResource(R.string.error_match_finished)
    RuleViolation.InvalidSetterPosition -> stringResource(R.string.error_setter_position)
    RuleViolation.LineupIncomplete -> stringResource(R.string.error_lineup_incomplete)
    RuleViolation.LineupLocked -> stringResource(R.string.error_lineup_locked)
    RuleViolation.DuplicateNumber -> stringResource(R.string.error_duplicate_number)
    is RuleViolation.InvalidNumber -> stringResource(R.string.error_invalid_number, number)
    is RuleViolation.NotInRoster -> stringResource(R.string.error_not_in_roster, number)
    is RuleViolation.LiberoNotAllowed ->
        stringResource(R.string.error_libero_not_allowed, number)
    RuleViolation.SubstitutionLimitReached ->
        stringResource(R.string.error_substitution_limit, MAX_SUBSTITUTIONS_PER_SET)
    is RuleViolation.StarterAlreadyReturned ->
        stringResource(R.string.error_starter_returned, starter)
    is RuleViolation.OnlyStarterMayReturn ->
        stringResource(R.string.error_only_starter, starter, substitute)
    is RuleViolation.StarterOnlyOwnPosition ->
        stringResource(R.string.error_starter_own_position, number)
    is RuleViolation.SubstituteAlreadyUsed ->
        stringResource(R.string.error_substitute_used, number)
    RuleViolation.LiberoAlreadyOnCourt -> stringResource(R.string.error_libero_on_court)
    RuleViolation.LiberoNotOnCourt -> stringResource(R.string.error_libero_not_on_court)
    RuleViolation.LiberoNeedsRally -> stringResource(R.string.error_libero_rally)
    RuleViolation.LiberoCannotServe -> stringResource(R.string.error_libero_serve)
    RuleViolation.LiberoNumberRequired -> stringResource(R.string.error_libero_number)
    RuleViolation.LiberoCoversPosition -> stringResource(R.string.error_libero_covers)
    is RuleViolation.NotALibero -> stringResource(R.string.error_not_a_libero, number)
}
