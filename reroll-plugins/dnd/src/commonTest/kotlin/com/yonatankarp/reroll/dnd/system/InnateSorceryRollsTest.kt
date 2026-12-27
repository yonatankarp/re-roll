package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.SORCERER
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.feature.RAGE
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What Innate Sorcery does to rolls: the attack rolls of the sorcerer's spells have Advantage (two d20s, the higher
// kept), other attacks roll one; the save DC of its sorcerer spells is 11, not 10. Only spells it learned as a
// sorcerer are its sorcerer spells: one learned at a wizard level, or a feature's save, keeps the plain DC. Its raise
// counts once however often it is on the sorcerer, while a raise from another source adds to it. The goblin's Armor
// Class is 15.

private val PLAYER = ActorId.PLAYER

private val FIRING = KnownAction.Id.Cast(FIRE_BOLT.id)

private val FREEZING = KnownAction.Id.Cast(RAY_OF_FROST.id)

private val STABBING = KnownAction.Id.Wielded(srdItem("dagger"))

private fun active(pregen: Pregen = SRD_SORCERER): Actor =
    aSorcerer(*unleashed(13).toTypedArray(), pregen = pregen)

/** A raise of the sorcerer's spell save DC by 1 from another feature than Innate Sorcery, as if Rage gave one. */
private val ANOTHER_RAISE = ActiveEffect(
    featureSource(RAGE.id, 0), PLAYER, ActiveEffect.What.Changes(Modifier.SpellSaveDcBonusFor(SORCERER.id, 1)),
    ActiveEffect.Lasts.UntilEnded,
)

/** The attack roll [action] at the goblin makes on d20s showing [faces]: its report, and the d20s it took. */
private fun DndState.attacking(action: KnownAction.Id, vararg faces: Int): Pair<List<Occurrence<DndEvent>>, List<Int>> {
    val dice = ScriptedDice(faces.toList())
    return running(DndFrame.AttackRoll(PLAYER, action, GOBLIN), dice).events to faces.take(faces.size - dice.left.size)
}

private fun hitting(action: KnownAction.Id, natural: Int, total: Int, setAside: Int? = null) = listOf(
    Occurrence.Own(
        DndEvent.RollReported(
            PLAYER, face(natural), total, DndEvent.RollReported.Against.Attack(GOBLIN, 15, AttackOutcome.Hit(critical = false), action),
            setAside?.let(::face),
        ),
    ),
)

class InnateSorceryRollsTest {
    @Test
    fun `a calm sorcerer's fire bolt rolls one d20`() {
        // Given
        val expected = listOf(5)

        // When
        val actual = aGoblinOffFromTheSorcerer().attacking(FIRING, 5, 17).second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer's fire bolt keeps the higher of two d20s, the second`() {
        // Given
        val expected = hitting(FIRING, 17, 19, setAside = 5) to listOf(5, 17)

        // When
        val actual = aGoblinOffFromTheSorcerer(active()).attacking(FIRING, 5, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer's fire bolt keeps the higher of two d20s, the first`() {
        // Given
        val expected = hitting(FIRING, 17, 19, setAside = 5) to listOf(17, 5)

        // When
        val actual = aGoblinOffFromTheSorcerer(active()).attacking(FIRING, 17, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer's ray of frost keeps the higher of two d20s`() {
        // Given
        val expected = hitting(FREEZING, 17, 19, setAside = 5) to listOf(5, 17)

        // When
        val actual = aGoblinOffFromTheSorcerer(active()).attacking(FREEZING, 5, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer's dagger rolls one d20`() {
        // Given
        val expected = listOf(5)

        // When
        val actual = aGoblinBesideTheSorcerer(active()).attacking(STABBING, 5, 17).second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ray of frost learned as a wizard rolls one d20`() {
        // Given
        val expected = listOf(5)

        // When
        val actual = aGoblinOffFromTheSorcerer(active(SRD_SORCERER_THEN_WIZARD)).attacking(FREEZING, 5, 17).second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fire bolt learned as a sorcerer by one that went on as a wizard keeps the higher of two d20s`() {
        // Given
        val expected = listOf(5, 17)

        // When
        val actual = aGoblinOffFromTheSorcerer(active(SRD_SORCERER_THEN_WIZARD)).attacking(FIRING, 5, 17).second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a calm sorcerer's spell save dc is 10`() {
        // Given
        val expected = 10

        // When
        val actual = aSorcerer().spellSaveDc(FIRE_BOLT.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer's spell save dc is 11`() {
        // Given
        val expected = 11

        // When
        val actual = active().spellSaveDc(FIRE_BOLT.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer unleashed twice over has a spell save dc of 11`() {
        // Given
        val expected = 11

        // When
        val actual = aSorcerer(*(unleashed(13) + unleashed(13)).toTypedArray()).spellSaveDc(FIRE_BOLT.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer whose spell save dc another source raises too has a spell save dc of 12`() {
        // Given
        val expected = 12

        // When
        val actual = aSorcerer(*(unleashed(13) + ANOTHER_RAISE).toTypedArray()).spellSaveDc(FIRE_BOLT.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer's save dc for a spell learned as a wizard is 10`() {
        // Given
        val expected = 10

        // When
        val actual = active(SRD_SORCERER_THEN_WIZARD).spellSaveDc(RAY_OF_FROST.id, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer's save dc for a feature is 10`() {
        // Given
        val expected = 10

        // When
        val actual = active().spellSaveDc(null, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin saves against 11 from an unleashed sorcerer's spell`() {
        // Given
        val unleashedBeside = aGoblinOffFromTheSorcerer(active())
        val expected = Occurrence.Own(
            DndEvent.RollReported(GOBLIN, face(4), 6, DndEvent.RollReported.Against.Save(Ability.Dexterity, Dc.of(11))),
        )

        // When
        val actual = unleashedBeside.savedAgainst(
            active(), Ability.Dexterity, mapOf(DamageType.Fire to 6), SavedDamage.Half, GOBLIN, SRD_RULEBOOK, ScriptedDice(listOf(4)),
            FIRE_BOLT.id,
        ).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin saves against 10 from an unleashed sorcerer's feature`() {
        // Given
        val unleashedBeside = aGoblinOffFromTheSorcerer(active())
        val expected = Occurrence.Own(
            DndEvent.RollReported(GOBLIN, face(4), 6, DndEvent.RollReported.Against.Save(Ability.Dexterity, Dc.of(10))),
        )

        // When
        val actual = unleashedBeside.savedAgainst(
            active(), Ability.Dexterity, mapOf(DamageType.Fire to 6), SavedDamage.Half, GOBLIN, SRD_RULEBOOK, ScriptedDice(listOf(4)),
        ).events.first()

        // Then
        assertEquals(expected, actual)
    }
}
