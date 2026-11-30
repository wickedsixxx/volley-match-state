package com.volleymatchstate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.volleymatchstate.R
import androidx.compose.ui.platform.LocalContext
import com.volleymatchstate.domain.LiberoRules
import com.volleymatchstate.domain.PlayerPosition
import com.volleymatchstate.domain.RuleViolation
import androidx.compose.ui.unit.sp
import com.volleymatchstate.domain.MAX_SUBSTITUTIONS_PER_SET
import com.volleymatchstate.domain.MatchEvent
import com.volleymatchstate.domain.MatchState
import com.volleymatchstate.domain.TeamId

private enum class DialogKind { LINEUP, SUBSTITUTION }

@Composable
fun ScoreScreen(
    state: MatchState,
    canUndo: Boolean,
    onEvent: (MatchEvent) -> RuleViolation?,
    onUndo: () -> Unit,
    onClose: () -> Unit,
    onHistory: () -> Unit,
) {
    var dialog by rememberSaveable { mutableStateOf<DialogKind?>(null) }
    var dialogTeam by rememberSaveable { mutableStateOf(TeamId.A) }
    var confirmClose by rememberSaveable { mutableStateOf(false) }

    var liberoChoice by rememberSaveable { mutableStateOf<TeamId?>(null) }
    var violation by remember { mutableStateOf<RuleViolation?>(null) }

    fun toggleLibero(team: TeamId) {
        val liberos = state.config.team(team).roster
            .filter { it.position == PlayerPosition.LIBERO }
        if (state.teams[team].libero != null) {
            violation = onEvent(MatchEvent.LiberoOut(team))
        } else if (liberos.size > 1) {
            // Ask which one only if an entry is allowed at all right now.
            violation = LiberoRules.checkEntry(state, team, liberos.first().number)
            if (violation == null) liberoChoice = team
        } else {
            violation = onEvent(MatchEvent.LiberoIn(team, liberos.singleOrNull()?.number))
        }
    }

    fun open(kind: DialogKind, team: TeamId) {
        dialogTeam = team
        dialog = kind
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        // Short screens scroll; tall ones show everything at once.
        val contentHeight = maxOf(maxHeight, if (isLandscape) 560.dp else 640.dp)

        Column(
            Modifier.verticalScroll(rememberScrollState()).fillMaxWidth()
                .padding(horizontal = 8.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.set_header, state.setNumber, state.targetPoints),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    TextButton(onClick = onUndo, enabled = canUndo) { Text(stringResource(R.string.undo)) }
                    TextButton(onClick = onHistory) { Text(stringResource(R.string.results)) }
                    TextButton(onClick = { confirmClose = true }) { Text(stringResource(R.string.finish)) }
                }

                val scoreHeight = contentHeight * if (isLandscape) 0.38f else 0.30f
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(state.leftTeam, state.rightTeam).forEach { team ->
                        ScorePanel(
                            state = state,
                            team = team,
                            onPoint = { onEvent(MatchEvent.Point(team)) },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            height = scoreHeight,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(state.leftTeam, state.rightTeam).forEach { team ->
                        Column(Modifier.weight(1f)) {
                            val used = state.teams[team].substitutionCount
                            OutlinedButton(
                                onClick = { open(DialogKind.SUBSTITUTION, team) },
                                enabled = !state.isSetFinished,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    stringResource(
                                        R.string.substitution_button,
                                        used,
                                        MAX_SUBSTITUTIONS_PER_SET,
                                    ),
                                )
                            }
                            OutlinedButton(
                                onClick = { toggleLibero(team) },
                                enabled = !state.isSetFinished,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val isOnCourt = state.teams[team].libero != null
                                Text(
                                    stringResource(
                                        if (isOnCourt) R.string.libero_out
                                        else R.string.libero_in,
                                    ),
                                )
                            }
                            OutlinedButton(
                                onClick = { open(DialogKind.LINEUP, team) },
                                enabled = !state.isSetFinished,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                val system = state.teams[team].system.label
                                Text(stringResource(R.string.lineup_button, system))
                            }
                        }
                    }
                }

                SetHistory(state)

                if (!state.isSetFinished) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.points.a + state.points.b == 0) {
                            TextButton(
                                onClick = {
                                    onEvent(MatchEvent.FirstServer(state.servingTeam.opponent))
                                },
                            ) { Text(stringResource(R.string.switch_serve)) }
                        }
                        TextButton(onClick = { onEvent(MatchEvent.SwapSides) }) {
                            Text(stringResource(R.string.switch_courts))
                        }
                    }
                }

                CourtView(
                    state,
                    Modifier.fillMaxWidth().height(contentHeight * 0.32f),
                )
            }
        }
    }

    when (dialog) {
        DialogKind.LINEUP -> LineupDialog(state, dialogTeam, onEvent) { dialog = null }
        DialogKind.SUBSTITUTION -> SubstitutionDialog(
            state = state,
            team = dialogTeam,
            onEvent = onEvent,
            onEditLineup = { dialog = DialogKind.LINEUP },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }

    liberoChoice?.let { team ->
        AlertDialog(
            onDismissRequest = { liberoChoice = null },
            title = { Text(stringResource(R.string.choose_libero)) },
            text = {
                ChoiceRow(
                    state.config.team(team).roster
                        .filter { it.position == PlayerPosition.LIBERO },
                    null,
                    { "#${it.number}" },
                    {
                        violation = onEvent(MatchEvent.LiberoIn(team, it.number))
                        liberoChoice = null
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { liberoChoice = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    violation?.let { broken ->
        AlertDialog(
            onDismissRequest = { violation = null },
            text = { Text(broken.message()) },
            confirmButton = {
                TextButton(onClick = { violation = null }) { Text(stringResource(R.string.ok)) }
            },
        )
    }

    if (state.isSetFinished && dialog == null && !confirmClose) {
        SetFinishedDialog(
            state = state,
            onNextSet = { onEvent(MatchEvent.NextSet) },
            onUndo = onUndo,
            onClose = onClose,
        )
    }

    if (confirmClose) {
        AlertDialog(
            onDismissRequest = { confirmClose = false },
            title = { Text(stringResource(R.string.close_match_title)) },
            text = {
                Text(stringResource(R.string.close_match_text))
            },
            confirmButton = {
                TextButton(onClick = { confirmClose = false; onClose() }) { Text(stringResource(R.string.close_match)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClose = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun ScorePanel(
    state: MatchState,
    team: TeamId,
    onPoint: () -> Unit,
    modifier: Modifier,
    height: androidx.compose.ui.unit.Dp,
) {
    val isServing = state.servingTeam == team
    Column(
        modifier
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(team.color)
            .clickable(enabled = !state.isSetFinished, onClick = onPoint)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            state.config.team(team).name,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "${state.points[team]}",
            color = Color.White,
            fontSize = 96.sp,
            lineHeight = 100.sp,
            fontWeight = FontWeight.Black,
        )
        Text(
            stringResource(R.string.sets_won, state.setsWon(team)),
            color = Color.White,
            fontSize = 18.sp,
        )
        Text(
            if (isServing) stringResource(R.string.serve_marker) else " ",
            color = ServeColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SetHistory(state: MatchState) {
    if (state.completedSets.isEmpty()) return
    // Scores are listed in the same left/right order as the score panels.
    val context = LocalContext.current
    val text = state.completedSets.joinToString("   ") { set ->
        val left = if (state.leftTeam == TeamId.A) set.pointsA else set.pointsB
        val right = if (state.leftTeam == TeamId.A) set.pointsB else set.pointsA
        context.getString(R.string.set_score, set.setNumber, left, right)
    }
    Text(text, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}

@Composable
private fun SetFinishedDialog(
    state: MatchState,
    onNextSet: () -> Unit,
    onUndo: () -> Unit,
    onClose: () -> Unit,
) {
    val last = state.completedSets.last()
    val winner = state.config.team(last.winner).name
    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(
                if (state.isMatchFinished) stringResource(R.string.match_won, winner)
                else stringResource(R.string.set_won, last.setNumber, winner),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    listOf(state.leftTeam, state.rightTeam).forEach { team ->
                        Column(
                            Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(state.config.team(team).name, textAlign = TextAlign.Center)
                            Text(
                                "${state.points[team]}",
                                fontSize = 48.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                stringResource(R.string.sets_won, state.setsWon(team)),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                SetHistory(state)
                Text(stringResource(R.string.result_saved))
                if (!state.isMatchFinished) Text(stringResource(R.string.sides_will_switch))
            }
        },
        confirmButton = {
            Button(onClick = { if (state.isMatchFinished) onClose() else onNextSet() }) {
                Text(
                    stringResource(
                        if (state.isMatchFinished) R.string.close_match else R.string.next_set,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onUndo) { Text(stringResource(R.string.undo_last_point)) }
        },
    )
}
