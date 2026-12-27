package com.levelup2027.data

import com.levelup2027.domain.AppSettings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull

@Serializable
data class BackupData(
    val schemaVersion: Int,
    val exportedAt: String,
    val appVersion: String,
    val plan: PlanData,
    val logs: List<HabitLog>,
    val days: List<DayRecord>,
    val settings: AppSettings,
)

enum class BackupProblem { UNREADABLE, MALFORMED, NEWER_VERSION, BAD_VERSION, DUPLICATE, OUT_OF_RANGE, DANGLING, EMPTY }

sealed interface BackupResult {
    data class Ok(val data: BackupData) : BackupResult
    /** [detail] names the part of the file at fault. */
    data class Rejected(val problem: BackupProblem, val detail: String = "") : BackupResult
}

object BackupCodec {
    const val SCHEMA_VERSION = 1

    private val json = Json { encodeDefaults = true }

    fun encode(data: BackupData): String = json.encodeToString(data)

    fun decode(text: String): BackupResult {
        val data = try {
            val root = json.parseToJsonElement(text) as? JsonObject
                ?: return BackupResult.Rejected(BackupProblem.MALFORMED)
            val version = (root["schemaVersion"] as? JsonPrimitive)?.intOrNull
                ?: return BackupResult.Rejected(BackupProblem.BAD_VERSION)
            if (version > SCHEMA_VERSION) return BackupResult.Rejected(BackupProblem.NEWER_VERSION, "$version")
            if (version < 1) return BackupResult.Rejected(BackupProblem.BAD_VERSION, "$version")
            json.decodeFromJsonElement<BackupData>(root)
        } catch (e: IllegalArgumentException) {
            // SerializationException is a subclass.
            return BackupResult.Rejected(BackupProblem.MALFORMED)
        }
        return validate(data) ?: BackupResult.Ok(data)
    }

    private fun validate(data: BackupData): BackupResult.Rejected? {
        val plan = data.plan
        if (plan.templates.isEmpty() || plan.habits.isEmpty()) return BackupResult.Rejected(BackupProblem.EMPTY)

        val keys: List<Pair<String, List<Any>>> = listOf(
            "templates" to plan.templates.map { it.id },
            "blocks" to plan.blocks.map { it.rowId },
            "assignments" to plan.assignments.map { it.weekday to it.validFrom },
            "choices" to plan.choices.map { it.date },
            "overrides" to plan.overrides.map { it.id },
            "habits" to plan.habits.map { it.id },
            "policies" to plan.policies.map { it.effectiveFrom },
            "logs" to data.logs.map { it.date to it.habitId },
            "days" to data.days.map { it.date },
        )
        keys.firstOrNull { (_, list) -> list.size != list.toSet().size }?.let {
            return BackupResult.Rejected(BackupProblem.DUPLICATE, it.first)
        }

        val s = data.settings
        val bad = when {
            !plan.blocks.all {
                minutes(it.startMin) && minutes(it.endMin) && date(it.validFrom) &&
                    (it.validTo == null || date(it.validTo))
            } -> "blocks"
            !plan.assignments.all { it.weekday in 1..7 && date(it.validFrom) } -> "assignments"
            !plan.choices.all { date(it.date) } -> "choices"
            !plan.overrides.all {
                date(it.date) && (it.startMin == null || minutes(it.startMin)) &&
                    (it.endMin == null || minutes(it.endMin))
            } -> "overrides"
            !plan.habits.all {
                it.xpNormal in 0..1000 && it.targetPerWeek in 0..7 &&
                    (it.suggestFrom == null || date(it.suggestFrom))
            } -> "habits"
            !plan.policies.all {
                date(it.effectiveFrom) && it.minHabits in 1..50 && it.daysPerWeek in 1..7 &&
                    it.passesPerMonth in 0..31
            } -> "policies"
            !data.logs.all { date(it.date) && it.xp in 0..1200 } -> "logs"
            !data.days.all {
                date(it.date) && it.capSnapshot in 0..10_000 &&
                    (it.bedMin == null || it.bedMin in 0..1439) &&
                    (it.wakeMin == null || it.wakeMin in 0..1439)
            } -> "days"
            s.dailyCap !in 0..10_000 || s.rolloverMin !in 0..719 || s.sleepTargetMin !in 60..900 ||
                s.usualWakeMin !in 0..1439 || s.commuteMin !in 0..300 -> "settings"
            else -> null
        }
        if (bad != null) return BackupResult.Rejected(BackupProblem.OUT_OF_RANGE, bad)

        val templates = plan.templates.map { it.id }.toSet()
        val dangling = when {
            plan.blocks.any { it.templateId !in templates } -> "blocks"
            plan.assignments.any { it.templateId !in templates } -> "assignments"
            plan.choices.any { it.templateId !in templates } -> "choices"
            else -> null
        }
        return dangling?.let { BackupResult.Rejected(BackupProblem.DANGLING, it) }
    }

    private fun minutes(value: Int) = value in 0..2880

    private fun date(value: Long) = value in 0L..100_000L
}
