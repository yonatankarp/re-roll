package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rulebook.id
import com.yonatankarp.reroll.dnd.rulebook.leftOutAtAssembly
import com.yonatankarp.reroll.dnd.rulebook.playedBeside
import com.yonatankarp.reroll.dnd.rulebook.rulebookWith
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.readYaml
import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's action that forces a save, as SRD 5.2.1 prints one ("Wisdom Saving Throw: DC 13, one creature the
// monster can see within 60 feet. Failure: 7 (2d6) Psychic damage. Success: Half damage."), plays when it costs the
// action, aims at up to a count of foes within a number of feet (each other one within some feet of the first where it
// prints so), and deals damage alone at the DC printed. Every other piece is told
// and leaves it out. The made-up Lash below, after a Claw at place 0.

private fun aLash(
    resolution: String = "",
    targeting: String = "{ creatures: 1, range: 60, side: enemy }",
    cost: String = "[action]",
    dc: String = "{ base: 13, add: [] }",
    onSuccess: String = "half",
    damage: String = "[{ amount: { dice: 2d6 }, type: psychic }]",
    keys: String = "",
) = "{ name: Lash, $keys activation: { cost: $cost, targeting: $targeting, resolution: { kind: save, ability: wis, dc: $dc, " +
    "damage: $damage, onSuccessDamage: $onSuccess, onFail: [], onSuccess: []$resolution } } }"

private fun readWith(lash: String) = aMonsterWith("actions: [$A_CLAW, $lash]")

private fun toldOf(lash: String) = readWith(lash).notPlayed

private fun at(key: String) = "actions.1.activation.$key"

