package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.check.FeatureCheck
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featId
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The bonus side of a check made with a tool (SRD 5.2.1, Equipment, Tools): the check uses the tool's ability, a
// character proficient with the tool adds its Proficiency Bonus once, and one proficient in the check's skill too has
// Advantage. Here Thieves' Tools are Dexterity's, and the locks ask other abilities to show it.

private val PICKS = requireNotNull(ContentId.parse("test:item/picks"))
private val PLAIN_TOOLS = requireNotNull(ContentId.parse("test:item/plain-tools"))
private val CLEVER_LOCK = requireNotNull(ContentId.parse("test:dungeon-feature/clever-lock"))
private val SLY_LOCK = requireNotNull(ContentId.parse("test:dungeon-feature/sly-lock"))
private val PLAIN_LOCK = requireNotNull(ContentId.parse("test:dungeon-feature/plain-lock"))

// A feat whose feature gives proficiency with the picks, and backgrounds giving it, with Sleight of Hand or without.
private val LOCKSMITHING = Feat(
    featId("locksmithing"),
    Feature(featureId("locksmithing"), "Locksmithing", listOf(Passive.ToolProficiency(setOf(PICKS))), null, emptyList()),
)

// A feat giving proficiency with two tools, the picks second.
private val TINKERING = Feat(
    featId("tinkering"),
    Feature(featureId("tinkering"), "Tinkering", listOf(Passive.ToolProficiency(setOf(PLAIN_TOOLS, PICKS))), null, emptyList()),
)

private fun locksmith(name: String, vararg skills: Skill) = Background(
    requireNotNull(ContentId.parse("test:background/$name")),
    setOf(Ability.Strength, Ability.Dexterity, Ability.Constitution), skills.toSet(), LOCKSMITHING,
)

// Fighters of 15, 13, 14, 8, 12 and 10, raising Dexterity by 2 and Constitution by 1: Dexterity +2, Intelligence -1,
// proficiency +2, proficient in Perception and Survival but not Sleight of Hand.
private fun fighter(id: String, background: Background, second: Skill = Skill.Survival) = pregen(
    id, id,
    buildOf(
        abilityScores(15, 13, 14, 8, 12, 10), background, mapOf(Ability.Dexterity to 2, Ability.Constitution to 1),
        listOf(level(FIGHTER, skills(Skill.Perception, second))),
    ).built(),
)

private val DRIFTER = locksmith("drifter").let { Background(it.id, it.abilities, it.skills, null) }
private val PLAIN_FIGHTER = fighter("plain", DRIFTER)
private val LEARNED_FIGHTER = fighter("learned", DRIFTER, Skill.History)
private val TOOL_FIGHTER = fighter("tool", locksmith("locksmith"))
private val SLY_FIGHTER = fighter("sly", locksmith("sly-locksmith", Skill.SleightOfHand))
private val TINKER_FIGHTER = fighter("tinker", locksmith("tinker").let { Background(it.id, it.abilities, it.skills, TINKERING) })

// The fighter proficient with the picks, a die of its checks made with proficiency counting as 10 at the least.
private val RELIABLE_FIGHTER = fighter(
    "reliable",
    Background(
        requireNotNull(ContentId.parse("test:background/reliable")), DRIFTER.abilities, DRIFTER.skills,
        Feat(
            featId("reliable-picking"),
            Feature(
                featureId("reliable-picking"), "Reliable Picking",
                listOf(Passive.ToolProficiency(setOf(PICKS)), Passive.CheckFloor(D20Face.of(10))), null, emptyList(),
            ),
        ),
    ),
)

private val RULES = DndSystem(
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER, PLAIN_FIGHTER, LEARNED_FIGHTER, TOOL_FIGHTER, SLY_FIGHTER, TINKER_FIGHTER, RELIABLE_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
            SrdItems.catalogue + mapOf(
                PICKS to Item("Picks", Coins.of(2500), null, toolAbility = Ability.Dexterity),
                PLAIN_TOOLS to Item("Plain Tools", Coins.of(100), null),
            ),
            featureChecks = mapOf(
                CLEVER_LOCK to FeatureCheck.OfAbility(Ability.Intelligence, PICKS),
                SLY_LOCK to FeatureCheck.WithSkill(Skill.History, PICKS),
                PLAIN_LOCK to FeatureCheck.OfAbility(Ability.Intelligence, PLAIN_TOOLS),
            ),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)

// The run as [pregen], carrying only [items].
private fun carrying(pregen: Pregen, vararg items: ContentId): DndState =
    aRunAs(pregen, RULES).withPlayer { it.copy(inventory = Actor.Inventory(items.toList(), emptyList())) }

