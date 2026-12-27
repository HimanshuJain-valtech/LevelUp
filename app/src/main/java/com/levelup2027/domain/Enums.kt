package com.levelup2027.domain

import kotlinx.serialization.Serializable

@Serializable
enum class Level { MIN, NORMAL, BONUS, REST }

@Serializable
enum class Category { FITNESS, MIND, CAREER, LIFE }

@Serializable
enum class HabitStatus { ACTIVE, LATER, PAUSED, ARCHIVED }

@Serializable
enum class BlockKind { NORMAL, COMMUTE, WORK, FREE }

@Serializable
enum class OverrideAction { EDIT, SKIP, ADD }

object HabitIds {
    const val SLEEP = "sleep"
    const val MOVE = "move"
    const val KRIYA = "kriya"
}

object TemplateIds {
    const val LATE = "late"
}
