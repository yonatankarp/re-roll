package com.yonatankarp.reroll.dnd.view.card

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.levels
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
// starts at character level 5, and Ripening at its level 5, which starts at once; Hollis is played as it.

private val GROWING = Feature(featureId("growing"), "Growing", emptyList(), null, emptyList(), starts = Level.of(5))
private val RIPENING = Feature(featureId("ripening"), "Ripening", emptyList(), null, emptyList())
private val GROWER = characterClass(
    "test:class/grower", grants = mapOf(Level.of(2) to listOf(GROWING), Level.of(5) to listOf(RIPENING)),
)

/** What the level-up card's note under Hollis says as Hollis, a grower of [level] levels, takes the next. */
private fun noteOnReaching(level: Int): String? {
    val before = HOLLIS_CHOSEN.withHollis(hp = 20, build = buildOf(levels = levels(GROWER, level)).built())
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
        val actual = noteOnReaching(4).orEmpty().endsWith("· Ripening")

        // Then
        assertEquals(expected, actual)
    }
}
