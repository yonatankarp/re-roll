package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.check.SaveEdge
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// What a failure against a stat block's save action leaves beside its damage and plain conditions, as SRD 5.2.1 prints
// it: a worse condition on a second failure (the gorgon's and the brass and silver dragons' breaths), a condition only
// for a creature no larger than a size (the gladiator's Shield Bash), damage at the end of the target's next turn (the
// black dragons' Vitriolic Sphere), a lowered Hit Point maximum (the wight's Life Drain) and a Speed of 0 while it has a
// condition (the incubus's Hypnotic Pattern); and the types of creature whose save goes worse (the blue dragons'
// Shatter). Whatever of it the rules do not play is told and leaves the action out.

private fun aBreath(onFail: String, damage: String = "[]", edges: String = "") =
    "{ name: Breath, activation: { cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, resolution: { kind: save, " +
        "ability: con, dc: { base: 13, add: [] }, damage: $damage, onSuccessDamage: none, onFail: [$onFail], onSuccess: []$edges } } }"

private const val SOME_DAMAGE = "[{ amount: { dice: 2d6 }, type: necrotic }]"
private const val CHARMED = "{ kind: applyCondition, condition: charmed, duration: { minutes: 1 } }"
private const val ACID_LATER =
    "{ kind: modifier, modifier: { kind: lingeringDamage, when: turnEnd, damage: [{ amount: { dice: 5d4 }, type: acid }], once: true }, " +
        "duration: { until: yourNextTurnEnd } }"

private fun restrained(rest: String) =
    "{ kind: applyCondition, condition: restrained, duration: { minutes: 1 }, repeatSave: true, $rest }"

private fun stopped(limit: String = "speed: none", rest: String = ", endsWith: charmed") =
    "{ kind: modifier, modifier: { kind: actionLimit, $limit }, duration: { minutes: 1 }$rest }"

private fun readWith(breath: String) = aMonsterWith("actions: [$A_CLAW, $breath]")

private fun at(key: String) = "actions.1.activation.resolution.$key"

/** The save of the action [place] of the shipped stat block [name]. */
private fun shippedSave(name: String, place: Int): Monster.Save =
    shipped<MonsterEntry>("srd52:monster/$name").monster.saveActions.getValue(place).save

