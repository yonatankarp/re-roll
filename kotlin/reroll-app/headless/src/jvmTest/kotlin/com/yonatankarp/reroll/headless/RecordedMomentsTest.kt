package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush played from seed u8a, as its views were recorded, at each moment the run reaches as recorded: what
// the live session shows there is what the recorded view shows, field by field.
class RecordedMomentsTest {
    @Test
    fun `the ways in are shown as recorded before anything is chosen`() {
        // Given
        val expected = recordedView("creation-ways-in").at("creation")

        // When
        val actual = u8a.sessions.first().creation.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the treasure found on the road is shown on its card as recorded`() {
        // Given
        val expected = recordedView("card-treasure").at("card")

        // When
        val actual = u8a.first { it.card != null }.card.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the spoils of the fight are shown on their card as recorded`() {
        // Given
        val expected = recordedView("card-spoils").at("card")

        // When
        val actual = u8a.sessions.filter { it.card != null }[1].card.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the party's sheets on the hero's first turn of the fight are shown as recorded`() {
        // Given
        val expected = recordedView("sheet-in-a-fight").at("party")

        // When
        val actual = namedAsRecorded(u8a.waitingOn("dnd5.5e:turn:player").party.recorded())

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the skill the new level asks for is shown as recorded`() {
        // Given
        val expected = recordedView("level-up-skill").at("creation")

        // When
        val actual = u8a.offering("arcana", "history", "investigation").creation.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the spell the new level asks for is shown as recorded, its story only marks aside`() {
        // Given: the rules here cast fewer spells than the old game, so more of them are marked story only
        val expected = unmarked(recordedView("level-up-spell").at("creation"))

        // When
        val actual = unmarked(spellPick().creation.recorded())

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `every spell the old game offered for the story only is marked so at the new level`() {
        // Given
        val expected = labels(recordedView("level-up-spell").at("creation")).filter { it.endsWith(STORY_ONLY) }

        // When
        val actual = labels(spellPick().creation.recorded()).filter { it in expected }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the camp's choices are shown as recorded`() {
        // Given
        val expected = recordedView("camp").at("choices")

        // When
        val actual = u8a.waitingOn("scene:camp").choices.recordedGroups()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the hero's own sheet at the camp is shown as recorded`() {
        // Given
        val expected = recordedView("camp").at("party").items().first()

        // When
        val actual = u8a.waitingOn("scene:camp").party.recorded().items().first()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `tam's stall is shown as recorded`() {
        // Given
        val expected = recordedView("shop").at("shop")

        // When
        val actual = u8a.first { it.shop != null }.shop.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `tam's stall once a dagger is bought is shown as recorded`() {
        // Given
        val expected = recordedView("shop-after-buying").at("shop")

        // When
        val actual = u8a.after("buy:srd52:item/dagger").shop.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `every roll of the run is listed under the answer it came in, in the order rolled, as recorded`() {
        // Given: the recorded run rested at the camp before trading, five answers that roll nothing and are not given
        val recorded = recordedView("rolls").at("rolls").items()
        val expected = recorded.take(CAMP_REST_STARTS) + recorded.drop(CAMP_REST_STARTS + CAMP_REST_ANSWERS)

        // When
        val actual = namedAsRecorded(u8a.last.rolls.recordedRolls())

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    private fun spellPick() = u8a.first { it.pending?.id.orEmpty().endsWith(":spells-0") }

    private fun labels(creation: Any?): List<String> = creation.at("choices").items().map { it.at("label").text() }

    /** [creation] with each pick's story only mark taken off its label. */
    private fun unmarked(creation: Any?): Any? = relabelled(creation, "choices") { choice ->
        relabelled(choice, "label") { it.text().removeSuffix(STORY_ONLY) }
    }

    /** [map] with the value under [key] put through [change], each item of it when it is a list. */
    private fun relabelled(map: Any?, key: String, change: (Any?) -> Any?): Any? = when (map) {
        is Map<*, *> -> map.mapValues { (name, value) ->
            when {
                name != key -> value
                value is List<*> -> value.map(change)
                else -> change(value)
            }
        }
        else -> map
    }

    private companion object {
        const val STORY_ONLY = " (story only)"

        /** The answer, counted from the start, at which the recorded run began its rest at the camp. */
        const val CAMP_REST_STARTS = 13

        /** The answers the recorded run gave during that rest: the rest, the gear, the ring, done, and finishing. */
        const val CAMP_REST_ANSWERS = 5
    }
}