class MonsterSaveActionReadTest {
    @Test
    fun `a save dealing damage alone at one foe plays at its place, its ability, DC, feet and half on a success`() {
        // Given
        val expected = listOf(1, Ability.Wisdom, 13, 60, true, listOf(DamageType.Psychic), null)

        // When
        val read = readWith(aLash())
        val (place, lash) = read.monster.saveActions.entries.single()
        val actual = listOf(place, lash.save.ability, lash.save.dc.value, lash.feet, lash.save.halved, lash.save.damage.map { it.type }, lash.uses)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save at one creature it sees reaches only foes it sees, and one written without seen or false reaches any`() {
        // Given: each targeting, and whether it reaches only foes the monster sees
        val table = listOf(
            "{ creatures: 1, range: 60, side: enemy, seen: true }" to true,
            "{ creatures: 1, range: 60, side: enemy, seen: false }" to false,
            "{ creatures: 1, range: 60, side: enemy }" to false,
        )
        val expected = table.map { it.second }

        // When
        val actual = table.map { (targeting, _) -> readWith(aLash(targeting = targeting)).monster.saveActions.getValue(1).seen }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save at up to two foes plays at up to two of them within its feet`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(Triple(60, 2, null))

        // When
        val read = readWith(aLash(targeting = "{ creatures: 2, range: 60, side: enemy }"))
        val actual = read.notPlayed to read.monster.saveActions.values.map { Triple(it.feet, it.count, it.within) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save leaping from its first foe plays at up to its count of foes, the others within the feet of the first it prints`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to listOf(Triple(150, 4, 30))

        // When
        val read = readWith(aLash(targeting = "{ creatures: 4, range: 150, side: enemy, within: 30 }"))
        val actual = read.notPlayed to read.monster.saveActions.values.map { Triple(it.feet, it.count, it.within) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save at two allies is told by its creatures and left out`() {
        // Given
        val expected = listOf(NotPlayedYet(at("targeting"), "creatures")) to emptyMap<Int, Monster.SaveAction>()

        // When
        val read = readWith(aLash(targeting = "{ creatures: 2, range: 60, side: ally }"))
        val actual = read.notPlayed to read.monster.saveActions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action is told of nothing and keeps the attack before it`() {
        // Given
        val expected = emptyList<NotPlayedYet>() to 1

        // When
        val read = readWith(aLash())
        val actual = read.notPlayed to read.monster.actions.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save taking no damage on a success plays so`() {
        // Given
        val expected = false

        // When
        val actual = readWith(aLash(onSuccess = "none")).monster.saveActions.getValue(1).save.halved

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of each damage part printed keeps every part in order`() {
        // Given
        val expected = listOf(DamageType.Piercing, DamageType.Radiant)

        // When
        val damage = "[{ amount: { dice: 1d8, bonus: { base: 2, add: [] } }, type: piercing }, { amount: { dice: 2d8 }, type: radiant }]"
        val actual = readWith(aLash(damage = damage)).monster.saveActions.getValue(1).save.damage.map { it.type }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that recharges plays with its recharge and one a day plays so`() {
        // Given
        val expected = listOf(Monster.Action.Uses.Recharge(Pool.of("recharge:lash"), 5), Monster.Action.Uses.PerDay(Pool.of("day:lash"), 1))

        // When
        val actual = listOf("recharge: 5," to "recharge:lash", "perDay: 1," to "day:lash").map { (keys, pool) ->
            readWith(aLash(keys = keys, cost = "[action, { resource: '$pool' }]")).monster.saveActions.getValue(1).uses
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a recharge with no pool to count it in is told and the save left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.recharge", "recharge")) to emptyMap<Int, Monster.SaveAction>()

        // When
        val read = readWith(aLash(keys = "recharge: 5,"))
        val actual = read.notPlayed to read.monster.saveActions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each piece of a save the rules do not play is told at its place and leaves the save out`() {
        // Given
        val expected = listOf(
            listOf(NotPlayedYet(at("resolution.onSuccessDamage"), "full")),
            listOf(NotPlayedYet(at("resolution.dc.add"), "add")),
            listOf(NotPlayedYet(at("resolution.edges.0.roll"), "immune")),
            listOf(NotPlayedYet(at("resolution.advantage"), "advantage")),
            listOf(NotPlayedYet(at("resolution.onFail.0.duration"), "duration")),
            listOf(NotPlayedYet(at("resolution.onSuccess.0"), "applyCondition")),
            listOf(NotPlayedYet(at("resolution.damage"), "types")),
            listOf(NotPlayedYet(at("cost"), "cost")),
            listOf(NotPlayedYet(at("targeting.side"), "any")),
            listOf(NotPlayedYet(at("targeting.creatureTypes"), "creatureTypes")),
            listOf(NotPlayedYet(at("targeting"), "targeting")),
            listOf(NotPlayedYet(at("oneTarget"), "oneTarget")),
            listOf(NotPlayedYet(at("resolution.damage"), "damage")),
        )

        // When
        val condition = "{ kind: applyCondition, condition: prone }"
        val onASuccess = "{ kind: applyCondition, condition: prone }"
        val actual = listOf(
            aLash(onSuccess = "full"),
            aLash(dc = "{ base: 13, add: [{ kind: proficiency }] }"),
            aLash(resolution = ", edges: [{ creatureTypes: [undead], roll: immune }]"),
            aLash(resolution = ", advantage: true"),
            aLash().replace("onFail: []", "onFail: [$condition]"),
            aLash().replace("onSuccess: []", "onSuccess: [$onASuccess]"),
            aLash(damage = "[{ amount: { dice: 2d6 }, type: fire, types: [fire, cold] }]"),
            aLash(cost = "[bonusAction]"),
            aLash(targeting = "{ area: { shape: sphere, radius: 10 }, range: 60, side: any }"),
            aLash(targeting = "{ creatures: 1, range: 60, side: enemy, creatureTypes: [humanoid] }"),
            aLash(targeting = "{ creatures: 1, range: 60, side: ally }"),
            aLash().replace("activation: { cost", "activation: { oneTarget: true, cost"),
            aLash(damage = "[]"),
        ).map { lash -> toldOf(lash).also { told -> check(readWith(lash).monster.saveActions.isEmpty()) { "$lash played with $told" } } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose failure polymorphs into a form left empty is told and never plays as any form`() {
        // Given
        val expected = listOf(NotPlayedYet(at("resolution.onFail.0"), "polymorph")) to emptyMap<Int, Monster.SaveAction>()

        // When
        val read = readWith(aLash(damage = "[]").replace("onFail: []", "onFail: [{ kind: polymorph, forms: {} }]"))
        val actual = read.notPlayed to read.monster.saveActions

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a DC below 1 is refused`() {
        // Given
        val expected = true

        // When
        val actual = toldOfAMonsterWith("actions: [$A_CLAW, ${aLash(dc = "{ base: 0 }")}]").any { it.contains("dc.base") }

        // Then
        assertEquals(expected, actual)
    }
}

// A spell Lash the content holds, beside a stat block's save action of the same name.
private val A_LASH_SPELL: SpellEntry = readOf(
    "spells/s.yaml", "a:spell/lash",
    "{ id: 'a:spell/lash', name: lash, school: evocation, classes: ['srd52:class/wizard'], castingTime: Action, " +
        "range: 60 feet, components: V, text: T, automation: full, level: 1, duration: instantaneous }",
)

// The Whirlwind spell, beside the srd52 air elemental's Whirlwind, a save action that is no cast in print.
private val A_WHIRLWIND_SPELL: SpellEntry = readOf(
    "spells/s.yaml", "a:spell/whirlwind",
    "{ id: 'a:spell/whirlwind', name: Whirlwind, school: evocation, classes: ['srd52:class/wizard'], castingTime: Action, " +
        "range: 300 feet, components: V, text: T, automation: full, level: 7, duration: instantaneous }",
)

// The `spell` key the shipped air elemental writes on its Whirlwind; null where it writes none.
private fun shippedWhirlwindSpellKey(): Yaml? {
    val monsters = readYaml(SRD52.resolve("monsters/srd.yaml").readText()) as Yaml.Sequence
    val elemental = monsters.items.filterIsInstance<Yaml.Mapping>().single { it["id"] == Yaml.Text("srd52:monster/air-elemental") }
    val actions = (elemental["actions"] as Yaml.Sequence).items.filterIsInstance<Yaml.Mapping>()
    return actions.single { it["name"] == Yaml.Text("Whirlwind") }["spell"]
}

class MonsterSaveActionSpellReadTest {
    @Test
    fun `the air elemental's Whirlwind is marked no spell, so beside the Whirlwind spell it is kept where an unmarked one is left out`() {
        // Given
        val expected = listOf(Yaml.TrueOrFalse(false), null, false)

        // When
        val whirlwind = { keys: String -> aLash(keys = keys).replace("name: Lash,", "name: Whirlwind,") }
        val kept = { keys: String -> readWith(whirlwind(keys)).playedBeside(listOf(A_WHIRLWIND_SPELL)).saveAction(1)?.spell }
        val actual = listOf(shippedWhirlwindSpellKey(), kept(""), kept("spell: false,"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action marked spell true is a spell, and one marked false or not marked is none`() {
        // Given
        val expected = listOf(true, false, false)

        // When
        val actual = listOf("spell: true,", "spell: false,", "").map { keys -> readWith(aLash(keys = keys)).monster.saveActions.getValue(1).spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only a save action that plays with no spell key written is unmarked`() {
        // Given
        val expected = listOf(setOf(1), emptySet(), emptySet(), emptySet())

        // When
        val actual = listOf(aLash(), aLash(keys = "spell: true,"), aLash(keys = "spell: false,"), aLash(cost = "[bonusAction]"))
            .map { readWith(it).unmarked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spell written beside an attack is told and leaves the attack out`() {
        // Given
        val expected = true to null

        // When
        val read = aMonsterWith("actions: [${A_CLAW.replaceFirst("{ name: Claw,", "{ name: Claw, spell: true,")}]")
        val actual = read.notPlayed.any { it.at == "actions.0.spell" } to read.monster.action(0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unmarked save action named as a spell the content holds is left out, whatever the case`() {
        // Given
        val expected = listOf(null, true, false)

        // When
        val actual = listOf(aLash(), aLash(keys = "spell: true,"), aLash(keys = "spell: false,"))
            .map { readWith(it).playedBeside(listOf(A_LASH_SPELL)).saveAction(1)?.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unmarked save action named as no spell plays, and so does its stat block's attack beside a lash spell`() {
        // Given
        val expected: Pair<Boolean?, Boolean> = false to true

        // When
        val beside = readWith(aLash()).playedBeside(listOf(aSpellWith("level: 1, duration: instantaneous")))
        val lashed = readWith(aLash()).playedBeside(listOf(A_LASH_SPELL))
        val actual = beside.saveAction(1)?.spell to (lashed.action(0) != null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with magic resistance keeps it when its lash is left out beside a lash spell`() {
        // Given
        val expected: Pair<Boolean?, Boolean> = null to true

        // When
        val beside = aMonsterWith("actions: [$A_CLAW, ${aLash()}], passives: [{ kind: magicResistance }]").playedBeside(listOf(A_LASH_SPELL))
        val actual = beside.saveAction(1)?.spell to beside.magicResistance

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside a lash spell only the lash is left out, and a spark after it plays`() {
        // Given
        val expected = null to false

        // When
        val read = aMonsterWith("actions: [$A_CLAW, ${aLash()}, ${aLash().replaceFirst("name: Lash", "name: Spark")}]")
        val beside = read.playedBeside(listOf(A_LASH_SPELL))
        val actual = beside.saveAction(1)?.spell to beside.saveAction(2)?.spell

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an assembled rulebook leaves out an unmarked lash beside a lash spell, and plays it beside a spark`() {
        // Given
        val expected = listOf<Any?>(true, null, false)

        // When
        fun assembledBeside(spell: String) = rulebookWith(
            mapOf(
                "spells/s.yaml" to "- { id: 'a:spell/s', name: $spell, school: evocation, classes: ['srd52:class/wizard'], " +
                    "castingTime: Action, range: 60 feet, components: V, text: T, automation: full, level: 1, duration: instantaneous }\n",
                "monsters/m.yaml" to "- ${aStatBlock("actions: [$A_CLAW, ${aLash()}]")}\n",
            ),
        ).monster(Monster.Id(id("a:monster/x")))
        val lashed = assembledBeside("Lash")
        val actual = listOf(lashed != null, lashed?.saveAction(1), assembledBeside("Spark")?.saveAction(1)?.spell)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what assembly leaves out is each stat block's unmarked lash beside a lash spell, by its place`() {
        // Given
        val expected = mapOf(id("a:monster/x") to setOf(1))

        // When
        val marked = readOf<MonsterEntry>(
            "monsters/m.yaml", "a:monster/y", aStatBlock("actions: [$A_CLAW, ${aLash(keys = "spell: true,")}]").replaceFirst("a:monster/x", "a:monster/y"),
        )
        val actual = leftOutAtAssembly(listOf(readWith(aLash()), marked, A_LASH_SPELL))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a typeset apostrophe in a save action's name matches a plain one in a spell's`() {
        // Given
        val expected = null

        // When
        val kiss = readOf<SpellEntry>(
            "spells/s.yaml", "a:spell/kiss",
            "{ id: 'a:spell/kiss', name: \"Lash's Kiss\", school: evocation, classes: ['srd52:class/wizard'], castingTime: Action, " +
                "range: 60 feet, components: V, text: T, automation: full, level: 1, duration: instantaneous }",
        )
        val actual = readWith(aLash().replaceFirst("name: Lash", "name: \"Lash\u2019s Kiss\"")).playedBeside(listOf(kiss)).saveAction(1)

        // Then
        assertEquals(expected, actual)
    }
}
