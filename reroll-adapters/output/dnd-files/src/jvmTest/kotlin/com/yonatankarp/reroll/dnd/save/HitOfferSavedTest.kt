package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

// A save made while the player's goliath chooses the features its dagger hit on the goblin carries, Fire's Burn riding
// it already and Hill's Tumble and Frost's Chill still offered (RIDDEN_HITS' features), and saves no run could write.

private const val THE_EVENT = "save.log.0.events.1"

private val A_HIT = """{"attacker":"player","action":{"is":"wielded","weapon":"srd52:item/dagger"},"target":"rearguard:goblin-warrior-1",""" +
    """"critical":false,"edge":"None","withoutModifier":false"""

private fun aHitOfferOf(attacker: String = "player", riding: String = """["srd52:feature/goliath-fire-giant-ancestry"]""", features: String) =
    waitingOn("""{"kind":"dnd5.5e:hitOffer","attacker":"$attacker","hit":$A_HIT,"riding":$riding},"features":$features}""")

private fun aHitRidden(riding: String) = pushed("""{"kind":"dnd5.5e:applyHit",${A_HIT.removePrefix("{")},"riding":$riding}""")

private val HILL_AND_FROST = """["srd52:feature/goliath-hill-giant-ancestry","srd52:feature/goliath-frost-giant-ancestry"]"""

private fun unreadable(flaw: SaveFlaw) = SaveFormat.Read.Unreadable(flaw)

/** The offer the decision waiting in [read]'s save asks about. */
private fun theOfferIn(read: SaveFormat.Read<DndState, DndFrame, DndResume, DndEffect, DndEvent>): HitOffer? {
    if (read !is SaveFormat.Read.Saved) return null
    return read.save.log.single().events
        .mapNotNull { ((it as? Happened.OfRun)?.event as? RunEvent.FramePushed)?.frame as? Stacked.Waiting }
        .firstNotNullOfOrNull { it.decision.resume as? HitOffer }
}

class HitOfferSavedTest {
    @Test
    fun `an offer saved with fire's burn picked takes the tumble on as the offer made in the run does`() {
        // Given
        val offer = EVERY_RESUME.filterIsInstance<HitOffer>().single()
        val expected = offer.answered(Option.Id("feature:${anAncestry("hill")}"))

        // When
        val actual = theOfferIn(storedAndRead(aSaveHolding(resumes = listOf(offer))))?.answered(Option.Id("feature:${anAncestry("hill")}"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer of the features the hit still allows is read`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(aSaveTextWith(aHitOfferOf(features = HILL_AND_FROST))) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer of no feature is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.decision.resume"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(aHitOfferOf(features = "[]")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer of a feature the rules do not hold is malformed at it`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.decision.resume.features.0"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(aHitOfferOf(features = """["srd52:feature/goliath-cloud-of-nowhere"]""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer of second wind, which is used on no hit, is malformed at it`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.decision.resume.features.1"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(aHitOfferOf(features = """["srd52:feature/goliath-hill-giant-ancestry","srd52:feature/second-wind"]""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer naming the tumble twice is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.decision.resume"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith(aHitOfferOf(features = """["srd52:feature/goliath-hill-giant-ancestry","srd52:feature/goliath-hill-giant-ancestry"]""")),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer of fire's burn, which already rides the hit, is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.decision.resume"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(aHitOfferOf(features = """["srd52:feature/goliath-fire-giant-ancestry"]""")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an offer to a creature that did not make the hit is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.decision.resume"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(aHitOfferOf(attacker = "rearguard:goblin-warrior-1", features = HILL_AND_FROST)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit ridden by the same feature twice is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith(aHitRidden("""["srd52:feature/goliath-fire-giant-ancestry","srd52:feature/goliath-fire-giant-ancestry"]""")),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit ridden by a feature written as no id is malformed`() {
        // Given
        val expected = unreadable(SaveFlaw.Malformed("$THE_EVENT.frame.riding.0"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(aHitRidden("""["fire"]""")))

        // Then
        assertEquals(expected, actual)
    }
}
