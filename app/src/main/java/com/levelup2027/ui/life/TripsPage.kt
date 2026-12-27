package com.levelup2027.ui.life

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.data.Trip
import com.levelup2027.domain.TripStatus
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.DateButton
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.formatDate

private fun TripStatus.labelRes(): Int = when (this) {
    TripStatus.IDEA -> R.string.trip_idea
    TripStatus.PLANNED -> R.string.status_planned
    TripStatus.DONE -> R.string.done
}

@Composable
fun TripsPage(state: LifeState, viewModel: LifeViewModel) {
    var editing by remember { mutableStateOf<Trip?>(null) }
    var deleting by remember { mutableStateOf<Trip?>(null) }
    val trips = state.data.trips

    OutlinedButton(onClick = { editing = Trip(viewModel.newId(), "") }) { Text(stringResource(R.string.add_trip)) }
    if (trips.isEmpty()) Text(stringResource(R.string.nothing_yet))

    listOf(TripStatus.PLANNED, TripStatus.IDEA, TripStatus.DONE).forEach { status ->
        val rows = trips.filter { it.status == status }.sortedBy { it.date ?: Long.MAX_VALUE }
        if (rows.isNotEmpty()) Text(stringResource(status.labelRes()), style = MaterialTheme.typography.titleLarge)
        rows.forEach { trip ->
            SectionCard {
                Text(trip.title, style = MaterialTheme.typography.titleMedium)
                trip.date?.let { Text(formatDate(it)) }
                trip.cost?.let { Text(stringResource(R.string.cost_line, it)) }
                if (trip.note.isNotBlank()) Text(trip.note)
                ButtonRow {
                    TextButton(onClick = { editing = trip }) { Text(stringResource(R.string.edit)) }
                    TextButton(onClick = { deleting = trip }) { Text(stringResource(R.string.delete)) }
                }
            }
        }
    }

    editing?.let { trip ->
        var title by remember(trip) { mutableStateOf(trip.title) }
        var status by remember(trip) { mutableStateOf(trip.status) }
        var date by remember(trip) { mutableStateOf(trip.date) }
        var cost by remember(trip) { mutableStateOf(trip.cost?.toString().orEmpty()) }
        var note by remember(trip) { mutableStateOf(trip.note) }
        EditDialog(
            title = stringResource(R.string.trip),
            canSave = title.isNotBlank(),
            onDismiss = { editing = null },
            onSave = {
                editing = null
                val saved = trip.copy(
                    title = title.trim(),
                    status = status,
                    date = if (status == TripStatus.DONE) date ?: state.today else date,
                    cost = cost.toIntOrNull(),
                    note = note.trim(),
                )
                viewModel.write { it.saveTrip(saved) }
            },
        ) {
            TextEntry(stringResource(R.string.block_title), title) { title = it }
            ChipRow(TripStatus.entries.map { it to stringResource(it.labelRes()) }, status) { status = it }
            DateButton(stringResource(R.string.date), date, state.today) { date = it.coerceIn(0L, 100_000L) }
            if (date != null) {
                TextButton(onClick = { date = null }) { Text(stringResource(R.string.clear)) }
            }
            NumberEntry(stringResource(R.string.cost), cost) { cost = it }
            TextEntry(stringResource(R.string.note), note) { note = it }
        }
    }

    deleting?.let { trip ->
        DeleteDialog(trip.title, onDismiss = { deleting = null }) {
            deleting = null
            viewModel.write { it.deleteTrip(trip) }
        }
    }
}
