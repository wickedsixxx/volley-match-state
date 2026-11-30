package com.volleymatchstate.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    onStart: (MatchConfig) -> Unit,
    onHistory: () -> Unit,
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

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Yeni Maç", style = MaterialTheme.typography.headlineMedium)

        TeamCard(TeamId.A, draft.teamA) { change(draft.copy(teamA = it)) }
        TeamCard(TeamId.B, draft.teamB) { change(draft.copy(teamB = it)) }

        Text("Maç formatı")
        ChoiceRow(
            options = listOf(3, 5),
            selected = draft.bestOf,
            label = { "$it set üzerinden" },
            onSelect = { change(draft.copy(bestOf = it)) },
        )

        Text("İlk servis")
        ChoiceRow(
            options = TeamId.entries,
            selected = draft.firstServer,
            label = { draft.team(it).name.ifBlank { defaultName(it) } },
            onSelect = { change(draft.copy(firstServer = it)) },
        )

        Button(
            onClick = {
                onStart(
                    draft.copy(
                        teamA = draft.teamA.named(TeamId.A),
                        teamB = draft.teamB.named(TeamId.B),
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Maçı Başlat") }

        OutlinedButton(onClick = onHistory, modifier = Modifier.fillMaxWidth()) {
            Text("Kayıtlı Sonuçlar")
        }
    }
}

private fun defaultName(id: TeamId): String = if (id == TeamId.A) "Takım A" else "Takım B"

private fun TeamSetup.named(id: TeamId): TeamSetup =
    copy(name = name.trim().ifEmpty { defaultName(id) })

@Composable
private fun TeamCard(id: TeamId, team: TeamSetup, onChange: (TeamSetup) -> Unit) {
    var number by rememberSaveable { mutableStateOf("") }
    var position by rememberSaveable { mutableStateOf<PlayerPosition?>(null) }
    var showRoster by rememberSaveable { mutableStateOf(false) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = team.name,
                onValueChange = { onChange(team.copy(name = it.take(30))) },
                label = { Text("${defaultName(id)} adı", color = id.color) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            ChoiceRow(
                options = RotationSystem.entries,
                selected = team.system,
                label = { "${it.label} sistemi" },
                onSelect = { onChange(team.copy(system = it)) },
            )
            TextButton(onClick = { showRoster = !showRoster }) {
                val action = if (showRoster) "gizle" else "göster"
                Text("Oyuncu listesi (isteğe bağlı): ${team.roster.size} oyuncu, $action")
            }
            if (!showRoster) return@Column

            team.roster.forEach { player ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "#${player.number}  ${player.position?.label ?: "Pozisyon yok"}",
                        Modifier.weight(1f),
                    )
                    TextButton(onClick = { onChange(team.copy(roster = team.roster - player)) }) {
                        Text("Sil")
                    }
                }
            }

            NumberField(number, { number = it }, "Forma no")
            ChoiceRow(
                options = PlayerPosition.entries,
                selected = position,
                label = { it.label },
                // Selecting the same chip again clears the position.
                onSelect = { position = if (position == it) null else it },
            )
            val parsed = number.toIntOrNull()
            val isDuplicate = team.roster.any { it.number == parsed }
            if (isDuplicate) {
                Text("Bu numara listede var.", color = MaterialTheme.colorScheme.error)
            }
            OutlinedButton(
                enabled = parsed != null && parsed in JERSEY_NUMBERS && !isDuplicate,
                onClick = {
                    val roster = team.roster + Player(parsed!!, position)
                    onChange(team.copy(roster = roster.sortedBy { it.number }))
                    number = ""
                    position = null
                },
            ) { Text("Oyuncu Ekle") }
        }
    }
}
