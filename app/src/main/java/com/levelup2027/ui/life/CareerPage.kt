package com.levelup2027.ui.life

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.data.CareerLog
import com.levelup2027.data.Project
import com.levelup2027.domain.Bucket
import com.levelup2027.domain.ConsistencyStats
import com.levelup2027.domain.Period
import com.levelup2027.domain.ProjectStage
import com.levelup2027.ui.ButtonRow
import com.levelup2027.ui.ChipRow
import com.levelup2027.ui.DateButton
import com.levelup2027.ui.DropdownPicker
import com.levelup2027.ui.GameButton
import com.levelup2027.ui.GameOutlinedButton
import com.levelup2027.ui.NumberEntry
import com.levelup2027.ui.SectionCard
import com.levelup2027.ui.SwitchRow
import com.levelup2027.ui.TextEntry
import com.levelup2027.ui.formatDate

private fun ProjectStage.labelRes(): Int = when (this) {
    ProjectStage.LEARN -> R.string.stage_learn
    ProjectStage.EXPERIMENT -> R.string.stage_experiment
    ProjectStage.BUILD -> R.string.stage_build
    ProjectStage.PUBLISH -> R.string.stage_publish
    ProjectStage.IMPROVE -> R.string.stage_improve
}

@Composable
fun CareerPage(state: LifeState, viewModel: LifeViewModel) {
    var editing by remember { mutableStateOf<Project?>(null) }
    var logging by remember { mutableStateOf<CareerLog?>(null) }
    var deleting by remember { mutableStateOf<CareerLog?>(null) }
    val projects = state.data.plan.projects

    val monthStart = ConsistencyStats.periodStart(Period.MONTH, state.today)
    val month = Bucket(monthStart, ConsistencyStats.periodEnd(Period.MONTH, monthStart))
    val minutes = ConsistencyStats.careerMin(state.data, month)
    Text(
        if (minutes == null) {
            stringResource(R.string.career_none_this_month)
        } else {
            stringResource(R.string.career_this_month, minutes / 60, minutes % 60)
        },
    )
    ButtonRow {
        GameButton(onClick = { logging = CareerLog(viewModel.newId(), state.today, 30) }) {
            Text(stringResource(R.string.log_time))
        }
        GameOutlinedButton(onClick = {
            editing = Project(viewModel.newId(), "", ProjectStage.LEARN, sort = projects.size + 1)
        }) { Text(stringResource(R.string.add_project)) }
    }

    if (projects.isEmpty()) Text(stringResource(R.string.nothing_yet))
    projects.forEach { project ->
        SectionCard {
            Text(project.title, style = MaterialTheme.typography.titleMedium)
            val stage = stringResource(project.stage.labelRes())
            val planned = project.month
            Text(if (planned == null) stage else stage + " · " + monthLabel(planned))
            if (project.note.isNotBlank()) Text(project.note)
            CheckRow(stringResource(R.string.done), project.done) { done ->
                viewModel.planEdit { it.saveProject(project.copy(done = done)) }
            }
            TextButton(onClick = { editing = project }) { Text(stringResource(R.string.edit)) }
        }
    }

    Text(stringResource(R.string.time_log), style = MaterialTheme.typography.titleLarge)
    if (state.data.careerLogs.isEmpty()) Text(stringResource(R.string.nothing_yet))
    state.data.careerLogs.sortedByDescending { it.date }.take(30).forEach { log ->
        SectionCard {
            Text(formatDate(log.date) + " · " + stringResource(R.string.minutes_value, log.minutes))
            projects.firstOrNull { it.id == log.projectId }?.let { Text(it.title) }
            if (log.note.isNotBlank()) Text(log.note)
            ButtonRow {
                TextButton(onClick = { logging = log }) { Text(stringResource(R.string.edit)) }
                TextButton(onClick = { deleting = log }) { Text(stringResource(R.string.delete)) }
            }
        }
    }

    editing?.let { project ->
        var title by remember(project) { mutableStateOf(project.title) }
        var stage by remember(project) { mutableStateOf(project.stage) }
        var note by remember(project) { mutableStateOf(project.note) }
        var planned by remember(project) { mutableStateOf(project.month) }
        var done by remember(project) { mutableStateOf(project.done) }
        EditDialog(
            title = stringResource(R.string.project),
            canSave = title.isNotBlank(),
            onDismiss = { editing = null },
            onSave = {
                editing = null
                val saved = project.copy(
                    title = title.trim(),
                    stage = stage,
                    note = note.trim(),
                    month = planned,
                    done = done,
                )
                viewModel.planEdit { it.saveProject(saved) }
            },
            onDelete = if (projects.none { it.id == project.id }) {
                null
            } else {
                {
                    editing = null
                    viewModel.planEdit { it.deleteProject(project) }
                }
            },
        ) {
            TextEntry(stringResource(R.string.block_title), title) { title = it }
            ChipRow(ProjectStage.entries.map { it to stringResource(it.labelRes()) }, stage) { stage = it }
            MonthPicker(planned) { planned = it }
            TextEntry(stringResource(R.string.note), note) { note = it }
            SwitchRow(stringResource(R.string.done), done) { done = it }
        }
    }

    logging?.let { log ->
        var date by remember(log) { mutableStateOf(log.date) }
        var spent by remember(log) { mutableStateOf(log.minutes.toString()) }
        var projectId by remember(log) { mutableStateOf(log.projectId) }
        var note by remember(log) { mutableStateOf(log.note) }
        val value = spent.toIntOrNull()?.takeIf { it in 1..1440 }
        EditDialog(
            title = stringResource(R.string.log_time),
            canSave = value != null,
            onDismiss = { logging = null },
            onSave = {
                logging = null
                if (value != null) {
                    val saved = log.copy(date = date, minutes = value, projectId = projectId, note = note.trim())
                    viewModel.write { it.saveCareerLog(saved) }
                }
            },
        ) {
            DateButton(stringResource(R.string.date), date, state.today) { date = it.coerceIn(0L, 100_000L) }
            NumberEntry(stringResource(R.string.duration_minutes), spent) { spent = it }
            val none = stringResource(R.string.no_project)
            val options: List<Pair<String?, String>> = listOf(null to none) + projects.map { it.id to it.title }
            DropdownPicker(projects.firstOrNull { it.id == projectId }?.title ?: none, options) { projectId = it }
            TextEntry(stringResource(R.string.note), note) { note = it }
        }
    }

    deleting?.let { log ->
        DeleteDialog(formatDate(log.date), onDismiss = { deleting = null }) {
            deleting = null
            viewModel.write { it.deleteCareerLog(log) }
        }
    }
}
