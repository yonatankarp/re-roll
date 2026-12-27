package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.progression.LevelUpHp
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

// How Hit Points go up at a level, as a save keeps it: the run's way written only when it is not the fixed value, a
// rolled level's face, the pick made when asked, and the question; anything else there refused as malformed.

/** The state as saved, of a run that has its system state [edited]. */
private fun aStateSavedAs(edited: (JsonObject) -> JsonObject): SavedText {
    val save = Json.parseToJsonElement(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_THIEF)))).text).jsonObject
    val log = save.getValue("log").jsonArray.single().jsonObject
    val started = log.getValue("events").jsonArray.single().jsonObject
    val state = started.getValue("state").jsonObject
    val system = edited(state.getValue("system").jsonObject)
    val events = JsonArray(listOf(JsonObject(started + ("state" to JsonObject(state + ("system" to system))))))
    return SavedText(JsonObject(save + ("log" to JsonArray(listOf(JsonObject(log + ("events" to events)))))).toString())
}

private const val THE_STATE = "save.log.0.events.0.state.system"

class LevelUpHpSavedTest {
    @Test
    fun `a run taking the fixed value writes no key, and one that rolls or asks writes its way by name`() {
        // Given
        val expected = listOf(null, "Roll", "Ask")

        // When
        val actual = LevelUpHp.entries.map { mode ->
            Json.parseToJsonElement(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_THIEF), levelUpHp = mode))).text)
                .jsonObject.getValue("log").jsonArray.single().jsonObject.getValue("events").jsonArray.single().jsonObject
                .getValue("state").jsonObject.getValue("system").jsonObject["levelUpHp"]?.let { (it as JsonPrimitive).content }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each way reads back as it was`() {
        // Given
        val saves = LevelUpHp.entries.map { aSaveHolding(state = DndState(listOf(THE_THIEF), levelUpHp = it)) }
        val expected = saves.map { SaveFormat.Read.Saved(it) }

        // When
        val actual = saves.map(::storedAndRead)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a way that is none of them is malformed`() {
        // Given
        val table = listOf(JsonPrimitive("Max"), JsonPrimitive("roll"), JsonPrimitive(3))
        val expected = table.map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.levelUpHp")) }

        // When
        val actual = table.map { way -> dndJsonSaves.read(aStateSavedAs { JsonObject(it + ("levelUpHp" to way)) }) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rolled level's face is written on its level only, and reads back`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_FALLEN)))
        val expected = listOf(null, null, 5, null)

        // When
        val levels = Json.parseToJsonElement(dndJsonSaves.write(save).text).jsonObject.getValue("log").jsonArray.single()
            .jsonObject.getValue("events").jsonArray.single().jsonObject.getValue("state").jsonObject.getValue("system")
            .jsonObject.getValue("actors").jsonArray.single().jsonObject.getValue("build").jsonObject.getValue("levels").jsonArray
        val actual = levels.map { level -> level.jsonObject["hitDie"]?.let { (it as JsonPrimitive).content.toInt() } }

        // Then
        assertEquals(expected, actual)
        assertEquals(SaveFormat.Read.Saved(save), storedAndRead(save))
    }

    @Test
    fun `a face on a first level, or one its hit die can't show, is malformed`() {
        // Given
        val table = listOf(0 to 4, 2 to 0, 2 to 9, 3 to -1)
        val expected = table.map { true }

        // When
        val actual = table.map { (index, face) ->
            val read = dndJsonSaves.read(
                aStateSavedAs { system ->
                    val actors = system.getValue("actors").jsonArray
                    val thief = actors.single().jsonObject
                    val build = thief.getValue("build").jsonObject
                    val levels = build.getValue("levels").jsonArray
                    val changed = levels.mapIndexed { i, level ->
                        if (i == index) JsonObject(level.jsonObject + ("hitDie" to JsonPrimitive(face))) else level
                    }
                    val newBuild = JsonObject(build + ("levels" to JsonArray(changed)))
                    JsonObject(system + ("actors" to JsonArray(listOf(JsonObject(thief + ("build" to newBuild))))))
                },
            )
            read is SaveFormat.Read.Unreadable && read.flaw is SaveFlaw.Malformed
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick of hit points is written by name only when made, and the question by its actor and answers`() {
        // Given
        val expected = listOf(
            """{"kind":"dnd5.5e:buildStep","actor":"player","answered":[]}""",
            """{"kind":"dnd5.5e:buildStep","actor":"player","answered":[],"hitPoints":"Average"}""",
            """{"kind":"dnd5.5e:buildStep","actor":"player","answered":[],"hitPoints":"Roll"}""",
        )

        // When
        val actual = listOf(null, DndFrame.BuildStep.HitPointsPick.Average, DndFrame.BuildStep.HitPointsPick.Roll).map { pick ->
            Json.parseToJsonElement(theJsonOfTheOneIn(aSaveHolding(frames = listOf(DndFrame.BuildStep(ActorId.PLAYER, emptyList(), pick)))))
                .jsonObject.getValue("frame").toString()
        }

        // Then
        assertEquals(expected, actual)
        val asked = aSaveHolding(resumes = listOf(HitPointsChoice(ActorId.PLAYER, emptyList())))
        assertEquals(SaveFormat.Read.Saved(asked), storedAndRead(asked))
    }

    @Test
    fun `a pick of hit points that is neither way is malformed`() {
        // Given
        val frame = """{"kind":"dnd5.5e:buildStep","actor":"player","answered":[],"hitPoints":"Max"}"""
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.hitPoints"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(pushed(frame)))

        // Then
        assertEquals(expected, actual)
    }
}
