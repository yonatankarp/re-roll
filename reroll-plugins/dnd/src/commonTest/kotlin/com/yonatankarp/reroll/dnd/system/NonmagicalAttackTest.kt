package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Passive.MagicalAttacks.Scope
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// A defence held only against nonmagical attacks: a goblin warrior made up with Slashing Resistance only against them,
// at 10 Hit Points, beside the fighter carrying only a longsword, so held in both hands (1d10 + 3 Slashing), rolled
// once with its Savage Attacker spent. A magic longsword is a longsword whose attacks are magical.

private val PLAYER = ActorId.PLAYER

private val MAGIC_LONGSWORD_ID = requireNotNull(ContentId.parse("test:item/magic-longsword"))
private val MAGIC_LONGSWORD = KnownAction.Id.Wielded(MAGIC_LONGSWORD_ID)
private val GREATSWORD = KnownAction.Id.Wielded(srdItem("greatsword"))
private val BLOWGUN = KnownAction.Id.Wielded(srdItem("blowgun"))

private val MAGIC_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER), SRD_ARMOUR,
            SRD_WEAPONS + (srdItem("greatsword") to SrdEquipment.greatsword) + (srdItem("blowgun") to SrdEquipment.blowgun) + (MAGIC_LONGSWORD_ID to magical(SrdEquipment.longsword)),
            SRD_SHIELDS, SRD_MONSTERS + MADE_UP_GOBLINS,
            items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

private val MAGIC_RULES = DndSystem(MAGIC_RULEBOOK)

private val MAGIC_DAGGER_ID = requireNotNull(ContentId.parse("test:item/magic-dagger"))

// A dagger whose attacks are magical: 1d4 Piercing, Finesse, Light, Thrown (20/60), Nick.
private val A_MAGIC_DAGGER = Weapon(
    Weapon.Category.Simple, Weapon.BaseDamage.Rolled(DiceExpression.of("1d4"), DamageType.Piercing),
    setOf(Weapon.Property.Finesse, Weapon.Property.Light, Weapon.Property.Thrown), Weapon.Range(20, 60), Weapon.Mastery.Nick,
    magical = true,
)

// The same rules, the magic longsword and a magic dagger needing attunement.
private val ATTUNED_RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_FIGHTER), SRD_ARMOUR,
        SRD_WEAPONS + (MAGIC_LONGSWORD_ID to magical(SrdEquipment.longsword)) + (MAGIC_DAGGER_ID to A_MAGIC_DAGGER),
        SRD_SHIELDS, SRD_MONSTERS + MADE_UP_GOBLINS,
        items = mapOf(
            MAGIC_LONGSWORD_ID to Item("Humming Longsword", null, null, attunement = true),
            MAGIC_DAGGER_ID to Item("Humming Dagger", null, null, attunement = true),
        ),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

private val ATTUNED_RULES = DndSystem(ATTUNED_RULEBOOK)

// The rules holding the SRD weapons of these [names], as the fixture copies them from the content.
private fun rulebookWithWeapons(names: List<String>): Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS + names.associate { srdItem(it) to SrdEquipment.weapons.getValue(it) },
            SRD_SHIELDS, SRD_MONSTERS, items = emptyMap(),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

private fun magical(weapon: Weapon) = Weapon(weapon.category, weapon.baseDamage, weapon.properties, null, weapon.mastery, magical = true)

private fun aGoblinResistingNonmagicalSlashing() = aGoblin(hp = 10, statBlock = testMonster("slash-resistant-to-nonmagical"))

// The fighter carrying [item] beside that goblin, with [effects] on it.
private fun theFighterWith(
    item: ContentId,
    effects: List<ActiveEffect> = emptyList(),
    magicalWith: Scope? = null,
    attuned: List<ContentId> = emptyList(),
) = anArena(
    thePlayer(SRD_FIGHTER, effects)
        .copy(usedThisTurn = listOf(SAVAGE_ATTACKER_MARK), inventory = Actor.Inventory(listOf(item), emptyList()), attuned = attuned)
        .let { fighter -> magicalWith?.let(fighter::magicalWith) ?: fighter } to Square(5, 5),
    aGoblinResistingNonmagicalSlashing() to Square(5, 4),
)

