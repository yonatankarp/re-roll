package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.DISSONANT_WHISPERS
import com.yonatankarp.reroll.dnd.spellcasting.FIREBALL
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard on 5,5 has cast Fireball, its 7 Fire rolled once, at creatures north of it, who save one after another in
// the order given. A creature concentrating that takes damage makes its Concentration save (DC 10 for 7) right after
// its own damage, before the next creature saves, so a Hold its broken Concentration ends no longer paralyzes a
// creature later in the list, which then rolls its Dexterity save rather than failing it.

private val PLAYER = ActorId.PLAYER
private val RIVAL = ActorId("rival")

/** Fireball's 8d6, rolled as 7 Fire. */
private val SEVEN_FIRE = mapOf(DamageType.Fire to 7)

/** A Hold spell kept up by Concentration. */
private val HOLD = ActiveEffect.Source.of("test:spell/hold")

/** The Paralyzed condition [holder]'s Hold leaves, lasting while it concentrates. */
private fun heldBy(holder: ActorId) = ActiveEffect(HOLD, holder, ActiveEffect.What.Has(Condition.Paralyzed), ActiveEffect.Lasts.WhileConcentrating)

/** The wizard knowing Fireball on 5,5, then [others] each on its square. */
private fun theFireballAmong(vararg others: Pair<Actor, Square>): DndState = anArena(aWizardOnlyKnowing(FIREBALL, 5, 30) to Square(5, 5), *others)

/** The wizard's Fireball, its saves made by [targets] in turn. */
private fun theSavesOf(targets: List<ActorId>) = DndFrame.SavesAgainst(PLAYER, FIREBALL.id, SEVEN_FIRE, targets, emptyList())

/** A wizard of the other side knowing Hellish Rebuke as its only levelled spell, with 20 Hit Points, concentrating on a Hold. */
private fun aRebukingHolder(): Actor {
    val wizard = aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20)
    return Actor(
        RIVAL, Actor.Side.Enemy, 20, 0, wizard.deathSaves, emptyList(), wizard.exhaustion, Actor.Budget.Whole,
        emptyList(), Actor.Spent.Nothing, wizard.inventory, wizard.build, heroicInspiration = false, monster = null,
        pregen = wizard.pregen,
    ).copy(concentratingOn = HOLD)
}

private fun Played.savesOf(creature: ActorId): List<Int> = events
    .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.RollReported }
    .filter { it.actor == creature && it.against is DndEvent.RollReported.Against.Save }
    .map { it.natural.value }

private fun fire(creature: ActorId, amount: Int) = DndEvent.Damaged(creature, amount, critical = false, massive = false, type = DamageType.Fire)

