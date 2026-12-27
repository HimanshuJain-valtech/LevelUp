package com.levelup2027.domain

/**
 * The JSON schema both providers are given. Ranges are not part of it (the APIs refuse
 * min/max keywords); [RoutineValidator] checks them on the phone.
 */
object CoachSchema {
    private val string = mapOf("type" to "string")
    private val integer = mapOf("type" to "integer")

    private fun array(items: Map<String, Any>) = mapOf("type" to "array", "items" to items)

    private fun closedObject(properties: Map<String, Any>): Map<String, Any> = mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to properties.keys.toList(),
        "additionalProperties" to false,
    )

    private val item = closedObject(
        mapOf(
            "exerciseName" to string,
            "unit" to mapOf("type" to "string", "enum" to ExerciseUnit.entries.map { it.name }),
            "sets" to integer,
            "minTarget" to integer,
            "maxTarget" to integer,
            "restSec" to integer,
            "loadText" to string,
            "note" to string,
        ),
    )

    val json: Map<String, Any> = closedObject(
        mapOf(
            "routineName" to string,
            "summary" to string,
            "items" to array(item),
            "weekdays" to array(mapOf("type" to "integer", "enum" to (1..7).toList())),
            "cautions" to array(string),
        ),
    )
}
