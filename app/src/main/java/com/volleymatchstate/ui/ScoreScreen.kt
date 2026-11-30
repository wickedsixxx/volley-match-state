package com.volleymatchstate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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

/** Below this height a landscape screen shows the court beside the score. */
private val SHORT_HEIGHT = 520.dp
private val WIDE_WIDTH = 600.dp

/** Width one team needs to show its three buttons next to each other. */
private val BUTTON_ROW_WIDTH = 390.dp

private val SERVE_BORDER = 8.dp

@Composable
fun ScoreScreen(
    state: MatchState,
    canUndo: Boolean,
    onEvent: (MatchEvent) -> RuleViolation?,
    onUndo: () -> Unit,
    onClose: () -> Unit,
    onMenu: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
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
        // A phone held sideways is too low to stack everything.
        val isLandscape = maxWidth > maxHeight
        val isSideBySide = isLandscape && maxHeight < SHORT_HEIGHT
        val isWide = maxWidth >= WIDE_WIDTH
        // Width of the part that holds the two team columns.
        val boardWidth = if (isSideBySide) maxWidth / 2 else maxWidth
        val hasButtonRows = boardWidth / 2 >= BUTTON_ROW_WIDTH
        val minHeight = when {
            isSideBySide -> 470.dp
            hasButtonRows -> 560.dp
            else -> 720.dp
        }
        val gap = if (isWide) 12.dp else 6.dp
        val courtHeight = maxHeight - gap * 2

        // Everything fits the screen; only very small screens scroll.
        val page = Modifier.verticalScroll(rememberScrollState()).fillMaxWidth()
            .height(maxOf(maxHeight, minHeight))
            .padding(gap)

        val board: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
                TopBar(
                    state = state,
                    isWide = isWide && !isSideBySide,
                    canUndo = canUndo,
                    onMenu = onMenu,
                    onUndo = onUndo,
                    onHistory = onHistory,
                    onSettings = onSettings,
                    onFinish = { confirmClose = true },
                )
                Row(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    listOf(state.leftTeam, state.rightTeam).forEach { team ->
                        ScorePanel(
                            state = state,
                            team = team,
                            onPoint = { onEvent(MatchEvent.Point(team)) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    listOf(state.leftTeam, state.rightTeam).forEach { team ->
                        TeamButtons(
                            state = state,
                            team = team,
                            isRow = hasButtonRows,
                            onSubstitution = { open(DialogKind.SUBSTITUTION, team) },
                            onLibero = { toggleLibero(team) },
                            onLineup = { open(DialogKind.LINEUP, team) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                SetHistory(state)
                SetControls(state, onEvent)
            }
        }

        if (isSideBySide) {
            Row(page, horizontalArrangement = Arrangement.spacedBy(gap)) {
                board(Modifier.weight(1f).fillMaxHeight())
                // The court stays fully visible even if the score column has to scroll.
                CourtView(state, Modifier.weight(1f).height(courtHeight))
            }
        } else {
            Column(page, verticalArrangement = Arrangement.spacedBy(gap)) {
                // Wide screens give the court a larger share of the height.
                val boardWeight = if (isLandscape) 1.2f else 1.4f
                board(Modifier.weight(boardWeight).fillMaxWidth())
                CourtView(state, Modifier.weight(1f).fillMaxWidth())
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
private fun TopBar(
    state: MatchState,
    isWide: Boolean,
    canUndo: Boolean,
    onMenu: () -> Unit,
    onUndo: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onFinish: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconTextButton("☰", stringResource(R.string.menu), onMenu)
        Text(
            stringResource(R.string.set_header, state.setNumber, state.targetPoints),
            Modifier.weight(1f),
            style = if (isWide) MaterialTheme.typography.headlineSmall
            else MaterialTheme.typography.titleMedium,
        )
        TextButton(onClick = onUndo, enabled = canUndo) {
            Text(stringResource(R.string.undo))
        }
        // On narrow screens the results are reached through the menu.
        if (isWide) {
            TextButton(onClick = onHistory) { Text(stringResource(R.string.results)) }
        }
        TextButton(onClick = onFinish) { Text(stringResource(R.string.finish)) }
        IconTextButton("⚙", stringResource(R.string.settings), onSettings)
    }
}

@Composable
private fun IconTextButton(symbol: String, description: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(symbol, fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
    }
}

/** The whole panel adds a point. Text sizes follow the size of the panel. */
@Composable
private fun ScorePanel(
    state: MatchState,
    team: TeamId,
    onPoint: () -> Unit,
    modifier: Modifier,
) {
    val isServing = state.servingTeam == team
    val serving = stringResource(R.string.serving)
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(
        modifier
            .clip(shape)
            .background(team.color)
            // The serving team is marked by a yellow frame around its panel.
            .then(if (isServing) Modifier.border(SERVE_BORDER, ServeColor, shape) else Modifier)
            .clickable(enabled = !state.isSetFinished, onClick = onPoint)
            .semantics { if (isServing) stateDescription = serving }
            .padding(SERVE_BORDER + 2.dp),
    ) {
        // Converted from dp so that the layout also fits with large system fonts.
        val density = LocalDensity.current
        fun size(value: Dp): TextUnit = with(density) { value.toSp() }
        val small = (maxHeight * 0.09f).coerceIn(14.dp, 36.dp)
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                state.config.team(team).name,
                color = Color.White,
                fontSize = size(small * 1.15f),
                lineHeight = size(small * 1.35f),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // The score only gets the height that the other lines leave free.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val score = minOf(maxHeight * 0.75f, maxWidth * 0.6f)
                Text(
                    "${state.points[team]}",
                    color = Color.White,
                    fontSize = size(score),
                    lineHeight = size(score * 1.1f),
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
            }
            Text(
                stringResource(R.string.sets_won, state.setsWon(team)),
                color = Color.White,
                fontSize = size(small),
                lineHeight = size(small * 1.2f),
            )
        }
    }
}

@Composable
private fun TeamButtons(
    state: MatchState,
    team: TeamId,
    isRow: Boolean,
    onSubstitution: () -> Unit,
    onLibero: () -> Unit,
    onLineup: () -> Unit,
    modifier: Modifier,
) {
    val setState = state.teams[team]
    val buttons = listOf(
        stringResource(
            R.string.substitution_button,
            setState.substitutionCount,
            MAX_SUBSTITUTIONS_PER_SET,
        ) to onSubstitution,
        stringResource(
            if (setState.libero != null) R.string.libero_out else R.string.libero_in,
        ) to onLibero,
        stringResource(R.string.lineup_button, setState.system.label) to onLineup,
    )

    @Composable
    fun TeamButton(text: String, onClick: () -> Unit, buttonModifier: Modifier) {
        OutlinedButton(
            onClick = onClick,
            enabled = !state.isSetFinished,
            modifier = buttonModifier.heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
        ) { Text(text, textAlign = TextAlign.Center) }
    }

    if (isRow) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            buttons.forEach { (text, onClick) -> TeamButton(text, onClick, Modifier.weight(1f)) }
        }
    } else {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            buttons.forEach { (text, onClick) ->
                TeamButton(text, onClick, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Corrections of serve and sides. */
@Composable
private fun SetControls(state: MatchState, onEvent: (MatchEvent) -> RuleViolation?) {
    if (state.isSetFinished) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        if (state.ralliesPlayed == 0) {
            TextButton(
                onClick = { onEvent(MatchEvent.FirstServer(state.servingTeam.opponent)) },
            ) { Text(stringResource(R.string.switch_serve)) }
        }
        TextButton(onClick = { onEvent(MatchEvent.SwapSides) }) {
            Text(stringResource(R.string.switch_courts))
        }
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
