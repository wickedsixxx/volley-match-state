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
import androidx.compose.ui.unit.sp
import com.volleymatchstate.domain.CourtPlayer
import com.volleymatchstate.domain.MatchState
import com.volleymatchstate.domain.Rotation
import com.volleymatchstate.domain.TeamId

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
    Row(modifier.background(courtColor).padding(4.dp)) {
        HalfCourt(state, state.leftTeam, listOf(leftBackRow, leftFrontRow), Modifier.weight(1f))
        Column(Modifier.fillMaxHeight().width(4.dp).background(Color.White)) {}
        HalfCourt(state, state.rightTeam, listOf(rightFrontRow, rightBackRow), Modifier.weight(1f))
    }
}

@Composable
private fun HalfCourt(
    state: MatchState,
    teamId: TeamId,
    columns: List<List<Int>>,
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
    modifier: Modifier,
) {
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
            fontSize = 18.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        val role = if (number != null) "$roleCode · " else ""
        val zone = stringResource(R.string.zone, player.courtPosition)
        Text(
            text = "$role$zone$substituteMark",
            color = Color.White,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
