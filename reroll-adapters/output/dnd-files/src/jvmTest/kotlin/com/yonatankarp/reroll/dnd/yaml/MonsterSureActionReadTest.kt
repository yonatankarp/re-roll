package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's action that lands with no attack roll and no save (`kind: automatic`) plays where it costs the action
// or the Bonus Action and does one thing at one creature: damage alone at a foe, a heal of one of its side, or a pull
// toward it of a foe its own action holds Restrained. The made-up Bolt, Mend and Haul below, after a Claw at place 0.

private fun aBolt(
    targeting: String = "{ creatures: 1, range: 90, side: enemy }",
    cost: String = "[action]",
    effects: String = "[]",
    keys: String = "",
) = "{ name: Bolt, activation: { cost: $cost, $keys targeting: $targeting, resolution: { kind: automatic, " +
    "damage: [{ amount: { dice: 1d6, bonus: { base: 1 } }, type: force }], effects: $effects } } }"

private fun aMend(
    targeting: String = "{ creatures: 1, range: touch, side: ally }",
    cost: String = "[bonusAction, { resource: 'day:mending' }]",
    heal: String = "{ kind: heal, amount: { dice: 2d8, bonus: { base: 3 } } }",
    keys: String = "perDay: 2,",
) = "{ name: Mend, $keys activation: { cost: $cost, targeting: $targeting, resolution: { kind: automatic, damage: [], effects: [$heal] } } }"

private fun aHaul(
    targeting: String = "{ creatures: 1, range: 30, side: enemy, targetConditions: [restrained], afflicted: Snare }",
    direction: String = "toward",
) = "{ name: Haul, activation: { cost: [bonusAction], targeting: $targeting, resolution: { kind: automatic, damage: [], " +
    "effects: [{ kind: forcedMove, feet: 20, direction: $direction }] } } }"

private fun readWith(action: String) = aMonsterWith("actions: [$A_CLAW, $action]")

// A bolt of 1d6 Force at one foe within 90 feet, its `spell` written as [spell].
private fun aSpellBolt(spell: String) = "{ name: Bolt, spell: $spell, activation: { cost: [action], targeting: { creatures: 1, range: 90, side: enemy }, " +
    "resolution: { kind: automatic, damage: [{ amount: { dice: 1d6 }, type: force }], effects: [] } } }"

private fun sureOf(action: String) = readWith(action).monster.sureAction(1)

private fun at(key: String) = "actions.1.activation.$key"

// The srd's spells a sure action casts, by the action's name.
private val SPELLS_CAST = listOf("Cure Wounds", "Healing Word", "Magic Missile", "Invisibility")
    .associateWith { Spell.Id(requireNotNull(ContentId.parse("srd52:spell/${it.lowercase().replace(' ', '-')}"))) }

