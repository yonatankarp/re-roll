package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.CHROMATIC_ORB
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The player choosing Chromatic Orb's type as it is cast ("Choose Acid, Cold, Fire, Lightning, Poison, or Thunder for
// the type of orb you create, and then make a ranged spell attack"), the type kept wherever it leaps. The wizard on 5,5
// casts at a goblin of 20 Hit Points on 5,1; its d20 shows 15 (a hit) and its d8s 2, 2 and 5 (a leap) or 1, 2 and 3.

private val SIX = listOf(DamageType.Acid, DamageType.Cold, DamageType.Fire, DamageType.Lightning, DamageType.Poison, DamageType.Thunder)
private val ACID_IMMUNE = testMonster("acid-immune")

/** The orb cast of [type], its leaps as the policy picks them. */
private fun ofType(type: DamageType): (Decision<DndFrame, DndResume>, DndState) -> Option.Id? = { asked, state ->
    if (asked.resume is ChooseOrbType) Option.Id(type.name) else BY_POLICY(asked, state)
}

class ChromaticOrbTypeChoiceTest {
    @Test
    fun `casting the orb asks the player its type of the six, before any attack roll`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1))
        val expected = ChooseOrbType(ActorId.PLAYER, THE_ORB, GOBLIN, Spell.Level.of(1), SIX) to emptyList<Occurrence<DndEvent>>()

        // When
        val played = fight.played(castingTheOrbAt(GOBLIN), 15, 1, 2, 3)
        val actual = played.asked to played.events.filter { (it as? Occurrence.Own)?.event is DndEvent.RollReported }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the type is asked with the slot already spent on the orb`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1))

        // When
        val actual = fight.played(castingTheOrbAt(GOBLIN), 15, 1, 2, 3).events.contains(slotSpent(1))

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `cast with a level 2 slot the question carries the slot`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1), wizard = anOrbWizard(level = 3))

        // When
        val actual = (fight.played(castingTheOrbAt(GOBLIN, slot = 2), 15).asked as? ChooseOrbType)?.slot

        // Then
        assertEquals(Spell.Level.of(2), actual)
    }

    @Test
    fun `an orb of fire deals fire`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1))
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 6, type = DamageType.Fire))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 1, 2, 3, answering = ofType(DamageType.Fire))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an orb of acid at a goblin immune to acid deals it nothing, though another type would hurt`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20, statBlock = ACID_IMMUNE) to Square(5, 1))
        val expected = listOf(orbRolled(GOBLIN, 15))

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 1, 2, 3, answering = ofType(DamageType.Acid))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the orb leaps on of the type picked`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1), aGoblin(GOBLIN_2, hp = 20) to Square(7, 1))
        val expected = listOf(
            orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 9, type = DamageType.Thunder),
            orbRolled(GOBLIN_2, 14), orbDamaged(GOBLIN_2, 6, type = DamageType.Thunder),
        )

        // When
        val actual = fight.orbed(castingTheOrbAt(GOBLIN), 15, 2, 2, 5, 14, 1, 2, 3, answering = ofType(DamageType.Thunder))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss rerolled with heroic inspiration keeps the type picked`() {
        // Given
        val missed = theOrbWizardAmong(aGoblin(hp = 20) to Square(5, 1), wizard = anOrbWizard(inspired = true))
            .played(castingTheOrbAt(GOBLIN), 3, answering = ofType(DamageType.Cold))
        val reroll = checkNotNull(missed.asked as? MissedAttack).answered(MissedAttack.REROLL.id)
        val expected = listOf(orbRolled(GOBLIN, 15), orbDamaged(GOBLIN, 6, type = DamageType.Cold))

        // When
        val actual = missed.state.orbed(reroll, 15, 1, 2, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack that halves on a miss deals the half of the type picked`() {
        // Given: a made-up 2d8 orb of Acid or Cold, half on a miss, cast of Acid at a goblin immune to Acid
        val halving = Spell(
            testSpellId("halving-orb"), Spell.Level.of(1), 90,
            Spell.Resolution.Attack(
                DiceExpression.of("2d8"), DamageType.Acid, null, halvesOnAMiss = true, types = listOf(DamageType.Acid, DamageType.Cold),
            ),
        )
        val wizard = thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(halving)).built())
        val fight = theOrbWizardAmong(aGoblin(hp = 20, statBlock = ACID_IMMUNE) to Square(5, 1), wizard = wizard)
        val casting = casting(TurnChoice.Use(KnownAction.Id.Cast(halving.id), GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)))

        // When
        val actual = fight.played(casting, 3, 3, 6, answering = ofType(DamageType.Acid)).events
            .filter { (it as? Occurrence.Own)?.event is DndEvent.Damaged }

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a type not offered is refused`() {
        // Given
        val asking = ChooseOrbType(ActorId.PLAYER, THE_ORB, GOBLIN, Spell.Level.of(1), SIX)

        // When, then
        assertFailsWith<Refusal> { asking.answered(Option.Id("Radiant")) }
    }

    @Test
    fun `the policy casts the orb of the type its target takes the most from`() {
        // Given
        val fight = theOrbWizardAmong(aGoblin(hp = 20, statBlock = ACID_IMMUNE) to Square(5, 1))
        val asking = ChooseOrbType(ActorId.PLAYER, THE_ORB, GOBLIN, Spell.Level.of(1), SIX)
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:orbType:player", ActorId.PLAYER, "Which type of orb?", asking.options, asking)

        // When
        val actual = ARENA_RULES.policy(asked, fight, noDice())

        // Then
        assertEquals(Option.Id("Cold"), actual)
    }

    @Test
    fun `a companion's orb asks nothing and leaps on of the type it first dealt`() {
        // Given: the companion casts at an undefended goblin, so of Acid, and leaps to one immune to Acid
        val companion = fighter(ALLY).copy(build = wizardPregen(1, levelled = listOf(CHROMATIC_ORB)).built())
        val fight = anArena(
            companion to Square(5, 5), aGoblin(hp = 20) to Square(5, 1), aGoblin(GOBLIN_2, hp = 20, statBlock = ACID_IMMUNE) to Square(7, 1),
            anOrbWizard() to Square(9, 9),
        )
        val casting = DndFrame.TakeAction(ALLY, TurnChoice.Use(THE_ORB, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)))
        val expected = null to listOf(orbDamaged(GOBLIN, 9))

        // When
        val played = fight.played(casting, 15, 2, 2, 5, 14, 1, 2, 3)
        val actual = played.asked to played.events.filter { (it as? Occurrence.Own)?.event is DndEvent.Damaged }

        // Then
        assertEquals(expected, actual)
    }
}
