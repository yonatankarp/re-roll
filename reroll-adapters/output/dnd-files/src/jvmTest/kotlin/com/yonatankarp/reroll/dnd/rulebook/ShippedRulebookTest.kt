package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.offered
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.system.SRD_ARMOUR
import com.yonatankarp.reroll.dnd.system.SRD_CLERIC
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_MONSTERS
import com.yonatankarp.reroll.dnd.system.SRD_ROGUE
import com.yonatankarp.reroll.dnd.system.SRD_SHIELDS
import com.yonatankarp.reroll.dnd.system.SRD_WEAPONS
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.yaml.ACreature
import com.yonatankarp.reroll.dnd.yaml.DamageSeen
import com.yonatankarp.reroll.dnd.yaml.seen
import kotlin.test.Test
import kotlin.test.assertEquals

// A run of the goblin ambush is played on a rulebook holding what the rules are tested with, where both hold it.
class ShippedRulebookTest {
    private val tested = listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD)

    // A pregen's build as the rules read it: its scores, species, background, increase, and each level's class and
    // picks other than spells, a variant by its name.
    private fun built(pregen: Pregen): List<Any> = with(pregen.build) {
        val picks = { level: CharacterBuild.LevelEntry ->
            level.answers.filter { answer ->
                when (answer) {
                    is CharacterBuild.Answer.Spells -> false
                    is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Abilities,
                    is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.WeaponMastery,
                    is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.SpellAbility,
                    is CharacterBuild.Answer.Invocation,
                    -> true
                }
            }.map(::seen)
        }
        listOf(base, species.id, background.id, backgroundIncrease, levels.map { it.characterClass.id to picks(it) })
    }

    @Test
    fun `the goblin ambush and the haunted house each play`() {
        // Given
        val expected = listOf(true, true)

        // When
        val actual = listOf("goblin-ambush", "haunted-house").map { assembledShipped(it) is Assembled.Built }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pregens are those the rules are tested with in the content's order each named and equipped as they are`() {
        // Given
        val expected = tested.map { Triple(it.id, it.name, it.equipment) }

        // When
        val actual = goblinAmbushRulebook.pregens.map { Triple(it.id, it.name, it.equipment) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pregen is played as the hero its content names`() {
        // Given
        val expected = listOf("Dara Wynn", "Hollis Brand", "Nell Tanner", "Corin Vale")

        // When
        val actual = goblinAmbushRulebook.pregens.map { it.hero }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pregen's build picks what the rules are tested with it picking, its spells aside`() {
        // Given
        val expected = tested.map(::built)

        // When
        val actual = goblinAmbushRulebook.pregens.map(::built)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each pregen learns the spells its content lists, those the rules don't cast kept for the story`() {
        // Given
        val expected = listOf(
            listOf("sacred-flame", "guidance", "light", "bless", "cure-wounds", "healing-word", "guiding-bolt", "spare-the-dying"),
            emptyList(),
            emptyList(),
            listOf("fire-bolt", "ray-of-frost", "light", "magic-missile", "shield", "sleep", "mage-armor"),
        ).map { names -> names.map { "srd52:spell/$it" } }

        // When
        val actual = goblinAmbushRulebook.pregens.map { pregen ->
            pregen.build.levels.flatMap { it.answers }.flatMap { answer ->
                when (answer) {
                    is CharacterBuild.Answer.Spells -> answer.spells.map { it.id.toString() }
                    is CharacterBuild.Answer.Skills, is CharacterBuild.Answer.Expertise, is CharacterBuild.Answer.Abilities,
                    is CharacterBuild.Answer.Feats, is CharacterBuild.Answer.Subclass, is CharacterBuild.Answer.WeaponMastery,
                    is CharacterBuild.Answer.Variant, is CharacterBuild.Answer.Lineage, is CharacterBuild.Answer.SpellAbility,
                    is CharacterBuild.Answer.Invocation,
                    -> emptyList()
                }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pregen offered cantrips is not offered one it learned for the story`() {
        // Given
        val wizard = goblinAmbushRulebook.pregens.single { it.id.toString() == "srd52:pregen/wizard" }.build
        val expected = listOf(
            "acid-splash", "chill-touch", "dancing-lights", "minor-illusion", "poison-spray", "shocking-grasp", "true-strike",
            "elementalism", "mage-hand", "mending", "message", "prestidigitation",
        ).map { "srd52:spell/$it" }

        // When
        val actual = wizard.offered(CharacterClass.Choice.Cantrips(1), wizard.levels.first().characterClass, Level.of(4), emptyMap())
            .map { pick ->
                when (pick) {
                    is Pick.LearnedSpell -> pick.spell.id.toString()
                    is Pick.Subclass, is Pick.Proficiency, is Pick.Expertise, is Pick.Mastery, is Pick.FightingStyle,
                    is Pick.Variant,
                    is Pick.Invocation, is Pick.GeneralFeat, is Pick.Increase,
                    -> pick.toString()
                }
            }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the items the rules are tested with are named and priced as they are`() {
        // Given
        val expected = SrdItems.catalogue.map { (id, item) -> Triple(id, item.name, item.cost) }

        // When
        val actual = SrdItems.catalogue.keys.map { id -> requireNotNull(goblinAmbushRulebook.item(id)).let { Triple(id, it.name, it.cost) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the potion of healing heals what the rules are tested with it healing`() {
        // Given
        val expected = SrdItems.potionHealing.doubledAverage(ACreature)

        // When
        val actual = goblinAmbushRulebook.item(SrdItems.potionOfHealing)?.healing?.doubledAverage(ACreature)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the armour weapons and shield the pregens start with are what the rules are tested with`() {
        // Given
        val expected = listOf(
            SRD_ARMOUR.mapValues { (_, armor) -> armor.seen() },
            SRD_WEAPONS.mapValues { (_, weapon) -> weapon.seen() },
            SRD_SHIELDS.mapValues { (_, shield) -> shield.bonus },
        )

        // When
        val actual = listOf(
            SRD_ARMOUR.mapValues { (id, _) -> goblinAmbushRulebook.armor(id)?.seen() },
            SRD_WEAPONS.mapValues { (id, _) -> goblinAmbushRulebook.weapon(id)?.seen() },
            SRD_SHIELDS.mapValues { (id, _) -> goblinAmbushRulebook.shield(id)?.bonus },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the monsters the encounters field have the stat blocks the rules are tested with`() {
        // Given
        val expected = SRD_MONSTERS.mapValues { (_, monster) -> seen(monster) }

        // When
        val actual = SRD_MONSTERS.mapValues { (id, _) -> goblinAmbushRulebook.monster(id)?.let(::seen) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with an action left out is in the rulebook with its claw and its spell attack at their places`() {
        // Given: the green hag's Claw and Ray of Sickness, around its Invisibility, which is left out
        val expected = listOf(KnownAction.Id.Printed(0), KnownAction.Id.Printed(2))

        // When
        val actual = goblinAmbushRulebook.monster(Monster.Id(id("srd52:monster/green-hag")))?.stats()?.actions?.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    // The first attack [id]'s stat block prints: its occasion, its damage then, and its printed damage otherwise.
    private fun occasionOf(id: String): Triple<Monster.Action.Occasional.On?, List<DamageSeen>?, List<DamageSeen>> {
        val monster = requireNotNull(goblinAmbushRulebook.monster(Monster.Id(id(id))))
        val first = monster.actions.first()
        val stats = monster.stats()
        return Triple(first.occasional?.on, first.occasional?.damage?.map { it.seen(stats) }, first.attack.damage.map { it.seen(stats) })
    }

    @Test
    fun `the blood hawk's beak deals 1d8 plus 2 piercing against a bloodied target and 1d4 plus 2 otherwise as printed`() {
        // Given
        val expected = Triple(
            Monster.Action.Occasional.On.BloodiedTarget,
            listOf(DamageSeen(DamageType.Piercing, listOf(8), 3)),
            listOf(DamageSeen(DamageType.Piercing, listOf(4), 3)),
        )

        // When
        val actual = occasionOf("srd52:monster/blood-hawk")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chimera's bite deals 4d6 plus 4 piercing with advantage and 2d6 plus 4 otherwise as printed`() {
        // Given
        val expected = Triple(
            Monster.Action.Occasional.On.Advantage,
            listOf(DamageSeen(DamageType.Piercing, listOf(6, 6, 6, 6), 8)),
            listOf(DamageSeen(DamageType.Piercing, listOf(6, 6), 6)),
        )

        // When
        val actual = occasionOf("srd52:monster/chimera")

        // Then
        assertEquals(expected, actual)
    }
}
