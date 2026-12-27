package com.levelup2027.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.data.BodyMetric
import com.levelup2027.domain.MetricType

/** Hand entry and the latest values of one body measure. */
@Composable
fun MetricSection(
    type: MetricType,
    metrics: List<BodyMetric>,
    today: Long,
    onAdd: (Long, Double) -> Unit,
    onDelete: (BodyMetric) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<BodyMetric?>(null) }
    val locale = LocalLocale.current.platformLocale
    val title = stringResource(if (type == MetricType.WEIGHT_KG) R.string.weight else R.string.waist)
    val label = stringResource(if (type == MetricType.WEIGHT_KG) R.string.weight_kg else R.string.waist_cm)
    val unit = if (type == MetricType.WEIGHT_KG) R.string.kg_value else R.string.cm_value

    Text(title, style = MaterialTheme.typography.titleLarge)
    val value = parseDecimal(text)?.takeIf { it > 0.0 && it <= 500.0 }
    DecimalEntry(label, text) { text = it }
    OutlinedButton(enabled = value != null, onClick = {
        value?.let { onAdd(today, it) }
        text = ""
    }) { Text(stringResource(R.string.add_item, title)) }

    metrics
        .filter { !it.hidden && it.type == type }
        .sortedByDescending { it.date }
        .take(10)
        .forEach { metric ->
            SectionCard {
                Text(formatDate(metric.date) + " · " + stringResource(unit, "%.1f".format(locale, metric.value)))
                TextButton(onClick = { deleting = metric }) { Text(stringResource(R.string.delete)) }
            }
        }

    deleting?.let { metric ->
        ConfirmDialog(
            title = stringResource(R.string.delete),
            message = stringResource(R.string.delete_forever, formatDate(metric.date)),
            onDismiss = { deleting = null },
        ) {
            deleting = null
            onDelete(metric)
        }
    }
}
