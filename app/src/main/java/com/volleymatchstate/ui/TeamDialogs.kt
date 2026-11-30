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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.volleymatchstate.domain.COURT_SIZE
import com.volleymatchstate.domain.CourtPlayer
import com.volleymatchstate.domain.MAX_SUBSTITUTIONS_PER_SET
import com.volleymatchstate.domain.MatchEvent
import com.volleymatchstate.domain.MatchState
import com.volleymatchstate.domain.Player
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
    onEvent: (MatchEvent) -> String?,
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
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    fun save() {
        val parsed = numbers.mapNotNull { it.toIntOrNull() }
        if (parsed.isNotEmpty() && parsed.size < COURT_SIZE) {
            error = "6 numaranın tamamını girin veya hepsini boş bırakın."
            return
        }
        error = onEvent(MatchEvent.Lineup(team, system, setterStart, parsed))
        if (error == null) onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${state.config.team(team).name}: başlangıç dizilişi") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isLocked) {
                    Text(RuleViolation.LineupLocked.message)
                    return@Column
                }
                ChoiceRow(RotationSystem.entries, system, { it.label }, { system = it })
                Text("Set başında pasörün bölgesi (4-2'de 1. pasör)")
                ChoiceRow(
                    (1..COURT_SIZE).toList(),
                    setterStart,
                    { "$it" },
                    { setterStart = it },
                )
                Text(
                    "Set başındaki forma numaraları. Skor takibi için boş bırakılabilir; " +
                        "oyuncu değişikliği için 6 numara gerekir.",
                )
                numbers.forEachIndexed { index, value ->
                    val position = index + 1
                    val role = Rotation.roleAtStart(system, setterStart, position)
                    val update = { text: String ->
                        numbers = numbers.toMutableList().also { it[index] = text }
                        error = null
                    }
                    NumberField(
                        value,
                        update,
                        "$position. bölge (${role.code})",
                        Modifier.fillMaxWidth(),
                    )
                    val available = roster.selectable()
                        .filter { it.number.toString() !in numbers }
                    if (value.isEmpty() && available.isNotEmpty()) {
                        ChoiceRow(
                            available,
                            null,
                            { it.chipLabel() },
                            { update(it.number.toString()) },
                        )
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (!isLocked) TextButton(onClick = ::save) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } },
    )
}

@Composable
fun SubstitutionDialog(
    state: MatchState,
    team: TeamId,
    onEvent: (MatchEvent) -> String?,
    onEditLineup: () -> Unit,
    onDismiss: () -> Unit,
) {
    val setState = state.teams[team]
    val roster = state.config.team(team).roster
    var slotIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var incoming by rememberSaveable { mutableStateOf("") }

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
        title = { Text("${state.config.team(team).name}: oyuncu değişikliği") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!setState.hasCompleteLineup) {
                    Text(RuleViolation.LineupIncomplete.message)
                    return@Column
                }
                if (isLimitReached) {
                    Text(RuleViolation.SubstitutionLimitReached.message)
                    return@Column
                }
                Text("Oyundan çıkacak oyuncu")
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
                    Text("Oyuna girecek: #$incoming (başlangıç oyuncusu geri dönüyor)")
                } else {
                    val available = roster.selectable().filter {
                        SubstitutionRules.check(setState, roster, selected, it.number) == null
                    }
                    if (roster.isEmpty()) {
                        NumberField(incoming, { incoming = it }, "Oyuna girecek forma no")
                    } else if (available.isEmpty()) {
                        Text("Listede oyuna girebilecek yedek kalmadı.")
                    } else {
                        Text("Oyuna girecek oyuncu")
                        ChoiceRow(
                            available,
                            available.find { it.number == number },
                            { it.chipLabel() },
                            { incoming = it.number.toString() },
                        )
                    }
                }
                violation?.let { Text(it.message, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            if (!setState.hasCompleteLineup) {
                TextButton(onClick = onEditLineup) { Text("Dizilişi Gir") }
            } else {
                TextButton(
                    enabled = selected != null && number != null && violation == null,
                    onClick = {
                        onEvent(MatchEvent.Substitution(team, selected!!, number!!))
                        onDismiss()
                    },
                ) { Text("Değiştir") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Kapat") } },
    )
}

@Composable
private fun OutgoingRow(player: CourtPlayer, isSelected: Boolean, onSelect: () -> Unit) {
    val slot = player.slot
    val note = when {
        slot.isClosed -> "değişiklik hakkı bitti"
        slot.isSubstituteOnCourt -> "yedek, yalnız #${slot.starter} girebilir"
        else -> "ilk altı"
    }
    Row(Modifier.fillMaxWidth()) {
        TextButton(onClick = onSelect, enabled = !slot.isClosed) {
            val mark = if (isSelected) "● " else "○ "
            Text("$mark#${slot.playerOnCourt} ${player.role.code}, ${player.courtPosition}. bölge ($note)")
        }
    }
}

private fun List<Player>.selectable(): List<Player> =
    filter { SubstitutionRules.checkPlayer(this, it.number) == null }

private fun Player.chipLabel(): String =
    if (position == null) "#$number" else "#$number ${position.label}"