class SavesKeepConcentrationTest {
    @Test
    fun `a foe that loses its hold to the hero's fireball frees the held hero before the hero saves`() {
        // Given: the goblin, concentrating on a Hold that paralyzes the ally, saves first and shows 1; the 7 Fire calls
        // for a DC 10 Concentration save that shows 1; the ally, no longer Paralyzed, rolls 20 and takes half
        val fight = theFireballAmong(aGoblin(hp = 200).copy(concentratingOn = HOLD) to Square(5, 2), anAlly(hp = 30).copy(effects = listOf(heldBy(GOBLIN))) to Square(5, 3))
        val expected = listOf(20) to listOf(fire(GOBLIN, 7), fire(ALLY, 3))

        // When
        val played = fight.played(theSavesOf(listOf(GOBLIN, ALLY)), 1, 1, 20)
        val actual = played.savesOf(ALLY) to played.damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero that loses its hold to the fireball frees the held foe before the foe saves`() {
        // Given: the ally, concentrating on a Hold that paralyzes the goblin, saves first and shows 1; the 7 Fire calls
        // for a DC 10 Concentration save that shows 1; the goblin, no longer Paralyzed, rolls 20 and takes half
        val fight = theFireballAmong(anAlly(hp = 30).copy(concentratingOn = HOLD) to Square(5, 2), aGoblin(hp = 30).copy(effects = listOf(heldBy(ALLY))) to Square(5, 3))
        val expected = listOf(20) to listOf(fire(ALLY, 7), fire(GOBLIN, 3))

        // When
        val played = fight.played(theSavesOf(listOf(ALLY, GOBLIN)), 1, 1, 20)
        val actual = played.savesOf(GOBLIN) to played.damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature's concentration save comes right after its own damage, before the next creature saves`() {
        // Given: the concentrating goblin fails its Dexterity save, takes the 7 Fire, then keeps Concentration on a 20;
        // the second goblin saves after it
        val fight = theFireballAmong(aGoblin(hp = 200).copy(concentratingOn = HOLD) to Square(5, 2), aGoblin(GOBLIN_2, hp = 30) to Square(5, 3))
        val expected = listOf("goblin save Dexterity", "goblin damaged", "goblin save Constitution", "goblin-2 save Dexterity", "goblin-2 damaged")

        // When
        val actual = fight.played(theSavesOf(listOf(GOBLIN, GOBLIN_2)), 1, 20, 1).events.mapNotNull { occurrence ->
            when (val event = (occurrence as? Occurrence.Own)?.event) {
                is DndEvent.RollReported -> (event.against as? DndEvent.RollReported.Against.Save)?.let { "${event.actor.value} save ${it.ability}" }
                is DndEvent.Damaged -> "${event.actor.value} damaged"
                else -> null
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating target that may strike back is offered it, then saves to keep concentration, then the rest save`() {
        // Given
        val fight = theFireballAmong(aRebukingHolder() to Square(5, 2), aGoblin() to Square(5, 3))
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.OfferReaction(Trigger.Damaged(RIVAL, PLAYER, 7))),
            Next.Run(DndFrame.ConcentrationSave(RIVAL, Dc.of(10))),
            Next.Run(theSavesOf(listOf(GOBLIN))),
        )

        // When
        val actual = fight.savedInTurn(PLAYER, FIREBALL.id, SEVEN_FIRE, listOf(RIVAL, GOBLIN), ARENA_RULEBOOK, ScriptedDice(listOf(1))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flight a failure forces is kept past that creature's concentration save, for after the last target`() {
        // Given: Dissonant Whispers' 7 Psychic at two goblins, the first concentrating; it fails its Wisdom save on a 1
        val fight = anArena(aWizardOnlyKnowing(DISSONANT_WHISPERS, 5, 30) to Square(5, 5), aGoblin(hp = 200).copy(concentratingOn = HOLD) to Square(5, 2), aGoblin(GOBLIN_2, hp = 200) to Square(5, 3))
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.ConcentrationSave(GOBLIN, Dc.of(10))),
            Next.Run(DndFrame.SavesAgainst(PLAYER, DISSONANT_WHISPERS.id, mapOf(DamageType.Psychic to 7), listOf(GOBLIN_2), listOf(DndFrame.FleeFrom(GOBLIN, PLAYER)))),
        )

        // When
        val actual = fight.savedInTurn(PLAYER, DISSONANT_WHISPERS.id, mapOf(DamageType.Psychic to 7), listOf(GOBLIN, GOBLIN_2), ARENA_RULEBOOK, ScriptedDice(listOf(1))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last target's flight still comes once it has made its concentration save`() {
        // Given: Dissonant Whispers' 7 Psychic at one concentrating goblin, which fails its Wisdom save on a 1
        val fight = anArena(aWizardOnlyKnowing(DISSONANT_WHISPERS, 5, 30) to Square(5, 5), aGoblin(hp = 200).copy(concentratingOn = HOLD) to Square(5, 2))
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(DndFrame.ConcentrationSave(GOBLIN, Dc.of(10))), Next.Run(DndFrame.FleeFrom(GOBLIN, PLAYER)))

        // When
        val actual = fight.savedInTurn(PLAYER, DISSONANT_WHISPERS.id, mapOf(DamageType.Psychic to 7), listOf(GOBLIN), ARENA_RULEBOOK, ScriptedDice(listOf(1))).next

        // Then
        assertEquals(expected, actual)
    }
}

private fun Played.damaged(): List<DndEvent.Damaged> = events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Damaged }