class MonsterSureActionReadTest {
    @Test
    fun `damage alone at one foe plays at its place with its feet, projectiles and damage, told of nothing`() {
        // Given
        val expected = listOf(90, 3, listOf(DamageType.Force), false, emptyList<NotPlayedYet>())

        // When
        val read = readWith(aBolt(keys = "projectiles: 3,"))
        val bolt = read.monster.sureAction(1)
        val deals = bolt?.does as? Monster.SureAction.Does.Deals
        val actual = listOf(deals?.feet, deals?.projectiles, deals?.damage?.map { it.type }, bolt?.bonusAction, read.notPlayed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage with no projectiles written is one`() {
        // Given
        val expected = 1

        // When
        val actual = (sureOf(aBolt())?.does as? Monster.SureAction.Does.Deals)?.projectiles

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal by touch reaches 5 feet with the bonus action and spends a use of its pool`() {
        // Given
        val expected = listOf(5, false, true, Monster.Action.Uses.PerDay(Pool.of("day:mending"), 2))

        // When
        val mend = sureOf(aMend())
        val heal = mend?.does as? Monster.SureAction.Does.Heal
        val actual = listOf(heal?.feet, heal?.notSelf, mend?.bonusAction, mend?.uses)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal of another creature keeps its user out`() {
        // Given
        val expected = true

        // When
        val mend = sureOf(aMend(targeting = "{ creatures: 1, range: touch, side: ally, notSelf: true }"))
        val actual = (mend?.does as? Monster.SureAction.Does.Heal)?.notSelf

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pull toward it of a foe its own action holds plays with the range, the feet and that action's name`() {
        // Given
        val expected = Monster.SureAction.Does.Pull(30, 20, "Snare") to emptyList<NotPlayedYet>()

        // When
        val read = readWith(aHaul())
        val actual = read.monster.sureAction(1)?.does to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a push away is told and left out`() {
        // Given
        val expected = true to null

        // When
        val read = readWith(aHaul(direction = "away"))
        val actual = (NotPlayedYet(at("resolution.effects.0.direction"), "away") in read.notPlayed) to read.monster.sureAction(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pull of a foe held by no named action is told and left out`() {
        // Given
        val expected = listOf(NotPlayedYet(at("targeting"), "targeting")) to null

        // When
        val read = readWith(aHaul(targeting = "{ creatures: 1, range: 30, side: enemy }"))
        val actual = read.notPlayed to read.monster.sureAction(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage beside an effect is told whole and left out`() {
        // Given
        val expected = listOf(NotPlayedYet(at("resolution"), "automatic")) to null

        // When
        val read = readWith(aBolt(effects = "[{ kind: heal, amount: { dice: 1d4 } }]"))
        val actual = read.notPlayed to read.monster.sureAction(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal beside another effect, its amount written in no shape a heal reads, is told whole and not refused`() {
        // Given
        val expected = listOf(NotPlayedYet(at("resolution"), "automatic")) to null

        // When
        val read = readWith(aMend(heal = "{ kind: heal, amount: {}, full: true }, { kind: ordeal, penalty: 4 }"))
        val actual = read.notPlayed to read.monster.sureAction(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a full heal is told at its full and its amount left unread`() {
        // Given
        val expected = listOf(NotPlayedYet(at("resolution.effects.0.full"), "full")) to null

        // When
        val read = readWith(aMend(heal = "{ kind: heal, amount: {}, full: true }"))
        val actual = read.notPlayed to read.monster.sureAction(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect the rules do not play is told by its kind and the action keeps its place left out`() {
        // Given
        val expected = listOf(NotPlayedYet(at("resolution.effects.0"), "teleport")) to listOf("Claw", "Bolt")

        // When
        val read = readWith(
            "{ name: Bolt, activation: { cost: [bonusAction], targeting: { self: true }, resolution: { kind: automatic, damage: [], " +
                "effects: [{ kind: teleport, feet: 30 }] } } }",
        )
        val actual = read.notPlayed to listOf(read.monster.action(0)?.name, read.monster.sureAction(1)?.name ?: "Bolt")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage at one of its own side is told at its targeting`() {
        // Given
        val expected = listOf(NotPlayedYet(at("targeting"), "targeting")) to null

        // When
        val read = readWith(aBolt(targeting = "{ creatures: 1, range: 90, side: ally }"))
        val actual = read.notPlayed to read.monster.sureAction(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sure action that costs a reaction is told at its cost`() {
        // Given
        val expected = null

        // When
        val actual = sureOf(aBolt(cost = "[reaction]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sure action names the spell it casts`() {
        // Given
        val expected = Spell.Id(requireNotNull(ContentId.parse("srd52:spell/magic-missile")))

        // When
        val actual = sureOf(aSpellBolt("srd52:spell/magic-missile"))?.spell

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sure action that says it casts a spell without naming it is told and left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.1.spell", "spell")) to null

        // When
        val read = readWith(aSpellBolt("true"))
        val actual = read.notPlayed to read.monster.sureAction(1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's stat blocks play one damage, seven heals, one pull and fifteen invisibilities with no roll or save`() {
        // Given
        val expected = listOf(1, 7, 1, 15)

        // When
        val read = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()).monster }
        val does = read.flatMap { it.sureActions.values }.map { it.does }
        val actual = listOf(
            does.count { it is Monster.SureAction.Does.Deals },
            does.count { it is Monster.SureAction.Does.Heal },
            does.count { it is Monster.SureAction.Does.Pull },
            does.count { it is Monster.SureAction.Does.Gives },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shipped sure actions are the SRD ones, each a spell where its stat block casts one`() {
        // Given
        val expected = listOf(
            "deva" to "Cure Wounds", "ettercap" to "Reel", "guardian-naga" to "Cure Wounds", "night-hag" to "Magic Missile",
            "planetar" to "Cure Wounds", "priest-acolyte" to "Healing Word", "priest" to "Healing Word", "solar" to "Cure Wounds",
            "unicorn" to "Cure Wounds", "will-o-wisp" to "Vanish",
        ).map { (monster, action) -> Triple(monster, action, SPELLS_CAST[action]) }.toSet() +
            listOf(
                "adult-blue-dragon", "ancient-blue-dragon", "archmage", "djinni", "efreeti", "green-hag", "imp", "lich", "mage", "oni",
                "planetar", "quasit", "rakshasa", "sprite",
            ).map { Triple(it, "Invisibility", SPELLS_CAST["Invisibility"]) } +
            mapOf(
                "doppelganger" to listOf("humanoid", "true"), "imp" to listOf("rat", "raven", "spider", "true"),
                "mimic" to listOf("blob", "object"), "night-hag" to listOf("humanoid", "true"), "oni" to listOf("giant", "humanoid", "true"),
                "quasit" to listOf("bat", "centipede", "toad", "true"), "succubus" to listOf("humanoid", "true"),
                "vampire" to listOf("bat", "mist", "vampire"), "werebear" to listOf("bear", "humanoid", "hybrid"),
                "wereboar" to listOf("boar", "humanoid", "hybrid"), "wererat" to listOf("humanoid", "hybrid", "rat"),
                "weretiger" to listOf("humanoid", "hybrid", "tiger"), "werewolf" to listOf("humanoid", "hybrid", "wolf"),
            ).flatMap { (monster, shapes) -> shapes.map { Triple(monster, "Shape-Shift ($it)", null) } }

        // When
        val actual = shippedIds("monsters").map { shipped<MonsterEntry>(it.toString()) }.flatMap { entry ->
            entry.monster.sureActions.values.map { Triple(entry.id.toString().substringAfterLast('/'), it.name, it.spell) }
        }.toSet()

        // Then
        assertEquals(expected, actual)
    }
}
