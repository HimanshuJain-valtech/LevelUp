package com.levelup2027.domain

import com.levelup2027.data.DayTemplate
import com.levelup2027.data.PlanData
import java.time.LocalDate

/** The editable values of a block. [endMin] may exceed 1440. */
data class BlockFields(
    val startMin: Int,
    val endMin: Int,
    val title: String,
    val kind: BlockKind,
    val habitId: String?,
)

data class PlannedBlock(
    val fields: BlockFields,
    /** Null for a block added for one day only. */
    val lineageId: String?,
    val overrideId: String?,
    val userEdited: Boolean,
)

data class ResolvedDay(val template: DayTemplate?, val blocks: List<PlannedBlock>)

sealed interface PlanWarning {
    data class Overlap(val first: String, val second: String) : PlanWarning
    data class BadDuration(val title: String) : PlanWarning
    data class ShortSleep(val minutes: Int) : PlanWarning
}

object DayPlanner {
    fun templateId(date: Long, plan: PlanData): String? {
        plan.choices.firstOrNull { it.date == date }?.let { return it.templateId }
        val weekday = LocalDate.ofEpochDay(date).dayOfWeek.value
        return plan.assignments
            .filter { it.weekday == weekday && it.validFrom <= date }
            .maxByOrNull { it.validFrom }
            ?.templateId
    }

    fun resolve(date: Long, plan: PlanData): ResolvedDay {
        val id = templateId(date, plan)
        val overrides = plan.overrides.filter { it.date == date }
        val byLineage = overrides
            .filter { it.action != OverrideAction.ADD && it.lineageId != null }
            .associateBy { it.lineageId }

        val fromTemplate = plan.blocks
            .filter { block ->
                val end = block.validTo
                block.templateId == id && block.validFrom <= date && (end == null || date <= end)
            }
            .mapNotNull { block ->
                val change = byLineage[block.lineageId]
                if (change?.action == OverrideAction.SKIP) return@mapNotNull null
                val fields = BlockFields(
                    startMin = change?.startMin ?: block.startMin,
                    endMin = change?.endMin ?: block.endMin,
                    title = change?.title ?: block.title,
                    kind = change?.kind ?: block.kind,
                    // An edit stores the final habit link, so null means "no habit".
                    habitId = if (change != null) change.habitId else block.habitId,
                )
                PlannedBlock(fields, block.lineageId, change?.id, change?.byUser == true)
            }

        val added = overrides.filter { it.action == OverrideAction.ADD }.map {
            val start = it.startMin ?: 0
            val fields = BlockFields(start, it.endMin ?: start, it.title.orEmpty(), it.kind ?: BlockKind.NORMAL, it.habitId)
            PlannedBlock(fields, null, it.id, it.byUser)
        }

        val blocks = (fromTemplate + added).sortedWith(compareBy({ it.fields.startMin }, { it.fields.endMin }))
        return ResolvedDay(plan.templates.firstOrNull { it.id == id }, blocks)
    }

    /** Warnings inform; they never block a change. */
    fun validate(day: List<PlannedBlock>, nextDay: List<PlannedBlock>, sleepTargetMin: Int): List<PlanWarning> {
        val warnings = mutableListOf<PlanWarning>()
        val sorted = day.map { it.fields }.sortedBy { it.startMin }
        sorted.filter { it.endMin <= it.startMin }.forEach { warnings += PlanWarning.BadDuration(it.title) }
        val valid = sorted.filter { it.endMin > it.startMin }
        for (i in valid.indices) {
            for (j in i + 1 until valid.size) {
                if (valid[j].startMin < valid[i].endMin) {
                    warnings += PlanWarning.Overlap(valid[i].title, valid[j].title)
                }
            }
        }
        val lastEnd = valid.maxOfOrNull { it.endMin }
        val nextStart = nextDay.minOfOrNull { it.fields.startMin }
        if (lastEnd != null && nextStart != null) {
            val sleep = 1440 + nextStart - lastEnd
            if (sleep < sleepTargetMin) warnings += PlanWarning.ShortSleep(sleep.coerceAtLeast(0))
        }
        return warnings
    }
}
