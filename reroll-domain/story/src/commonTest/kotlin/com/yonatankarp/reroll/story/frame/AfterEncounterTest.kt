package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryState
import kotlin.test.Test
import kotlin.test.assertEquals

// What the choice that started the encounter still had to do.
private val AFTER = setFlag("after")
private val LATER = setFlag("later")

/** The wait for the end of [encounter], holding what the choice that started it [stillHadToDo]. */
private fun theEndOf(encounter: String, vararg stillHadToDo: StoryEffect<GainLuck>) =
    StoryFrame.AfterEncounter(Encounter.Id(encounter), stillHadToDo.toList())

/** A story that says nothing itself and leaves one frame of [effects] to run, or none when there are none. */
private fun followedBy(vararg effects: StoryEffect<GainLuck>) =
    Came(null, emptyList(), if (effects.isEmpty()) emptyList() else listOf(frameOf(effects.toList())))

// The ford plans nothing for the rats, a victory over the keeper, a defeat by the wolves, a flight from the ghost,
// and all three for the mob. Its stories stand on the far bank after the last encounter was won, lost or fled.
class AfterEncounterTest {
    private val ford = ford()

    private fun story(name: String) = fordStories().getValue(name)

    private fun after(frame: StoryFrame.AfterEncounter<GainLuck>, story: StoryState) =
        came(ford.run(frame, story, d6Rules(), LoadedDice()))

