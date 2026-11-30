package com.volleymatchstate.domain

/** Reason why an event is rejected. The user interface translates it. */
sealed interface RuleViolation {
    data object SetAlreadyFinished : RuleViolation
    data object SetNotFinished : RuleViolation
    data object MatchAlreadyFinished : RuleViolation
    data object InvalidSetterPosition : RuleViolation

    data object LineupIncomplete : RuleViolation
    data object LineupLocked : RuleViolation
    data object DuplicateNumber : RuleViolation
    data class InvalidNumber(val number: Int) : RuleViolation
    data class NotInRoster(val number: Int) : RuleViolation
    data class LiberoNotAllowed(val number: Int) : RuleViolation

    data object SubstitutionLimitReached : RuleViolation
    data class StarterAlreadyReturned(val starter: Int) : RuleViolation
    data class OnlyStarterMayReturn(val starter: Int, val substitute: Int) : RuleViolation
    data class StarterOnlyOwnPosition(val number: Int) : RuleViolation
    data class SubstituteAlreadyUsed(val number: Int) : RuleViolation

    data object LiberoAlreadyOnCourt : RuleViolation
    data object LiberoNotOnCourt : RuleViolation
    data object LiberoNeedsRally : RuleViolation
    data object LiberoCannotServe : RuleViolation
    data object LiberoNumberRequired : RuleViolation
    data object LiberoCoversPosition : RuleViolation
    data class NotALibero(val number: Int) : RuleViolation
}
