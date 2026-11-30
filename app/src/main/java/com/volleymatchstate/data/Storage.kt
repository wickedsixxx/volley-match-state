package com.volleymatchstate.data

import android.content.Context
import com.volleymatchstate.domain.MatchConfig
import com.volleymatchstate.domain.MatchEvent
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class OngoingMatch(
    val id: Long,
    val config: MatchConfig,
    val events: List<MatchEvent> = emptyList(),
)

@Serializable
data class SetScore(val pointsA: Int, val pointsB: Int)

/** Saved results of a match; [id] is the start time in milliseconds. */
@Serializable
data class MatchRecord(
    val id: Long,
    val teamA: String,
    val teamB: String,
    val sets: List<SetScore>,
    val isFinished: Boolean,
)

@Serializable
data class SavedData(
    val ongoing: OngoingMatch? = null,
    val records: List<MatchRecord> = emptyList(),
    /** Kept to prefill the setup screen of the next match. */
    val lastConfig: MatchConfig? = null,
)

class Storage(context: Context) {
    private val preferences = context.getSharedPreferences("scoreboard", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): SavedData {
        val text = preferences.getString(KEY, null) ?: return SavedData()
        return runCatching { json.decodeFromString<SavedData>(text) }.getOrElse {
            // Keep the unreadable text so the next save does not destroy it.
            preferences.edit().putString("$KEY.unreadable", text).apply()
            SavedData()
        }
    }

    fun save(data: SavedData) {
        preferences.edit().putString(KEY, json.encodeToString(data)).apply()
    }

    private companion object {
        const val KEY = "data"
    }
}
