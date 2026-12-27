package com.levelup2027.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.levelup2027.R
import com.levelup2027.domain.PlanWarning
import com.levelup2027.domain.PlannedBlock
import com.levelup2027.ui.formatTime
import com.levelup2027.ui.labelRes

@Composable
fun BlockRow(block: PlannedBlock, editable: Boolean, onEdit: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    formatTime(block.fields.startMin) + " – " + formatTime(block.fields.endMin),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(block.fields.title, style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(block.fields.kind.labelRes()), style = MaterialTheme.typography.bodySmall)
            }
            if (editable) {
                TextButton(onClick = onEdit) { Text(stringResource(R.string.edit)) }
            }
        }
    }
}

@Composable
fun WarningText(warning: PlanWarning) {
    val text = when (warning) {
        is PlanWarning.Overlap -> stringResource(R.string.warn_overlap, warning.first, warning.second)
        is PlanWarning.BadDuration -> stringResource(R.string.warn_duration, warning.title)
        is PlanWarning.ShortSleep ->
            stringResource(R.string.warn_sleep, warning.minutes / 60, warning.minutes % 60)
    }
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
}
