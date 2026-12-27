package com.levelup2027.ui.life

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.ui.ConfirmDialog
import com.levelup2027.ui.DropdownPicker
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** A scrolling form. [onDelete] adds a delete button. */
@Composable
fun EditDialog(
    title: String,
    canSave: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                content()
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = canSave, onClick = onSave) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** For log rows, which cannot be undone. */
@Composable
fun DeleteDialog(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.delete),
        message = stringResource(R.string.delete_forever, name),
        onDismiss = onDismiss,
        onConfirm = onConfirm,
    )
}

/** [month] is yyyymm. */
@Composable
fun monthLabel(month: Int): String {
    val locale = LocalLocale.current.platformLocale
    return LocalDate.of(month / 100, month % 100, 1).format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
}

/** Months of 2027 and 2028, plus the current value. */
@Composable
fun MonthPicker(month: Int?, onPick: (Int?) -> Unit) {
    val none = stringResource(R.string.no_month)
    val months = (listOfNotNull(month) + listOf(2027, 2028).flatMap { year -> (1..12).map { year * 100 + it } })
        .distinct()
        .sorted()
    val options: List<Pair<Int?, String>> = listOf(null to none) + months.map { it to monthLabel(it) }
    DropdownPicker(if (month == null) none else monthLabel(month), options, onPick)
}
