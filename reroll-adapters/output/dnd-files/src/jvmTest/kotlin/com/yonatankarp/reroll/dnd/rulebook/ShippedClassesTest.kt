package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.EVOKER
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.LIFE_DOMAIN
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.THIEF
import com.yonatankarp.reroll.dnd.character.WARLOCK
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.equipment.SrdEquipment
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.yaml.seen
import kotlin.test.Test
import kotlin.test.assertEquals

// The classes of a run of the goblin ambush play as the rules are tested with them, where both hold the same thing.
// The fixtures keep only what the rules read: the classes read grant every feature the content prints, and offer every
// spell and fighting style that plays.
class ShippedClassesTest {
    private val tested = listOf(FIGHTER, ROGUE, CLERIC, WIZARD)
    private val firstLevels = (1..3).map(Level::of)
    private val everyLevel = (1..20).map(Level::of)

    private fun read(characterClass: CharacterClass) = requireNotNull(goblinAmbushRulebook.characterClass(characterClass.id))

    // What [characterClass] asks at its first three levels, a fighting style by the ids of its feats and a variant by
    // its feature's id.
    private fun asked(characterClass: CharacterClass) = firstLevels.map { level ->
        characterClass.choicesAt(level).map { choice ->
            when (choice) {
                is CharacterClass.Choice.FightingStyle -> "fighting style" to choice.feats.map { it.id.toString() }
                is CharacterClass.Choice.Variant -> "variant" to choice.feature.id.toString()
                is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise, is CharacterClass.Choice.Cantrips,
                is CharacterClass.Choice.Spells, is CharacterClass.Choice.WeaponMastery, CharacterClass.Choice.Subclass,
                is CharacterClass.Choice.Invocations, is CharacterClass.Choice.SpellsFrom, is CharacterClass.Choice.GeneralFeat,
                is CharacterClass.Choice.AbilityIncrease,
                -> choice
            }
        }
    }

    // What the features [characterClass] grants at [levels] do, each of those named [among].
    private fun granted(characterClass: CharacterClass, levels: List<Level>, among: CharacterClass = characterClass) =
        levels.map { level ->
            val named = among.grantsAt(level).map { it.id }
            characterClass.grantsAt(level).filter { it.id in named }.map { seen(it) }
        }

