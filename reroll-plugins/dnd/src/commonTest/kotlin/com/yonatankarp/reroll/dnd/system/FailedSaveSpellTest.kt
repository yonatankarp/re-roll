package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.SaveEdge
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a failed save against a spell leaves besides damage, as SRD 5.2.1 prints Vitriolic Sphere's later acid, Harm's
// lowered maximum and Sunburst's blindness, whom the save goes worse for, as Shatter's, and a charm never saved against
// again, as Charm Person's. Each spell here is made up at level 1 so the wizard pregen at level 1 knows it, its save
// against DC 13 and its damage 1d6. The wizard on 5,5; a foe of 30 Hit Points, adding nothing to its saves, on 5,1.

private val ACID_LATER = OnFail.Damages.Rider.DamageAtItsTurnEnd(DiceExpression.of("5d4"), DamageType.Acid)

/** A level 1 spell called [name] dealing 1d6 [type], half on a success, its failure leaving [rider], on one foe or in an [area]. */
private fun aHurting(
    name: String,
    type: DamageType,
    rider: OnFail.Damages.Rider? = null,
    edges: List<SaveEdge> = emptyList(),
    area: Spell.Resolution.Save.Area? = null,
) = aSpellSavedAgainst(
    name,
    Spell.Resolution.Save(
        Ability.Constitution,
        OnFail.Damages(DiceExpression.of("1d6"), type, upgrade = null, rider = rider, halved = true),
        area = area,
        edges = edges,
    ),
)

private fun aSpellSavedAgainst(name: String, save: Spell.Resolution.Save) = Spell(spellId(name), Spell.Level.of(1), 90, save)

private val A_CHARM_LEFT = OnFail.Afflicts(listOf(Condition.Charmed), endsOnCasterSideDamage = true, minutes = 60, savesAgain = false)

/** Charmed for an hour, ended by damage and never saved against again, the save made with Advantage. */
private val A_CHARM = aSpellSavedAgainst(
    "made-up-charm",
    Spell.Resolution.Save(Ability.Wisdom, A_CHARM_LEFT, advantage = true),
)

private fun theWizardFacing(spell: Spell, foe: ContentId = A_SHRUB, hp: Int = 30): DndState = anArena(
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(spell)).built()) to Square(5, 5),
    theRuin(foe).copy(hp = hp) to Square(5, 1),
)

/** What the wizard's [spell] cast at the foe leads to on dice showing [faces], once it is paid for. */
private fun DndState.cast(spell: Spell, vararg faces: Int): List<DndEvent> =
    played(castingAt(spell.id, THE_RUIN), *faces).events.owned().drop(SLEEP_PAID.size)

private fun leftBy(spell: Spell, what: ActiveEffect.What, lasts: ActiveEffect.Lasts = ActiveEffect.Lasts.UntilEnded) =
    ActiveEffect(ActiveEffect.Source.ofSpell(spell.id), ActorId.PLAYER, what, lasts)

private fun saving(ability: Ability, natural: Int, setAside: Int? = null) = aSave(THE_RUIN, ability, 13, natural, natural, setAside)

private fun hurt(amount: Int, type: DamageType) = DndEvent.Damaged(THE_RUIN, amount, critical = false, massive = false, type = type)

