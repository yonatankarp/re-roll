package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.ROADSIDE_FIGHT
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_1
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.fighting
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What a roll and a Reaction tell of what was done: an attack's weapon, spell or bare hand, a check's skill or ability
// and what it was for, and the spell a Reaction cast or the stat block's action it was spent on. Corin Vale, the wizard pregen, at the start of the roadside
// fight, unless the test says Hollis Brand.

private val CORIN_AT_THE_ROADSIDE: DndState = aRunAs(SRD_WIZARD).fighting(ROADSIDE_FIGHT, "start-0")

private val A_HIT = AttackOutcome.Hit(critical = false)

// Where the goblin warrior's stat block prints its Shortbow, after its Scimitar, and a place past its two actions.
private const val SHORTBOWS_PLACE = 1
private const val PAST_ITS_ACTIONS = 2

/** Corin Vale's attack roll with [action] at Goblin Warrior 1, of Armor Class 15. */
private fun corinsAttack(action: KnownAction.Id, natural: Int, total: Int, outcome: AttackOutcome) = DndEvent.RollReported(
    ActorId.PLAYER, D20Face.of(natural), total, DndEvent.RollReported.Against.Attack(ROADSIDE_GOBLIN_1, 15, outcome, action),
)

/** The player's check [made] so against [dc]. */
private fun aCheck(made: DndEvent.RollReported.Against.Check.Made, natural: Int, total: Int, dc: Int) =
    DndEvent.RollReported(ActorId.PLAYER, D20Face.of(natural), total, DndEvent.RollReported.Against.Check(Dc.of(dc), made))

class RolledLinesTest {
    @Test
    fun `a weapon thrown is told as the throw`() {
        // Given
        val expected = "Corin Vale uses Throw Dagger on Goblin Warrior 1: rolled 16, total 20, hit."

        // When
        val actual = told(corinsAttack(KnownAction.Id.Thrown(srdItem("dagger")), 16, 20, A_HIT), CORIN_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's attack roll names the spell`() {
        // Given
        val expected = "Corin Vale uses Fire Bolt on Goblin Warrior 1: rolled 17, total 22, hit."

        // When
        val actual = told(corinsAttack(KnownAction.Id.Cast(FIRE_BOLT.id), 17, 22, A_HIT), CORIN_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bare hand is told as an unarmed strike`() {
        // Given
        val expected = "Corin Vale uses Unarmed Strike on Goblin Warrior 1: rolled 8, total 9, miss."

        // When
        val actual = told(corinsAttack(KnownAction.Id.UnarmedStrike, 8, 9, AttackOutcome.Miss), CORIN_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a weapon wielded is told by its name`() {
        // Given
        val shot = DndEvent.RollReported(
            ActorId.PLAYER, D20Face.of(20), 23,
            DndEvent.RollReported.Against.Attack(ROADSIDE_GOBLIN_1, 15, A_HIT, KnownAction.Id.Wielded(srdItem("shortbow"))),
        )
        val expected = "Hollis Brand uses Shortbow on Goblin Warrior 1: rolled 20, total 23, hit."

        // When
        val actual = told(shot)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hiding is told as a stealth check`() {
        // Given
        val expected = "Stealth check: rolled 12, total 15, success."

        // When
        val actual = told(aCheck(DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Stealth), 12, 15, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill of two words is told in words`() {
        // Given
        val expected = "Sleight of Hand check: rolled 10, total 13, success."

        // When
        val actual = told(aCheck(DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.SleightOfHand), 10, 13, 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check made with a tool is told by the tool's name`() {
        // Given
        val expected = "Thieves' Tools check: rolled 6, total 8, failure."

        // When
        val actual = told(aCheck(DndEvent.RollReported.Against.Check.Made.WithTool(srdItem("thieves-tools"), null), 6, 8, 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check made with a tool beside a skill is told with the skill in brackets`() {
        // Given
        val expected = "Thieves' Tools (Sleight of Hand) check: rolled 11, total 15, success."

        // When
        val made = DndEvent.RollReported.Against.Check.Made.WithTool(srdItem("thieves-tools"), Skill.SleightOfHand)
        val actual = told(aCheck(made, 11, 15, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain ability check is told by the ability's name`() {
        // Given
        val expected = "Strength check: rolled 10, total 9, failure."

        // When
        val actual = told(aCheck(DndEvent.RollReported.Against.Check.Made.OfAbility(Ability.Strength), 10, 9, 10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `escaping a grapple is told with the skill it was made with`() {
        // Given
        val expected = "Escape (Acrobatics) check: rolled 15, total 17, success."

        // When
        val actual = told(aCheck(DndEvent.RollReported.Against.Check.Made.ToEscape(Skill.Acrobatics), 15, 17, 13))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `studying a goblin that succeeds tells its armour class`() {
        // Given
        val studied = DndEvent.RollReported.Against.Check.Made.ToStudy(Skill.Arcana, ROADSIDE_GOBLIN_1)
        val expected = "Arcana (Goblin Warrior 1: AC 15) check: rolled 20, total 19, success."

        // When
        val actual = told(aCheck(studied, 20, 19, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `studying a goblin that fails tells only the skill`() {
        // Given
        val studied = DndEvent.RollReported.Against.Check.Made.ToStudy(Skill.Arcana, ROADSIDE_GOBLIN_1)
        val expected = "Arcana check: rolled 3, total 2, failure."

        // When
        val actual = told(aCheck(studied, 3, 2, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction taken to cast shield names the spell`() {
        // Given
        val expected = "Corin Vale uses Shield."

        // When
        val actual = told(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Reaction, SHIELD.id), CORIN_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction spent on a stat block's printed action names the action printed at its place`() {
        // Given
        val expected = "Goblin Warrior 1 uses Shortbow."

        // When
        val actual = told(DndEvent.BudgetSpent(ROADSIDE_GOBLIN_1, Actor.Budget.Part.Reaction, place = SHORTBOWS_PLACE), CORIN_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reaction spent at a place its stat block prints nothing at is not told`() {
        // Given
        val spent = DndEvent.BudgetSpent(ROADSIDE_GOBLIN_1, Actor.Budget.Part.Reaction, place = PAST_ITS_ACTIONS)

        // When
        val actual = told(spent, CORIN_AT_THE_ROADSIDE)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a reaction spent on an opportunity attack is not told on its own`() {
        // Given
        val spent = DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Reaction)

        // When
        val actual = told(spent, CORIN_AT_THE_ROADSIDE)

        // Then
        assertNull(actual)
    }

    @Test
    fun `a die that counts as more tells what it shows and what it counts as`() {
        // Given
        val expected = "Stealth check: rolled 4 (counts as 10), total 17, success."

        // When
        val check = aCheck(DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Stealth), natural = 4, total = 17, dc = 15)
        val actual = told(check.copy(counted = D20Face.of(10)), CORIN_AT_THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }
}