private fun swingWith(
    item: ContentId,
    action: KnownAction.Id,
    vararg faces: Int,
    effects: List<ActiveEffect> = emptyList(),
    magicalWith: Scope? = null,
    attuned: List<ContentId> = emptyList(),
    rules: DndSystem = MAGIC_RULES,
) = rules.runFrame(
    DndFrame.ApplyHit(PLAYER, action, GOBLIN, critical = false, Edge.None),
    theFighterWith(item, effects, magicalWith, attuned),
    ScriptedDice(faces.toList()),
).events

// The same creature, its species granting a trait that makes its attacks [with] that magical.
private fun Actor.magicalWith(with: Scope): Actor {
    val build = checkNotNull(build)
    val trait = Feature(featureId("magical-attacks"), "Magical Attacks", listOf(Passive.MagicalAttacks(with)), null, emptyList())
    val species = Species(build.species.id, build.species.speed, build.species.traits + trait)
    return copy(build = CharacterBuild.of(build.base, species, build.background, build.backgroundIncrease, build.levels).built())
}

class NonmagicalAttackTest {
    @Test
    fun `each attack is nonmagical but a spell's and a magic weapon's`() {
        // Given
        val expected = mapOf(
            "a plain longsword" to true, "a magic longsword" to false, "a dagger thrown" to true, "an unarmed strike" to true,
            "a stat block's own attack" to true, "a spell" to false,
        )
        val actions = mapOf(
            "a plain longsword" to LONGSWORD, "a magic longsword" to MAGIC_LONGSWORD, "a dagger thrown" to THROWN_DAGGER,
            "an unarmed strike" to UNARMED_STRIKE, "a stat block's own attack" to SCIMITAR, "a spell" to CAST_FIRE_BOLT,
        )
        val rulebook = MAGIC_RULEBOOK

        // When
        val actual = actions.mapValues { (_, action) -> action.isNonmagicalAttack(rulebook) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain longsword's hit is halved by a resistance to nonmagical slashing, rounded down`() {
        // Given: 7
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Slashing))

        // When
        val actual = swingWith(srdItem("longsword"), LONGSWORD, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic longsword's hit is dealt whole past a resistance to nonmagical slashing`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 7, DamageType.Slashing))

        // When
        val actual = swingWith(MAGIC_LONGSWORD_ID, MAGIC_LONGSWORD, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic longsword that needs attunement is dealt whole past the resistance by a fighter attuned to it`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 7, DamageType.Slashing))

        // When
        val actual = swingWith(MAGIC_LONGSWORD_ID, MAGIC_LONGSWORD, 4, attuned = listOf(MAGIC_LONGSWORD_ID), rules = ATTUNED_RULES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic longsword that needs attunement is halved by the resistance in a fighter's hands not attuned to it`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Slashing))

        // When
        val actual = swingWith(MAGIC_LONGSWORD_ID, MAGIC_LONGSWORD, 4, rules = ATTUNED_RULES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a magic dagger that needs attunement thrown by a fighter not attuned to it is a nonmagical attack`() {
        // Given
        val fighter = thePlayer(SRD_FIGHTER).copy(inventory = Actor.Inventory(listOf(MAGIC_DAGGER_ID), emptyList()))
        val expected = true

        // When
        val actual = fighter.attacksNonmagically(KnownAction.Id.Thrown(MAGIC_DAGGER_ID), ATTUNED_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a favor's dice a plain longsword's hit carries are dealt whole, as a spell's`() {
        // Given: the hit's 7 halved to 3, then the favor's 4 whole
        val favor = ActiveEffect(
            ActiveEffect.Source.of("test:favor"), PLAYER,
            ActiveEffect.What.Changes(Modifier.Favored(DiceExpression.of("1d4"), DamageType.Slashing)), ActiveEffect.Lasts.UntilEnded,
        )
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Slashing), damagedBy(GOBLIN, 4, DamageType.Slashing))

        // When
        val actual = swingWith(srdItem("longsword"), LONGSWORD, 4, 4, effects = listOf(favor))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain greatsword's graze is halved by a resistance to nonmagical slashing`() {
        // Given: the fighter's Strength modifier, 3, halved
        val expected = listOf(damagedBy(GOBLIN, 1, DamageType.Slashing))
        val fight = anArena(theFighterMastering("greatsword") to Square(5, 5), aGoblinResistingNonmagicalSlashing() to Square(5, 4))

