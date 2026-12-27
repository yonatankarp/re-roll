package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.HEALING_WORD
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell that goes to another creature than its caster (on [Spell.Side.OtherAllies], `notSelf`), as Warding Bond: the
// caster is not offered, an ally in reach is; a spell on its allies may still go to the caster. The level 1 cleric pregen, knowing Cure Wounds made to go
// to another creature in place of its own, on 5,5 with a hurt ally beside it on 6,5 and a goblin on 5,3.

private val CURE_ANOTHER = (CURE_WOUNDS.resolves as Spell.Resolution.Automatic.Gives).let {
    Spell(CURE_WOUNDS.id, CURE_WOUNDS.level, CURE_WOUNDS.range, Spell.Resolution.Automatic.Gives(Spell.Side.OtherAllies, it.targets, it.gift))
}

private val THE_FIGHT: DndState = anArena(
    thePlayer(SRD_CLERIC).copy(build = clericPregen(1, levelled = listOf(BLESS, CURE_ANOTHER, HEALING_WORD, GUIDING_BOLT)).built()) to
        Square(5, 5),
    anAlly(hp = 3) to Square(6, 5),
    aGoblin() to Square(5, 3),
)

/** Whom the turn offers [spell] at, by their ids. */
private fun offeredAt(spell: Spell.Id): Set<String> = checkNotNull(ARENA_RULES.nextDecision(THE_FIGHT)).options
    .map { it.id.value }.filter { it.startsWith("spell:$spell|") }.map { it.substringAfter("|") }.toSet()

class SpellNotSelfTest {
    @Test
    fun `cure wounds made to go to another creature is offered at the ally, not the cleric`() {
        // Given
        val expected = setOf(ALLY.value)

        // When
        val actual = offeredAt(CURE_WOUNDS.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `healing word on allies is offered at the cleric and the ally`() {
        // Given
        val expected = setOf("player", ALLY.value)

        // When
        val actual = offeredAt(HEALING_WORD.id)

        // Then
        assertEquals(expected, actual)
    }
}
