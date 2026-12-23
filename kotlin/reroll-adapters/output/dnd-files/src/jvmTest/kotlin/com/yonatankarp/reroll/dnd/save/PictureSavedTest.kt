package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The picture a fight's map is cropped from is kept, in the fight and in the event that began it, as the image and the
// crop the battlemap names and the map's columns and rows; what the fog counts by, its id and corner, is worked out
// from them again on reading.

private const val THE_STATE = "save.log.0.events.0.state.system"

/** The rearguard map cropped from another part of a larger picture, at 50 pixels a square. */
private val ANOTHER_CROP = Picture.of("maps/wide.webp", Picture.Crop(250, 0, 600, 450), 12, 9)

/** The rearguard fight on a map cropped as [picture]. */
private fun theFightOn(picture: Picture) = DndState(
    listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR),
    combat = Combat(
        THE_REARGUARD, THE_FIGHT.order, THE_FIGHT.index, THE_FIGHT.round, THE_FIGHT.placement, THE_FIGHT.terrain,
        THE_FIGHT.options, THE_FIGHT.loot, THE_FIGHT.calmRounds, THE_FIGHT.moved, THE_FIGHT.partyShare,
        THE_FIGHT.dropped, picture, THE_FIGHT.plan,
    ),
)

/** The rearguard fight on [ANOTHER_CROP], saved with [written] in its text put as [instead]. */
private fun theFightSavedWith(written: String, instead: String) =
    SavedText(dndJsonSaves.write(aSaveHolding(state = theFightOn(ANOTHER_CROP))).text.replace(written, instead))

class PictureSavedTest {
    @Test
    fun `the rearguard picture of 12 by 9 squares cropped at 140, 70 is the 70 pixel picture from cell 2, 1`() {
        // Given
        val expected = Picture.Id("maps/rearguard.png@70x70") to Square(2, 1)

        // When
        val actual = THE_PICTURE.id to THE_PICTURE.corner

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight on a map cropped from a picture reads back with its image and crop`() {
        // Given
        val save = aSaveHolding(state = theFightOn(ANOTHER_CROP))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun on a map cropped from a picture reads back with its image and crop`() {
        // Given
        val started = DndEvent.CombatStarted(
            THE_REARGUARD, listOf(THE_GOBLIN_WARRIOR), listOf(THE_GOBLIN, ActorId.PLAYER, THE_ROGUE), THE_PLACEMENT,
            THE_GROUND, SOMEWHERE_TO_FLEE, THE_LOOT, PartyShare.of(1.5), ANOTHER_CROP, THE_FIGHT.plan,
        )
        val save = aSaveHolding(events = listOf(started))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crop of no width is malformed at the crop`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.combat.picture.crop"))

        // When
        val actual = dndJsonSaves.read(theFightSavedWith(""""width":600""", """"width":0"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture of no rows is malformed at the picture`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.combat.picture"))

        // When
        val actual = dndJsonSaves.read(theFightSavedWith(""""rows":9""", """"rows":0"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture naming no image is malformed at the picture`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_STATE.combat.picture"))

        // When
        val actual = dndJsonSaves.read(theFightSavedWith(""""image":"maps/wide.webp"""", """"image":" """"))

        // Then
        assertEquals(expected, actual)
    }
}
