package com.volleymatchstate.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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
import com.volleymatchstate.data.MatchRecord
import java.text.DateFormat
import java.util.Date

@Composable
fun HistoryScreen(records: List<MatchRecord>, onDelete: (Long) -> Unit, onBack: () -> Unit) {
    var pendingDelete by rememberSaveable { mutableStateOf<Long?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Kayıtlı Sonuçlar",
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
            )
            TextButton(onClick = onBack) { Text("Geri") }
        }
        if (records.isEmpty()) Text("Henüz tamamlanan set yok.")

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(records, key = { it.id }) { record ->
                RecordCard(record) { pendingDelete = record.id }
            }
        }
    }

    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Kayıt silinsin mi?") },
            confirmButton = {
                TextButton(onClick = { onDelete(id); pendingDelete = null }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
private fun RecordCard(record: MatchRecord, onDelete: () -> Unit) {
    val setsA = record.sets.count { it.pointsA > it.pointsB }
    val setsB = record.sets.size - setsA
    val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(record.id))

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(
                "${record.teamA}  $setsA - $setsB  ${record.teamB}",
                style = MaterialTheme.typography.titleMedium,
            )
            record.sets.forEachIndexed { index, set ->
                Text("${index + 1}. set: ${set.pointsA} - ${set.pointsB}")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val status = if (record.isFinished) "" else " · tamamlanmadı"
                Text("$date$status", Modifier.weight(1f))
                TextButton(onClick = onDelete) { Text("Sil") }
            }
        }
    }
}
