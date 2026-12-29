package com.levelup2027.data

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class MigrationSqlTest {
    @Test
    fun handWrittenTableMatchesTheExportedSchema() {
        // Unit tests run in the module folder. The build writes the schema before them, except
        // when it reuses cached output; then there is nothing to compare unless it is committed.
        val file = File("schemas/com.levelup2027.data.LevelUpDatabase/3.json")
        assumeTrue(file.exists())
        val schema = file.readText()
        val entity = Json.parseToJsonElement(schema).jsonObject.getValue("database")
            .jsonObject.getValue("entities").jsonArray
            .map { it.jsonObject }
            .single { it.getValue("tableName").jsonPrimitive.content == "block_tick" }
        val sql = entity.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", "block_tick")
        assertEquals(sql, CREATE_BLOCK_TICK)
    }
}
