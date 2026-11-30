package com.volleymatchstate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.volleymatchstate.R
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import com.volleymatchstate.domain.CourtPlayer
import com.volleymatchstate.domain.MatchState
import com.volleymatchstate.domain.Rotation
import com.volleymatchstate.domain.TeamId

private const val MIN_ASPECT_RATIO = 1.3f
private const val MAX_ASPECT_RATIO = 2.4f

private val courtColor = Color(0xFFD9822B)
private val liberoColor = Color(0xFF2E7D32)

// Court positions per column, top to bottom, as seen from the side line.
private val leftBackRow = listOf(5, 6, 1)
private val leftFrontRow = listOf(4, 3, 2)
private val rightFrontRow = listOf(2, 3, 4)
private val rightBackRow = listOf(1, 6, 5)

/** Both half courts with the net in the middle, following the current sides. */
@Composable
fun CourtView(state: MatchState, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // A real court is twice as wide as deep; allow some stretch but no more.
        val width = minOf(maxWidth, maxHeight * MAX_ASPECT_RATIO)
        val height = minOf(maxHeight, width / MIN_ASPECT_RATIO)
        val cell = DpSize(width / 4, height / 3)

        Row(Modifier.size(width, height).background(courtColor).padding(4.dp)) {
            val half = Modifier.weight(1f)
            HalfCourt(state, state.leftTeam, listOf(leftBackRow, leftFrontRow), cell, half)
            Column(Modifier.fillMaxHeight().width(4.dp).background(Color.White)) {}
            HalfCourt(state, state.rightTeam, listOf(rightFrontRow, rightBackRow), cell, half)
        }
    }
}

@Composable
private fun HalfCourt(
    state: MatchState,
    teamId: TeamId,
    columns: List<List<Int>>,
    cell: DpSize,
    modifier: Modifier,
) {
    val players = Rotation.court(state.teams[teamId]).associateBy { it.courtPosition }
    Row(modifier.fillMaxHeight()) {
        columns.forEach { positions ->
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                positions.forEach { position ->
                    PlayerCell(
                        player = players.getValue(position),
                        teamId = teamId,
                        isServer = position == 1 && state.servingTeam == teamId,
                        cell = cell,
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerCell(
    player: CourtPlayer,
    teamId: TeamId,
    isServer: Boolean,
    cell: DpSize,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    fun size(value: Dp): TextUnit = with(density) { value.toSp() }
    val numberSize = minOf(cell.height * 0.4f, cell.width * 0.35f).coerceIn(14.dp, 56.dp)
    val labelSize = minOf(cell.height * 0.2f, cell.width * 0.12f).coerceIn(8.dp, 22.dp)

    val shape = RoundedCornerShape(8.dp)
    val borderColor = when {
        isServer -> ServeColor
        player.role.isSetter -> Color.White
        else -> Color.Transparent
    }
    val number = player.number
    val isSubstitute = !player.isLibero && player.slot.isSubstituteOnCourt
    val substituteMark = if (isSubstitute) " ⇄" else ""
    val roleCode =
        if (player.isLibero) stringResource(R.string.role_libero) else player.role.code()
    val background = if (player.isLibero) liberoColor else teamId.color

    Column(
        modifier.background(background, shape).border(3.dp, borderColor, shape),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = if (number != null) "$number" else roleCode,
            color = Color.White,
            fontSize = size(numberSize),
            lineHeight = size(numberSize * 1.1f),
            fontWeight = FontWeight.Bold,
        )
        val role = if (number != null) "$roleCode · " else ""
        val zone = stringResource(R.string.zone, player.courtPosition)
        Text(
            text = "$role$zone$substituteMark",
            color = Color.White,
            fontSize = size(labelSize),
            lineHeight = size(labelSize * 1.2f),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
