package com.volleymatchstate.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.volleymatchstate.R
import androidx.compose.ui.platform.LocalContext
import com.volleymatchstate.domain.COURT_SIZE
import com.volleymatchstate.domain.CourtPlayer
import com.volleymatchstate.domain.MAX_SUBSTITUTIONS_PER_SET
import com.volleymatchstate.domain.MatchEvent
import com.volleymatchstate.domain.MatchState
import com.volleymatchstate.domain.Player
import com.volleymatchstate.domain.PlayerPosition
import com.volleymatchstate.domain.Rotation
import com.volleymatchstate.domain.RotationSystem
import com.volleymatchstate.domain.RuleViolation
import com.volleymatchstate.domain.SubstitutionRules
import com.volleymatchstate.domain.TeamId

/** System, setter position and the optional starting six of one team for the current set. */
@Composable
fun LineupDialog(
    state: MatchState,
    team: TeamId,
    onEvent: (MatchEvent) -> RuleViolation?,
    onDismiss: () -> Unit,
) {
    val setState = state.teams[team]
    val roster = state.config.team(team).roster
    val isLocked = setState.substitutionCount > 0
    var system by rememberSaveable { mutableStateOf(setState.system) }
    var setterStart by rememberSaveable { mutableStateOf(setState.setterStart) }
    var numbers by rememberSaveable {
        mutableStateOf(List(COURT_SIZE) { setState.slots[it].starter?.toString() ?: "" })
    }
    var error by remember { mutableStateOf<RuleViolation?>(null) }
    var isPartial by rememberSaveable { mutableStateOf(false) }
    val positionLabels = PlayerPosition.entries.associateWith { it.label() }

    fun save() {
        val parsed = numbers.mapNotNull { it.toIntOrNull() }
        if (parsed.isNotEmpty() && parsed.size < COURT_SIZE) {
            isPartial = true
            return
        }
        error = onEvent(MatchEvent.Lineup(team, system, setterStart, parsed))
        if (error == null) onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.lineup_title, state.config.team(team).name))
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isLocked) {
                    Text(RuleViolation.LineupLocked.message())
                    return@Column
                }
                ChoiceRow(RotationSystem.entries, system, { it.label }, { system = it })
                Text(stringResource(R.string.setter_zone_question))
                ChoiceRow(
                    (1..COURT_SIZE).toList(),
                    setterStart,
                    { "$it" },
                    { setterStart = it },
                )
                Text(stringResource(R.string.lineup_hint))
                numbers.forEachIndexed { index, value ->
                    val position = index + 1
                    val role = Rotation.roleAtStart(system, setterStart, position)
                    val update = { text: String ->
                        numbers = numbers.toMutableList().also { it[index] = text }
                        error = null
                        isPartial = false
                    }
                    NumberField(
                        value,
                        update,
                        stringResource(R.string.zone_with_role, position, role.code()),
                        Modifier.fillMaxWidth(),
                    )
                    val available = roster.selectable()
                        .filter { it.number.toString() !in numbers }
                    if (value.isEmpty() && available.isNotEmpty()) {
                        ChoiceRow(
                            available,
                            null,
                            { it.chipLabel(positionLabels) },
                            { update(it.number.toString()) },
                        )
                    }
                }
                if (isPartial) {
                    Text(
                        stringResource(R.string.lineup_partial),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                error?.let { Text(it.message(), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (!isLocked) TextButton(onClick = ::save) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
fun SubstitutionDialog(
    state: MatchState,
    team: TeamId,
    onEvent: (MatchEvent) -> RuleViolation?,
    onEditLineup: () -> Unit,
    onDismiss: () -> Unit,
) {
    val setState = state.teams[team]
    val roster = state.config.team(team).roster
    var slotIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var incoming by rememberSaveable { mutableStateOf("") }

    val positionLabels = PlayerPosition.entries.associateWith { it.label() }
    val selected = slotIndex
    val number = incoming.toIntOrNull()
    // Checked while typing so that an illegal substitution cannot even be confirmed.
    val violation = if (selected != null && number != null) {
        SubstitutionRules.check(setState, roster, selected, number)
    } else {
        null
    }
    val isLimitReached = setState.substitutionCount >= MAX_SUBSTITUTIONS_PER_SET

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.substitution_title, state.config.team(team).name))
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!setState.hasCompleteLineup) {
                    Text(RuleViolation.LineupIncomplete.message())
                    return@Column
                }
                if (isLimitReached) {
                    Text(RuleViolation.SubstitutionLimitReached.message())
                    return@Column
                }
                Text(stringResource(R.string.player_going_out))
                Rotation.court(setState).forEach { player ->
                    OutgoingRow(player, isSelected = player.slotIndex == selected) {
                        slotIndex = player.slotIndex
                        // A substitute can only be replaced by the paired starter.
                        incoming = if (player.slot.isSubstituteOnCourt) {
                            "${player.slot.starter}"
                        } else {
                            ""
                        }
                    }
                }
                if (selected == null) return@Column

                val isReturn = setState.slots[selected].isSubstituteOnCourt
                if (isReturn) {
                    Text(stringResource(R.string.returning_starter, incoming))
                } else {
                    val available = roster.selectable().filter {
                        SubstitutionRules.check(setState, roster, selected, it.number) == null
                    }
                    if (roster.isEmpty()) {
                        NumberField(
                            incoming,
                            { incoming = it },
                            stringResource(R.string.incoming_number),
                        )
                    } else if (available.isEmpty()) {
                        Text(stringResource(R.string.no_substitute_left))
                    } else {
                        Text(stringResource(R.string.player_coming_in))
                        ChoiceRow(
                            available,
                            available.find { it.number == number },
                            { it.chipLabel(positionLabels) },
                            { incoming = it.number.toString() },
                        )
                    }
                }
                violation?.let { Text(it.message(), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (!setState.hasCompleteLineup) {
                TextButton(onClick = onEditLineup) { Text(stringResource(R.string.enter_lineup)) }
            } else {
                TextButton(
                    enabled = selected != null && number != null && violation == null,
                    onClick = {
                        onEvent(MatchEvent.Substitution(team, selected!!, number!!))
                        onDismiss()
                    },
                ) { Text(stringResource(R.string.substitute_action)) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

@Composable
private fun OutgoingRow(player: CourtPlayer, isSelected: Boolean, onSelect: () -> Unit) {
    val slot = player.slot
    val note = when {
        player.isLibero -> stringResource(R.string.note_libero)
        slot.isClosed -> stringResource(R.string.note_closed)
        slot.isSubstituteOnCourt ->
            stringResource(R.string.note_substitute, requireNotNull(slot.starter))
        else -> stringResource(R.string.note_starter)
    }
    Row(Modifier.fillMaxWidth()) {
        TextButton(onClick = onSelect, enabled = !slot.isClosed && !player.isLibero) {
            val mark = if (isSelected) "● " else "○ "
            val text = stringResource(
                R.string.outgoing_row,
                requireNotNull(slot.playerOnCourt),
                player.role.code(),
                player.courtPosition,
                note,
            )
            Text(mark + text)
        }
    }
}

private fun List<Player>.selectable(): List<Player> =
    filter { SubstitutionRules.checkPlayer(this, it.number) == null }

private fun Player.chipLabel(positionLabels: Map<PlayerPosition, String>): String =
    position?.let { "#$number ${positionLabels.getValue(it)}" } ?: "#$number"
