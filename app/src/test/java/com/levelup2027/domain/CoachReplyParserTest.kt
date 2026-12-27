package com.levelup2027.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachReplyParserTest {
    private val item = """{"exerciseName":"Plank","unit":"SECONDS","sets":3,"minTarget":20,""" +
        """"maxTarget":40,"restSec":45,"loadText":"","note":""}"""
    private val valid = """{"routineName":"Core","summary":"s","items":[$item],"weekdays":[2],"cautions":[]}"""

    @Test
    fun readsAValidReply() {
        val routine = CoachReplyParser.parse(valid)
        assertEquals("Core", routine?.routineName)
        assertEquals(ExerciseUnit.SECONDS, routine?.items?.single()?.unit)
    }

    @Test
    fun rejectsMissingAndUnknownFields() {
        assertNull(CoachReplyParser.parse(valid.replace(""","cautions":[]""", "")))
        assertNull(CoachReplyParser.parse(valid.replace(""""sets":3,""", "")))
        assertNull(CoachReplyParser.parse(valid.replace(""""summary":"s",""", """"summary":"s","x":1,""")))
    }

    @Test
    fun rejectsExtraText() {
        assertNull(CoachReplyParser.parse("Here is your plan: $valid"))
        assertNull(CoachReplyParser.parse("$valid Enjoy."))
        assertNull(CoachReplyParser.parse(""))
    }

    @Test
    fun rejectsWrongTypesAndOverflow() {
        assertNull(CoachReplyParser.parse(valid.replace("SECONDS", "HOURS")))
        assertNull(CoachReplyParser.parse(valid.replace(""""sets":3""", """"sets":99999999999""")))
    }

    @Test
    fun absurdNumbersParseButFailValidation() {
        val routine = CoachReplyParser.parse(valid.replace(""""sets":3""", """"sets":500"""))
        assertNotNull(routine)
        assertTrue(RoutineValidator.problems(routine!!).any { it.kind == ProblemKind.SETS })
    }
}