        // When
        val actual = MAGIC_RULES.runFrame(DndFrame.MasteryMiss(PLAYER, GREATSWORD, GOBLIN), fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the likely damage of a plain longsword at a goblin resisting nonmagical slashing is halved`() {
        // Given: held in both hands with nothing else carried, 1d10 + 3 averages 8.5, halved and rounded down to 4,
        // against 8.5 whole for the magic longsword, each a twentieth more for Critical Hits
        val expected = listOf(4.0, 8.5).map { it * 1.05 }
        val rulebook = MAGIC_RULEBOOK

        // When
        val actual = listOf(srdItem("longsword") to LONGSWORD, MAGIC_LONGSWORD_ID to MAGIC_LONGSWORD).map { (item, action) ->
            val fight = theFighterWith(item)
            val fighter = fight.actors.getValue(PLAYER)
            val known = fighter.knownActions(rulebook).single { it.id == action }
            fight.likelyDamage(fighter, fight.actors.getValue(GOBLIN), known, rulebook, Reckoning.Sure)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each scope a passive makes magical covers its own attacks and no other`() {
        // Given: for each scope, the attacks left nonmagical
        val attacks = mapOf(
            "a plain longsword" to LONGSWORD, "a dagger thrown" to THROWN_DAGGER, "a shortbow" to SHORTBOW, "a blowgun" to BLOWGUN,
            "an unarmed strike" to UNARMED_STRIKE, "a stat block's own attack" to SCIMITAR,
        )
        val expected = mapOf(
            Scope.Weapons to setOf("an unarmed strike", "a stat block's own attack"),
            Scope.UnarmedStrike to setOf("a plain longsword", "a dagger thrown", "a shortbow", "a blowgun", "a stat block's own attack"),
            Scope.NaturalWeapons to setOf("a plain longsword", "a dagger thrown", "a shortbow", "a blowgun", "an unarmed strike"),
            Scope.Ammunition to setOf("a plain longsword", "a dagger thrown", "an unarmed strike", "a stat block's own attack"),
            Scope.BowArrows to setOf("a plain longsword", "a dagger thrown", "a blowgun", "an unarmed strike", "a stat block's own attack"),
        )
        val fighter = theFighterWith(srdItem("longsword")).actors.getValue(PLAYER)

        // When
        val actual = Scope.entries.associateWith { scope ->
            val bearer = fighter.magicalWith(scope)
            attacks.filterValues { bearer.attacksNonmagically(it, MAGIC_RULEBOOK) }.keys
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a passive making a bows arrows magical covers the longbow and shortbow and no loading weapon held in two hands`() {
        // Given: which of the SRD's ammunition weapons fire magical arrows, a bow being neither Loading nor one-handed
        val fired = listOf("shortbow", "longbow", "light-crossbow", "heavy-crossbow", "musket", "hand-crossbow", "pistol", "blowgun", "sling")
        val expected = setOf("shortbow", "longbow")
        val rulebook = rulebookWithWeapons(fired)
        val archer = theFighterWith(srdItem("longsword"), magicalWith = Scope.BowArrows).actors.getValue(PLAYER)

        // When
        val actual = fired.filterNot { archer.attacksNonmagically(KnownAction.Id.Wielded(srdItem(it)), rulebook) }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero without a passive making attacks magical attacks nonmagically but with a spell or a magic weapon`() {
        // Given
        val expected = mapOf(LONGSWORD to true, UNARMED_STRIKE to true, MAGIC_LONGSWORD to false, CAST_FIRE_BOLT to false)
        val fighter = theFighterWith(srdItem("longsword")).actors.getValue(PLAYER)

        // When
        val actual = expected.keys.associateWith { fighter.attacksNonmagically(it, MAGIC_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain longsword's hit by a hero whose weapon attacks are magical is dealt whole past a resistance to nonmagical slashing`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 7, DamageType.Slashing))

        // When
        val actual = swingWith(srdItem("longsword"), LONGSWORD, 4, magicalWith = Scope.Weapons)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain longsword's hit by a hero whose unarmed strikes alone are magical is still halved`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 3, DamageType.Slashing))

        // When
        val actual = swingWith(srdItem("longsword"), LONGSWORD, 4, magicalWith = Scope.UnarmedStrike)

        // Then
        assertEquals(expected, actual)
    }
}
