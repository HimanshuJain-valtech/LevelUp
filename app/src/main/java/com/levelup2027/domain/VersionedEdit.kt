package com.levelup2027.domain

import com.levelup2027.data.TemplateBlock

/** Rows to write and rows to remove. */
data class RowChanges(
    val upserts: List<TemplateBlock> = emptyList(),
    val deletes: List<TemplateBlock> = emptyList(),
)

/** "From now on" edits: rows that were already in force are closed, never rewritten. */
object VersionedEdit {
    fun isOpen(row: TemplateBlock, today: Long): Boolean {
        val end = row.validTo
        return end == null || end >= today
    }

    fun edit(row: TemplateBlock, fields: BlockFields, today: Long, newRowId: String): RowChanges {
        val changed = row.copy(
            startMin = fields.startMin,
            endMin = fields.endMin,
            title = fields.title,
            kind = fields.kind,
            habitId = fields.habitId,
        )
        return if (row.validFrom < today) {
            RowChanges(
                upserts = listOf(
                    row.copy(validTo = today - 1),
                    changed.copy(rowId = newRowId, validFrom = today),
                ),
            )
        } else {
            RowChanges(upserts = listOf(changed))
        }
    }

    fun delete(row: TemplateBlock, today: Long): RowChanges =
        if (row.validFrom < today) {
            RowChanges(upserts = listOf(row.copy(validTo = today - 1)))
        } else {
            RowChanges(deletes = listOf(row))
        }

    /** Replaces a template's open rows with the original ones, effective today. */
    fun reset(
        templateId: String,
        current: List<TemplateBlock>,
        seed: List<TemplateBlock>,
        today: Long,
        newId: () -> String,
    ): RowChanges {
        val removed = current
            .filter { it.templateId == templateId && isOpen(it, today) }
            .map { delete(it, today) }
        val restored = seed
            .filter { it.templateId == templateId }
            .map { it.copy(rowId = newId(), validFrom = today, validTo = null) }
        return RowChanges(
            upserts = removed.flatMap { it.upserts } + restored,
            deletes = removed.flatMap { it.deletes },
        )
    }
}
