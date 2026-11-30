package com.volleymatchstate.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.volleymatchstate.data.MatchRecord
import com.volleymatchstate.data.OngoingMatch
import com.volleymatchstate.data.SavedData
import com.volleymatchstate.data.SetScore
import com.volleymatchstate.data.Storage
import com.volleymatchstate.domain.EventResult
import com.volleymatchstate.domain.MatchConfig
import com.volleymatchstate.domain.MatchEngine
import com.volleymatchstate.domain.MatchEvent
import com.volleymatchstate.domain.MatchState
import com.volleymatchstate.domain.RuleViolation
import com.volleymatchstate.domain.TeamSetup

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = Storage(application)

    var data by mutableStateOf(storage.load())
        private set

    var matchState by mutableStateOf(replay(data.ongoing))
        private set

    /** [typed] is the setup as entered; it prefills the next setup screen. */
    fun startMatch(config: MatchConfig, typed: MatchConfig) {
        val match = OngoingMatch(id = System.currentTimeMillis(), config = config)
        matchState = replay(match)
        persist(data.copy(ongoing = match, lastConfig = typed))
    }

    /** Keeps a match in progress; otherwise starts one with the previous setup. */
    fun openScoreboard(nameA: String, nameB: String) {
        if (matchState != null) return
        val typed = data.lastConfig ?: MatchConfig(TeamSetup(""), TeamSetup(""))
        startMatch(typed.withDefaultNames(nameA, nameB), typed)
    }

    /** Applies the event; returns the violated rule if it is not allowed. */
    fun send(event: MatchEvent): RuleViolation? {
        val match = data.ongoing ?: return null
        val state = matchState ?: return null
        return when (val result = MatchEngine.apply(state, event)) {
            is EventResult.Rejected -> result.violation
            is EventResult.Accepted -> {
                if (result.state != state) {
                    matchState = result.state
                    update(match.copy(events = match.events + event), result.state)
                }
                null
            }
        }
    }

    fun undo() {
        val match = data.ongoing ?: return
        if (match.events.isEmpty()) return
        val shortened = match.copy(events = match.events.dropLast(1))
        val state = MatchEngine.replay(shortened.config, shortened.events)
        matchState = state
        update(shortened, state)
    }

    /** Leaves the match; results of completed sets stay in the history. */
    fun closeMatch() {
        matchState = null
        persist(data.copy(ongoing = null))
    }

    fun deleteRecord(id: Long) {
        persist(data.copy(records = data.records.filterNot { it.id == id }))
    }

    private fun update(match: OngoingMatch, state: MatchState) {
        val others = data.records.filterNot { it.id == match.id }
        val records = if (state.completedSets.isEmpty()) {
            others
        } else {
            val record = MatchRecord(
                id = match.id,
                teamA = match.config.teamA.name,
                teamB = match.config.teamB.name,
                sets = state.completedSets.map { SetScore(it.pointsA, it.pointsB) },
                isFinished = state.isMatchFinished,
            )
            (others + record).sortedByDescending { it.id }
        }
        persist(data.copy(ongoing = match, records = records))
    }

    private fun persist(newData: SavedData) {
        data = newData
        storage.save(newData)
    }

    private fun replay(match: OngoingMatch?): MatchState? =
        match?.let { MatchEngine.replay(it.config, it.events) }
}
