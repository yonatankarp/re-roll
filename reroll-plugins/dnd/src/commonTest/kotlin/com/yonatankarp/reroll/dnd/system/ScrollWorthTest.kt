package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the party makes of a Spell Scroll of Magic Missile: what reading it does less the price of an item used up,
// the scroll's darts in the wizard's threat (spending no slot, so free), and what the wizard picks. The wizard on 5,5
// with a dagger and the scroll, goblin warriors on 5,4 (10 HP) and 6,4 (4 HP), at Normal.

private val PLAYER = ActorId.PLAYER
private val THE_WIZARD = carrying(aWizard(1), SrdItems.dagger, A_SCROLL)
private val THE_FIGHT = facingTwoGoblins(THE_WIZARD, hurtGoblin = 4)
private val WITH_NO_SLOT = facingTwoGoblins(carrying(aWizard(1, slotsSpent(1 to 2)), SrdItems.dagger, A_SCROLL), hurtGoblin = 4)

private fun read(aim: TurnChoice.Cast.Aim) = TurnChoice.Read(A_SCROLL, "Spell Scroll (Magic Missile)", aim)

/** What the wizard's judge weighs [choice] worth in this fight. */
private fun DndState.worthOf(choice: TurnChoice): Double? {
    val wizard = actors.getValue(PLAYER)
    return Judge(this, wizard, SCROLL_RULEBOOK).worth(wizard, choice)
}

/** What the rules' tactics answer the wizard's turn with in this fight. */
private fun DndState.answered(): Option.Id = checkNotNull(SCROLL_RULES.tactical(checkNotNull(SCROLL_RULES.nextDecision(this)), this, noDice()))

/** What the rules' tactics answer when the wizard has aimed darts of the scroll at [picked]. */
private fun DndState.pickAnswered(picked: List<ActorId>): Option.Id {
    val decision = when (val next = SCROLL_RULES.runFrame(DndFrame.ChooseReadTargets(PLAYER, A_SCROLL, picked), this, noDice()).next.single()) {
        is Next.Ask -> next.decision
        is Next.Run -> error("Nothing asked")
    }
    return checkNotNull(SCROLL_RULES.tactical(decision, this, noDice()))
}

class ScrollWorthTest {
    @Test
    fun `reading the darts at a goblin is worth what they do less an item's price`() {
        // Given
        val expected = 2.0645625

        // When
        val actual = THE_FIGHT.worthOf(read(TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing where the darts go is worth them spread over the goblins, the hurt one first`() {
        // Given
        val expected = 3.378375

        // When
        val actual = THE_FIGHT.worthOf(read(TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(3))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sending the darts at the weakest is worth them spread the same way`() {
        // Given
        val expected = 3.378375

        // When
        val actual = THE_FIGHT.worthOf(read(TurnChoice.Cast.Aim.LowestHitPoints))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `carrying the scroll makes magic missile's slot dearer, the darts it spares counting in the free threat`() {
        // Given
        val expected = 3.58483125

        // When
        val actual = THE_FIGHT.worthOf(TurnChoice.Cast(MAGIC_MISSILE_ID, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the scroll's darts are the wizard's threat reckoned free of anything it runs out of`() {
        // Given
        val expected = 10.5

        // When
        val actual = THE_FIGHT.threat(THE_FIGHT.actors.getValue(PLAYER), SCROLL_RULEBOOK, Reckoning.Free)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no slot left the scroll's darts are still the wizard's threat`() {
        // Given
        val expected = 10.5

        // When
        val actual = WITH_NO_SLOT.threat(WITH_NO_SLOT.actors.getValue(PLAYER), SCROLL_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a slot left the wizard chooses where magic missile's darts go, the slot being cheaper than the scroll`() {
        // Given
        val expected = Option.Id("$MAGIC_MISSILE_KEY|pick")

        // When
        val actual = THE_FIGHT.answered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no slot left the wizard reads the scroll, choosing where its darts go`() {
        // Given
        val expected = Option.Id("item:$A_SCROLL|pick")

        // When
        val actual = WITH_NO_SLOT.answered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard aims the scroll's darts at the hurt goblin until it would drop, then at the other, then reads it`() {
        // Given
        val picks = listOf(emptyList(), listOf(GOBLIN_2), listOf(GOBLIN_2, GOBLIN_2), listOf(GOBLIN_2, GOBLIN_2, GOBLIN))
        val expected = listOf(PickTargets.adding(GOBLIN_2), PickTargets.adding(GOBLIN_2), PickTargets.adding(GOBLIN), PickTargets.CAST)

        // When
        val actual = picks.map { WITH_NO_SLOT.pickAnswered(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `barred from casting spells the wizard counts no scroll in its threat`() {
        // Given
        val barred = ActiveEffect(
            ActiveEffect.Source.of("test:effect"), GOBLIN, ActiveEffect.What.Changes(Modifier.NoSpells), ActiveEffect.Lasts.UntilEnded,
        )
        val fight = facingTwoGoblins(carrying(aWizard(1, slotsSpent(1 to 2)), A_SCROLL).copy(effects = listOf(barred)))
        val expected = 0.0

        // When
        val actual = fight.threat(fight.actors.getValue(PLAYER), SCROLL_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `reading takes the action, so a hurt wizard drinks its potion with the bonus action first`() {
        // Given
        val wizard = carrying(aWizard(1, slotsSpent(1 to 2)), SrdItems.potionOfHealing, A_SCROLL).copy(hp = 5)
        val expected = Option.Id("item:${SrdItems.potionOfHealing}|player")

        // When
        val actual = facingTwoGoblins(wizard, hurtGoblin = 4).answered()

        // Then
        assertEquals(expected, actual)
    }
}
