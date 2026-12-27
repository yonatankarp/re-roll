package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A wave as Thunderwave's, a cube of 15 feet beside the wizard on 5,5, whose failed save sends a creature fleeing with
// its Reaction as Dissonant Whispers' does. The 2d8 come to 8, the goblin rolls 2 on its save, and the wizard's
// Opportunity Attack as it goes rolls 1. Down a corridor a square wide, two goblins caught flee one after the other,
// the first past the second to the far end, the second as far as the first left it room.

/** The wave, a Constitution save for 2d8 Thunder and the flight on a failure. */
private val A_FLEEING_WAVE = Spell(
    spellId("fleeing-wave"), Spell.Level.of(1), 15,
    Spell.Resolution.Save(
        Ability.Constitution,
        Spell.Resolution.Save.OnFail.Damages(
            DiceExpression.of("2d8"), DamageType.Thunder, null, Spell.Resolution.Save.OnFail.Damages.Rider.FleesWithItsReaction,
            DiceExpression.of("1d8"), halved = true,
        ),
        Spell.Resolution.Save.Cube(15),
    ),
)

class DissonantWhispersAreaFleeTest {
    @Test
    fun `a goblin failing its save against an area that sends it fleeing flees`() {
        // Given
        val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(A_FLEEING_WAVE)).built())
        val fight = anArena(wizard to Square(5, 5), aGoblin(hp = 20) to Square(5, 4))
        val expected = listOf(Occurrence.Own(DndEvent.Moved(GOBLIN, Square(11, 0), 0, path = through("5,4 6,3 7,2 8,1 9,0 10,0 11,0"))))

        // When
        val actual = fight.played(DndFrame.CastInArea(ActorId.PLAYER, A_FLEEING_WAVE.id, null, Square(5, 4)), 3, 5, 2, 1).events
            .filter { (it as? Occurrence.Own)?.event is DndEvent.Moved }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two goblins fleeing down a corridor, the second goes where the first left room`() {
        // Given
        val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(A_FLEEING_WAVE)).built())
        val fight = anArena(
            wizard to Square(0, 7),
            aGoblin(hp = 20) to Square(0, 5),
            aGoblin(SECOND_GOBLIN, hp = 20) to Square(0, 4),
            terrain = openGround(1, 8),
        )
        val expected = listOf(
            Occurrence.Own(DndEvent.Moved(GOBLIN, Square(0, 0), 0, path = through("0,5 0,4 0,3 0,2 0,1 0,0"))),
            Occurrence.Own(DndEvent.Moved(SECOND_GOBLIN, Square(0, 1), 0, path = through("0,4 0,3 0,2 0,1"))),
        )

        // When
        val actual = fight.played(DndFrame.CastInArea(ActorId.PLAYER, A_FLEEING_WAVE.id, null, Square(0, 6)), 3, 5, 2, 2).events
            .filter { (it as? Occurrence.Own)?.event is DndEvent.Moved }

        // Then
        assertEquals(expected, actual)
    }
}

/** A goblin behind the first in the corridor. */
private val SECOND_GOBLIN = ActorId("second-goblin")
