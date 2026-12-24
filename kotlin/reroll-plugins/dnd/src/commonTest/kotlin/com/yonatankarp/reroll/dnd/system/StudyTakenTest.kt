package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.feature.PROTECTOR
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Studying a foe: the action is spent, then one check with the foe's skill against DC 15, whose result changes nothing
// else; either way the studier is done with it, as with an attack. The studier on 5,5 and the foe on 5,1, on d20s
// showing the faces given. The cleric adds +2 to Arcana (Intelligence -1, Thaumaturge's +3) and +4 to Religion (and its
// proficiency), the fighter -1 to Nature, the wizard +5 to Arcana.

private val PLAYER = ActorId.PLAYER
private val FLY = ActorId("fly")

private val THE_PROTECTOR =
    pregen("cleric", "Human Cleric", clericPregen(1, order = PROTECTOR).built(), "mace", "shortbow", "scale-mail", "shield")

private fun done(by: ActorId) = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(by)))

private fun spentAction(by: ActorId) = Occurrence.Own(DndEvent.BudgetSpent(by, Actor.Budget.Part.Action))

private fun checked(foe: ActorId, skill: Skill, natural: Int, total: Int, setAside: Int? = null) = Occurrence.Own(
    DndEvent.RollReported(
        PLAYER, face(natural), total, DndEvent.RollReported.Against.Check(Dc.of(15), DndEvent.RollReported.Against.Check.Made.ToStudy(skill, foe)),
        setAside?.let(::face),
    ),
)

/** [studier] on 5,5 studying [foe] on 5,1 with [skill], on d20s showing [faces]. */
private fun studied(studier: Actor, foe: Actor, skill: Skill, vararg faces: Int) =
    anArena(studier to Square(5, 5), foe to Square(5, 1))
        .let { ARENA_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.Study(foe.id, skill)), it, ScriptedDice(faces.toList())) }
        .let { it.events to it.next }

private val HELPED = ActiveEffect(
    ActiveEffect.Source.of("tactic:help"), ActorId("ally"), ActiveEffect.What.Changes(Modifier.AdvantageOnChecks),
    ActiveEffect.Lasts.UntilCastersNextTurn,
)

class StudyTakenTest {
    @Test
    fun `the cleric studying a goblin with arcana makes DC 15 on a natural 13`() {
        // Given
        val expected = listOf(spentAction(PLAYER), checked(GOBLIN, Skill.Arcana, 13, 15)) to done(PLAYER)

        // When
        val actual = studied(thePlayer(SRD_CLERIC), aGoblin(), Skill.Arcana, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric falls short on a natural 12, its action spent all the same`() {
        // Given
        val expected = listOf(spentAction(PLAYER), checked(GOBLIN, Skill.Arcana, 12, 14)) to done(PLAYER)

        // When
        val actual = studied(thePlayer(SRD_CLERIC), aGoblin(), Skill.Arcana, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a protector studies a goblin without thaumaturge's bonus`() {
        // Given
        val expected = listOf(spentAction(PLAYER), checked(GOBLIN, Skill.Arcana, 12, 11)) to done(PLAYER)

        // When
        val actual = studied(thePlayer(THE_PROTECTOR), aGoblin(), Skill.Arcana, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric studies an avatar of death with religion, proficient and a thaumaturge`() {
        // Given
        val expected = listOf(spentAction(PLAYER), checked(AVATAR, Skill.Religion, 10, 14)) to done(PLAYER)

        // When
        val actual = studied(thePlayer(SRD_CLERIC), aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH), Skill.Religion, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter studies a giant fly with nature and its intelligence alone`() {
        // Given
        val expected = listOf(spentAction(PLAYER), checked(FLY, Skill.Nature, 14, 13)) to done(PLAYER)

        // When
        val actual = studied(thePlayer(SRD_FIGHTER), aGoblin(FLY, statBlock = GIANT_FLY), Skill.Nature, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard studies a goblin with its arcana`() {
        // Given
        val expected = listOf(spentAction(PLAYER), checked(GOBLIN, Skill.Arcana, 10, 15)) to done(PLAYER)

        // When
        val actual = studied(thePlayer(SRD_WIZARD), aGoblin(), Skill.Arcana, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned cleric studies with disadvantage, keeping the lower d20`() {
        // Given
        val poisoned = thePlayer(SRD_CLERIC, effects = listOf(given(Condition.Poisoned, by = GOBLIN)))
        val expected = listOf(spentAction(PLAYER), checked(GOBLIN, Skill.Arcana, 4, 6, setAside = 15)) to done(PLAYER)

        // When
        val actual = studied(poisoned, aGoblin(), Skill.Arcana, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a helped cleric studies with advantage, and the help is spent after the roll`() {
        // Given
        val helped = thePlayer(SRD_CLERIC, effects = listOf(HELPED))
        val helpEnded = Occurrence.Own(DndEvent.EffectEnded(PLAYER, HELPED.source, null))
        val expected = listOf(spentAction(PLAYER), checked(GOBLIN, Skill.Arcana, 13, 15, setAside = 4), helpEnded) to done(PLAYER)

        // When
        val actual = studied(helped, aGoblin(), Skill.Arcana, 4, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hidden cleric stays hidden after studying`() {
        // Given
        val hidden = thePlayer(SRD_CLERIC, effects = hiding(PLAYER))
        val expected = listOf(spentAction(PLAYER), checked(GOBLIN, Skill.Arcana, 15, 17)) to done(PLAYER)

        // When
        val actual = studied(hidden, aGoblin(), Skill.Arcana, 15)

        // Then
        assertEquals(expected, actual)
    }
}
