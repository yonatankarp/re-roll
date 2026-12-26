package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Polymorph on a foe: the goblin's Wisdom save against DC 14, the wizard asked which Beast a failure makes it, the form
// taken with its Hit Points as Temporary Hit Points, what the goblin then is and does, and every way the form ends.

/** The goblin as [this] state has it. */
private val DndState.goblin get() = actors.getValue(GOBLIN)

class PolymorphTest {
    @Test
    fun `a goblin failing its save leaves the wizard to pick its form from the beasts of its challenge rating or lower`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin()
        val expected = CHOOSING_THE_GOBLINS_FORM

        // When
        val actual = fight.played(POLYMORPH_AT_THE_GOBLIN, 13, rules = POLYMORPH_RULES).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard concentrates on polymorph and the goblin one short of the dc fails`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin()
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), slotSpent(4),
            THE_TURNS_SLOT, Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, POLYMORPHING)),
            Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 14, 14, 13)),
        )

        // When
        val actual = fight.played(POLYMORPH_AT_THE_GOBLIN, 14, rules = POLYMORPH_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin reaching the dc keeps its own shape`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin()
        val expected = null

        // When
        val actual = fight.played(POLYMORPH_AT_THE_GOBLIN, 15, rules = POLYMORPH_RULES).asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard is asked which form before the fight is looked at`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin()
        val expected = listOf(
            Next.Ask(Decision<DndFrame, DndResume>("dnd5.5e:form:goblin", ActorId.PLAYER, "Which form?", CHOOSING_THE_GOBLINS_FORM.options, CHOOSING_THE_GOBLINS_FORM)),
            Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(ActorId.PLAYER)),
        )

        // When
        val actual = POLYMORPH_RULES.runFrame(POLYMORPH_AT_THE_GOBLIN, fight, ScriptedDice(listOf(3))).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each form is offered by its stat block`() {
        // Given
        val expected = THE_GOBLINS_FORMS.map { Option(Option.Id(it.toString()), it.toString()) }

        // When
        val actual = CHOOSING_THE_GOBLINS_FORM.options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the form picked becomes the goblin's while the wizard concentrates, with its hit points as temporary ones`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin(wizard = aPolymorphingWizard(POLYMORPHING))
        val expected = listOf(
            Occurrence.Own(DndEvent.TempHpGained(GOBLIN, 11)), Occurrence.Own(DndEvent.EffectAdded(GOBLIN, polymorphedInto(WOLF))),
        )

        // When
        val actual = POLYMORPH_RULES.runFrame(theGoblinTurnedInto(WOLF), fight, ScriptedDice(emptyList())).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a form the content holds no stat block for is refused`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin(wizard = aPolymorphingWizard(POLYMORPHING))
        val expected = "No stat block for the form test:monster/newt"

        // When
        val actual = runCatching {
            POLYMORPH_RULES.runFrame(theGoblinTurnedInto(Monster.Id(testMonster("newt"))), fight, ScriptedDice(emptyList()))
        }.exceptionOrNull()?.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a form above the goblin's challenge rating is refused, whatever the save names`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin(wizard = aPolymorphingWizard(POLYMORPHING))
        val expected = "$BEAR is no form $POLYMORPHING gives ${GOBLIN.value}"

        // When
        val actual = runCatching { POLYMORPH_RULES.runFrame(theGoblinTurnedInto(BEAR), fight, ScriptedDice(emptyList())) }.exceptionOrNull()?.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a form of a creature type the spell does not give is refused`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin(wizard = aPolymorphingWizard(POLYMORPHING))
        val expected = "$PIXIE is no form $POLYMORPHING gives ${GOBLIN.value}"

        // When
        val actual = runCatching { POLYMORPH_RULES.runFrame(theGoblinTurnedInto(PIXIE), fight, ScriptedDice(emptyList())) }.exceptionOrNull()?.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the bot gives the beast of the lowest challenge rating, then the fewest hit points`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin()
        val asked = Decision<DndFrame, DndResume>("dnd5.5e:form:goblin", ActorId.PLAYER, "Which form?", CHOOSING_THE_GOBLINS_FORM.options, CHOOSING_THE_GOBLINS_FORM)
        val expected = Option.Id(FROG.toString())

        // When
        val actual = POLYMORPH_RULES.policy(asked, fight, ScriptedDice(emptyList()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in a frog's form bites with the frog's bonus, not its scimitar's`() {
        // Given
        val fight = theFrogFight()
        val expected = 13

        // When
        val actual = POLYMORPH_RULES.runFrame(DndFrame.AttackRoll(GOBLIN, SCIMITAR, ActorId.PLAYER), fight, ScriptedDice(listOf(10, 1)))
            .events.firstNotNullOf { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.total }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in a form keeps its own maximum hit points and creature type`() {
        // Given
        val goblin = theFrogFight().goblin
        val expected = 10 to CreatureType.Humanoid

        // When
        val actual = goblin.maxHp(POLYMORPH_RULEBOOK) to goblin.creatureType(POLYMORPH_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin in a form cannot cast spells`() {
        // Given
        val goblin = theFrogFight().goblin

        // When
        val actual = goblin.barredFromSpells

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `damage past the form's temporary hit points falls on the goblin's own and ends the form`() {
        // Given
        val fight = theFrogFight()
        val expected = Triple(6, 0, emptyList<ActiveEffect>())

        // When
        val actual = fight.struckBy(FIRE_BOLT_AT_THE_FROG, 15, 4, 1).state.goblin
            .let { Triple(it.hp, it.tempHp, it.effects) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the form ends as the damage that empties its temporary hit points lands`() {
        // Given
        val fight = theFrogFight()
        val expected = Occurrence.Own(DndEvent.EffectEnded(GOBLIN, POLYMORPHING, ActorId.PLAYER))

        // When
        val actual = fight.struckBy(FIRE_BOLT_AT_THE_FROG, 15, 4, 1).events
            .dropWhile { (it as? Occurrence.Own)?.event !is DndEvent.Damaged }.drop(1).first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a form that outlasts its temporary hit points ends when its goblin dies`() {
        // Given
        val lasting = ActiveEffect(
            POLYMORPHING, ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Form(FROG, setOf(Kept.Type))), ActiveEffect.Lasts.WhileConcentrating,
        )
        val fight = theWizardFacingTheRatedGoblin(aRatedGoblin(hp = 1, effects = listOf(lasting)), aPolymorphingWizard(POLYMORPHING))
        val expected = emptyList<ActiveEffect>()

        // When
        val actual = fight.struckBy(FIRE_BOLT_AT_THE_FROG, 15, 5, 5).state.goblin.effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard losing concentration ends the form and its temporary hit points vanish`() {
        // Given
        val fight = theFrogFight()
        val expected = 0 to emptyList<ActiveEffect>()

        // When
        val actual = POLYMORPH_RULES.applyEvent(fight, DndEvent.ConcentrationEnded(ActorId.PLAYER)).goblin
            .let { it.tempHp to it.effects }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin taking a form keeps its own concentration`() {
        // Given
        val held = ActiveEffect.Source.of("spell:srd52:spell/bless")
        val fight = theWizardFacingTheRatedGoblin(aRatedGoblin(concentrating = held), aPolymorphingWizard(POLYMORPHING))
        val expected = held

        // When
        val actual = fight.played(theGoblinTurnedInto(FROG), rules = POLYMORPH_RULES).state.goblin.concentratingOn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin whose stat block prints no challenge rating is no target`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin(aGoblin())

        // When
        val actual = fight.polymorphOffered()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a goblin already holding temporary hit points is no target`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin(aRatedGoblin(tempHp = 3))

        // When
        val actual = fight.polymorphOffered()

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a goblin of a challenge rating with no temporary hit points is a target`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin()
        val expected = 1

        // When
        val actual = fight.polymorphOffered().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already in a form is no target`() {
        // Given
        val fight = theWizardFacingTheRatedGoblin(aRatedGoblin(effects = listOf(polymorphedInto(FROG))))

        // When
        val actual = fight.polymorphOffered()

        // Then
        assertEquals(emptyList(), actual)
    }
}
