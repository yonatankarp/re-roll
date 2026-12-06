package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.Skill.Acrobatics
import com.yonatankarp.reroll.dnd.ability.Skill.AnimalHandling
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.Deception
import com.yonatankarp.reroll.dnd.ability.Skill.History
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Intimidation
import com.yonatankarp.reroll.dnd.ability.Skill.Investigation
import com.yonatankarp.reroll.dnd.ability.Skill.Medicine
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.Skill.Religion
import com.yonatankarp.reroll.dnd.ability.Skill.SleightOfHand
import com.yonatankarp.reroll.dnd.ability.Skill.Stealth
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Answer.Abilities.Cap
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.IncreaseOutOfRange
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.IncreaseOutsideBackground
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.NoLevelData
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.NoLevels
import com.yonatankarp.reroll.dnd.character.CharacterBuild.Finding.TooManyLevels
import com.yonatankarp.reroll.dnd.character.CharacterBuild.LevelEntry
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.spellcasting.FULL_CASTER
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.dnd.spellcasting.slots
import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d7.ts (deriveStats' abilities, maxHp, slots,
// classLevels, savingThrows and skills; buildAbilities; CharacterBuildSchema's issues; deriveStats' throw for a level
// a class has no data for).
class CharacterBuildTest {
    private class Row(val label: String, val build: CharacterBuild.Result, val expected: Derived)

    private class Raised(val label: String, val build: CharacterBuild.Result, val expected: List<Int>)

    private class Refused(val label: String, val build: CharacterBuild.Result, val expected: List<Finding>)

    @Test
    fun thePregensAndTheCharactersOfFirstOptionsDeriveWhatTheTypeScriptGameDerivesAtLevelsOneToThree() {
        // Given
        val fighterSkills = setOf(Athletics, Intimidation, Perception, Survival, Insight)
        val rogueSkills = setOf(SleightOfHand, Stealth, Perception, Acrobatics, Deception, Investigation, Insight)
        val clericSkills = setOf(Insight, Religion, Medicine, Persuasion, Perception)
        val wizardSkills = setOf(Arcana, History, Investigation, Insight, Perception)
        val fighterScores = listOf(17, 13, 15, 8, 12, 10)
        val rogueScores = listOf(8, 17, 14, 12, 14, 10)
        val clericScores = listOf(13, 10, 14, 8, 17, 13)
        val wizardScores = listOf(8, 14, 14, 17, 12, 10)
        val createdScores = listOf(15, 14, 13, 14, 11, 8)
        val createdRogueSkills = setOf(Insight, Religion, Acrobatics, Athletics, Deception, Intimidation)
        val str = setOf(Strength, Constitution)
        val dex = setOf(Dexterity, Intelligence)
        val wis = setOf(Wisdom, Charisma)
        val int = setOf(Intelligence, Wisdom)
        val none = SpellSlots.None
        val table = listOf(
            Row("fighter 1", fighterPregen(1), derived(fighterScores, 12, none, FIGHTER, 1, str, fighterSkills)),
            Row("fighter 2", fighterPregen(2), derived(fighterScores, 20, none, FIGHTER, 2, str, fighterSkills)),
            Row("fighter 3", fighterPregen(3), derived(fighterScores, 28, none, FIGHTER, 3, str, fighterSkills)),
            Row("rogue 1", roguePregen(1), derived(rogueScores, 10, none, ROGUE, 1, dex, rogueSkills)),
            Row("rogue 2", roguePregen(2), derived(rogueScores, 17, none, ROGUE, 2, dex, rogueSkills)),
            Row("rogue 3", roguePregen(3), derived(rogueScores, 24, none, ROGUE, 3, dex, rogueSkills)),
            Row("cleric 1", clericPregen(1), derived(clericScores, 10, slots(2), CLERIC, 1, wis, clericSkills)),
            Row("cleric 2", clericPregen(2), derived(clericScores, 17, slots(3), CLERIC, 2, wis, clericSkills)),
            Row("cleric 3", clericPregen(3), derived(clericScores, 24, slots(4, 2), CLERIC, 3, wis, clericSkills)),
            Row("wizard 1", wizardPregen(1), derived(wizardScores, 8, slots(2), WIZARD, 1, int, wizardSkills)),
            Row("wizard 2", wizardPregen(2), derived(wizardScores, 14, slots(3), WIZARD, 2, int, wizardSkills)),
            Row("wizard 3", wizardPregen(3), derived(wizardScores, 20, slots(4, 2), WIZARD, 3, int, wizardSkills)),
            Row(
                "created fighter 1", createdFighter(1),
                derived(createdScores, 11, none, FIGHTER, 1, str, setOf(Insight, Religion, Acrobatics, AnimalHandling)),
            ),
            Row(
                "created fighter 3", createdFighter(3),
                derived(createdScores, 25, none, FIGHTER, 3, str, setOf(Insight, Religion, Acrobatics, AnimalHandling)),
            ),
            Row(
                "created rogue 1", createdRogue(1),
                derived(createdScores, 9, none, ROGUE, 1, dex, createdRogueSkills),
            ),
            Row(
                "created rogue 3", createdRogue(3),
                derived(createdScores, 21, none, ROGUE, 3, dex, createdRogueSkills),
            ),
            Row(
                "created cleric 1", createdCleric(1),
                derived(createdScores, 9, slots(2), CLERIC, 1, wis, setOf(Insight, Religion, History, Medicine)),
            ),
            Row(
                "created cleric 3", createdCleric(3),
                derived(createdScores, 21, slots(4, 2), CLERIC, 3, wis, setOf(Insight, Religion, History, Medicine)),
            ),
            Row(
                "created wizard 1", createdWizard(1),
                derived(createdScores, 7, slots(2), WIZARD, 1, int, setOf(Insight, Religion, Arcana, History)),
            ),
            Row(
                "created wizard 3", createdWizard(3),
                derived(createdScores, 17, slots(4, 2), WIZARD, 3, int, setOf(Insight, Religion, Arcana, History)),
            ),
        )
        val expected = table.map { it.label to it.expected }

        // When
        val actual = table.map { it.label to it.build.built().derived() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aMulticlassBuildCountsEachClassAndTakesSavesFromTheFirstAndSlotsFromTheTableOrTheLastCaster() {
        // Given
        val scores = listOf(13, 10, 14, 8, 17, 13)
        val wis = setOf(Wisdom, Charisma)
        val origin = setOf(Insight, Religion)
        val clericSkills = origin + setOf(Medicine, Persuasion, Perception)
        val first = level(CLERIC, skills(Medicine, Persuasion), skills(Perception))
        fun cleric(vararg rest: LevelEntry) = clericOrigin(listOf(first) + rest)
        val table = listOf(
            Row(
                "cleric 1, wizard 2", cleric(level(WIZARD), level(WIZARD)),
                Derived(scores, 22, slots(4, 2), classLevels(CLERIC to 1, WIZARD to 2), wis, clericSkills),
            ),
            Row(
                "cleric 1, fighter 1, cleric 1: one caster, its own slots", cleric(level(FIGHTER), level(CLERIC)),
                Derived(scores, 25, slots(3), classLevels(CLERIC to 2, FIGHTER to 1), wis, clericSkills),
            ),
            Row(
                "cleric 1, fighter 1, wizard 1: a class without slots is no caster",
                cleric(level(FIGHTER), level(WIZARD)),
                Derived(scores, 24, slots(3), classLevels(CLERIC to 1, FIGHTER to 1, WIZARD to 1), wis, clericSkills),
            ),
            Row(
                "cleric 2, fighter 1: the slots outlast a level without", cleric(level(CLERIC), level(FIGHTER)),
                Derived(scores, 25, slots(3), classLevels(CLERIC to 2, FIGHTER to 1), wis, clericSkills),
            ),
            Row(
                "cleric 1, paladin 3", cleric(level(PALADIN), level(PALADIN), level(PALADIN)),
                Derived(scores, 34, slots(4, 2), classLevels(CLERIC to 1, PALADIN to 3), wis, clericSkills),
            ),
            Row(
                "paladin 2, ranger 2", clericOrigin(levels(PALADIN, 2) + levels(RANGER, 2)),
                Derived(scores, 36, slots(3), classLevels(PALADIN to 2, RANGER to 2), wis, origin),
            ),
            Row(
                "rogue 1, wizard 1, a skill answered twice",
                clericOrigin(listOf(level(ROGUE, skills(Stealth, Insight)), level(WIZARD, skills(Arcana, Stealth)))),
                Derived(
                    scores, 16, slots(2), classLevels(ROGUE to 1, WIZARD to 1),
                    setOf(Dexterity, Intelligence), origin + setOf(Stealth, Arcana),
                ),
            ),
            Row(
                "cleric 1, warlock 2: Pact Magic is no caster for the table, so the last slots",
                cleric(*levels(WARLOCK, 2).toTypedArray()),
                Derived(scores, 24, slots(2), classLevels(CLERIC to 1, WARLOCK to 2), wis, clericSkills),
            ),
            Row(
                "warlock 2, cleric 1", clericOrigin(levels(WARLOCK, 2) + level(CLERIC)),
                Derived(scores, 24, slots(2), classLevels(WARLOCK to 2, CLERIC to 1), wis, origin),
            ),
            Row(
                "warlock 1", clericOrigin(levels(WARLOCK, 1)),
                Derived(scores, 10, slots(1), classLevels(WARLOCK to 1), wis, origin),
            ),
            Row(
                "warlock 3", clericOrigin(levels(WARLOCK, 3)),
                Derived(scores, 24, slots(0, 2), classLevels(WARLOCK to 3), wis, origin),
            ),
            Row(
                "cleric 1, wizard 1, warlock 2: the table without the warlock",
                cleric(level(WIZARD), *levels(WARLOCK, 2).toTypedArray()),
                Derived(scores, 30, slots(3), classLevels(CLERIC to 1, WIZARD to 1, WARLOCK to 2), wis, clericSkills),
            ),
            Row(
                "cleric 1, warlock 3: the warlock's slots, the last any level gave",
                cleric(*levels(WARLOCK, 3).toTypedArray()),
                Derived(scores, 31, slots(0, 2), classLevels(CLERIC to 1, WARLOCK to 3), wis, clericSkills),
            ),
            Row(
                "paladin 2, warlock 1", clericOrigin(levels(PALADIN, 2) + levels(WARLOCK, 1)),
                Derived(scores, 27, slots(1), classLevels(PALADIN to 2, WARLOCK to 1), wis, origin),
            ),
            Row(
                "sorcerer 1, warlock 5", clericOrigin(levels(SORCERER, 1) + levels(WARLOCK, 5)),
                Derived(
                    scores, 43, slots(0, 0, 2), classLevels(SORCERER to 1, WARLOCK to 5), setOf(Constitution, Charisma),
                    origin,
                ),
            ),
            Row(
                "cleric 20", cleric(*levels(CLERIC, 19).toTypedArray()),
                Derived(scores, 143, FULL_CASTER.last(), classLevels(CLERIC to 20), wis, clericSkills),
            ),
            Row(
                "cleric 10, paladin 10", cleric(*(levels(CLERIC, 9) + levels(PALADIN, 10)).toTypedArray()),
                Derived(
                    scores, 153, slots(4, 3, 3, 3, 2, 1, 1, 1), classLevels(CLERIC to 10, PALADIN to 10), wis,
                    clericSkills,
                ),
            ),
        )
        val expected = table.map { it.label to it.expected }

        // When
        val actual = table.map { it.label to it.build.built().derived() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theConstitutionModifierCountsAtEveryLevelAndCanBringHitPointsBelowOne() {
        // Given
        fun withCon(con: Int, levels: List<LevelEntry>) =
            clericOrigin(levels, base = abilityScores(13, 10, con, 8, 15, 12))
        val table = listOf(
            Triple("wizard 3 with CON 3", withCon(3, levels(WIZARD, 3)), 2),
            Triple("wizard 3 with CON 1", withCon(1, levels(WIZARD, 3)), -1),
            Triple("fighter 2 with CON 20", withCon(20, levels(FIGHTER, 2)), 26),
            Triple(
                "fighter 2 with CON 14 raised to 16 at level 2",
                withCon(14, listOf(level(FIGHTER), level(FIGHTER, increase(Constitution to 2)))),
                22,
            ),
        )
        val expected = table.map { (label, _, hp) -> label to hp }

        // When
        val actual = table.map { (label, build, _) -> label to build.built().maxHp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun increasesRaiseScoresUpToTheirCapInOrderAndNeverLowerOne() {
        // Given
        val base = intArrayOf(15, 13, 14, 8, 12, 10)
        fun scores(vararg changes: Pair<Ability, Int>): AbilityScores {
            val values = base.copyOf()
            changes.forEach { (ability, score) -> values[ability.ordinal] = score }
            return abilityScores(values[0], values[1], values[2], values[3], values[4], values[5])
        }
        fun raised(vararg changes: Pair<Ability, Int>): List<Int> = scores(*changes).values()
        fun strengthPlus2(strength: Int, vararg levels: LevelEntry) = buildOf(
            scores(Strength to strength),
            increase = mapOf(Strength to 2),
            levels = levels.toList().ifEmpty { listOf(level(FIGHTER)) },
        )
        val table = listOf(
            Raised("no increase", buildOf(scores()), raised()),
            Raised(
                "background +2 STR +1 CON", buildOf(scores(), increase = mapOf(Strength to 2, Constitution to 1)),
                raised(Strength to 17, Constitution to 15),
            ),
            Raised(
                "background +1 to three",
                buildOf(scores(), increase = mapOf(Strength to 1, Dexterity to 1, Constitution to 1)),
                raised(Strength to 16, Dexterity to 14, Constitution to 15),
            ),
            Raised("19 +2 by the background stops at 20", strengthPlus2(19), raised(Strength to 20)),
            Raised("20 +2 by the background stays 20", strengthPlus2(20), raised(Strength to 20)),
            Raised("22 +2 by the background is not lowered", strengthPlus2(22), raised(Strength to 22)),
            Raised(
                "19 +2 by the background then +1 up to 30",
                strengthPlus2(19, level(FIGHTER, increase(Strength to 1, cap = Cap.Thirty))),
                raised(Strength to 21),
            ),
            Raised(
                "19 +2 by the background then +1 up to 20",
                strengthPlus2(19, level(FIGHTER, increase(Strength to 1))),
                raised(Strength to 20),
            ),
            Raised(
                "29 +2 up to 30",
                buildOf(
                    scores(Strength to 29),
                    levels = listOf(level(FIGHTER, increase(Strength to 2, cap = Cap.Thirty))),
                ),
                raised(Strength to 30),
            ),
            Raised(
                "15 +2 at level 1, then +2 and +1 at level 2",
                buildOf(
                    scores(Charisma to 15),
                    levels = listOf(
                        level(FIGHTER, increase(Charisma to 2)),
                        level(FIGHTER, increase(Charisma to 2), increase(Charisma to 1)),
                    ),
                ),
                raised(Charisma to 20),
            ),
            Raised(
                "20 +1 up to 30, then +1 up to 20 does not lower the 21",
                buildOf(
                    scores(Wisdom to 20),
                    levels = listOf(
                        level(FIGHTER, increase(Wisdom to 1, cap = Cap.Thirty)),
                        level(FIGHTER, increase(Wisdom to 1)),
                    ),
                ),
                raised(Wisdom to 21),
            ),
            Raised(
                "+1 to all six",
                buildOf(
                    scores(),
                    levels = listOf(
                        level(FIGHTER, increase(*Ability.entries.map { it to 1 }.toTypedArray())),
                    ),
                ),
                raised(
                    Strength to 16, Dexterity to 14, Constitution to 15,
                    Intelligence to 9, Wisdom to 13, Charisma to 11,
                ),
            ),
            Raised("a skills answer", buildOf(scores(), levels = listOf(level(FIGHTER, skills(Arcana)))), raised()),
            Raised(
                "1 +2", buildOf(scores(Intelligence to 1), SAGE, mapOf(Intelligence to 2)),
                raised(Intelligence to 3),
            ),
        )
        val expected = table.map { it.label to it.expected }

        // When
        val actual = table.map { it.label to it.build.built().abilities.values() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aBuildThatCannotBeIsRefusedWithEverythingWrongInOrder() {
        // Given
        val oneLevel = characterClass("test:class/one-level", levels = mapOf(Level.of(1) to SpellSlots.None))
        val firstAndThird = characterClass(
            "test:class/first-and-third",
            levels = mapOf(Level.of(1) to SpellSlots.None, Level.of(3) to SpellSlots.None),
        )
        val table = listOf(
            Refused("no levels", buildOf(levels = emptyList()), listOf(NoLevels)),
            Refused("21 levels", buildOf(levels = levels(FIGHTER, 21)), listOf(TooManyLevels(21))),
            Refused(
                "21 levels of a class with only a first",
                buildOf(levels = levels(oneLevel, 21)),
                listOf(TooManyLevels(21)) + (2..20).map { NoLevelData(oneLevel.id, Level.of(it)) },
            ),
            Refused(
                "a background increase of 0", buildOf(increase = mapOf(Strength to 0)),
                listOf(IncreaseOutOfRange(Strength, 0)),
            ),
            Refused(
                "a background increase of 3", buildOf(increase = mapOf(Constitution to 3)),
                listOf(IncreaseOutOfRange(Constitution, 3)),
            ),
            Refused(
                "a background increase outside the background",
                buildOf(increase = mapOf(Intelligence to 2, Constitution to 1)),
                listOf(IncreaseOutsideBackground(Intelligence)),
            ),
            Refused(
                "first, middle and last abilities wrong in the background increase",
                buildOf(increase = mapOf(Charisma to -1, Strength to 3, Wisdom to 1, Intelligence to 2)),
                listOf(
                    IncreaseOutOfRange(Strength, 3), IncreaseOutOfRange(Charisma, -1),
                    IncreaseOutsideBackground(Intelligence), IncreaseOutsideBackground(Wisdom),
                    IncreaseOutsideBackground(Charisma),
                ),
            ),
            Refused(
                "an answered increase of 3, and one of 0 at a later level",
                buildOf(
                    levels = listOf(
                        level(FIGHTER, increase(Dexterity to 3)),
                        level(FIGHTER),
                        level(FIGHTER, skills(Arcana), increase(Wisdom to 0)),
                    ),
                ),
                listOf(IncreaseOutOfRange(Dexterity, 3), IncreaseOutOfRange(Wisdom, 0)),
            ),
            Refused(
                "the second and last answered increase of one level out of range",
                buildOf(
                    levels = listOf(level(FIGHTER, increase(Dexterity to 1), skills(Arcana), increase(Wisdom to 3))),
                ),
                listOf(IncreaseOutOfRange(Wisdom, 3)),
            ),
            Refused(
                "one answered increase out of range on its first and last abilities",
                buildOf(levels = listOf(level(FIGHTER, increase(Charisma to 0, Wisdom to 1, Strength to 3)))),
                listOf(IncreaseOutOfRange(Strength, 3), IncreaseOutOfRange(Charisma, 0)),
            ),
            Refused(
                "a second level in a class with data for its first and third only",
                buildOf(levels = listOf(level(firstAndThird), level(firstAndThird))),
                listOf(NoLevelData(firstAndThird.id, Level.of(2))),
            ),
            Refused(
                "a second level in a class with only a first, after another class",
                buildOf(levels = listOf(level(oneLevel), level(FIGHTER), level(oneLevel, increase(Charisma to 3)))),
                listOf(NoLevelData(oneLevel.id, Level.of(2)), IncreaseOutOfRange(Charisma, 3)),
            ),
            Refused(
                "everything at once",
                buildOf(
                    increase = mapOf(Intelligence to 3),
                    levels = listOf(level(FIGHTER, increase(Strength to 5)), level(oneLevel), level(oneLevel)),
                ),
                listOf(
                    IncreaseOutOfRange(Intelligence, 3), IncreaseOutsideBackground(Intelligence),
                    IncreaseOutOfRange(Strength, 5),
                    NoLevelData(oneLevel.id, Level.of(2)),
                ),
            ),
            Refused("20 levels of one class", buildOf(levels = levels(FIGHTER, 20)), emptyList()),
            Refused(
                "increases of 1 and 2, up to 30, inside the background",
                buildOf(
                    increase = mapOf(Strength to 2, Dexterity to 1),
                    levels = listOf(level(FIGHTER, increase(Intelligence to 1, Charisma to 2, cap = Cap.Thirty))),
                ),
                emptyList(),
            ),
        )
        val expected = table.map { it.label to it.expected }

        // When
        val actual = table.map { it.label to it.build.findings() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun theAnswersOfALevelAreKeptAsTheyWereGiven() {
        // Given
        val answers = mutableListOf<CharacterBuild.Answer>(skills(Arcana))
        val values = mutableSetOf(Arcana)
        val amounts = mutableMapOf(Strength to 1)
        val expected = listOf(1, 1, 1)

        // When
        val entry = LevelEntry(FIGHTER, answers)
        val skillsAnswer = CharacterBuild.Answer.Skills(values)
        val abilitiesAnswer = CharacterBuild.Answer.Abilities(amounts, Cap.Twenty)
        answers += skills(History)
        values += History
        amounts[Dexterity] = 2
        val actual = listOf(entry.answers.size, skillsAnswer.values.size, abilitiesAnswer.increases.size)

        // Then
        assertEquals(expected, actual)
    }

    private fun derived(
        abilities: List<Int>,
        maxHp: Int,
        slots: SpellSlots,
        characterClass: CharacterClass,
        level: Int,
        saves: Set<Ability>,
        skills: Set<Skill>,
    ) = Derived(abilities, maxHp, slots, classLevels(characterClass to level), saves, skills)

    /** A build on the cleric pregen's scores, background and increase, as the oracle swaps in its levels. */
    private fun clericOrigin(levels: List<LevelEntry>, base: AbilityScores = abilityScores(13, 10, 14, 8, 15, 12)) =
        buildOf(base, ACOLYTE, mapOf(Wisdom to 2, Charisma to 1), levels)
}
