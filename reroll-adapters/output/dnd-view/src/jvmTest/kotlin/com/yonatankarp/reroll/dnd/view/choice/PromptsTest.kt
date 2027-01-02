package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Commanded
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseGuidedSkill
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.withHollis
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// What the rules ask by a creature's id, asked by its name at the roadside, where Hollis Brand fights the goblins.
class PromptsTest {
    private fun asked(resume: DndResume, actor: ActorId = ActorId.PLAYER, state: DndState = THE_ROADSIDE): String? =
        THE_VIEW.prompt(Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:test", actor, "Asked by ids", listOf(ANY_OPTION), resume)), state)

    @Test
    fun `the hero's turn asks by the hero's name with the round and the hero's hit points`() {
        // Given: as the earlier game asked Hollis Brand's first turn at the roadside
        val expected = "Round 1: Hollis Brand's turn (12 HP)."

        // When
        val actual = asked(TurnOf(ActorId.PLAYER, listOf(TurnChoice.Pass)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's turn tells the hit points the hero has left`() {
        // Given
        val hurt = THE_ROADSIDE.withHollis(hp = 5)
        val expected = "Round 1: Hollis Brand's turn (5 HP)."

        // When
        val actual = asked(TurnOf(ActorId.PLAYER, listOf(TurnChoice.Pass)), state = hurt)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's turn tells the goblin's own hit points`() {
        // Given: a Goblin Warrior's 10 Hit Points, as its stat block prints them
        val expected = "Round 1: Goblin Warrior 1's turn (10 HP)."

        // When
        val actual = asked(TurnOf(ROADSIDE_GOBLIN_1, listOf(TurnChoice.Pass)), actor = ROADSIDE_GOBLIN_1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn asked with no fight going on keeps its prompt`() {
        // Given: the roadside's party and goblins out of the fight
        val noFight = DndState(THE_ROADSIDE.actors.values.toList())
        val expected: String? = null

        // When
        val actual = asked(TurnOf(ActorId.PLAYER, listOf(TurnChoice.Pass)), state = noFight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn of a creature the fight does not hold keeps its prompt`() {
        // Given: a creature that never joined the roadside's fight
        val stranger = ActorId("roadside:stranger")
        val expected: String? = null

        // When
        val actual = asked(TurnOf(stranger, listOf(TurnChoice.Pass)), actor = stranger)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn that offers only a death saving throw asks who is dying`() {
        // Given
        val dying = THE_ROADSIDE.withHollis(hp = 0)
        val expected = "Hollis Brand is dying."

        // When
        val actual = asked(TurnOf(ActorId.PLAYER, listOf(TurnChoice.DeathSave)), state = dying)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the effect a command a condition a hindrance or a guidance gives a goblin asks by the goblin's name`() {
        // Given
        val choosing = listOf(
            ChooseCommand(ActorId.PLAYER, spellId("command"), ROADSIDE_GOBLIN_1, listOf(Commanded.Command.Halt, Commanded.Command.Grovel)),
            ChooseCondition(ActorId.PLAYER, spellId("blindness-deafness"), ROADSIDE_GOBLIN_1, listOf(Condition.Blinded, Condition.Deafened)),
            ChooseHindrance(ActorId.PLAYER, ActiveEffect.Source.of("spell:srd52:spell/hex"), ROADSIDE_GOBLIN_1, Ability.entries),
            ChooseGuidedSkill(ActorId.PLAYER, spellId("guidance"), ROADSIDE_GOBLIN_1, listOf(Skill.Stealth)),
        )
        val expected = choosing.map { "Which effect on Goblin Warrior 1?" }

        // When
        val actual = choosing.map { asked(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a decision the rules ask in words of their own keeps its prompt`() {
        // Given: the orb's type, which the rules ask without naming the goblin it flies at
        val choosing = ChooseOrbType(
            ActorId.PLAYER, KnownAction.Id.Cast(spellId("chromatic-orb")), ROADSIDE_GOBLIN_1, Spell.Level.of(1), listOf(DamageType.Acid, DamageType.Fire),
        )
        val expected: String? = null

        // When
        val actual = asked(choosing)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        // The prompt is read from what is asked and of whom, never from the options offered.
        val ANY_OPTION = Option(Option.Id("pass"), "End your turn")
    }
}
