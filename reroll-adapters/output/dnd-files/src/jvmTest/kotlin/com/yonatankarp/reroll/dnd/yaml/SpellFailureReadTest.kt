package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.SaveEdge
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Save.OnFail.Damages.Rider
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a failed save against a spell leaves, as SRD 5.2.1 prints it: a charm no save ends (Animal Friendship, Charm Person
// and Charm Monster), damage at the end of the target's next turn (Vitriolic Sphere), a lowered Hit Point maximum (Harm),
// a condition beside the damage (Sunburst), and the types of creature whose save goes worse (Blight and Shatter).

private fun entry(name: String): SpellEntry = shipped("srd52:spell/$name")

private fun saveOf(name: String): Spell.Resolution.Save = entry(name).spell?.resolves as Spell.Resolution.Save

private fun damagesOf(name: String): OnFail.Damages = saveOf(name).onFail as OnFail.Damages

/** A level 1 spell dealing 1d6 Radiant, half on a success, a failure leaving [onFail] besides, with [higher] written of a higher slot. */
private fun aBlast(onFail: String, higher: String = "") = aSpellWith(
    "level: 1, duration: instantaneous, ${higher}activation: { cost: [action, slot], targeting: { creatures: 1, range: 60, side: enemy }, " +
        "resolution: { kind: save, ability: con, dc: { add: [{ kind: spellSaveDc }] }, damage: [{ amount: { dice: 1d6 }, type: radiant }], " +
        "onSuccessDamage: half, onFail: [$onFail] } }",
)

/** A level 1 spell lasting an hour, whose failed Wisdom save charms, or gives another [condition], [more] written of it, [save] of the save and [target] its targets. */
private fun aCharm(more: String = "", save: String = "", target: String = "creatures: 1, range: 30", condition: String = "charmed") = aSpellWith(
    "level: 1, duration: { minutes: 60 }, activation: { cost: [action, slot], targeting: { $target, side: enemy }, resolution: { kind: save, " +
        "ability: wis, dc: { add: [{ kind: spellSaveDc }] }, damage: [], onFail: [{ kind: applyCondition, condition: $condition, duration: { minutes: 60 }$more }]$save } }",
)

class SpellFailureReadTest {
    @Test
    fun `each charm the srd ships lasts its time until damage ends it, a humanoid or a monster saving with advantage`() {
        // Given
        fun charmed(minutes: Int) = OnFail.Afflicts(listOf(Condition.Charmed), endsOnCasterSideDamage = true, minutes = minutes, savesAgain = false)
        val expected = listOf(
            listOf(Ability.Wisdom, charmed(1440), false, setOf(CreatureType.Beast), 1),
            listOf(Ability.Wisdom, charmed(60), true, setOf(CreatureType.Humanoid), 1),
            listOf(Ability.Wisdom, charmed(60), true, emptySet<CreatureType>(), 1),
        )

        // When
        val actual = listOf("animal-friendship", "charm-person", "charm-monster").map {
            val save = saveOf(it)
            listOf(save.ability, save.onFail, save.advantage, entry(it).spell?.creatureTypes, save.moreTargets)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `vitriolic sphere deals 5d4 acid later, and a higher slot adds 2d4 a level to its first damage alone`() {
        // Given
        val expected = Triple(DiceExpression.of("2d4"), Rider.DamageAtItsTurnEnd(DiceExpression.of("5d4"), DamageType.Acid), true)

        // When
        val actual = damagesOf("vitriolic-sphere").let { Triple(it.upcast, it.rider, it.halved) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `harm lowers the maximum and sunburst blinds for a minute`() {
        // Given
        val expected = listOf(Rider.LowersItsMaxHp, Rider.Gives(Condition.Blinded, minutes = 1))

        // When
        val actual = listOf("harm", "sunburst").map { damagesOf(it).rider }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plant fails its save against blight and a construct has disadvantage against shatter`() {
        // Given
        val expected = listOf(setOf(CreatureType.Plant) to SaveEdge.Roll.Fails, setOf(CreatureType.Construct) to SaveEdge.Roll.Disadvantage)

        // When
        val actual = listOf("blight", "shatter").map { saveOf(it).edges.single() }.map { it.types to it.roll }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each spell whose failed save plays whole tells nothing`() {
        // Given
        val whole = listOf("animal-friendship", "charm-person", "charm-monster", "vitriolic-sphere", "harm", "blight", "shatter")
        val expected = whole.associateWith { emptyList<NotPlayedYet>() }

        // When
        val actual = whole.associateWith { entry(it).notPlayed }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition beside the damage kept any other way is told and the spell plays without it`() {
        // Given
        val onFail = "activation.resolution.onFail.0"
        val rows = mapOf(
            "one never saved against again" to ("condition: blinded, duration: { minutes: 1 }" to listOf(NotPlayedYet(onFail, "applyCondition"))),
            "one that damage ends" to (
                "condition: blinded, duration: { minutes: 1 }, repeatSave: true, endsOnDamage: true" to
                    listOf(NotPlayedYet("$onFail.endsOnDamage", "endsOnDamage"))
                ),
            "one held with concentration" to (
                "condition: blinded, duration: { concentration: true, minutes: 1 }, repeatSave: true" to
                    listOf(NotPlayedYet("$onFail.duration", "duration"))
                ),
            "grappled, which an escape ends" to ("condition: grappled, duration: { minutes: 1 }, repeatSave: true" to listOf(NotPlayedYet(onFail, "applyCondition"))),
            "prone, which standing ends" to ("condition: prone, duration: { minutes: 1 }, repeatSave: true" to listOf(NotPlayedYet(onFail, "applyCondition"))),
        )
        val expected = rows.mapValues { (_, row) -> Triple(row.second, true, null) }

        // When
        val actual = rows.eachRead { (condition, _) ->
            aBlast("{ kind: applyCondition, $condition }").let { Triple(it.notPlayed, it.spell != null, ((it.spell?.resolves as? Spell.Resolution.Save)?.onFail as? OnFail.Damages)?.rider) }
        }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `damage later than the end of the target's next turn is told and the spell plays without it`() {
        // Given
        val onFail = "activation.resolution.onFail.0"
        val later = "{ kind: modifier, modifier: { kind: lingeringDamage, when: turnEnd, damage: [{ amount: { dice: 5d4 }, type: acid }], once: true }, " +
            "duration: { minutes: 1 } }"
        val expected = Triple(listOf(NotPlayedYet("$onFail.duration", "duration")), true, null)

        // When
        val actual = aBlast(later).let { Triple(it.notPlayed, it.spell != null, ((it.spell?.resolves as? Spell.Resolution.Save)?.onFail as? OnFail.Damages)?.rider) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice a higher slot adds to all the damage, some of it later, are told and the spell plays without them`() {
        // Given
        val later = "{ kind: modifier, modifier: { kind: lingeringDamage, when: turnEnd, damage: [{ amount: { dice: 5d4 }, type: acid }], once: true }, " +
            "duration: { until: yourNextTurnEnd } }"
        val expected = Triple(listOf(NotPlayedYet("upcast.perSlotLevel", "addDice")), true, null)

        // When
        val actual = aBlast(later, "upcast: { perSlotLevel: { addDice: 2d4 } }, ")
            .let { Triple(it.notPlayed, it.spell != null, ((it.spell?.resolves as? Spell.Resolution.Save)?.onFail as? OnFail.Damages)?.upcast) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the caster's side's damage ends a charm, and anyone's a fright`() {
        // Given
        val expected = listOf("charmed" to (false to true), "frightened" to (true to false))

        // When
        val actual = listOf("charmed", "frightened").map { condition ->
            val left = (aCharm(", endsOnDamage: true", condition = condition).spell?.resolves as Spell.Resolution.Save).onFail as OnFail.Afflicts
            condition to (left.endsOnDamage to left.endsOnCasterSideDamage)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charm nothing ends does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.onFail.0", "applyCondition")) to null

        // When
        val actual = aCharm().let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area's save with advantage does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.advantage", "advantage")) to null

        // When
        val actual = aCharm(", endsOnDamage: true", ", advantage: true", "area: { shape: sphere, radius: 20 }, range: 30").let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save with advantage against conditions to pick from does not play`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.resolution.advantage", "advantage")) to null

        // When
        val actual = aSpellWith(
            "level: 1, duration: { concentration: true, minutes: 1 }, activation: { cost: [action, slot], targeting: { creatures: 1, range: 30, side: enemy }, " +
                "resolution: { kind: save, ability: wis, dc: { add: [{ kind: spellSaveDc }] }, advantage: true, damage: [], onFail: [" +
                "{ kind: applyCondition, option: Dazed, condition: poisoned, duration: { concentration: true, minutes: 1 }, repeatSave: true }] } }",
        ).let { it.notPlayed to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
