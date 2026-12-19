package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.INFLICT_WOUNDS
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Inflict Wounds in the wizard pregen's hands, as its only levelled spell: the goblin it touches, on 5,4 beside the
// wizard on 5,5, makes a Constitution save against DC 13 (a goblin warrior adds 0), taking 2d10 Necrotic on a failure
// and half on a success. Another goblin stands on 5,3, out of its reach.

private const val INFLICT_WOUNDS_KEY = "spell:srd52:spell/inflict-wounds"

private val fight = anArena(
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(INFLICT_WOUNDS)).built()) to Square(5, 5),
    aGoblin(hp = 30) to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 3),
)

/** The goblin's Constitution save, rolled [natural] for the same total, and the Necrotic it takes. */
private fun theGoblinSavingAndTaking(natural: Int, amount: Int): List<Occurrence<DndEvent>> = listOf(
    Occurrence.Own(aSave(GOBLIN, Ability.Constitution, 13, natural, natural)),
    Occurrence.Own(DndEvent.Damaged(GOBLIN, amount, critical = false, massive = false, type = DamageType.Necrotic)),
)

/** The saves and damage of a cast at the goblin on dice showing [faces]. */
private fun touching(vararg faces: Int): List<Occurrence<DndEvent>> =
    fight.played(castingAt(INFLICT_WOUNDS.id, GOBLIN), *faces).events.filter { occurrence ->
        val event = (occurrence as? Occurrence.Own)?.event
        event is DndEvent.RollReported || event is DndEvent.Damaged
    }

class InflictWoundsCastTest {
    @Test
    fun `it is offered only at the goblin within touch`() {
        // Given
        val expected = listOf(castingOption(INFLICT_WOUNDS_KEY, GOBLIN))

        // When
        val actual = fight.castingOffered(INFLICT_WOUNDS_KEY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin failing its save takes all of it`() {
        // Given
        val expected = theGoblinSavingAndTaking(2, 10)

        // When
        val actual = touching(7, 3, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin reaching the dc exactly takes half, rounded down`() {
        // Given
        val expected = theGoblinSavingAndTaking(13, 5)

        // When
        val actual = touching(7, 4, 13)

        // Then
        assertEquals(expected, actual)
    }
}