// The player's check against [feature] at DC 15 on d20s showing [faces] in turn; the rolls are the faces it took.
private fun triedOn(state: DndState, feature: ContentId, vararg faces: Int): Checked {
    val dice = ScriptedDice(faces.toList())
    val result = RULES.resolveCheck(DndCheck.AgainstFeature(feature, Dc.of(15)), state, dice)
    return Checked(result.outcome, result.events, faces.take(faces.size - dice.left.size).map(::d20))
}

// The roll made with [tool], beside [skill] if any, as the log keeps it.
private fun with(tool: ContentId, natural: Int, total: Int, skill: Skill? = null, setAside: Int? = null, counted: Int? = null) =
    rolled(DndEvent.RollReported.Against.Check.Made.WithTool(tool, skill), natural, total, 15, setAside = setAside, counted = counted)

class ToolBonusTest {
    @Test
    fun `a fighter not proficient with the picks rolls their dexterity in place of the lock's intelligence`() {
        // Given
        val fighter = carrying(PLAIN_FIGHTER, PICKS)
        val expected = Checked(SUCCESS, listOf(with(PICKS, natural = 13, total = 15)), listOf(d20(13)))

        // When
        val actual = triedOn(fighter, CLEVER_LOCK, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter whose feat gives proficiency with the picks adds its proficiency on one die`() {
        // Given
        val fighter = carrying(TOOL_FIGHTER, PICKS)
        val expected = Checked(SUCCESS, listOf(with(PICKS, natural = 11, total = 15)), listOf(d20(11)))

        // When
        val actual = triedOn(fighter, CLEVER_LOCK, 11, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature giving two tools gives proficiency with the second as with the first`() {
        // Given
        val fighter = carrying(TINKER_FIGHTER, PICKS)
        val expected = Checked(SUCCESS, listOf(with(PICKS, natural = 11, total = 15)), listOf(d20(11)))

        // When
        val actual = triedOn(fighter, CLEVER_LOCK, 11, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter proficient with the picks but not the lock's skill rolls one die`() {
        // Given
        val fighter = carrying(TOOL_FIGHTER, PICKS)
        val expected = Checked(SUCCESS, listOf(with(PICKS, natural = 11, total = 15, Skill.History)), listOf(d20(11)))

        // When
        val actual = triedOn(fighter, SLY_LOCK, 11, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter proficient with the skill but not the picks adds its proficiency on one die`() {
        // Given
        val fighter = carrying(LEARNED_FIGHTER, PICKS)
        val expected = Checked(SUCCESS, listOf(with(PICKS, natural = 11, total = 15, Skill.History)), listOf(d20(11)))

        // When
        val actual = triedOn(fighter, SLY_LOCK, 11, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter proficient with both the picks and the skill has advantage and adds its proficiency once`() {
        // Given
        val fighter = carrying(SLY_FIGHTER, PICKS)
        val lock = FeatureCheck.WithSkill(Skill.SleightOfHand, PICKS)
        val expected = Checked(
            SUCCESS, listOf(with(PICKS, natural = 11, total = 15, Skill.SleightOfHand, setAside = 3)), listOf(d20(3), d20(11)),
        )

        // When
        val actual = triedOnLock(fighter, lock, 3, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tool with no ability keeps the ability the lock asks`() {
        // Given
        val fighter = carrying(PLAIN_FIGHTER, PLAIN_TOOLS)
        val expected = Checked(
            FAILURE, listOf(with(PLAIN_TOOLS, natural = 13, total = 12), Occurrence.Told(NarrativeEvent.GmOpportunity)),
            listOf(d20(13)),
        )

        // When
        val actual = triedOn(fighter, PLAIN_LOCK, 13)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 3 with the picks counts as 10 for a fighter reliable with them`() {
        // Given: Dexterity +2 and proficiency +2
        val fighter = carrying(RELIABLE_FIGHTER, PICKS)
        val expected = with(PICKS, natural = 3, total = 14, counted = 10)

        // When
        val actual = triedOn(fighter, CLEVER_LOCK, 3).events.first()

        // Then
        assertEquals(expected, actual)
    }
}

// The player's check against a lock asking [lock], on d20s showing [faces], in rules that hold that lock alone.
private fun triedOnLock(state: DndState, lock: FeatureCheck, vararg faces: Int): Checked {
    val id = requireNotNull(ContentId.parse("test:dungeon-feature/one-lock"))
    val rules = DndSystem(
        when (
            val result = Rulebook.of(
                listOf(SRD_FIGHTER, SLY_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
                SrdItems.catalogue + (PICKS to Item("Picks", Coins.of(2500), null, toolAbility = Ability.Dexterity)),
                featureChecks = mapOf(id to lock),
            )
        ) {
            is Rulebook.Result.Built -> result.rulebook
            is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
        },
    )
    val dice = ScriptedDice(faces.toList())
    val result = rules.resolveCheck(DndCheck.AgainstFeature(id, Dc.of(15)), state, dice)
    return Checked(result.outcome, result.events, faces.take(faces.size - dice.left.size).map(::d20))
}