    @Test
    fun `after a fight won the story carries on with what the choice still had to do`() {
        // Given
        val won = story("won")
        val expected = followedBy(AFTER, LATER)

        // When
        val actual = after(theEndOf("rats", AFTER, LATER), won)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing follows a fight won when the choice had nothing left and the adventure planned nothing`() {
        // Given
        val won = story("won")
        val expected = followedBy()

        // When
        val actual = after(theEndOf("rats"), won)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect the choice still had to do twice is done twice`() {
        // Given
        val won = story("won")
        val expected = followedBy(AFTER, AFTER)

        // When
        val actual = after(theEndOf("rats", AFTER, AFTER), won)

        // Then
        assertEquals(expected, actual)
    }

    // The keeper beaten sets a flag, goes to the camp and gives gold, as written. The goto is made last.
    @Test
    fun `what the adventure planned for a victory follows what the choice still had to do`() {
        // Given
        val won = story("won")
        val expected = followedBy(AFTER, setFlag("won"), adjustResource("gold", 1), goto("camp"))

        // When
        val actual = after(theEndOf("keeper", AFTER), won)

        // Then
        assertEquals(expected, actual)
    }

    // The choice still had to go to the camp and then set a flag. The mob beaten goes nowhere.
    @Test
    fun `a goto the choice still had to make is made after everything the victory does`() {
        // Given
        val won = story("won")
        val expected = followedBy(AFTER, adjustResource("gold", 2), setFlag("feared"), goto("camp"))

        // When
        val actual = after(theEndOf("mob", goto("camp"), AFTER), won)

        // Then
        assertEquals(expected, actual)
    }

    // The choice still had to go on to the road, and the keeper beaten leads to the camp.
    @Test
    fun `of the gotos of the choice and of the victory the victorys is made`() {
        // Given
        val won = story("won")
        val expected = followedBy(AFTER, setFlag("won"), adjustResource("gold", 1), goto("camp"))

        // When
        val actual = after(theEndOf("keeper", goto("road"), AFTER), won)

        // Then
        assertEquals(expected, actual)
    }

    // The wolves have only a defeat planned and the ghost only a flight.
    @Test
    fun `what the adventure planned for a defeat or a flight is not done after a victory`() {
        // Given
        val won = story("won")
        val expected = mapOf("wolves" to followedBy(AFTER), "ghost" to followedBy(AFTER))

        // When
        val actual = expected.keys.associateWith { after(theEndOf(it, AFTER), won) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story in which no encounter has ended reads as a win`() {
        // Given
        val stories = listOf("on the far bank", "nowhere")
        val asAfterAWin = followedBy(AFTER, setFlag("won"), adjustResource("gold", 1), goto("camp"))
        val expected = stories.associateWith { asAfterAWin }

        // When
        val actual = stories.associateWith { after(theEndOf("keeper", AFTER), story(it)) }

        // Then
        assertEquals(expected, actual)
    }

    // The story fled the mob and then beat the rats.
    @Test
    fun `the last encounter to end is the one that counts`() {
        // Given
        val fledThenWon = story("fled, then won")
        val expected = followedBy(AFTER, LATER, adjustResource("gold", 2), setFlag("feared"))

        // When
        val actual = after(theEndOf("mob", AFTER, LATER), fledThenWon)

        // Then
        assertEquals(expected, actual)
    }

    // What the choice planned next assumed a win.
    @Test
    fun `after a defeat the story does what the adventure planned for it and not what the choice still had to do`() {
        // Given
        val beaten = story("beaten")
        val expected = mapOf(
            "wolves" to followedBy(setFlag("mauled"), adjustResource("rope", -1), goto("camp")),
            "mob" to followedBy(setFlag("robbed"), setFlag("shamed"), goto("bank")),
        )

        // When
        val actual = expected.keys.associateWith { after(theEndOf(it, AFTER, LATER), beaten) }

        // Then
        assertEquals(expected, actual)
    }

    // The rats have nothing planned and the ghost only a flight.
    @Test
    fun `nothing follows a defeat the adventure planned nothing for`() {
        // Given
        val beaten = story("beaten")
        val expected = mapOf("rats" to followedBy(), "ghost" to followedBy())

        // When
        val actual = expected.keys.associateWith { after(theEndOf(it, AFTER), beaten) }

        // Then
        assertEquals(expected, actual)
    }

    // The story may stand on the far bank, in a cave the ford does not have, or nowhere at all.
    @Test
    fun `after a flight the story does what the adventure planned for it wherever it stands`() {
        // Given
        val stories = listOf("fled", "lost, fled", "fled from nowhere")
        val expected = stories.associateWith { followedBy(setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")) }

        // When
        val actual = stories.associateWith { after(theEndOf("mob", AFTER), story(it)) }

        // Then
        assertEquals(expected, actual)
    }

    // The rats have nothing planned and the wolves only a defeat. An earlier scene could lead on along paths that
    // assume a win, so the party goes back to where the fight began: the far bank.
    @Test
    fun `a flight the adventure planned nothing for goes back into the scene the story stands in`() {
        // Given
        val fled = story("fled")
        val expected = mapOf("rats" to followedBy(goto("far")), "wolves" to followedBy(goto("far")))

        // When
        val actual = expected.keys.associateWith { after(theEndOf(it, AFTER), fled) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flight goes back into the scene the story stands in though the adventure lacks it`() {
        // Given
        val lostAndFled = story("lost, fled")
        val expected = followedBy(goto("cave"))

        // When
        val actual = after(theEndOf("wolves", AFTER), lostAndFled)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing follows a flight with nothing planned in a story that stands nowhere`() {
        // Given
        val fledFromNowhere = story("fled from nowhere")
        val expected = followedBy()

        // When
        val actual = after(theEndOf("rats", AFTER), fledFromNowhere)

        // Then
        assertEquals(expected, actual)
    }

    // The ford has no bandits.
    @Test
    fun `an encounter the adventure lacks has nothing planned however it ended`() {
        // Given
        val expected = mapOf(
            "won" to followedBy(AFTER, LATER),
            "beaten" to followedBy(),
            "fled" to followedBy(goto("far")),
        )

        // When
        val actual = expected.keys.associateWith { after(theEndOf("bandits", AFTER, LATER), story(it)) }

        // Then
        assertEquals(expected, actual)
    }

    // In the story that fled: only the mob's own id finds what the adventure wrote for fleeing the mob. Any other
    // spelling is an encounter the adventure lacks, with nothing planned, so the party goes back into the scene it
    // stands in.
    @Test
    fun `what the adventure planned is found by the encounters exact id`() {
        // Given
        val fled = story("fled")
        val back = listOf(frameOf(listOf(goto("far"))))
        val expected = mapOf(
            "mob" to listOf(frameOf(listOf(setFlag("ran"), adjustAttitude("keeper", 1), goto("camp")))),
            "MOB" to back,
            "Mob" to back,
            "mob " to back,
            "mo" to back,
            "mob-" to back,
        )

        // When
        val actual = expected.keys.associateWith { encounter ->
            after(theEndOf(encounter, AFTER), fled).frames
        }

        // Then
        assertEquals(expected, actual)
    }
}
