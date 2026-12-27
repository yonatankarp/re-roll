package com.yonatankarp.reroll.dnd.view.card

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.levelsIn
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.Telling
import kotlin.test.Test
import kotlin.test.assertEquals

// The level-up card names what a level gave, and a feature it gave that starts at a later character level is named
// with that level after it, as the sheet names it (owner, #287). A made-up class grants Growing at its level 2, which
// starts at character level 5, and Blooming and Ripening at its level 5, which start at character level 5 and at once;
// Hollis is played as it, or as a fighter who takes grower levels.

private val GROWING = Feature(featureId("growing"), "Growing", emptyList(), null, emptyList(), starts = Level.of(5))
private val BLOOMING = Feature(featureId("blooming"), "Blooming", emptyList(), null, emptyList(), starts = Level.of(5))
private val RIPENING = Feature(featureId("ripening"), "Ripening", emptyList(), null, emptyList())
private val GROWER = characterClass(
    "test:class/grower", grants = mapOf(Level.of(2) to listOf(GROWING), Level.of(5) to listOf(BLOOMING, RIPENING)),
)

/** What the level-up card's note under Hollis says as Hollis, a grower of [level] levels, takes the next. */
private fun noteOnReaching(level: Int): String? = noteAfter(levels(GROWER, level))

/** What the level-up card's note under Hollis says as Hollis, of the [taken] levels, takes a grower level. */
private fun noteAfter(taken: List<CharacterBuild.LevelEntry>): String? {
    val before = HOLLIS_CHOSEN.withHollis(hp = 20, build = buildOf(abilityScores(15, 13, 14, 8, 12, 10), levels = taken).built())
    val advanced = DndEvent.CharacterAdvanced(ActorId.PLAYER, CharacterBuild.LevelEntry(GROWER, emptyList()), 20)
    return THE_VIEW.moment(listOf(Telling.Said(Occurrence.Own(advanced), before)), before)?.members?.single()?.note
}

class LaterFeatureCardTest {
    @Test
    fun `reaching level 2 names growing from level 5`() {
        // Given
        val expected = true

        // When
        val actual = noteOnReaching(1).orEmpty().contains("Growing (from level 5)")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `reaching level 5 names ripening as it is`() {
        // Given
        val expected = true

        // When
        val actual = noteOnReaching(4).orEmpty().endsWith("Blooming, Ripening")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `reaching level 5 names blooming, which starts at character level 5, as it is`() {
        // Given
        val expected = listOf(true, false)

        // When
        val note = noteOnReaching(4).orEmpty()
        val actual = listOf("Blooming" in note, "Blooming (from level" in note)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter of three levels taking a second grower level is of character level 5 and names growing as it is`() {
        // Given
        val expected = listOf(true, false)

        // When
        val note = noteAfter(levelsIn(FIGHTER to 3, GROWER to 1)).orEmpty()
        val actual = listOf("Growing" in note, "Growing (from level" in note)

        // Then
        assertEquals(expected, actual)
    }
}
