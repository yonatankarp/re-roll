package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Magic Resistance gives Advantage on saves against spells: two d20s, the higher counting. A goblin warrior made up with
// it (Constitution +0, Wisdom -1) beside the level 1 wizard (spell save DC 13) or facing the cleric and the wizard's
// spells, against a plain goblin warrior, on the faces given.

private val PLAYER = ActorId.PLAYER

/** The wizard on 5,5 and [goblin] beside it on 5,4. */
private fun besideTheWizard(goblin: Actor): DndState = anArena(aWizard(1) to Square(5, 5), goblin to Square(5, 4))

private fun dice(vararg faces: Int) = ScriptedDice(faces.toList())

/** [goblin]'s save of [ability] against DC 13, the d20 that counted showing [natural] for a [total]. */
private fun save(ability: Ability, natural: Int, total: Int, goblin: ActorId = GOBLIN, setAside: Int? = null) =
    aSave(goblin, ability, 13, natural, total, setAside)

/** [goblin]'s Constitution save against the wizard's 8 Fire damage, halved on a success, from [spell] or from none. */
private fun DndState.burned(goblin: ActorId = GOBLIN, spell: String? = "fire-bolt", vararg faces: Int): List<Occurrence<DndEvent>> =
    savedAgainst(
        actors.getValue(PLAYER), Ability.Constitution, mapOf(DamageType.Fire to 8), SavedDamage.Half, goblin, ARENA_RULEBOOK,
        dice(*faces), spell?.let(::spellId),
    ).events

private fun burnt(amount: Int) = DndEvent.Damaged(GOBLIN, amount, false, false, DamageType.Fire)

/** What holds a creature until it makes a Wisdom save against DC 13 at its turn's end, from [source]. */
private fun aHold(source: ActiveEffect.Source) = ActiveEffect(
    source, PLAYER, ActiveEffect.What.Has(Condition.Charmed), ActiveEffect.Lasts.UntilEnded,
    repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13), null),
)

private val HELD_BY_A_SPELL = ActiveEffect.Source.ofSpell(spellId("hold-person"))

private val HELD_BY_NO_SPELL = ActiveEffect.Source.of("test:hold")

/** What Restrains a creature, from no spell. */
private val NETTED = ActiveEffect(
    ActiveEffect.Source.of("test:net"), PLAYER, ActiveEffect.What.Has(Condition.Restrained), ActiveEffect.Lasts.UntilEnded,
)

/** [saving]'s save of [ability] against a spell's DC 13 beside the wizard, and the faces [faces] leaves unrolled. */
private fun saveAgainstASpell(saving: Actor, ability: Ability, vararg faces: Int, id: ActorId = GOBLIN): Pair<SavingThrow, List<Int>> {
    val state = besideTheWizard(saving)
    val dice = dice(*faces)
    return state.actors.getValue(id).rollSave(ability, Dc.of(13), state, ARENA_RULEBOOK, dice, againstSpell = true) to dice.left
}

