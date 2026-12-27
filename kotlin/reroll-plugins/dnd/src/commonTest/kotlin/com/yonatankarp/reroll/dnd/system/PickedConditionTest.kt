package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A condition picked, as Blindness/Deafness's (SRD 5.2.1: a creature failing a Constitution save is Blinded or
// Deafened, the caster's choice, for 1 minute with no Concentration, saving again at the end of each of its turns),
// made up at level 1 so the wizard pregen at level 1 knows it: DC 13, a goblin warrior adding +0. The wizard on 5,5, a
// goblin on 5,1 and another on 9,1.

private val BLINDING = Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Blinded), minutes = 1)

private val DEAFENING = Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Deafened), minutes = 1)

private val A_BLINDING = Spell(
    spellId("made-up-blinding"), Spell.Level.of(1), 120,
    Spell.Resolution.Save(Ability.Constitution, Spell.Resolution.Save.OnFail.Picked(listOf(BLINDING, DEAFENING)), moreTargets = 1),
    seen = true,
)

/** The same spell blinding alone, held as the picked one is. */
private val A_BLINDING_ALONE = Spell(
    spellId("made-up-blinding"), Spell.Level.of(1), 120,
    Spell.Resolution.Save(Ability.Constitution, BLINDING, moreTargets = 1),
    seen = true,
)

private val BLINDED_BY_IT: ActiveEffect.Source = ActiveEffect.Source.of("spell:srd52:spell/made-up-blinding")

private val PICKING = ChooseCondition(ActorId.PLAYER, A_BLINDING.id, GOBLIN, listOf(Condition.Blinded, Condition.Deafened))

/** What the spell leaves on a goblin given [condition] in the first round: a minute, to the wizard's turn ten rounds on. */
private fun given(condition: Condition) = ActiveEffect(
    BLINDED_BY_IT, ActorId.PLAYER, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.UntilEnded,
    ActiveEffect.RunsOut(ActorId.PLAYER, 11), repeats = ActiveEffect.RepeatedSave(Ability.Constitution, Dc.of(13)),
)

private fun aWizardKnowing(spell: Spell, level: Int): Actor = thePlayer(SRD_WIZARD).copy(build = wizardPregen(level, levelled = listOf(spell)).built())

/** The wizard at [level] knowing [spell] before the goblins, the [goblin] first, on [whose] turn. */
private fun theWizardFacing(goblin: Actor = aGoblin(), whose: ActorId = ActorId.PLAYER, spell: Spell = A_BLINDING, level: Int = 1): DndState =
    anArena(aWizardKnowing(spell, level) to Square(5, 5), goblin to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1)).atTurnOf(whose)

private fun theGoblinSaving(natural: Int, total: Int = natural, goblin: ActorId = GOBLIN): Occurrence<DndEvent> =
    Occurrence.Own(aSave(goblin, Ability.Constitution, 13, natural, total))

private fun givenTo(condition: Condition) = DndFrame.GiveCondition(ActorId.PLAYER, A_BLINDING.id, GOBLIN, condition)

/** The book of a run whose made-up item holds the picked spell, so the spell is found from the item for one who doesn't know it. */
private val ITEM_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + CONDITION_IMMUNE_GOBLINS,
            SrdItems.catalogue + mapOf(
                requireNotNull(ContentId.parse("test:item/made-up-blinding-wand")) to Item("Made-up Blinding Wand", null, null, spell = A_BLINDING),
            ),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

private val ITEM_RULES = DndSystem(ITEM_RULEBOOK)

/** The wizard pregen at level 1, who doesn't know the picked spell, before the goblins ([goblin] first) on its turn. */
private fun theWizardNotKnowingIt(goblin: Actor = aGoblin()): DndState =
    anArena(thePlayer(SRD_WIZARD) to Square(5, 5), goblin to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1)).atTurnOf(ActorId.PLAYER)

private val CASTING = TurnChoice.Cast(A_BLINDING.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(0)))

