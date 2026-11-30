package com.volleymatchstate.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.volleymatchstate.R
import androidx.compose.ui.platform.LocalContext
import com.volleymatchstate.domain.JERSEY_NUMBERS
import com.volleymatchstate.domain.MatchConfig
import com.volleymatchstate.domain.Player
import com.volleymatchstate.domain.PlayerPosition
import com.volleymatchstate.domain.RotationSystem
import com.volleymatchstate.domain.TeamId
import com.volleymatchstate.domain.TeamSetup
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Composable
fun SetupScreen(
    initial: MatchConfig?,
    onStart: (match: MatchConfig, typed: MatchConfig) -> Unit,
    hasOngoingMatch: Boolean,
    onBack: () -> Unit,
) {
    // Stored as JSON so that typed values survive leaving and re-creating the screen.
    var draftJson by rememberSaveable {
        mutableStateOf(
            Json.encodeToString(initial ?: MatchConfig(TeamSetup(""), TeamSetup(""))),
        )
    }
    val draft = Json.decodeFromString<MatchConfig>(draftJson)
    fun change(config: MatchConfig) {
        draftJson = Json.encodeToString(config)
    }

    val context = LocalContext.current
    var confirmReplace by rememberSaveable { mutableStateOf(false) }

    fun start() {
        val match = draft.withDefaultNames(
            context.getString(R.string.team_a),
            context.getString(R.string.team_b),
        )
        // The draft has no default names, so those follow a later language change.
        onStart(match, draft)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.new_match),
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineMedium,
            )
            TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        }

        TeamCard(TeamId.A, draft.teamA) { change(draft.copy(teamA = it)) }
        TeamCard(TeamId.B, draft.teamB) { change(draft.copy(teamB = it)) }

        Text(stringResource(R.string.match_format))
        ChoiceRow(
            options = listOf(3, 5),
            selected = draft.bestOf,
            label = { context.getString(R.string.best_of, it) },
            onSelect = { change(draft.copy(bestOf = it)) },
        )

        Text(stringResource(R.string.first_serve))
        ChoiceRow(
            options = TeamId.entries,
            selected = draft.firstServer,
            label = { draft.team(it).name.ifBlank { context.getString(it.defaultNameRes) } },
            onSelect = { change(draft.copy(firstServer = it)) },
        )

        Button(
            onClick = { if (hasOngoingMatch) confirmReplace = true else start() },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.start_match)) }
    }

    if (confirmReplace) {
        AlertDialog(
            onDismissRequest = { confirmReplace = false },
            title = { Text(stringResource(R.string.replace_match_title)) },
            text = { Text(stringResource(R.string.replace_match_text)) },
            confirmButton = {
                TextButton(onClick = { confirmReplace = false; start() }) {
                    Text(stringResource(R.string.start_match))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReplace = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun TeamCard(id: TeamId, team: TeamSetup, onChange: (TeamSetup) -> Unit) {
    var number by rememberSaveable { mutableStateOf("") }
    var position by rememberSaveable { mutableStateOf<PlayerPosition?>(null) }
    var showRoster by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val positionLabels = PlayerPosition.entries.associateWith { it.label() }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = team.name,
                onValueChange = { onChange(team.copy(name = it.take(30))) },
                label = {
                    val teamName = stringResource(id.defaultNameRes)
                    Text(stringResource(R.string.team_name_label, teamName), color = id.color)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ChoiceRow(
                options = RotationSystem.entries,
                selected = team.system,
                label = { context.getString(R.string.system_option, it.label) },
                onSelect = { onChange(team.copy(system = it)) },
            )
            TextButton(onClick = { showRoster = !showRoster }) {
                val text = if (showRoster) R.string.roster_hide else R.string.roster_show
                Text(stringResource(text, team.roster.size))
            }
            if (!showRoster) return@Column

            team.roster.forEach { player ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    val position = positionLabels[player.position]
                        ?: stringResource(R.string.no_position)
                    Text("#${player.number}  $position", Modifier.weight(1f))
                    TextButton(onClick = { onChange(team.copy(roster = team.roster - player)) }) {
                        Text(stringResource(R.string.delete))
                    }
                }
            }

            NumberField(number, { number = it }, stringResource(R.string.jersey_number))
            ChoiceRow(
                options = PlayerPosition.entries,
                selected = position,
                label = { positionLabels.getValue(it) },
                // Selecting the same chip again clears the position.
                onSelect = { position = if (position == it) null else it },
            )
            val parsed = number.toIntOrNull()
            val isDuplicate = team.roster.any { it.number == parsed }
            if (isDuplicate) {
                Text(
                    stringResource(R.string.duplicate_in_roster),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            OutlinedButton(
                enabled = parsed != null && parsed in JERSEY_NUMBERS && !isDuplicate,
                onClick = {
                    val roster = team.roster + Player(parsed!!, position)
                    onChange(team.copy(roster = roster.sortedBy { it.number }))
                    number = ""
                    position = null
                },
            ) { Text(stringResource(R.string.add_player)) }
        }
    }
}
