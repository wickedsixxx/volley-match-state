package com.volleymatchstate.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.volleymatchstate.R
import com.volleymatchstate.domain.MatchState
import com.volleymatchstate.domain.TeamId

/** Main menu. Settings stays the last entry. */
@Composable
fun MenuScreen(
    ongoing: MatchState?,
    onScoreboard: () -> Unit,
    onNewMatch: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )

        val scoreboardSummary = if (ongoing == null) {
            stringResource(R.string.scoreboard_new)
        } else {
            stringResource(
                R.string.scoreboard_ongoing,
                ongoing.config.teamA.name,
                ongoing.points[TeamId.A],
                ongoing.points[TeamId.B],
                ongoing.config.teamB.name,
            )
        }
        MenuCard(R.string.scoreboard, scoreboardSummary, onScoreboard, isPrimary = true)
        MenuCard(R.string.new_match, stringResource(R.string.new_match_summary), onNewMatch)
        MenuCard(
            R.string.saved_results,
            stringResource(R.string.saved_results_summary),
            onHistory,
        )
        MenuCard(R.string.settings, stringResource(R.string.settings_summary), onSettings)
    }
}

@Composable
private fun MenuCard(
    titleRes: Int,
    summary: String,
    onClick: () -> Unit,
    isPrimary: Boolean = false,
) {
    val colors = if (isPrimary) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
    Card(
        onClick = onClick,
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        colors = colors,
    ) {
        Column(
            Modifier.heightIn(min = 88.dp).padding(20.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(stringResource(titleRes), style = MaterialTheme.typography.headlineSmall)
            Text(summary, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