    @Test
    fun `the rogue cleric and wizard ask at their first three levels what the rules are tested with them asking`() {
        // Given
        val expected = listOf(ROGUE, CLERIC, WIZARD).map(::asked)

        // When
        val actual = listOf(ROGUE, CLERIC, WIZARD).map { asked(read(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter offers every fighting style feat the content prints where the rules are tested with two`() {
        // Given
        val styles = listOf("archery", "defense", "great-weapon-fighting", "two-weapon-fighting").map { "srd52:feat/$it" }
        val expected = asked(FIGHTER).map { level ->
            level.map { if (it == "fighting style" to listOf("srd52:feat/defense", "srd52:feat/two-weapon-fighting")) "fighting style" to styles else it }
        }

        // When
        val actual = asked(read(FIGHTER))

        // Then
        assertEquals(expected, actual)
    }

    // What each variant of [characterClass]'s Fighting Style asks at level 2, where it asks anything: a fighting style by
    // its id and its feats' ids, spells by their id and how many.
    private fun fightingStyleAsks(characterClass: String) = goblinAmbushRulebook.everyClass
        .single { it.id.content.toString() == "srd52:class/$characterClass" }.choicesAt(Level.of(2))
        .filterIsInstance<CharacterClass.Choice.Variant>().single().asks.map { (variant, asks) ->
            variant.id to asks.map { choice ->
                when (choice) {
                    is CharacterClass.Choice.FightingStyle -> "${choice.id} of ${choice.feats.map { it.id.toString() }}"
                    is CharacterClass.Choice.SpellsFrom -> "${choice.id}, ${choice.count} of them"
                    CharacterClass.Choice.Subclass, is CharacterClass.Choice.Cantrips, is CharacterClass.Choice.Spells,
                    is CharacterClass.Choice.Skills, is CharacterClass.Choice.Expertise,
                    is CharacterClass.Choice.WeaponMastery, is CharacterClass.Choice.Variant,
                    is CharacterClass.Choice.Invocations, is CharacterClass.Choice.GeneralFeat,
                    is CharacterClass.Choice.AbilityIncrease,
                    -> choice.toString()
                }
            }
        }

    // The class of the goblin ambush's content named [name].
    private fun shipped(name: String) = goblinAmbushRulebook.everyClass.single { it.id.content.toString() == "srd52:class/$name" }

    @Test
    fun `the paladin's and ranger's fighting style variants ask for every fighting style feat printed or two cantrips`() {
        // Given
        val styles = listOf("archery", "defense", "great-weapon-fighting", "two-weapon-fighting").map { "srd52:feat/$it" }
        val expected = listOf("paladin" to "blessed-warrior", "ranger" to "druidic-warrior").map { (characterClass, warrior) ->
            val variant = "variant:srd52:feature/$characterClass-fighting-style"
            listOf("feat" to listOf("$variant:feat-fighting-style of $styles"), warrior to listOf("$variant:$warrior-cantrips, 2 of them"))
        }

        // When
        val actual = listOf("paladin", "ranger").map(::fightingStyleAsks)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the blessed warrior's cantrips are the cleric's and the druidic warrior's the druid's`() {
        // Given
        val expected = listOf("cleric", "druid").map { name -> shipped(name).spellList.filter { it.level.isCantrip }.map { it.id } }

        // When
        val actual = listOf("paladin", "ranger").map { name ->
            shipped(name).choicesAt(Level.of(2)).filterIsInstance<CharacterClass.Choice.Variant>().single().asks.values.flatten()
                .filterIsInstance<CharacterClass.Choice.SpellsFrom>().single().from.map { it.id }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each class grants at its first three levels every feature the rules are tested with it granting`() {
        // Given
        val expected = listOf(FIGHTER, CLERIC, WIZARD).map { granted(it, firstLevels) } + listOf(granted(ROGUE, firstLevels.take(2)))

        // When
        val actual = listOf(FIGHTER, CLERIC, WIZARD).map { granted(read(it), firstLevels, it) } +
            listOf(granted(read(ROGUE), firstLevels.take(2), ROGUE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each class keeps at every level the scaling numbers the rules are tested with`() {
        // Given
        val expected = tested.map { characterClass -> everyLevel.map(characterClass::scalingAt) }

        // When
        val actual = tested.map { characterClass ->
            everyLevel.map { level -> read(characterClass).scalingAt(level).filterKeys { it in characterClass.scalingAt(level) } }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each subclass grants by level three every feature the rules are tested with it granting`() {
        // Given
        val subclasses = listOf(FIGHTER to CHAMPION, ROGUE to THIEF, CLERIC to LIFE_DOMAIN, WIZARD to EVOKER)
        val expected = subclasses.map { (_, subclass) -> subclass.id to subclass.featuresTo(Level.of(3)).map { seen(it) } }

        // When
        val actual = subclasses.map { (characterClass, tested) ->
            val named = tested.featuresTo(Level.of(3)).map { it.id }
            read(characterClass).subclasses.single()
                .let { it.id to it.featuresTo(Level.of(3)).filter { feature -> feature.id in named }.map { feature -> seen(feature) } }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each spell list holds the spells the rules are tested with in the content's order`() {
        // Given
        val expected = tested.map { characterClass -> characterClass.spellList.map { it.id } }

        // When
        val actual = tested.map { characterClass ->
            read(characterClass).spellList.map { it.id }.filter { id -> characterClass.spellList.any { it.id == id } }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each class has the hit die saving throws slots casting and tools the rules are tested with`() {
        // Given
        val classes = tested + WARLOCK
        val expected = classes.map { listOf(it.hitDie, it.savingThrows, it.levels, it.pactMagic, it.spellcastingAbility, it.tools, it.priority) }

        // When
        val actual = classes.map { read(it) }
            .map { listOf(it.hitDie, it.savingThrows, it.levels, it.pactMagic, it.spellcastingAbility, it.tools, it.priority) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each class trains with the weapons armour and shields the rules are tested with it training`() {
        // Given
        val weapons = SrdEquipment.weapons.values
        val armour = listOf(SrdEquipment.leatherArmor, SrdEquipment.scaleMail, SrdEquipment.chainMail, SrdEquipment.plateArmor)
        val expected = tested.map { characterClass ->
            weapons.map(characterClass.weaponTraining::covers) + armour.map(characterClass.armorTraining::covers) +
                characterClass.armorTraining.shields
        }

        // When
        val actual = tested.map(::read).map { characterClass ->
            weapons.map(characterClass.weaponTraining::covers) + armour.map(characterClass.armorTraining::covers) +
                characterClass.armorTraining.shields
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard keeps the spellbook the rules are tested with at every level`() {
        // Given
        val expected = WIZARD.spellbook

        // When
        val actual = read(WIZARD).spellbook

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric keeps no spellbook`() {
        // Given
        val expected = CLERIC.spellbook

        // When
        val actual = read(CLERIC).spellbook

        // Then
        assertEquals(expected, actual)
    }
}
