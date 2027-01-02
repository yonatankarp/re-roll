package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.DISSONANT_WHISPERS
import com.yonatankarp.reroll.dnd.spellcasting.HELLISH_REBUKE
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard on 5,5 casting Thunderwave north (the cube over columns 4 to 6 of rows 2 to 4) at a rival wizard on 5,3
// who knows Hellish Rebuke and a goblin warrior on 5,4, in that Initiative order. The rival (Constitution +2, 20 Hit
// Points) strikes back as soon as its own damage lands, before the goblin saves; its rebuke is a Dexterity save
// against DC 13, which the wizard (Dexterity +2) makes on its natural roll plus 2, and 2 more for the half cover the
// goblin between them gives once the rival has been pushed to 5,1.

private val PLAYER = ActorId.PLAYER
private val RIVAL = ActorId("rival")

/** Thunderwave's 2d8 rolled as 9 Thunder. */
private val NINE_THUNDER = mapOf(DamageType.Thunder to 9)

/** A wizard of the other side knowing Hellish Rebuke as its only levelled spell, with 20 Hit Points. */
private fun aRebukingRival(): Actor {
    val wizard = aWizardOnlyKnowing(HELLISH_REBUKE, 1, 20)
    return Actor(
        RIVAL, Actor.Side.Enemy, 20, 0, wizard.deathSaves, emptyList(), wizard.exhaustion, Actor.Budget.Whole,
        emptyList(), Actor.Spent.Nothing, wizard.inventory, wizard.build, heroicInspiration = false, monster = null,
        pregen = wizard.pregen,
    )
}

/** The rival behind the goblin, both north of the thundering wizard. */
private fun theRivalBehindAGoblin(): DndState = theThunderingWizardAmong(aRebukingRival() to Square(5, 3), aGoblin() to Square(5, 4))

/** Two goblins north of the thundering wizard, neither knowing a strike back. */
private fun twoGoblins(): DndState = theThunderingWizardAmong(aGoblin(GOBLIN_2) to Square(5, 3), aGoblin() to Square(5, 4))

/** [creature]'s Dexterity save against the rival's Hellish Rebuke, rolled [natural] for a [total]. */
private fun savingAgainstFire(creature: ActorId, natural: Int, total: Int): Occurrence<DndEvent> =
    Occurrence.Own(aSave(creature, Ability.Dexterity, 13, natural, total))

private fun fired(creature: ActorId, amount: Int): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.Damaged(creature, amount, critical = false, massive = false, type = DamageType.Fire))

private val THE_RIVALS_REACTION: Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.BudgetSpent(RIVAL, Actor.Budget.Part.Reaction, HELLISH_REBUKE.id))

