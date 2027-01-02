package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An invented level 1 spell giving a foe the form of a Beast, one foe more for each higher slot, cast by the wizard at
// level 3 (a spell save DC of 13) on 5,5 at two goblins of Challenge Rating 1/4 on 5,1 and 9,1, each adding -1 to its
// Wisdom save: both turn on a failure, each into the form the wizard picks for it.

private val HERD_SHAPE = Spell(
    testSpellId("herd-shape"), Spell.Level.of(1), 60,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Polymorphs(setOf(CreatureType.Beast), setOf(Kept.Type)), moreTargets = 1),
    concentration = 60,
)

private fun theWizardFacingTwoGoblins(): DndState = anArena(
    aWizardOnlyKnowing(HERD_SHAPE, 3, 24) to Square(5, 5), aRatedGoblin() to Square(5, 1),
    aGoblin(GOBLIN_2, statBlock = RATED_GOBLIN) to Square(9, 1),
)

private val AT_BOTH_FROM_A_LEVEL_2_SLOT = DndFrame.CastAt(ActorId.PLAYER, HERD_SHAPE.id, Spell.Level.of(2), listOf(GOBLIN, GOBLIN_2))

/** Who takes which form as the wizard casts the spell at both goblins, their saves showing [faces], picking a wolf then a rat. */
private fun DndState.formsGiven(vararg faces: Int): List<Pair<ActorId, String>> {
    val picks = ArrayDeque(listOf(WOLF, RAT))
    return played(AT_BOTH_FROM_A_LEVEL_2_SLOT, *faces, rules = POLYMORPH_RULES, answering = { asked, _ ->
        if (asked.resume is ChooseForm) Option.Id(picks.removeFirst().toString()) else null
    }).events.mapNotNull { event ->
        val added = (event as? Occurrence.Own)?.event as? DndEvent.EffectAdded
        (added?.effect?.modifier as? Modifier.Form)?.let { added.actor to it.monster.toString() }
    }
}

class PolymorphUpcastTest {
    @Test
    fun `from its own slot the spell is aimed at each goblin and from a level 2 slot at up to two`() {
        // Given
        val key = KnownAction.Id.Cast(HERD_SHAPE.id).key
        val expected = listOf("$key|goblin", "$key|goblin-2", "$key|pick|2")

        // When
        val actual = theWizardFacingTwoGoblins().polymorphOffered(key).map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `both goblins failing take each its own form`() {
        // Given
        val expected = listOf(GOBLIN to WOLF.toString(), GOBLIN_2 to RAT.toString())

        // When
        val actual = theWizardFacingTwoGoblins().formsGiven(5, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the second goblin alone failing takes the first form picked`() {
        // Given
        val expected = listOf(GOBLIN_2 to WOLF.toString())

        // When
        val actual = theWizardFacingTwoGoblins().formsGiven(20, 6)

        // Then
        assertEquals(expected, actual)
    }
}
