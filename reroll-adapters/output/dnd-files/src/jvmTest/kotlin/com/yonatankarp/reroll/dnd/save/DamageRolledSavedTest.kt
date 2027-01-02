package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

// A save made while the rogue is asked whether to dodge the goblin's hit (A_HIT_ROLLED: 6 Slashing and 3 Force rolled),
// and offers of a hit's damage no run could write.

private const val THE_TRIGGER = "save.log.0.events.1.frame.trigger"

private val THE_SCIMITAR = """{"attacker":"rearguard:goblin-warrior-1","action":{"is":"printed","index":0},"target":"ally",""" +
    """"critical":false,"edge":"None","withoutModifier":false}"""

private fun anOfferOf(bearer: String = "ally", source: String = "rearguard:goblin-warrior-1", parts: String = """[{"type":"Slashing","amount":6}]""") =
    pushed("""{"kind":"dnd5.5e:offerReaction","trigger":{"is":"damageRolled","bearer":"$bearer","source":"$source","parts":$parts,"hit":$THE_SCIMITAR}}""")

private fun unreadable(flaw: SaveFlaw) = SaveFormat.Read.Unreadable(flaw)

/** The Reaction offer the decision waiting in [read]'s save asks about. */
private fun theOfferIn(read: SaveFormat.Read<DndState, DndFrame, DndResume, DndEffect, DndEvent>): ReactionOffer? {
    if (read !is SaveFormat.Read.Saved) return null
    return read.save.log.single().events
        .mapNotNull { ((it as? Happened.OfRun)?.event as? RunEvent.FramePushed)?.frame as? Stacked.Waiting }
        .firstNotNullOfOrNull { it.decision.resume as? ReactionOffer }
}

class DamageRolledSavedTest {
    @Test
    fun `an offer saved while the rogue is asked dodges as the offer made in the run does`() {
        // Given
        val offer = ReactionOffer(THE_ROGUE, A_HIT_ROLLED, listOf(UNCANNY_DODGE))
        val dodge = Option.Id(UNCANNY_DODGE.key)
        val expected = offer.answered(dodge)

        // When
        val actual = theOfferIn(storedAndRead(aSaveHolding(resumes = listOf(offer))))?.answered(dodge)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer of the scimitar's damage is read`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(aSaveTextWith(anOfferOf())) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer of no damage is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed(THE_TRIGGER))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(anOfferOf(parts = "[]")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part of less than no damage is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_TRIGGER.parts.0"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(anOfferOf(parts = """[{"type":"Slashing","amount":-1}]""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part of no damage type the rules know is refused at its type`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_TRIGGER.parts.0.type"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(anOfferOf(parts = """[{"type":"Sonic","amount":6}]""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer to one the hit did not strike is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed(THE_TRIGGER))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(anOfferOf(bearer = "player")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer naming another than the hit's attacker as its source is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed(THE_TRIGGER))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(anOfferOf(source = "player")))

        // Then
        assertEquals(expected, actual)
    }
}
