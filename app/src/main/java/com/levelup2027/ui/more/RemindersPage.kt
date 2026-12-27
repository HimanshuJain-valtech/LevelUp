package com.levelup2027.ui.more

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.ui.ButtonRow
import com.levelup2027.data.Reminder
import com.levelup2027.domain.HabitStatus
import com.levelup2027.domain.ReminderKind
import com.levelup2027.domain.ReminderTimes
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.SwitchRow
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.TimeButton
import com.levelup2027.ui.formatTime
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.UUID

private fun ReminderKind.labelRes(): Int = when (this) {
    ReminderKind.HABIT -> R.string.habit
    ReminderKind.BACKUP -> R.string.backup
    ReminderKind.REVIEW -> R.string.review
    ReminderKind.CUSTOM -> R.string.custom
}

@Composable
fun RemindersPage(state: MoreState, viewModel: MoreViewModel) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<Reminder?>(null) }
    /** The reminder to switch on once notifications are allowed. */
    var waitingId by rememberSaveable { mutableStateOf<String?>(null) }
    var denied by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val reminder = state.plan.reminders.firstOrNull { it.id == waitingId }
        waitingId = null
        denied = !granted
        if (granted && reminder != null) viewModel.saveReminder(reminder.copy(enabled = true))
    }
    val locale = LocalLocale.current.platformLocale
    val dayNames = DayOfWeek.values().map { it.getDisplayName(TextStyle.SHORT, locale) }

    Text(stringResource(R.string.reminders_note))
    if (denied) Text(stringResource(R.string.notifications_denied), color = MaterialTheme.colorScheme.tertiary)
    OutlinedButton(onClick = {
        editing = Reminder(UUID.randomUUID().toString(), ReminderKind.CUSTOM, "", 540, 127)
    }) { Text(stringResource(R.string.add_reminder)) }

    state.plan.reminders.forEach { reminder ->
        SectionCard {
            SwitchRow(reminder.title, reminder.enabled) { on ->
                val allowed = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                if (on && !allowed) {
                    waitingId = reminder.id
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.saveReminder(reminder.copy(enabled = on))
                }
            }
            val days = dayNames.filterIndexed { index, _ -> reminder.daysMask and (1 shl index) != 0 }
            Text(
                formatTime(reminder.timeMin) + " · " +
                    if (days.size == 7) stringResource(R.string.every_day) else days.joinToString(" "),
            )
            if (ReminderTimes.isQuiet(reminder.timeMin)) Text(stringResource(R.string.quiet_note))
            ButtonRow {
                TextButton(onClick = { editing = reminder }) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = { viewModel.deleteReminder(reminder) }) { Text(stringResource(R.string.delete)) }
            }
        }
    }

    editing?.let { reminder ->
        ReminderDialog(reminder, state, dayNames, onDismiss = { editing = null }) {
            editing = null
            viewModel.saveReminder(it)
        }
    }
}

@Composable
private fun ReminderDialog(
    reminder: Reminder,
    state: MoreState,
    dayNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (Reminder) -> Unit,
) {
    var title by remember { mutableStateOf(reminder.title) }
    var time by remember { mutableStateOf(reminder.timeMin) }
    var mask by remember { mutableStateOf(reminder.daysMask) }
    var kind by remember { mutableStateOf(reminder.kind) }
    var habitId by remember { mutableStateOf(reminder.habitId) }
    val habits = state.plan.habits.filter { it.status != HabitStatus.ARCHIVED }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextEntry(stringResource(R.string.name), title) { title = it }
                val kinds = ReminderKind.entries.map { it to stringResource(it.labelRes()) }
                DropdownPicker(stringResource(kind.labelRes()), kinds) { kind = it }
                if (kind == ReminderKind.HABIT) {
                    val none = stringResource(R.string.no_habit)
                    val linked = habits.firstOrNull { it.id == habitId }?.name ?: none
                    val options: List<Pair<String?, String>> =
                        listOf(null to none) + habits.map { it.id to it.name }
                    DropdownPicker(stringResource(R.string.linked_habit, linked), options) { habitId = it }
                }
                TimeButton(stringResource(R.string.time), time, time) { time = it }
                dayNames.forEachIndexed { index, name ->
                    SwitchRow(name, mask and (1 shl index) != 0) { on ->
                        mask = if (on) mask or (1 shl index) else mask and (1 shl index).inv()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank() && mask != 0, onClick = {
                onSave(
                    reminder.copy(
                        title = title.trim(),
                        timeMin = time,
                        daysMask = mask,
                        kind = kind,
                        habitId = habitId.takeIf { kind == ReminderKind.HABIT },
                    ),
                )
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
