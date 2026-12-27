package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.clueRevealed
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.flagSet
import com.yonatankarp.reroll.story.fixtures.gainLuck
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.luckChanged
import com.yonatankarp.reroll.story.fixtures.manor
import com.yonatankarp.reroll.story.fixtures.manorStories
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.resourceAdjusted
import com.yonatankarp.reroll.story.fixtures.reveal
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.secretRevealed
import com.yonatankarp.reroll.story.fixtures.setFlag
import kotlin.test.Test
import kotlin.test.assertEquals

private const val PAGE = "A page under the bed"
private const val ASH = "Ash in the grate"
private const val SCRATCHES = "Scratches on the door"

// One effect happening at the manor: what it says happened, and what it leaves waiting. A clock's advance has a file
// of its own.
class ApplyEffectsTest {
    // The busy story has the lamp lit already.
    @Test
    fun `a flag is set to what the effect says whatever it was`() {
        // Given
        val expected = mapOf(
            (setFlag("lit") to "fresh") to happened(flagSet("lit", true)),
            (setFlag("lit") to "busy") to happened(flagSet("lit", true)),
            (setFlag("lit", false) to "fresh") to happened(flagSet("lit", false)),
            (setFlag("lit", false) to "busy") to happened(flagSet("lit", false)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    // Hale starts at 2 and the finch at -1; the busy story has the crow at 5.
    @Test
    fun `an attitude moves by what the effect says from where the story has it`() {
        // Given
        val expected = mapOf(
            (adjustAttitude("crow", 2) to "fresh") to happened(attitudeAdjusted("crow", 2)),
            (adjustAttitude("crow", 2) to "busy") to happened(attitudeAdjusted("crow", 7)),
            (adjustAttitude("crow", -3) to "busy") to happened(attitudeAdjusted("crow", 2)),
            (adjustAttitude("finch", -1) to "fresh") to happened(attitudeAdjusted("finch", -2)),
            (adjustAttitude("hale", 0) to "fresh") to happened(attitudeAdjusted("hale", 2)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attitude has no floor`() {
        // Given
        val expected = happened(attitudeAdjusted("crow", -5))

        // When
        val actual = atTheManor("fresh", adjustAttitude("crow", -5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `someone the adventure does not list is met with no feeling either way`() {
        // Given
        val expected = happened(attitudeAdjusted("stranger", 1))

        // When
        val actual = atTheManor("fresh", adjustAttitude("stranger", 1))

        // Then
        assertEquals(expected, actual)
    }

    // The manor starts with three flasks of oil and no gold; the busy story has one flask left.
    @Test
    fun `a resource moves by what the effect says from where the story has it`() {
        // Given
        val expected = mapOf(
            (adjustResource("oil", -1) to "fresh") to happened(resourceAdjusted("oil", 2)),
            (adjustResource("oil", 2) to "busy") to happened(resourceAdjusted("oil", 3)),
            (adjustResource("gold", 7) to "fresh") to happened(resourceAdjusted("gold", 7)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    // To nothing exactly and past it, from one flask, from three and from none.
    @Test
    fun `a resource cannot fall below nothing`() {
        // Given
        val expected = mapOf(
            (adjustResource("oil", -1) to "busy") to happened(resourceAdjusted("oil", 0)),
            (adjustResource("oil", -2) to "busy") to happened(resourceAdjusted("oil", 0)),
            (adjustResource("oil", -3) to "fresh") to happened(resourceAdjusted("oil", 0)),
            (adjustResource("oil", -4) to "fresh") to happened(resourceAdjusted("oil", 0)),
            (adjustResource("gold", -1) to "fresh") to happened(resourceAdjusted("gold", 0)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resource the adventure does not list starts at nothing`() {
        // Given
        val expected = mapOf(
            adjustResource("favor", 1) to happened(resourceAdjusted("favor", 1)),
            adjustResource("favor", -1) to happened(resourceAdjusted("favor", 0)),
        )

        // When
        val actual = expected.keys.associateWith { atTheManor("fresh", it) }

        // Then
        assertEquals(expected, actual)
    }

    // The letter's clue in the hall is its second, and the hall holds a third; the knock's only clue in the attic is
    // its last, and the cellar holds its first two.
    @Test
    fun `a secret is revealed by its first clue in the scene the story stands in`() {
        // Given
        val expected = mapOf(
            (reveal("letter") to "busy") to happened(secretRevealed("letter"), clueRevealed("letter", ASH)),
            (reveal("letter") to "in attic") to happened(secretRevealed("letter"), clueRevealed("letter", PAGE)),
            (reveal("knock") to "in attic") to
                happened(secretRevealed("knock"), clueRevealed("knock", "A loose board")),
            (reveal("knock") to "in cellar") to happened(secretRevealed("knock"), clueRevealed("knock", SCRATCHES)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    // The letter has no clue in the cellar, nor the knock in the hall.
    @Test
    fun `a secret with no clue in the scene is revealed by its first clue`() {
        // Given
        val expected = mapOf(
            (reveal("letter") to "in cellar") to happened(secretRevealed("letter"), clueRevealed("letter", PAGE)),
            (reveal("knock") to "busy") to happened(secretRevealed("knock"), clueRevealed("knock", SCRATCHES)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a secret revealed before the story stands anywhere is revealed by its first clue`() {
        // Given
        val expected = happened(secretRevealed("letter"), clueRevealed("letter", PAGE))

        // When
        val actual = atTheManor("fresh", reveal("letter"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the rule system makes of its own effect is the whole of what happened`() {
        // Given
        val expected = mapOf(
            (gainLuck(2) to "fresh") to theSystemSaid(luckChanged(2)),
            (gainLuck(1) to "busy") to theSystemSaid(luckChanged(1)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect) }

        // Then
        assertEquals(expected, actual)
    }

    // A goto gives no event of its own, only the frame that enters the scene.
    @Test
    fun `a goto only asks for the scene to be entered`() {
        // Given
        val from = listOf("fresh", "busy", "ended")
        val expected = List(3) { Came(null, emptyList(), listOf(StoryFrame.EnterScene(sceneId("attic")))) }

        // When
        val actual = from.map { atTheManor(it, goto("attic")) }

        // Then
        assertEquals(expected, actual)
    }

    // Nothing about an effect asks whether the story is over: each kind does what it does in the busy story.
    @Test
    fun `the story being over stops no effect`() {
        // Given
        val expected = mapOf(
            setFlag("lit") to happened(flagSet("lit", true)),
            advance("dread", 1) to happened(clockAdvanced("dread", 3)),
            adjustAttitude("crow", 2) to happened(attitudeAdjusted("crow", 7)),
            adjustResource("oil", -1) to happened(resourceAdjusted("oil", 0)),
            reveal("letter") to happened(secretRevealed("letter"), clueRevealed("letter", ASH)),
            gainLuck(2) to theSystemSaid(luckChanged(2)),
        )

        // When
        val actual = expected.keys.associateWith { atTheManor("ended", it) }

        // Then
        assertEquals(expected, actual)
    }

    // Each kind of effect with a flag still to set after it.
    @Test
    fun `what was still to happen waits in a frame behind the first effect`() {
        // Given
        val after = setFlag("after")
        val expected = mapOf(
            (setFlag("barred") to "fresh") to (happened(flagSet("barred", true)) leaving listOf(after)),
            (advance("dread", 1) to "busy") to (happened(clockAdvanced("dread", 3)) leaving listOf(after)),
            (adjustAttitude("crow", 4) to "busy") to (happened(attitudeAdjusted("crow", 9)) leaving listOf(after)),
            (adjustResource("oil", -1) to "fresh") to (happened(resourceAdjusted("oil", 2)) leaving listOf(after)),
            (reveal("knock") to "busy") to
                (happened(secretRevealed("knock"), clueRevealed("knock", SCRATCHES)) leaving listOf(after)),
            (gainLuck(1) to "fresh") to (theSystemSaid(luckChanged(1)) leaving listOf(after)),
        )

        // When
        val actual = expected.keys.associateWith { (effect, story) -> atTheManor(story, effect, after) }

        // Then
        assertEquals(expected, actual)
    }

    // An adventure that names what it lacks is never built, so only a frame from elsewhere can ask this.
    @Test
    fun `an effect can only move a clock or reveal a secret the adventure has`() {
        // Given
        val manor = manor()
        val story = manorStories().getValue("fresh")
        val effects = listOf(advance("storm"), reveal("well"))
        val expected = listOf("Unknown clock storm", "Unknown secret well")

        // When
        val actual = effects.map {
            refusal { manor.run(StoryFrame.ApplyEffects(effects(it)), story, d6Rules(), LoadedDice()) }
        }

        // Then
        assertEquals(expected, actual)
    }
}