class MagicResistanceTest {
    @Test
    fun `a magic resistant goblin saves against a damaging spell with advantage, the higher d20 counting`() {
        // Given
        val expected = listOf(save(Ability.Constitution, 15, 15, setAside = 5), burnt(4)).map { Occurrence.Own(it) }

        // When
        val actual = besideTheWizard(aMagicResistantGoblin()).burned(faces = intArrayOf(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves against damage from no spell without advantage`() {
        // Given
        val expected = listOf(save(Ability.Constitution, 5, 5), burnt(8)).map { Occurrence.Own(it) }

        // When
        val actual = besideTheWizard(aMagicResistantGoblin()).burned(spell = null, faces = intArrayOf(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin without magic resistance saves against a damaging spell without advantage`() {
        // Given
        val expected = listOf(save(Ability.Constitution, 5, 5), burnt(8)).map { Occurrence.Own(it) }

        // When
        val actual = besideTheWizard(aGoblin()).burned(faces = intArrayOf(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves against sleep with advantage while the plain goblin beside it does not`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(goblin = aMagicResistantGoblin())
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + Occurrence.Own(save(Ability.Wisdom, 15, 14, setAside = 3)) +
            aGoblinSavingAgainstSleep(GOBLIN_2, 3, 2) + fallingAsleep(GOBLIN_2)

        // When
        val actual = fight.played(sleepAimedAt(Square(5, 1)), 3, 15, 3, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves against command with advantage, leaving the cleric nothing to pick`() {
        // Given
        val fight = theClericFacingAGoblin(goblin = aMagicResistantGoblin())
        val expected = COMMAND_PAID + Occurrence.Own(save(Ability.Wisdom, 15, 14, setAside = 3)) to null

        // When
        val actual = fight.played(COMMAND_AT_THE_GOBLIN, 3, 15).let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves again at its turn's end against a spell with advantage, which ends what holds it`() {
        // Given
        val goblin = aMagicResistantGoblin().copy(effects = listOf(aHold(HELD_BY_A_SPELL)))
        val expected = listOf(save(Ability.Wisdom, 15, 14, setAside = 5), DndEvent.EffectEnded(GOBLIN, HELD_BY_A_SPELL, PLAYER))

        // When
        val actual = besideTheWizard(goblin).savedAgain(goblin, ARENA_RULEBOOK, dice(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin saves again at its turn's end against no spell without advantage`() {
        // Given
        val goblin = aMagicResistantGoblin().copy(effects = listOf(aHold(HELD_BY_NO_SPELL)))
        val expected = listOf(save(Ability.Wisdom, 5, 4))

        // When
        val actual = besideTheWizard(goblin).savedAgain(goblin, ARENA_RULEBOOK, dice(5, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained magic resistant goblin's dexterity save against a spell is a straight roll, disadvantage cancelling advantage`() {
        // Given
        val expected = aSave(GOBLIN, Ability.Dexterity, 13, 5, 7) to listOf(15)

        // When
        val actual = saveAgainstASpell(aMagicResistantGoblin().copy(effects = listOf(NETTED)), Ability.Dexterity, 5, 15)
            .let { (thrown, left) -> thrown.rolled to left }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin failing with both d20s spends legendary resistance, the higher d20 reported`() {
        // Given
        val expected = Triple(true, aSave(GOBLIN, Ability.Constitution, 13, 4, 4, setAside = 3), aResistanceSpent())

        // When
        val goblin = aLegendaryGoblin(statBlock = MAGIC_RESISTANT_LEGENDARY_GOBLIN)
        val actual = saveAgainstASpell(goblin, Ability.Constitution, 3, 4).first.let { Triple(it.saved, it.rolled, it.spent) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a character saves against a spell without advantage beside a magic resistant goblin`() {
        // Given
        val expected = listOf(15)

        // When
        val actual = saveAgainstASpell(aMagicResistantGoblin(), Ability.Constitution, 5, 15, id = PLAYER).second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only an effect a spell left is of a spell, not a tactic's, an item's or a feature's named for one`() {
        // Given
        val expected = listOf(true, false, false, false)

        // When
        val actual = listOf(
            HELD_BY_A_SPELL, ActiveEffect.Source.ofTactic("help"), ActiveEffect.Source.of("item:spell-scroll"),
            ActiveEffect.Source.of("feature:spellbreaker"),
        ).map { it.ofASpell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic resistant goblin concentrating on a spell saves to keep it without advantage, the first d20 alone counting`() {
        // Given
        val goblin = aMagicResistantGoblin().copy(concentratingOn = BLESSING)
        val expected = listOf(save(Ability.Constitution, 5, 5), DndEvent.ConcentrationEnded(GOBLIN)).map { Occurrence.Own(it) }

        // When
        val actual = besideTheWizard(goblin).concentrationSaved(DndFrame.ConcentrationSave(GOBLIN, Dc.of(13)), ARENA_RULEBOOK, dice(5, 15)).events

        // Then
        assertEquals(expected, actual)
    }
}
