package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import kotlin.test.Test
import kotlin.test.assertEquals

// The immunity a successful save leaves, as a save holds it (approved shape, #277 S5): against the giver's own action at
// a place, any creature's of a stat block at a place, or a spell. Each read back as written is EveryKindSavedTest's;
// here, what is refused, each where it stands.

private const val THE_EVENT = "save.log.0.events.1"

/** The goblin's mark on the player, its `of` written as [of]. */
private fun aMarkOf(of: String) =
    """{"kind":"dnd5.5e:effectAdded","actor":"player","effect":{"source":"printed@0","caster":"player",""" +
        """"what":{"is":"changes","modifier":{"is":"immuneAfterSave","of":$of}},""" +
        """"lasts":"UntilEnded","endsOnDamage":false,"shaken":false,"lingers":{"is":"lasting","hours":24}}}"""

class ImmuneAfterSaveSavedTest {
    @Test
    fun `each mark of a kind not known, a place below 0, or an id that is none is malformed where it stands`() {
        // Given
        val at = "$THE_EVENT.effect.what.modifier.of"
        val expected = listOf("$at.is", at, "$at.monster", "$at.spell", "$at.place")
            .map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed(it)) }

        // When
        val actual = listOf(
            """{"is":"anyone","place":0}""",
            """{"is":"giver","place":-1}""",
            """{"is":"kin","monster":"no id","place":0}""",
            """{"is":"spell","spell":"no id"}""",
            """{"is":"giver"}""",
        ).map { dndJsonSaves.read(aSaveTextWith(aMarkOf(it))) }

        // Then
        assertEquals(expected, actual)
    }
}
