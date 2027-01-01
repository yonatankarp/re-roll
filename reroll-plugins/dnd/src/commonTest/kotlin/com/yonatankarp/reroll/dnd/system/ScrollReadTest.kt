package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Reading a Spell Scroll of Magic Missile in a fight: the action spent and no slot, then each dart strikes in turn for
// 1d4 + 1 Force, and the scroll is used up once the last has struck. A scroll of a spell above every slot the reader
// has takes a check of its spellcasting ability against 10 plus the spell's level first, whose failure wastes it. The
// wizard on 5,5; goblin warriors on 5,4 (10 HP) and 6,4 (4 HP), or a rival wizard who knows Shield on 5,4.

private val PLAYER = ActorId.PLAYER
private val THE_ACTION_SPENT: Occurrence<DndEvent> = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.Action))
private val AT_THE_GOBLIN = TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
private val THE_LEVEL_2_SCROLL_USED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ItemUsed(PLAYER, A_LEVEL_2_SCROLL))

private fun theWizardWith(reader: Actor = carrying(aWizard(1), SrdItems.dagger, A_SCROLL)) = facingTwoGoblins(reader, hurtGoblin = 4)

private fun dart(at: ActorId) = DndFrame.Dart(PLAYER, MAGIC_MISSILE_ID, DndFrame.Dart.Aimed.At(at))

/** Whom each dart struck and for how much, the Intelligence check made before them, and the scrolls used up, in order. */
private fun Played.told(): List<Any> = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.mapNotNull { event ->
    (event as? DndEvent.Damaged)?.let { it.actor to it.amount }
        ?: event.takeIf { it is DndEvent.RollReported || it is DndEvent.ItemUsed || it is DndEvent.EffectEnded }
}

/** The Intelligence check of [natural] against DC 12 the wizard makes to read the level 2 scroll. */
private fun intelligenceCheck(natural: Int) = DndEvent.RollReported(
    PLAYER, D20Face.of(natural), natural + 3,
    DndEvent.RollReported.Against.Check(Dc.of(12), DndEvent.RollReported.Against.Check.Made.OfAbility(Ability.Intelligence)),
)

class ScrollReadTest {
    @Test
    fun `reading it at a goblin spends the action and no slot, sends three darts there, then uses the scroll up`() {
        // Given
        val fight = theWizardWith()
        val expected = listOf(THE_ACTION_SPENT) to List(3) { Next.Run(dart(GOBLIN)) } +
            Next.Run(DndFrame.UsedUp(PLAYER, A_SCROLL)) + Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.AfterAction(PLAYER))

