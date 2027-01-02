package com.brewprint.data

import java.io.File
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The MCP server's run_out_test.ts works through the same cases, so Claude's answer and the app's card agree. */
class RunOutTest {
    @Serializable private class Fixture(val zone: String, val time: String, val cases: List<Case>)
    @Serializable private class Case(val name: String, val today: String, val beans: List<Beans>, val brews: List<Brewed>, val runOut: Answer)
    @Serializable private class Brewed(val beans: String, val batch: String?, val dose: Double, val on: List<String>, val unloggedAfter: Boolean = false)
    @Serializable private data class Answer(val status: String, val runOutDate: String?, val gramsLeft: Double?, val gramsPerDay: Double?, val lastBrewDate: String?)

    @Test fun `the run-out date follows the cases shared with the MCP server`() {
        val fixture = Json.decodeFromString<Fixture>(File("../supabase/functions/brewprint-mcp/fixtures/run-out.json").readText())
        fixture.cases.forEach { case ->
            val brews = case.brews.flatMap { brewed ->
                brewed.on.map { date ->
                    BrewRecord(startedAt = OffsetDateTime.parse(date + fixture.time).toInstant().toEpochMilli(), beans = Beans(id = brewed.beans), grinder = Grinder(), setting = 20,
                        recipe = Recipe(dose = brewed.dose), batchId = brewed.batch, unloggedAfter = brewed.unloggedAfter)
                }
            }
            val runOut = AppState(beans = case.beans, brews = brews).runOut(LocalDate.parse(case.today), ZoneId.of(fixture.zone))
            // The app shows no card for either; only the server says which it is.
            if (case.runOut.status in listOf("no_weight", "no_brews")) return@forEach assertNull(case.name, runOut)
            assertEquals(case.name, case.runOut, runOut?.run {
                Answer(status.name.lowercase(), date?.toString(), roundedAmount(gramsLeft), roundedAmount(gramsPerDay), lastBrewDate.toString())
            })
        }
    }
}
