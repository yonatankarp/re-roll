package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that knocks its target Prone, as the SRD's wolf's Bite does to a Medium or smaller creature
// (srd52 wolf): after the hit's damage, from the Bite, kept until the target stands up, and never on a creature larger
// than the size printed, immune to Prone, Prone already, or dropped by the hit. The wolf (HitEffectFixture) on 5,4, its
// turn; the creature it bites beside it on 5,5.

private val THE_WOLF = ActorId("wolf")
private val PLAYER = ActorId.PLAYER

private fun theWolf() = fighter(THE_WOLF, Actor.Side.Enemy, hp = 11, statBlock = SRD_WOLF)

private fun theWolfBeside(target: Actor): DndState = anArena(theWolf() to Square(5, 4), target to Square(5, 5))

/** Prone from the wolf's Bite, kept until it is ended. */
private val PRONE_FROM_THE_BITE =
    ActiveEffect(ActiveEffect.Source.ofPrinted(0), THE_WOLF, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded)

/** What the Bite's hit leaves on [target] once it has dealt [damage] Piercing. */
private fun DndState.bitten(target: ActorId, damage: Int = 0): List<DndEvent> {
    val dealt = if (damage > 0) dealt(target, THE_WOLF, mapOf(DamageType.Piercing to damage), critical = false, ARENA_RULEBOOK, noDice()) else emptyList()
    return leftOnAHit(actors.getValue(THE_WOLF), KnownAction.Id.Printed(0), target, dealt, ARENA_RULEBOOK).mapNotNull { (it as? Occurrence.Own)?.event }
}

class KnockedProneOnAHitTest {
    @Test
    fun `a bite that hits deals its damage, then knocks its target prone`() {
        // Given
        val fight = theWolfBeside(thePlayer(SRD_FIGHTER))
        val expected = listOf("Damaged", "EffectAdded")

        // When
        val actual = fight.played(requireNotNull(ARENA_RULES.nextDecision(fight)).answered(Option.Id("monster:0|${PLAYER.value}")), 19, 1)
            .events.mapNotNull { (it as? Occurrence.Own)?.event }
            .filter { it is DndEvent.Damaged || it is DndEvent.EffectAdded }
            .map { it::class.simpleName }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the prone the bite leaves is the bite's own and lasts until it is ended`() {
        // Given
        val expected = listOf(DndEvent.EffectAdded(PLAYER, PRONE_FROM_THE_BITE))

        // When
        val actual = theWolfBeside(thePlayer(SRD_FIGHTER)).bitten(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bite knocks a creature of the size printed or smaller prone, and none larger or of no known size`() {
        // Given
        val sizes = Size.entries + null
        val expected = sizes.associateWith { it != null && it <= Size.Medium }

        // When
        val actual = sizes.associateWith { theWolfBeside(aSizedGoblin(it)).bitten(GOBLIN).isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature immune to prone is not knocked prone`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theWolfBeside(aGoblin(statBlock = A_SMALL_GOBLIN_IMMUNE_TO_PRONE)).bitten(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature prone already is not knocked prone again`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theWolfBeside(thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Prone, by = GOBLIN)))).bitten(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that drops its target to 0 hit points leaves nothing on it`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = theWolfBeside(thePlayer(SRD_FIGHTER, hp = 3)).bitten(PLAYER, damage = 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bite whose damage drops its target leaves it without the prone`() {
        // Given
        val fight = theWolfBeside(thePlayer(SRD_FIGHTER, hp = 3))
        val expected = emptyList<DndEvent>()

        // When
        val actual = fight.played(requireNotNull(ARENA_RULES.nextDecision(fight)).answered(Option.Id("monster:0|${PLAYER.value}")), 19, 1)
            .events.mapNotNull { (it as? Occurrence.Own)?.event }
            .filter { it == DndEvent.EffectAdded(PLAYER, PRONE_FROM_THE_BITE) }

        // Then
        assertEquals(expected, actual)
    }
}
