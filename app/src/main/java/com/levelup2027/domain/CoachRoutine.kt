package com.levelup2027.domain

import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

/** The coach's reply. No defaults, so a missing field fails the parse. */
@Serializable
data class CoachRoutine(
    val routineName: String,
    val summary: String,
    val items: List<CoachItem>,
    /** 1 is Monday. */
    val weekdays: List<Int>,
    val cautions: List<String>,
)

@Serializable
data class CoachItem(
    val exerciseName: String,
    val unit: ExerciseUnit,
    val sets: Int,
    val minTarget: Int,
    val maxTarget: Int,
    val restSec: Int,
    val loadText: String,
    val note: String,
)

object CoachReplyParser {
    /** Null for anything that is not exactly one reply object. */
    fun parse(text: String): CoachRoutine? =
        try {
            Json.decodeFromString<CoachRoutine>(text)
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
}