class FailedSaveSpellTest {
    @Test
    fun `a failure leaves its later damage until the end of the targets next turn`() {
        // Given
        val sphere = aHurting("made-up-sphere", DamageType.Acid, ACID_LATER)
        val later = leftBy(sphere, ActiveEffect.What.Changes(Modifier.DamageAtTurnEnd(DiceExpression.of("5d4"), DamageType.Acid)))
            .copy(runsOut = ActiveEffect.RunsOut(THE_RUIN, 1, atItsTurnEnd = true))
        val expected = listOf(saving(Ability.Constitution, 5), hurt(4, DamageType.Acid), DndEvent.EffectAdded(THE_RUIN, later))

        // When
        val actual = theWizardFacing(sphere).cast(sphere, 4, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a caster that fails its own spell takes the later damage as its next turn ends, not as this one does`() {
        // Given: a 5-foot Sphere on the caster itself; later the 5d4 show 1 each
        val sphere = aHurting("made-up-sphere", DamageType.Acid, ACID_LATER, area = Spell.Resolution.Save.Sphere(5, chosen = false))
        val fight = theWizardFacing(sphere)
        val caught = fight.after(fight.played(DndFrame.CastInArea(ActorId.PLAYER, sphere.id, null, Square(5, 5)), 1, 5).events)
        val expected = listOf(emptyList(), listOf(5))

        // When
        val thisTurn = caught.endingTheTurn(1, 1, 1, 1, 1)
        val nextTurn = caught.afterAll(thisTurn).atTurnOf(ActorId.PLAYER, round = 2).endingTheTurn(1, 1, 1, 1, 1)
        val actual = listOf(thisTurn, nextTurn).map { events -> events.filterIsInstance<DndEvent.Damaged>().map { it.amount } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure lowers the maximum by the damage taken until a long rest`() {
        // Given
        val harm = aHurting("made-up-harm", DamageType.Necrotic, OnFail.Damages.Rider.LowersItsMaxHp)
        val lowered = leftBy(harm, ActiveEffect.What.Changes(Modifier.MaxHpBonus(-4))).copy(lingers = ActiveEffect.Lingers.UntilALongRest)
        val expected = listOf(saving(Ability.Constitution, 5), hurt(4, DamageType.Necrotic), DndEvent.EffectAdded(THE_RUIN, lowered))

        // When
        val actual = theWizardFacing(harm).cast(harm, 4, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure blinds for a minute, saved against again at the end of each of its turns`() {
        // Given
        val burst = aHurting("made-up-burst", DamageType.Radiant, OnFail.Damages.Rider.Gives(Condition.Blinded, minutes = 1))
        val blinded = leftBy(burst, ActiveEffect.What.Has(Condition.Blinded)).copy(
            runsOut = ActiveEffect.RunsOut(ActorId.PLAYER, 11), repeats = ActiveEffect.RepeatedSave(Ability.Constitution, Dc.of(13)),
        )
        val expected = listOf(saving(Ability.Constitution, 5), hurt(4, DamageType.Radiant), DndEvent.EffectAdded(THE_RUIN, blinded))

        // When
        val actual = theWizardFacing(burst).cast(burst, 4, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a failure leaves a creature immune to the condition the damage alone`() {
        // Given
        val lure = aHurting("made-up-lure", DamageType.Psychic, OnFail.Damages.Rider.Gives(Condition.Charmed, minutes = 1))
        val expected = listOf(saving(Ability.Constitution, 5), hurt(4, DamageType.Psychic))

        // When
        val actual = theWizardFacing(lure, THE_UNCHARMED).cast(lure, 4, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a success leaves nothing but half the damage, whatever a failure leaves`() {
        // Given
        val riders = listOf(ACID_LATER, OnFail.Damages.Rider.LowersItsMaxHp, OnFail.Damages.Rider.Gives(Condition.Blinded, minutes = 1))
        val expected = List(riders.size) { listOf(saving(Ability.Constitution, 13), hurt(2, DamageType.Acid)) }

        // When
        val actual = riders.map { rider -> aHurting("made-up-sphere", DamageType.Acid, rider).let { theWizardFacing(it).cast(it, 4, 13) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a construct saves against a shattering spell on the lower of two d20s, a plant on one`() {
        // Given
        val shatter = aHurting(
            "made-up-shatter", DamageType.Thunder, edges = listOf(SaveEdge(setOf(CreatureType.Construct), SaveEdge.Roll.Disadvantage)),
        )
        val expected = listOf(saving(Ability.Constitution, 6, setAside = 17), saving(Ability.Constitution, 17))

        // When
        val actual = listOf(A_LARGE_CONSTRUCT, A_SHRUB).map { theWizardFacing(shatter, it).cast(shatter, 4, 17, 6).first() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charm saved against with advantage lasts its hour with no save made again, ended by damage`() {
        // Given
        val charmed = leftBy(A_CHARM, ActiveEffect.What.Has(Condition.Charmed))
            .copy(runsOut = ActiveEffect.RunsOut(ActorId.PLAYER, 601), endsOnCasterSideDamage = true)
        val expected = listOf(saving(Ability.Wisdom, 9, setAside = 5), DndEvent.EffectAdded(THE_RUIN, charmed))

        // When
        val actual = theWizardFacing(A_CHARM).cast(A_CHARM, 9, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature the damage kills has no maximum lowered`() {
        // Given
        val harm = aHurting("made-up-harm", DamageType.Necrotic, OnFail.Damages.Rider.LowersItsMaxHp)
        val expected = listOf(saving(Ability.Constitution, 5), hurt(4, DamageType.Necrotic), DndEvent.CombatEnded)

        // When
        val actual = theWizardFacing(harm, hp = 4).cast(harm, 4, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legend that fails succeeds instead where its maximum would fall, and not for the damage alone`() {
        // Given
        val spells = listOf(OnFail.Damages.Rider.LowersItsMaxHp, null).map { aHurting("made-up-harm", DamageType.Necrotic, it) }
        val failed = saving(Ability.Constitution, 5)
        val expected = listOf(
            listOf(failed, aResistanceSpent(THE_RUIN), hurt(2, DamageType.Necrotic)),
            listOf(failed, hurt(4, DamageType.Necrotic)),
        )

        // When
        val actual = spells.map { theWizardFacing(it, LEGENDARY_GOBLIN, hp = 10).cast(it, 4, 5) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charm saved against with advantage is a long shot, where a save on one d20 is even odds`() {
        // Given: DC 13 is reached by 8 faces in 20, missed once 12 in 20, twice 144 in 400
        val plain = aSpellSavedAgainst("made-up-plain-charm", Spell.Resolution.Save(Ability.Wisdom, A_CHARM_LEFT))
        val expected = listOf(Odds.LongShot, Odds.EvenOdds)

        // When
        val actual = listOf(A_CHARM, plain).map { spell ->
            val fight = theWizardFacing(spell)
            fight.oddsOf(fight.player, TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(THE_RUIN, TurnChoice.Use.Looks.HitPoints(30))), ARENA_RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tactics weigh a charm saved against with advantage below one saved against on one d20`() {
        // Given
        val plain = aSpellSavedAgainst("made-up-plain-charm", Spell.Resolution.Save(Ability.Wisdom, A_CHARM_LEFT))
        val expected = listOf(A_CHARM, plain)

        // When
        val actual = listOf(plain, A_CHARM).sortedBy { spell ->
            val fight = theWizardFacing(spell)
            val cast = TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(THE_RUIN, TurnChoice.Use.Looks.HitPoints(30)))
            checkNotNull(Judge(fight, fight.player, ARENA_RULEBOOK).worth(fight.player, cast))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a type of creature a spell's save goes worse for is likely to fail it, rolled twice or not at all`() {
        // Given: DC 13 is missed by 12 faces in 20, even odds on one d20; on the lower of two, 336 in 400
        val spells = SaveEdge.Roll.entries.map { aHurting("made-up-blight", DamageType.Necrotic, edges = listOf(SaveEdge(setOf(CreatureType.Plant), it))) }
        val expected = listOf(Odds.Likely, Odds.Likely)

        // When
        val actual = spells.map { spell ->
            val fight = theWizardFacing(spell)
            fight.oddsOf(fight.player, TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(THE_RUIN, TurnChoice.Use.Looks.HitPoints(30))), ARENA_RULEBOOK)
        }

        // Then
        assertEquals(expected, actual)
    }
}