class PickedConditionTest {
    @Test
    fun `a goblin failing its save leaves the wizard to pick its condition, with no concentration begun`() {
        // Given
        val expected = SLEEP_PAID + theGoblinSaving(12) to PICKING

        // When
        val actual = theWizardFacing().played(castingAt(A_BLINDING.id, GOBLIN), 12).let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin reaching the dc exactly saves and leaves nothing to pick`() {
        // Given
        val expected = SLEEP_PAID + theGoblinSaving(13) to null

        // When
        val actual = theWizardFacing().played(castingAt(A_BLINDING.id, GOBLIN), 13).let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a slot a level higher, each of its two foes failing is asked its own condition`() {
        // Given
        val both = DndFrame.CastAt(ActorId.PLAYER, A_BLINDING.id, Spell.Level.of(2), listOf(GOBLIN, GOBLIN_2))
        val expected = listOf(GOBLIN, GOBLIN_2)

        // When
        val actual = ARENA_RULES.runFrame(both, theWizardFacing(level = 3), ScriptedDice(listOf(2, 2))).next
            .mapNotNull { ((it as? Next.Ask)?.decision?.resume as? ChooseCondition)?.target }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the condition answered is given to the goblin`() {
        // Given
        val expected = givenTo(Condition.Deafened)

        // When
        val actual = PICKING.answered(Option.Id("Deafened"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin given blinded is blinded for a minute whatever the wizard concentrates on, saving again at its turns' end`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, given(Condition.Blinded))))

        // When
        val actual = theWizardFacing().played(givenTo(Condition.Blinded)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to blinded given it is left as it was`() {
        // Given
        val fight = theWizardFacing(aGoblin(statBlock = immuneTo(Condition.Blinded)))

        // When
        val actual = fight.played(givenTo(Condition.Blinded), rules = PARTY_RULES).events

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a legendary goblin immune to blinded still spends its resistance, as deafened can be picked`() {
        // Given
        val expected = SLEEP_PAID + theGoblinSaving(12) + aResistanceUsed() to null

        // When
        val actual = theWizardFacing(aLegendaryGoblin(statBlock = legendaryImmuneTo(Condition.Blinded))).played(castingAt(A_BLINDING.id, GOBLIN), 12)
            .let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin saving at the end of its turn is no longer blinded`() {
        // Given
        val fight = theWizardFacing(aGoblin(effects = listOf(given(Condition.Blinded))), whose = GOBLIN)
        val expected = listOf(
            theGoblinSaving(15), Occurrence.Own(DndEvent.EffectEnded(GOBLIN, BLINDED_BY_IT, ActorId.PLAYER)), Occurrence.Own(DndEvent.TurnAdvanced),
        )

        // When
        val actual = fight.played(DndFrame.EndTurn, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's concentration ending leaves the goblin blinded`() {
        // Given
        val fight = theWizardFacing(aGoblin(effects = listOf(given(Condition.Blinded))))

        // When
        val actual = fight.afterOwn(listOf(Occurrence.Own(DndEvent.ConcentrationEnded(ActorId.PLAYER)))).actors.getValue(GOBLIN).has(Condition.Blinded)

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `the policy blinds a goblin rather than deafening it`() {
        // Given
        val expected = Option.Id("Blinded")

        // When
        val actual = theWizardFacing().conditionPolicy(PICKING, PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy deafens a goblin immune to blinded`() {
        // Given
        val fight = theWizardFacing(aGoblin(statBlock = immuneTo(Condition.Blinded)))
        val expected = Option.Id("Deafened")

        // When
        val actual = fight.conditionPolicy(PICKING, PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the judge weighs the spell at the condition worth most, as the spell blinding alone`() {
        // Given
        val expected = checkNotNull(theWizardFacing(spell = A_BLINDING_ALONE).worthOfTheTurns(CASTING))

        // When
        val actual = checkNotNull(theWizardFacing().worthOfTheTurns(CASTING))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard not knowing the spell, which an item of the content holds, gives the goblin the condition picked`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, given(Condition.Blinded))))

        // When
        val actual = theWizardNotKnowingIt().played(givenTo(Condition.Blinded), rules = ITEM_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition given from a spell the wizard neither knows nor holds is refused`() {
        // When
        val actual = assertFailsWith<Refusal> { theWizardNotKnowingIt().played(givenTo(Condition.Blinded)) }

        // Then
        assertEquals("player casts no spell srd52:spell/made-up-blinding", actual.message)
    }

    @Test
    fun `the policy's pick for a spell the wizard neither knows nor holds is refused`() {
        // When
        val actual = assertFailsWith<Refusal> { theWizardNotKnowingIt().conditionPolicy(PICKING, PARTY_RULEBOOK) }

        // Then
        assertEquals("player casts no spell srd52:spell/made-up-blinding", actual.message)
    }

    @Test
    fun `the policy deafens a goblin immune to blinded for a spell an item holds, the wizard not knowing it`() {
        // Given
        val expected = Option.Id("Deafened")

        // When
        val actual = theWizardNotKnowingIt(aGoblin(statBlock = immuneTo(Condition.Blinded))).conditionPolicy(PICKING, ITEM_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the spell doesn't give is refused`() {
        // When
        val actual = assertFailsWith<Refusal> { theWizardFacing().played(givenTo(Condition.Prone)) }

        // Then
        assertEquals("srd52:spell/made-up-blinding gives no Prone", actual.message)
    }

    @Test
    fun `a condition given from a spell whose failed save gives no condition picked is refused`() {
        // When
        val actual = assertFailsWith<Refusal> { theWizardFacing(spell = A_BLINDING_ALONE).played(givenTo(Condition.Blinded)) }

        // Then
        assertEquals("srd52:spell/made-up-blinding gives no condition picked", actual.message)
    }

    @Test
    fun `a condition given from a spell saved against by no one is refused`() {
        // Given
        val frame = DndFrame.GiveCondition(ActorId.PLAYER, MAGIC_MISSILE.id, GOBLIN, Condition.Blinded)

        // When
        val actual = assertFailsWith<Refusal> { theWizardFacing(spell = MAGIC_MISSILE).played(frame) }

        // Then
        assertEquals("${MAGIC_MISSILE.id} is saved against by no one", actual.message)
    }
}
