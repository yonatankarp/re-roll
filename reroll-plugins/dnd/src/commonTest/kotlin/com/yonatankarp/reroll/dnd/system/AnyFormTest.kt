package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.wizardFirstLevelKnowing
import com.yonatankarp.reroll.dnd.character.wizardIncrease
import com.yonatankarp.reroll.dnd.character.wizardScores
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell of any form, as True Polymorph's creature into creature: a level 4 spell here, so the level 7 wizard of
// PolymorphFixture knows it, whose foe failing a Wisdom save takes the form of a stat block of any creature type at a
// Challenge Rating no higher than its own, keeping nothing of its own but its Hit Points, with the form's Hit Points as
// Temporary Hit Points, which vanish as the form ends; the form lasts while the wizard concentrates, once none are
// left as well. And, against a Polymorph into a Beast, a stat block of which something is left out is never a form.

private val ANY_FORM = Spell(
    spellId("any-form"), Spell.Level.of(4), 60,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Polymorphs(emptySet(), emptySet(), untilNoTempHp = false)),
    seen = true,
    concentration = 60,
)

private val ANY_FORMING = ActiveEffect.Source.ofSpell(ANY_FORM.id)

private val anyFormingBuild = buildOf(
    wizardScores, SAGE, wizardIncrease,
    listOf(
        wizardFirstLevelKnowing(),
        level(WIZARD, expertise(Arcana)),
        level(WIZARD, spells(ACID_ARROW)),
        level(WIZARD, increase(Strength to 2)),
        level(WIZARD),
        level(WIZARD),
        level(WIZARD, spells(ANY_FORM)),
    ),
).built()

private fun theAnyFormingWizard(concentrating: ActiveEffect.Source? = null): Actor =
    thePlayer(SRD_WIZARD).copy(build = anyFormingBuild, concentratingOn = concentrating)

/** The goblin in [form] from the wizard's spell of any form. */
private fun anyFormed(form: Monster.Id) = ActiveEffect(
    ANY_FORMING, ActorId.PLAYER,
    ActiveEffect.What.Changes(Modifier.Form(form, emptySet(), untilNoTempHp = false, tempHpVanish = true)),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(ActorId.PLAYER, 601),
)

/** The goblin with [hp] of its own as [form], with the form's 1 Hit Point as Temporary Hit Points, the wizard concentrating. */
private fun theGoblinAnyFormed(form: Monster.Id = FROG, hp: Int = 10): DndState = theWizardFacingTheRatedGoblin(
    aRatedGoblin(hp, tempHp = 1, effects = listOf(anyFormed(form))), theAnyFormingWizard(ANY_FORMING),
)

private val DndState.goblin get() = actors.getValue(GOBLIN)

class AnyFormTest {
    @Test
    fun `a goblin failing its save against a spell of any form is offered every creature type at its rating or lower`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin(wizard = theAnyFormingWizard())
        val expected = ChooseForm(ActorId.PLAYER, ANY_FORMING, GOBLIN, listOf(FROG, PIXIE, TOAD, RAT, Monster.Id(RATED_GOBLIN), WOLF))

        // When
        val actual = fight.played(castingAt(ANY_FORM.id, GOBLIN), 13, rules = POLYMORPH_RULES).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a beast of which something is left out is never offered as a form`() {
        // Given
        val intoABeast = Spell.Resolution.Save.OnFail.Polymorphs(setOf(CreatureType.Beast), setOf(Kept.Type))
        val expected = false

        // When
        val actual = HALF_READ_BEETLE in POLYMORPH_RULEBOOK.formsFor(aRatedGoblin(), intoABeast)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the form taken keeps nothing of the goblin's own and lasts on past its temporary hit points`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin(wizard = theAnyFormingWizard(ANY_FORMING))
        val expected = listOf(Occurrence.Own(DndEvent.TempHpGained(GOBLIN, 2)), Occurrence.Own(DndEvent.EffectAdded(GOBLIN, anyFormed(RAT))))

        // When
        val actual = POLYMORPH_RULES.runFrame(DndFrame.TakeForm(ActorId.PLAYER, ANY_FORMING, GOBLIN, RAT), fight, ScriptedDice(emptyList())).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage past the temporary hit points of such a form falls on the goblin's own and leaves it in the form`() {
        // Given
        val fight = theGoblinAnyFormed()
        val expected = Triple(6, 0, listOf(anyFormed(FROG)))

        // When
        val actual = fight.struckBy(FIRE_BOLT_AT_THE_FROG, 15, 4, 1).state.goblin.let { Triple(it.hp, it.tempHp, it.effects) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in the pixie's form is a fey`() {
        // Given
        val goblin = theGoblinAnyFormed(PIXIE).goblin
        val expected = CreatureType.Fey

        // When
        val actual = goblin.creatureType(POLYMORPH_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