class MonsterFailureReadTest {
    @Test
    fun `the gorgon restrains for a minute, then petrifies for one on a second failure`() {
        // Given
        val expected = listOf(
            Monster.Afflict(
                Condition.Restrained, Monster.Lasting.Minutes(1), repeats = true,
                worse = Monster.Afflict.Worse(Condition.Petrified, Monster.Lasting.Minutes(1)),
            ),
        )

        // When
        val actual = shippedSave("gorgon", 1).afflicts

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a brass dragon's sleep breath a shake ends leaves it unconscious on a second failure until damage wakes it`() {
        // Given
        val expected = listOf(1, 1, 10, 10).map { minutes ->
            Monster.Afflict(
                Condition.Incapacitated, Monster.Lasting.UntilTheTargetsNextTurnEnds, repeats = true, shaken = true,
                worse = Monster.Afflict.Worse(Condition.Unconscious, Monster.Lasting.Minutes(minutes), endsOnDamage = true),
            )
        }

        // When
        val actual = listOf("brass-dragon-wyrmling", "young-brass-dragon", "adult-brass-dragon", "ancient-brass-dragon")
            .map { shippedSave(it, 2).afflicts.single() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a silver dragon's paralyzing breath paralyzes on a second failure until the end of the target's next turn`() {
        // Given
        val expected = List(4) {
            Monster.Afflict(
                Condition.Incapacitated, Monster.Lasting.UntilTheTargetsNextTurnEnds, repeats = true,
                worse = Monster.Afflict.Worse(Condition.Paralyzed, Monster.Lasting.UntilTheTargetsNextTurnEnds),
            )
        }

        // When
        val actual = listOf("silver-dragon-wyrmling", "young-silver-dragon", "adult-silver-dragon", "ancient-silver-dragon")
            .map { shippedSave(it, 2).afflicts.single() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the gladiator's bash knocks down a medium creature or smaller, the giant ape's boulder a large one or smaller`() {
        // Given
        val expected = listOf(Size.Medium, Size.Large)

        // When
        val actual = listOf(shippedSave("gladiator", 2), shippedSave("giant-ape", 1)).map { it.afflicts.single().largest }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a black dragon's vitriolic sphere deals 5d4 acid more at the end of the target's turn`() {
        // Given
        val expected = List(2) { listOf<Monster.Save.Rider>(Monster.Save.Rider.DamageAtItsTurnEnd(DiceExpression.of("5d4"), DamageType.Acid)) }

        // When
        val actual = listOf("adult-black-dragon", "ancient-black-dragon").map { shippedSave(it, 4).riders }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wight's life drain and the mummy lord's harm lower the maximum`() {
        // Given
        val expected = List(2) { listOf<Monster.Save.Rider>(Monster.Save.Rider.LowersItsMaxHp) }

        // When
        val actual = listOf(shippedSave("wight", 2), shippedSave("mummy-lord", 3)).map { it.riders }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the incubus's pattern stops its target while it is charmed`() {
        // Given
        val expected = listOf<Monster.Save.Rider>(Monster.Save.Rider.HeldStill(Condition.Charmed))

        // When
        val actual = shippedSave("incubus", 1).riders

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a construct saves with disadvantage against a blue dragon's shatter`() {
        // Given
        val expected = List(2) { setOf(CreatureType.Construct) to SaveEdge.Roll.Disadvantage }

        // When
        val actual = listOf("adult-blue-dragon", "ancient-blue-dragon").map { shippedSave(it, 3).edges.single() }.map { it.types to it.roll }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each piece of a failure the rules do not play is told at its place and leaves the save out`() {
        // Given
        val petrified = "condition: petrified, duration: { minutes: 1 }"
        val rows = mapOf(
            "a worse condition counted over failures" to (
                aBreath(restrained("secondFailure: { $petrified, count: 3 }")) to
                    listOf(NotPlayedYet(at("onFail.0.secondFailure.count"), "count"))
                ),
            "a worse condition with no time of its own" to (
                aBreath(restrained("secondFailure: { condition: petrified }")) to
                    listOf(NotPlayedYet(at("onFail.0.secondFailure.duration"), "duration"))
                ),
            "a worse condition with no save made again" to (
                aBreath(restrained("secondFailure: { $petrified }").replace("repeatSave: true", "repeatSave: false")) to
                    listOf(NotPlayedYet(at("onFail.0"), "secondFailure"))
                ),
            "a maximum lowered by no damage" to (aBreath("$CHARMED, { kind: drainMaxHp }") to listOf(NotPlayedYet(at("onFail"), "onFail"))),
            "later damage beside a condition" to (aBreath("$CHARMED, $ACID_LATER", SOME_DAMAGE) to listOf(NotPlayedYet(at("onFail"), "onFail"))),
            "later damage for another time" to (
                aBreath(ACID_LATER.replace("yourNextTurnEnd", "yourNextTurnStart"), SOME_DAMAGE) to
                    listOf(NotPlayedYet(at("onFail.0.duration"), "duration"))
                ),
            "a halved speed" to (aBreath("$CHARMED, ${stopped("speed: half")}") to listOf(NotPlayedYet(at("onFail.1.modifier.speed"), "half"))),
            "a stop with no reactions" to (
                aBreath("$CHARMED, ${stopped("speed: none, noReactions: true")}") to
                    listOf(NotPlayedYet(at("onFail.1.modifier.noReactions"), "noReactions"))
                ),
            "a stop held with nothing" to (aBreath("$CHARMED, ${stopped(rest = "")}") to listOf(NotPlayedYet(at("onFail.1.modifier"), "actionLimit"))),
            "a stop held with a condition not given" to (aBreath("{ kind: applyCondition, condition: frightened, duration: { minutes: 1 } }, ${stopped()}") to listOf(NotPlayedYet(at("onFail"), "onFail"))),
            "a people's save" to (
                aBreath("", SOME_DAMAGE, ", edges: [{ creatureTypes: [elf], roll: disadvantage }]") to
                    listOf(NotPlayedYet(at("edges.0.creatureTypes"), "creatureTypes"))
                ),
            "a type's save that succeeds" to (
                aBreath("", SOME_DAMAGE, ", edges: [{ creatureTypes: [undead], roll: succeed }]") to
                    listOf(NotPlayedYet(at("edges.0.roll"), "succeed"))
                ),
        )
        val expected = rows.mapValues { (_, row) -> row.second to true }

        // When
        val actual = rows.eachRead { (breath, _) -> readWith(breath).let { it.notPlayed to it.monster.saveActions.isEmpty() } }

        // Then
        assertRows(expected, actual)
    }
}