        // When
        val result = SCROLL_RULES.runFrame(reading(AT_THE_GOBLIN), fight, ScriptedDice(emptyList()))
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each dart deals 1d4 plus 1, and the scroll is used up after the last`() {
        // Given
        val fight = theWizardWith()
        val expected = listOf(GOBLIN to 2, GOBLIN to 3, GOBLIN to 5, DndEvent.ItemUsed(PLAYER, A_SCROLL))

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN), 1, 2, 4, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard who never learned magic missile reads it, its darts striking as the spell's`() {
        // Given
        val reader = carrying(thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, listOf(SLEEP)).built()), SrdItems.dagger, A_SCROLL)
        val expected = listOf(GOBLIN to 2, GOBLIN to 3, GOBLIN to 5, DndEvent.ItemUsed(PLAYER, A_SCROLL))

        // When
        val actual = theWizardWith(reader).played(reading(AT_THE_GOBLIN), 1, 2, 4, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the first dart drops the hurt goblin the others are lost on it, striking no other goblin`() {
        // Given
        val fight = theWizardWith()
        val expected = listOf(GOBLIN_2 to 5, DndEvent.ItemUsed(PLAYER, A_SCROLL))

        // When
        val actual = fight.played(reading(TurnChoice.Cast.Aim.At(GOBLIN_2, TurnChoice.Use.Looks.Hurt(Wounds.Bloodied))), 4, 2, 3, rules = SCROLL_RULES)
            .told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sent at the weakest its darts are all aimed as it is read, before any die is rolled`() {
        // Given
        val fight = theWizardWith()
        val expected = listOf(dart(GOBLIN_2), dart(GOBLIN_2), dart(GOBLIN)).map { Next.Run(it) } +
            Next.Run(DndFrame.UsedUp(PLAYER, A_SCROLL))

        // When
        val actual = SCROLL_RULES.runFrame(reading(TurnChoice.Cast.Aim.LowestHitPoints), fight, ScriptedDice(emptyList())).next.take(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sent at the weakest the darts are spread as it is read, one at the goblin an earlier dart dropped lost`() {
        // Given
        val fight = theWizardWith()
        val expected = listOf(GOBLIN_2 to 4, GOBLIN to 4, DndEvent.ItemUsed(PLAYER, A_SCROLL))

        // When
        val actual = fight.played(reading(TurnChoice.Cast.Aim.LowestHitPoints), 3, 3, 3, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once read the scroll is gone from what the wizard carries`() {
        // Given
        val fight = theWizardWith()
        val expected = listOf(SrdItems.dagger)

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN), 1, 2, 4, rules = SCROLL_RULES).state.actors.getValue(PLAYER).inventory.items

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing where the darts go spends nothing until they are chosen`() {
        // Given
        val fight = theWizardWith()
        val expected = emptyList<Occurrence<DndEvent>>() to listOf(Next.Run(DndFrame.ChooseReadTargets(PLAYER, A_SCROLL, emptyList())))

        // When
        val result = SCROLL_RULES.runFrame(reading(TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(3))), fight, ScriptedDice(emptyList()))
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing where the second dart goes is asked under the scroll's name, one dart aimed`() {
        // Given
        val fight = theWizardWith()
        val expected = "dnd5.5e:targets:player:1|item:$A_SCROLL|3|goblin" to listOf("+goblin", "-goblin", "+goblin-2", "back")

        // When
        val decision = when (val next = SCROLL_RULES.runFrame(DndFrame.ChooseReadTargets(PLAYER, A_SCROLL, listOf(GOBLIN)), fight, ScriptedDice(emptyList())).next.single()) {
            is Next.Ask -> next.decision
            is Next.Run -> error("Nothing asked")
        }
        val actual = decision.id to decision.options.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `reading at the darts chosen spends the action then, and sends the darts there`() {
        // Given
        val fight = theWizardWith()
        val expected = listOf(THE_ACTION_SPENT) to listOf(dart(GOBLIN), dart(GOBLIN_2), dart(GOBLIN)).map { Next.Run(it) } +
            Next.Run(DndFrame.UsedUp(PLAYER, A_SCROLL)) + Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.AfterAction(PLAYER))

        // When
        val result = SCROLL_RULES.runFrame(DndFrame.ReadAt(PLAYER, A_SCROLL, listOf(GOBLIN, GOBLIN_2, GOBLIN)), fight, ScriptedDice(emptyList()))
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the darts chosen strike where they were sent once the action is spent`() {
        // Given
        val fight = theWizardWith()
        val expected = listOf(GOBLIN to 2, GOBLIN to 3, GOBLIN to 4, DndEvent.ItemUsed(PLAYER, A_SCROLL))

        // When
        val actual = fight.played(DndFrame.ReadAt(PLAYER, A_SCROLL, List(3) { GOBLIN }), 1, 2, 3, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts read at a rival wizard who casts shield deal it nothing, and the scroll is still used up`() {
        // Given
        val rival = asACompanion(aWizard(3), ActorId("rival"), Actor.Side.Enemy)
        val fight = anArena(carrying(aWizard(1), SrdItems.dagger, A_SCROLL) to Square(5, 5), rival to Square(5, 4))
        val expected = listOf<Any>(DndEvent.ItemUsed(PLAYER, A_SCROLL))

        // When
        val actual = fight.played(DndFrame.ReadAt(PLAYER, A_SCROLL, List(3) { rival.id }), 1, 2, 3, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `darts read at a rival wizard already shielded are told stopped once as the scroll is read`() {
        // Given
        val rival = asACompanion(aWizard(3), ActorId("rival"), Actor.Side.Enemy)
        val shielded = rival.copy(effects = listOf(shieldFrom(rival.id)), budget = REACTION_SPENT)
        val fight = anArena(carrying(aWizard(1), SrdItems.dagger, A_SCROLL) to Square(5, 5), shielded to Square(5, 4))
        val expected = listOf(DndEvent.Warded(rival.id, MAGIC_MISSILE_ID))

        // When
        val played = fight.played(DndFrame.ReadAt(PLAYER, A_SCROLL, List(3) { rival.id }), 1, 2, 3, rules = SCROLL_RULES)
        val actual = played.events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Warded>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 1 wizard reading a level 2 scroll checks intelligence against 12 first, and on a 9 reads it`() {
        // Given
        val fight = theWizardWith(carrying(aWizard(1), A_LEVEL_2_SCROLL))
        val expected = listOf(intelligenceCheck(9), GOBLIN to 2, GOBLIN to 2, GOBLIN to 2, DndEvent.ItemUsed(PLAYER, A_LEVEL_2_SCROLL))

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN, A_LEVEL_2_SCROLL, "Spell Scroll (Made-up Missile)"), 9, 1, 1, 1, rules = SCROLL_RULES)
            .told()

        // Then
        assertEquals(expected, actual)
    }

    // The action is spent as the choice is taken, before the check is rolled, as every choice's part of the turn is.
    @Test
    fun `failing the check on an 8 wastes the action and the scroll, and no dart flies`() {
        // Given
        val fight = theWizardWith(carrying(aWizard(1), A_LEVEL_2_SCROLL))
        val expected = listOf(THE_ACTION_SPENT, Occurrence.Own(intelligenceCheck(8)), THE_LEVEL_2_SCROLL_USED) to
            listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(PLAYER)))

        // When
        val result = SCROLL_RULES.runFrame(
            reading(AT_THE_GOBLIN, A_LEVEL_2_SCROLL, "Spell Scroll (Made-up Missile)"), fight, ScriptedDice(listOf(8)),
        )
        val actual = result.events to result.next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 wizard, with a level 2 slot, reads the level 2 scroll with no check`() {
        // Given
        val fight = theWizardWith(carrying(aWizard(3), A_LEVEL_2_SCROLL))
        val expected = listOf(GOBLIN to 2, GOBLIN to 2, GOBLIN to 2, DndEvent.ItemUsed(PLAYER, A_LEVEL_2_SCROLL))

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN, A_LEVEL_2_SCROLL, "Spell Scroll (Made-up Missile)"), 1, 1, 1, rules = SCROLL_RULES)
            .told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden wizard gives its hiding away as it reads`() {
        // Given
        val fight = theWizardWith(carrying(aWizard(1), A_SCROLL).copy(effects = hiding(PLAYER)))
        val expected = listOf(
            DndEvent.EffectEnded(PLAYER, ActiveEffect.Source.of("tactic:hide"), null),
            GOBLIN to 2, GOBLIN to 2, GOBLIN to 2, DndEvent.ItemUsed(PLAYER, A_SCROLL),
        )

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN), 1, 1, 1, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }
}