/** The saves, hits, pushes and Reactions of [frame] played through on dice showing [faces]. */
private fun DndState.struck(frame: DndFrame, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(frame, *faces).events.filter {
        it is Occurrence.Own && (
            it.event is DndEvent.RollReported || it.event is DndEvent.Damaged || it.event is DndEvent.Moved ||
                (it.event as? DndEvent.BudgetSpent)?.part == Actor.Budget.Part.Reaction
            )
    }

class SavesStruckBackTest {
    @Test
    fun `the saves stop at a target who may strike back, the rest left to save once it has`() {
        // Given
        val fight = theRivalBehindAGoblin()
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.OfferReaction(Trigger.Damaged(RIVAL, PLAYER, 9))),
            Next.Run(DndFrame.SavesAgainst(PLAYER, THUNDERWAVE.id, NINE_THUNDER, listOf(GOBLIN), emptyList())),
        )

        // When
        val actual = fight.savedInTurn(PLAYER, THUNDERWAVE.id, NINE_THUNDER, listOf(RIVAL, GOBLIN), ARENA_RULEBOOK, ScriptedDice(listOf(1))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a target that flees and may strike back flees first, after the flights before it, then is offered it, then the targets left save`() {
        // Given
        val fight = anArena(
            aWizardOnlyKnowing(DISSONANT_WHISPERS, 1, 20) to Square(5, 5), aGoblin() to Square(5, 2), aRebukingRival() to Square(5, 3),
            aGoblin(GOBLIN_2) to Square(6, 3),
        )
        val psychic = mapOf(DamageType.Psychic to 9)
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.FleeFrom(GOBLIN, PLAYER)), Next.Run(DndFrame.FleeFrom(RIVAL, PLAYER)),
            Next.Run(DndFrame.OfferReaction(Trigger.Damaged(RIVAL, PLAYER, 9))),
            Next.Run(DndFrame.SavesAgainst(PLAYER, DISSONANT_WHISPERS.id, psychic, listOf(GOBLIN_2), emptyList())),
        )

        // When
        val actual = fight.savedInTurn(PLAYER, DISSONANT_WHISPERS.id, psychic, listOf(GOBLIN, RIVAL, GOBLIN_2), ARENA_RULEBOOK, ScriptedDice(listOf(1, 1))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last target's flight, after any released before it, comes before its offer to strike back`() {
        // Given
        val fight = anArena(aWizardOnlyKnowing(DISSONANT_WHISPERS, 1, 20) to Square(5, 5), aGoblin() to Square(5, 2), aRebukingRival() to Square(5, 3))
        val psychic = mapOf(DamageType.Psychic to 9)
        val expected: List<Next<DndFrame, DndResume>> = listOf(
            Next.Run(DndFrame.FleeFrom(GOBLIN, PLAYER)), Next.Run(DndFrame.FleeFrom(RIVAL, PLAYER)),
            Next.Run(DndFrame.OfferReaction(Trigger.Damaged(RIVAL, PLAYER, 9))),
        )

        // When
        val actual = fight.savedInTurn(PLAYER, DISSONANT_WHISPERS.id, psychic, listOf(GOBLIN, RIVAL), ARENA_RULEBOOK, ScriptedDice(listOf(1, 1))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the targets left after the cut keep their order`() {
        // Given
        val fight = theRivalBehindAGoblin().withOutsider(aGoblin(GOBLIN_2), Square(6, 3))
        val expected = listOf(GOBLIN, GOBLIN_2)

        // When
        val next = fight.savedInTurn(PLAYER, THUNDERWAVE.id, NINE_THUNDER, listOf(RIVAL, GOBLIN, GOBLIN_2), ARENA_RULEBOOK, ScriptedDice(listOf(1))).next
        val actual = next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame }.filterIsInstance<DndFrame.SavesAgainst>().single().targets

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last target striking back leaves no saves after it`() {
        // Given
        val fight = theRivalBehindAGoblin()
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(DndFrame.OfferReaction(Trigger.Damaged(RIVAL, PLAYER, 9))))

        // When
        val actual = fight.savedInTurn(PLAYER, THUNDERWAVE.id, NINE_THUNDER, listOf(GOBLIN, RIVAL), ARENA_RULEBOOK, ScriptedDice(listOf(1, 1))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rival rebukes the wizard right after its own push, before the goblin saves`() {
        // Given
        val fight = theRivalBehindAGoblin()
        val expected = listOf(
            savingAgainstThunder(RIVAL, 1, 3), thundered(RIVAL, 9), pushed(RIVAL, Square(5, 1), path = through("5,3 5,2 5,1")), THE_RIVALS_REACTION,
            savingAgainstFire(PLAYER, 1, 5), fired(PLAYER, 6), savingAgainstThunder(GOBLIN, 1), thundered(GOBLIN, 9),
            pushed(GOBLIN, Square(5, 2), path = through("5,4 5,3 5,2")),
        )

        // When
        val actual = fight.struck(thunderwaveAimedAt(Square(5, 4)), 4, 5, 1, 3, 3, 1, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no one to strike back every target saves in the one step`() {
        // Given
        val fight = twoGoblins()
        val expected = emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = fight.savedInTurn(PLAYER, THUNDERWAVE.id, NINE_THUNDER, listOf(GOBLIN_2, GOBLIN), ARENA_RULEBOOK, ScriptedDice(listOf(1, 1))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the targets left save in the state the reaction left, each taking the one roll`() {
        // Given
        val fight = theRivalBehindAGoblin()
        val expected = listOf(savingAgainstThunder(GOBLIN, 20), thundered(GOBLIN, 4))

        // When
        val actual = fight.struck(DndFrame.SavesAgainst(PLAYER, THUNDERWAVE.id, NINE_THUNDER, listOf(GOBLIN), emptyList()), 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the earlier failures released comes after the last target has saved`() {
        // Given
        val fight = theRivalBehindAGoblin()
        val expected: List<Next<DndFrame, DndResume>> = listOf(Next.Run(DndFrame.CheckCombatEnd))

        // When
        val actual = ARENA_RULES.runFrame(
            DndFrame.SavesAgainst(PLAYER, THUNDERWAVE.id, NINE_THUNDER, listOf(GOBLIN), listOf(DndFrame.CheckCombatEnd)), fight, ScriptedDice(listOf(20)),
        ).next

        // Then
        assertEquals(expected, actual)
    }
}
