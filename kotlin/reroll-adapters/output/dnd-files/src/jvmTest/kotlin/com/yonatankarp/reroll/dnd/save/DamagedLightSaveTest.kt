package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.grid.ground.Glow
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// D&D saves holding a light or a breath no run could have left: a turn offering to light an item that sheds no light, a
// light or darkness reaching farther than across the largest battlemap (60 squares, 300 feet), a light from neither a
// spell nor a light held in hand, a light burning less than an hour of fuel or a spell's light burning any, and a
// breath held that never runs out. Each is refused as malformed, never read into
// a fight the rules cannot reckon.

/** The torch the turn offers to light, as a save of it writes the choice. */
private const val THE_TORCH = """"item":"srd52:item/torch""""

/** The Light spell's glow on the player, as a save of every kind of state writes it. */
private const val THE_SPELLS_GLOW = """"glow":{"is":"shining","bright":20,"dim":10}"""

/** The source of the light the player holds in hand, as a save of every kind of state writes it. */
private const val THE_HELD_LIGHTS_SOURCE = """"source":"light","caster":"player","what":{"is":"changes","modifier":{"is":"lit""""

/** The lamp an ally holds burning, with its fuel left, as a save of every kind of state writes it. */
private const val THE_LAMPS_FUEL = """"glow":{"is":"shining","bright":15,"dim":30},"fuelLeft":6"""

/** The source of the Light spell's light on the player, as a save of every kind of state writes it. */
private const val THE_SPELLS_SOURCE = """"source":"spell:srd52:spell/light""""

/** When the player's held breath runs out, as a save of every kind of state writes it. */
private const val THE_BREATH_RUNNING_OUT = """"what":{"is":"holdingBreath"},"lasts":"UntilEnded","runsOut":{"actor":"player","round":31},"""

/** A save of every kind of state with [old], which it writes once, written as [new]. */
private fun everyStateWith(old: String, new: String): SavedText {
    val text = dndJsonSaves.write(aSaveHolding(state = EVERY_STATE)).text
    require(text.split(old).size == 2) { "The save writes $old once" }
    return SavedText(text.replace(old, new))
}

/** A save waiting on the player's turn offering to light the torch, with [THE_TORCH] written as [item]. */
private fun aTurnOfferingToLight(item: String): SavedText {
    val turn = TurnOf(ActorId.PLAYER, listOf(TurnChoice.LightUp(A_TORCH, "Torch", TORCHLIGHT), TurnChoice.Pass))
    val text = dndJsonSaves.write(aSaveHolding(resumes = listOf(turn))).text
    require(text.split(THE_TORCH).size == 2) { "The save writes the torch once" }
    return SavedText(text.replace(THE_TORCH, item))
}

/** Whether [read] was refused as malformed. */
private fun malformed(read: SaveFormat.Read<*, *, *, *, *>): Boolean = (read as? SaveFormat.Read.Unreadable)?.flaw is SaveFlaw.Malformed

class DamagedLightSaveTest {
    @Test
    fun `a turn offering to light the torch or the lamp is read with the name and light the content gives each`() {
        // Given: the turn as saved names each otherwise and sheds otherwise
        val saved = TurnOf(
            ActorId.PLAYER,
            listOf(TurnChoice.LightUp(A_TORCH, "Brand", Glow.Shining(1, 1)), TurnChoice.LightUp(A_LAMP, "Glim", Glow.Shining(1, 1)), TurnChoice.Pass),
        )
        val read = TurnOf(
            ActorId.PLAYER,
            listOf(TurnChoice.LightUp(A_TORCH, "Torch", TORCHLIGHT), TurnChoice.LightUp(A_LAMP, "Lamp", LAMPLIGHT), TurnChoice.Pass),
        )
        val expected = SaveFormat.Read.Saved(aSaveHolding(resumes = listOf(read)))

        // When
        val actual = dndJsonSaves.read(SavedText(dndJsonSaves.write(aSaveHolding(resumes = listOf(saved))).text))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn offering to light rope, which sheds no light, or an item the content doesn't hold is malformed`() {
        // Given
        val items = listOf(""""item":"srd52:item/rope"""", """"item":"srd52:item/no-such-thing"""")
        val expected = items.map { true }

        // When
        val actual = items.map { malformed(dndJsonSaves.read(aTurnOfferingToLight(it))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light reaching 300 feet, across the largest map, reads and one reaching 301 is malformed`() {
        // Given
        val glows = listOf(150 to 150, 150 to 151)
        val expected = listOf(false, true)

        // When
        val actual = glows.map { (bright, dim) ->
            malformed(dndJsonSaves.read(everyStateWith(THE_SPELLS_GLOW, """"glow":{"is":"shining","bright":$bright,"dim":$dim}""")))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a darkness reaching 301 feet is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(everyStateWith(""""glow":{"is":"darkness","radius":15}""", """"glow":{"is":"darkness","radius":301}""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light of no spell level from anything but a light held in hand is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(everyStateWith(THE_HELD_LIGHTS_SOURCE, THE_HELD_LIGHTS_SOURCE.replace("\"light\"", "\"lamp\""))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a light of a spell level whose source names no content is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(everyStateWith(THE_SPELLS_SOURCE, """"source":"light"""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a breath held that never runs out is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(
            dndJsonSaves.read(everyStateWith(THE_BREATH_RUNNING_OUT, """"what":{"is":"holdingBreath"},"lasts":"UntilEnded",""")),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lamp burning an hour of fuel reads, and one burning none is malformed`() {
        // Given
        val fuel = listOf(1, 0)
        val expected = listOf(false, true)

        // When
        val actual = fuel.map { left ->
            malformed(dndJsonSaves.read(everyStateWith(THE_LAMPS_FUEL, THE_LAMPS_FUEL.replace("\"fuelLeft\":6", "\"fuelLeft\":$left"))))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's light burning fuel is malformed`() {
        // Given
        val expected = true

        // When
        val actual = malformed(dndJsonSaves.read(everyStateWith(THE_SPELLS_GLOW, "$THE_SPELLS_GLOW,\"fuelLeft\":6")))

        // Then
        assertEquals(expected, actual)
    }
}
