package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Legendary Actions are read as their uses a round and their options, each at its place: an option that
// costs one use and makes one attack the stat block prints by that name and plays every turn plays; any other is told,
// and Legendary Actions with no option that plays are told whole.

/** A Tail Swipe costing one use, taken any number of times a round, written with [keys] after the rest. */
private fun aTailSwipe(keys: String = "makes: [Claw]") = "{ name: Tail Swipe, cost: 1, oncePerRound: false, moves: false, $keys }"

/** A stat block with a claw, a bite, and Legendary Actions of three uses a round written with [options]. */
private fun aLegendaryClawer(vararg options: String, actions: String = "$A_CLAW, $A_BITE") =
    aMonsterWith("actions: [$actions], legendary: { uses: 3, usesInLair: 4, actions: [${options.joinToString()}] }")

// The legendary actions read: their uses a round and their options, or null where none are.
private fun MonsterEntry.legendary(): Pair<Int, List<Monster.Legendary.Option>>? = monster.legendary?.let { it.uses to it.options }

private val SWIPE_WITH_THE_CLAW = Monster.Legendary.Option.Makes("Tail Swipe", makes = 0, oncePerRound = false, moves = false)

class MonsterLegendaryReadTest {
    @Test
    fun `an option making one printed attack is read with its uses a round`() {
        // Given
        val expected = 3 to listOf<Monster.Legendary.Option>(SWIPE_WITH_THE_CLAW)

        // When
        val actual = aLegendaryClawer(aTailSwipe()).legendary()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option taken once a round that moves first is read so, making the attack at its place`() {
        // Given
        val expected = 3 to listOf<Monster.Legendary.Option>(Monster.Legendary.Option.Makes("Pounce", makes = 1, oncePerRound = true, moves = true))

        // When
        val actual = aLegendaryClawer("{ name: Pounce, cost: 1, oncePerRound: true, moves: true, makes: [Bite] }").legendary()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option that says nothing of moving stays put`() {
        // Given
        val expected = 3 to listOf<Monster.Legendary.Option>(SWIPE_WITH_THE_CLAW)

        // When
        val actual = aLegendaryClawer("{ name: Tail Swipe, cost: 1, oncePerRound: false, makes: [Claw] }").legendary()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option written inline is told and keeps its place, so the one after it is known by its own`() {
        // Given
        val expected = (3 to listOf(Monster.Legendary.Option.Told, SWIPE_WITH_THE_CLAW)) to
            listOf(NotPlayedYet("legendary.actions.0.activation", "activation"))

        // When
        val read = aLegendaryClawer("{ name: Roar, cost: 1, oncePerRound: true, moves: false, activation: { cost: [] } }", aTailSwipe())
        val actual = read.legendary() to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option that teleports before its attack plays the attack alone and tells the teleport`() {
        // Given
        val expected = (3 to listOf<Monster.Legendary.Option>(SWIPE_WITH_THE_CLAW)) to
            listOf(NotPlayedYet("legendary.actions.0.teleport", "teleport"))

        // When
        val read = aLegendaryClawer(aTailSwipe("teleport: 30, makes: [Claw]"))
        val actual = read.legendary() to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option costing two uses is told`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.cost", "cost"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), "{ name: Wing Attack, cost: 2, oncePerRound: false, makes: [Claw] }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option that writes no cost is told, not read as costing one`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.cost", "cost"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), "{ name: Wing Attack, oncePerRound: false, makes: [Claw] }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option that does not say whether it is taken once a round is told`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.oncePerRound", "oncePerRound"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), "{ name: Wing Attack, cost: 1, makes: [Claw] }").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option making two attacks is told, as the two may be one or the other`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.makes", "makes"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), aTailSwipe("makes: [Claw, Bite]")).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option making an attack the stat block does not print is told`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.makes", "makes"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), aTailSwipe("makes: [Gore]")).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option making a save reaction, set off by its trigger alone, is told`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.makes", "makes"))

        // When
        val gaze = "{ name: Gaze, activation: { cost: [reaction], trigger: { turnStart: true, within: 30 }, " +
            "targeting: { creatures: 1, range: 30, side: enemy }, resolution: { kind: save, ability: wis, " +
            "dc: { base: 15, add: [] }, damage: [], onSuccessDamage: none, onFail: [{ kind: applyCondition, " +
            "condition: frightened, duration: { until: turnEnd } }], onSuccess: [] } } }"
        val actual = aLegendaryClawer(aTailSwipe(), aTailSwipe("makes: [Gaze]"), actions = "$A_CLAW, $gaze").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option making an attack the rules leave out is told, and the attack with it`() {
        // Given: the Bite's to-hit is worked out from an ability, which is not played
        val unplayedBite = "{ name: Bite, activation: { cost: [action], targeting: { creatures: 1, range: 5, side: enemy }, " +
            "resolution: { kind: attack, attack: { type: weapon, ability: str }, damage: [{ amount: { dice: 1d6 }, type: piercing }] } } }"
        val expected = (3 to listOf(SWIPE_WITH_THE_CLAW, Monster.Legendary.Option.Told)) to
            listOf(NotPlayedYet("actions.1.activation.resolution.attack.ability", "ability"), NotPlayedYet("legendary.actions.1.makes", "makes"))

        // When
        val read = aLegendaryClawer(aTailSwipe(), aTailSwipe("makes: [Bite]"), actions = "$A_CLAW, $unplayedBite")
        val actual = read.legendary() to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option making an attack of limited use is told`() {
        // Given
        val limitedBite = "{ name: Bite, recharge: 5, activation: { cost: [action, { resource: 'day:bite' }], " +
            "targeting: { creatures: 1, range: 5, side: enemy }, resolution: { kind: attack, attack: { type: weapon, flatBonus: 4 }, " +
            "damage: [{ amount: { dice: 1d4 }, type: piercing }] } } }"
        val expected = listOf(NotPlayedYet("legendary.actions.1.makes", "makes"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), aTailSwipe("makes: [Bite]"), actions = "$A_CLAW, $limitedBite").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option said to cast a spell that makes an attack that is no spell is told, never played as no spell`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.spell", "spell"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), aTailSwipe("makes: [Claw], spell: true")).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option said to cast no spell that makes a spell attack is told`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.spell", "spell"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), aTailSwipe("makes: [Ice Knife], spell: false"), actions = "$A_CLAW, $AN_ICE_KNIFE").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option said to cast a spell that makes a spell attack plays`() {
        // Given
        val expected = 3 to listOf<Monster.Legendary.Option>(Monster.Legendary.Option.Makes("Tail Swipe", makes = 1, oncePerRound = false, moves = false))

        // When
        val actual = aLegendaryClawer(aTailSwipe("makes: [Ice Knife], spell: true"), actions = "$A_CLAW, $AN_ICE_KNIFE").legendary()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option said to cast a spell that makes a spell's save plays`() {
        // Given
        val expected = (3 to listOf<Monster.Legendary.Option>(Monster.Legendary.Option.Makes("Jolt", makes = 1, oncePerRound = true, moves = false))) to
            emptyList<NotPlayedYet>()

        // When
        val read = aLegendaryClawer("{ name: Jolt, cost: 1, oncePerRound: true, spell: true, makes: [Mind Needle] }", actions = "$A_CLAW, ${aMindNeedle()}")
        val actual = read.legendary() to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option said not to cast a spell that makes a spell's save is told`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.spell", "spell"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), aTailSwipe("makes: [Mind Needle], spell: false"), actions = "$A_CLAW, ${aMindNeedle()}").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option making a save of limited use is told`() {
        // Given
        val expected = listOf(NotPlayedYet("legendary.actions.1.makes", "makes"))

        // When
        val actual = aLegendaryClawer(aTailSwipe(), aTailSwipe("makes: [Mind Needle]"), actions = "$A_CLAW, ${aMindNeedle(keys = "recharge: 5, ", cost = "[action, { resource: needle }]")}").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option making a spell attack of three rays plays`() {
        // Given
        val expected = (3 to listOf<Monster.Legendary.Option>(Monster.Legendary.Option.Makes("Rays", makes = 1, oncePerRound = false, moves = false))) to
            emptyList<NotPlayedYet>()

        // When
        val read = aLegendaryClawer("{ name: Rays, cost: 1, oncePerRound: false, spell: true, makes: [Fire Rays] }", actions = "$A_CLAW, $FIRE_RAYS")
        val actual = read.legendary() to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `legendary actions none of whose options play are told whole, and the stat block has none`() {
        // Given
        val expected = null to listOf(NotPlayedYet("legendary.actions.0.makes", "makes"), NotPlayedYet("legendary", "legendary"))

        // When
        val read = aLegendaryClawer(aTailSwipe("makes: [Gore]"))
        val actual = read.legendary() to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the uses in the lair are read beside the uses a round`() {
        // Given
        val expected = 3 to 4

        // When
        val actual = aLegendaryClawer(aTailSwipe()).monster.legendary?.let { it.uses to it.usesInLair }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair count lower than the uses a round is refused`() {
        // Given
        val expected = listOf("0.legendary.usesInLair: must be at least 3")

        // When
        val actual = toldOfAMonsterWith("actions: [$A_CLAW], legendary: { uses: 3, usesInLair: 2, actions: [${aTailSwipe()}] }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the srd's legendary stat blocks play the options that make an action the stat block plays`() {
        // Given: of the 30 srd52 stat blocks that print Legendary Actions, 27 play an option that makes an attack: the
        // aboleth's Lash, the blue dragons' Tail Swipe, every other adult and ancient dragon's Pounce, the mummy lord's
        // Necrotic Strike, the sphinxes' Arcane Prowl, the tarrasque's Onslaught, the unicorn's Charging Horn and the
        // vampire's Deathless Strike. Twelve dragons also cast a spell their Spellcasting prints: the bronze and gold
        // dragons' Guiding Light its Guiding Bolt, the brass dragons' Blazing Light and the red dragons' Fiery Rays its
        // Scorching Ray, the copper dragons' Mind Jolt and the green dragons' Mind Invasion its Mind Spike. The kraken's
        // Storm Bolt makes its Lightning Strike, and the mummy lord's Glare its Dreadful Glare (#277 S2), save actions;
        // the lich's and the solar's options are all inline
        val expected = mapOf(
            "Lash" to 1, "Tail Swipe" to 2, "Pounce" to 18, "Necrotic Strike" to 1, "Arcane Prowl" to 2,
            "Onslaught" to 1, "Charging Horn" to 1, "Deathless Strike" to 1, "Guiding Light" to 4, "Blazing Light" to 2,
            "Fiery Rays" to 2, "Mind Jolt" to 2, "Mind Invasion" to 2, "Storm Bolt" to 1, "Glare" to 1,
        )

        // When
        val actual = shippedIds("monsters").mapNotNull { shipped<MonsterEntry>(it.toString()).monster.legendary }
            .flatMap { legendary -> legendary.played.map { (_, option) -> option.name } }
            .groupingBy { it }.eachCount()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sphinxes' arcane prowl tells its teleport and plays its claw alone`() {
        // Given: each sphinx's first legendary option teleports up to 30 feet before its Claw
        val sphinxes = listOf("srd52:monster/sphinx-of-lore", "srd52:monster/sphinx-of-valor")
        val expected = sphinxes.map { listOf(NotPlayedYet("legendary.actions.0.teleport", "teleport")) to "Arcane Prowl" }

        // When
        val actual = sphinxes.map { shipped<MonsterEntry>(it) }.map { sphinx ->
            sphinx.notPlayed.filter { it.at.endsWith(".teleport") } to sphinx.monster.legendary?.played?.single()?.second?.name
        }

        // Then
        assertEquals(expected, actual)
    }
}

/** A Mind Needle spell that costs the action and [cost], written with [keys] first: Wisdom DC 13 within 120 feet, 2d6 Psychic damage, half on a success. */
private fun aMindNeedle(keys: String = "", cost: String = "[action]") =
    "{ name: Mind Needle, ${keys}spell: true, activation: { cost: $cost, targeting: { creatures: 1, range: 120, side: enemy }, resolution: " +
        "{ kind: save, ability: wis, dc: { base: 13, add: [] }, damage: [{ amount: { dice: 2d6 }, type: psychic }], onSuccessDamage: half, " +
        "onFail: [], onSuccess: [] } } }"

/** Fire Rays, a spell attack that costs the action and throws three rays, +8 to hit within 120 feet for 2d6 Fire damage each. */
private const val FIRE_RAYS = "{ name: Fire Rays, activation: { cost: [action], projectiles: 3, targeting: { creatures: 1, range: 120, side: enemy }, " +
    "resolution: { kind: attack, attack: { type: spell, flatBonus: 8 }, damage: [{ amount: { dice: 2d6 }, type: fire }] } } }"

/** An Ice Knife spell attack that costs the action, +11 to hit within 60 feet for 1d10 Piercing damage. */
private const val AN_ICE_KNIFE = "{ name: Ice Knife, activation: { cost: [action], targeting: { creatures: 1, range: 60, side: enemy }, " +
    "resolution: { kind: attack, attack: { type: spell, flatBonus: 11 }, damage: [{ amount: { dice: 1d10 }, type: piercing }] } } }"
