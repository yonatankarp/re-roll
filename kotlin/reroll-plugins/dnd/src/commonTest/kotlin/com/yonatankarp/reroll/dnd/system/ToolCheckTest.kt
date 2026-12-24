package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregenAsCriminal
import com.yonatankarp.reroll.dnd.character.fighterPregenAsThief
import com.yonatankarp.reroll.dnd.character.roguePregenAsSoldier
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.check.FeatureCheck
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A dungeon feature's check made with a tool, as Thieves' Tools on a locked door: a character not carrying the tool
// fails it outright, told it has no such tool, and one carrying it adds the tool's proficiency once, with Advantage when its skill is proficient too.

private val LOCKED_DOOR = requireNotNull(ContentId.parse("test:dungeon-feature/locked-door"))
private val STIFF_LOCK = requireNotNull(ContentId.parse("test:dungeon-feature/stiff-lock"))
private val WARDED_LOCK = requireNotNull(ContentId.parse("test:dungeon-feature/warded-lock"))
private val ODD_LOCK = requireNotNull(ContentId.parse("test:dungeon-feature/odd-lock"))
private val TRAPPED_LOCK = requireNotNull(ContentId.parse("test:dungeon-feature/trapped-lock"))
private val RIGGED_DICE = requireNotNull(ContentId.parse("test:dungeon-feature/rigged-dice"))
private val GAMING_SET = srdItem("gaming-set")
private val UNHEARD_OF_TOOLS = requireNotNull(ContentId.parse("test:item/unheard-of"))
private val OTHER_THIEVES_TOOLS = requireNotNull(ContentId.parse("test:item/thieves-tools"))

private val FIGHTER_TURNED_THIEF = pregen("fighter-thief", "Human Fighter Thief", fighterPregenAsThief().built(), "thieves-tools")

private val FIGHTER_WITH_A_PAST = pregen("fighter-criminal", "Human Fighter Criminal", fighterPregenAsCriminal().built(), "thieves-tools")

private val ROGUE_FROM_THE_ARMY = pregen("rogue-soldier", "Human Rogue Soldier", roguePregenAsSoldier().built(), "thieves-tools")

private val RULES_WITH_LOCKS = DndSystem(
    when (
        val result = Rulebook.of(
            listOf(SRD_FIGHTER, SRD_ROGUE, FIGHTER_TURNED_THIEF, FIGHTER_WITH_A_PAST, ROGUE_FROM_THE_ARMY), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
            SrdItems.catalogue + (OTHER_THIEVES_TOOLS to Item("Thieves’ Tools", Coins.of(2500), null)),
            featureChecks = mapOf(
                LOCKED_DOOR to FeatureCheck.WithSkill(Skill.SleightOfHand, SrdItems.thievesTools),
                STIFF_LOCK to FeatureCheck.OfAbility(Ability.Dexterity, SrdItems.thievesTools),
                WARDED_LOCK to FeatureCheck.WithSkill(Skill.Arcana, SrdItems.thievesTools),
                ODD_LOCK to FeatureCheck.OfAbility(Ability.Dexterity, UNHEARD_OF_TOOLS),
                TRAPPED_LOCK to FeatureCheck.WithSkill(Skill.Perception, SrdItems.thievesTools),
                RIGGED_DICE to FeatureCheck.OfAbility(Ability.Wisdom, GAMING_SET),
            ),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)

private val SLEIGHT_OF_HAND = DndCheck.OfSkill(Skill.SleightOfHand, Dc.of(15))
private val DEXTERITY = DndCheck.OfAbility(Ability.Dexterity, Dc.of(15))

// The player's check against [feature] at DC 15 on d20s showing [faces] in turn; the rolls are the faces it took.
private fun pickedOn(state: DndState, feature: ContentId, vararg faces: Int): Checked {
    val dice = ScriptedDice(faces.toList())
    val result = RULES_WITH_LOCKS.resolveCheck(DndCheck.AgainstFeature(feature, Dc.of(15)), state, dice)
    return Checked(result.outcome, result.events, faces.take(faces.size - dice.left.size).map(::d20))
}

// The run as [pregen], carrying only [items].
private fun carrying(pregen: Pregen, vararg items: ContentId): DndState =
    aRunAs(pregen, RULES_WITH_LOCKS).withPlayer { it.copy(inventory = Actor.Inventory(items.toList(), emptyList())) }

// The player's roll of [check] made with [tool], as the log keeps it.
private fun withTools(check: DndCheck.Rolled, natural: Int, total: Int, tool: ContentId = SrdItems.thievesTools, setAside: Int? = null) =
    rolled(DndEvent.RollReported.Against.Check.Made.WithTool(tool, (check as? DndCheck.OfSkill)?.skill), natural, total, check.dc.value, setAside = setAside)

// The player's check not even tried, for want of [tool].
private fun missing(tool: ContentId): Occurrence<DndEvent> = Occurrence.Own(DndEvent.ToolMissing(ActorId.PLAYER, tool))

// A miss on [face]: the roll, then the story's opening.
private fun failedTo(roll: Occurrence<DndEvent>, face: Int) =
    Checked(FAILURE, listOf(roll, Occurrence.Told(NarrativeEvent.GmOpportunity)), listOf(d20(face)))

class ToolCheckTest {
    @Test
    fun `the rogue picks the lock with its tools and sleight of hand at advantage adding its proficiency once`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE, RULES_WITH_LOCKS)
        val expected = Checked(SUCCESS, listOf(withTools(SLEIGHT_OF_HAND, natural = 12, total = 17, setAside = 8)), listOf(d20(8), d20(12)))

        // When
        val actual = pickedOn(rogue, LOCKED_DOOR, 8, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's advantage keeps the higher die when it comes first`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE, RULES_WITH_LOCKS)
        val expected = Checked(SUCCESS, listOf(withTools(SLEIGHT_OF_HAND, natural = 12, total = 17, setAside = 8)), listOf(d20(12), d20(8)))

        // When
        val actual = pickedOn(rogue, LOCKED_DOOR, 12, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue without its tools fails the lock outright saying so with no roll and no opening for the story`() {
        // Given
        val rogue = carrying(SRD_ROGUE, SrdItems.shortsword)
        val expected = Checked(FAILURE, listOf(missing(SrdItems.thievesTools)), emptyList())

        // When
        val actual = pickedOn(rogue, LOCKED_DOOR, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter as chosen carries no tools and fails the lock outright`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER, RULES_WITH_LOCKS)
        val expected = Checked(FAILURE, listOf(missing(SrdItems.thievesTools)), emptyList())

        // When
        val actual = pickedOn(fighter, LOCKED_DOOR, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter carrying tools it has no proficiency with rolls dexterity alone and misses`() {
        // Given
        val fighter = carrying(SRD_FIGHTER, SrdItems.longsword, SrdItems.thievesTools)
        val expected = failedTo(withTools(SLEIGHT_OF_HAND, natural = 12, total = 13), 12)

        // When
        val actual = pickedOn(fighter, LOCKED_DOOR, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter carrying tools picks the lock on exactly the dc`() {
        // Given
        val fighter = carrying(SRD_FIGHTER, SrdItems.longsword, SrdItems.thievesTools)
        val expected = Checked(SUCCESS, listOf(withTools(SLEIGHT_OF_HAND, natural = 14, total = 15)), listOf(d20(14)))

        // When
        val actual = pickedOn(fighter, LOCKED_DOOR, 14)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lock asking dexterity alone takes the rogue's tool proficiency on one die`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE, RULES_WITH_LOCKS)
        val expected = Checked(SUCCESS, listOf(withTools(DEXTERITY, natural = 12, total = 17)), listOf(d20(12)))

        // When
        val actual = pickedOn(rogue, STIFF_LOCK, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lock asking dexterity alone gives the fighter's carried tools nothing`() {
        // Given
        val fighter = carrying(SRD_FIGHTER, SrdItems.thievesTools)
        val expected = failedTo(withTools(DEXTERITY, natural = 12, total = 13), 12)

        // When
        val actual = pickedOn(fighter, STIFF_LOCK, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tools of the same name from another book are the same tool to carry and to be proficient with`() {
        // Given
        val rogue = carrying(SRD_ROGUE, OTHER_THIEVES_TOOLS)
        val expected = Checked(SUCCESS, listOf(withTools(SLEIGHT_OF_HAND, natural = 12, total = 17, setAside = 8)), listOf(d20(8), d20(12)))

        // When
        val actual = pickedOn(rogue, LOCKED_DOOR, 8, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter who took rogue levels later gets no proficiency with the rogue's tools`() {
        // Given
        val thief = aRunAs(FIGHTER_TURNED_THIEF, RULES_WITH_LOCKS)
        val expected = failedTo(withTools(DEXTERITY, natural = 12, total = 13), 12)

        // When
        val actual = pickedOn(thief, STIFF_LOCK, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with a criminal past is proficient with its tools by its background alone`() {
        // Given
        val fighter = aRunAs(FIGHTER_WITH_A_PAST, RULES_WITH_LOCKS)
        val expected = Checked(SUCCESS, listOf(withTools(DEXTERITY, natural = 12, total = 16)), listOf(d20(12)))

        // When
        val actual = pickedOn(fighter, STIFF_LOCK, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with a criminal past picks the door with sleight of hand at advantage`() {
        // Given
        val fighter = aRunAs(FIGHTER_WITH_A_PAST, RULES_WITH_LOCKS)
        val expected = Checked(SUCCESS, listOf(withTools(SLEIGHT_OF_HAND, natural = 12, total = 16, setAside = 3)), listOf(d20(3), d20(12)))

        // When
        val actual = pickedOn(fighter, LOCKED_DOOR, 3, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's tools without arcana add its proficiency on one die`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE, RULES_WITH_LOCKS)
        val arcana = DndCheck.OfSkill(Skill.Arcana, Dc.of(15))
        val expected = Checked(SUCCESS, listOf(withTools(arcana, natural = 12, total = 15)), listOf(d20(12)))

        // When
        val actual = pickedOn(rogue, WARDED_LOCK, 12, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lock naming a tool the content does not hold fails a character carrying no such tool`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER, RULES_WITH_LOCKS)
        val expected = Checked(FAILURE, listOf(missing(UNHEARD_OF_TOOLS)), emptyList())

        // When
        val actual = pickedOn(fighter, ODD_LOCK, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with a soldier's past is proficient with its tools by its class alone`() {
        // Given
        val rogue = aRunAs(ROGUE_FROM_THE_ARMY, RULES_WITH_LOCKS)
        val expected = Checked(SUCCESS, listOf(withTools(DEXTERITY, natural = 12, total = 17)), listOf(d20(12)))

        // When
        val actual = pickedOn(rogue, STIFF_LOCK, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's expertise with the skill is kept doubled beside its tools at advantage`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE, RULES_WITH_LOCKS)
        val perception = DndCheck.OfSkill(Skill.Perception, Dc.of(15))
        val expected = Checked(SUCCESS, listOf(withTools(perception, natural = 12, total = 18, setAside = 3)), listOf(d20(3), d20(12)))

        // When
        val actual = pickedOn(rogue, TRAPPED_LOCK, 3, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `exhaustion lowers a check made with tools as any other`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE, RULES_WITH_LOCKS).withPlayer { it.copy(exhaustion = Actor.Exhaustion.of(1)) }
        val expected = Checked(SUCCESS, listOf(withTools(DEXTERITY, natural = 12, total = 15)), listOf(d20(12)))

        // When
        val actual = pickedOn(rogue, STIFF_LOCK, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue with a soldier's past is proficient with its background's tool beside its class's`() {
        // Given
        val rogue = carrying(ROGUE_FROM_THE_ARMY, GAMING_SET)
        val wisdom = DndCheck.OfAbility(Ability.Wisdom, Dc.of(15))
        val expected = Checked(SUCCESS, listOf(withTools(wisdom, natural = 12, total = 16, GAMING_SET)), listOf(d20(12)))

        // When
        val actual = pickedOn(rogue, RIGGED_DICE, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a missing tool told changes nothing of the run`() {
        // Given
        val rogue = carrying(SRD_ROGUE, SrdItems.shortsword)
        val expected = rogue.actors

        // When
        val actual = rogue.apply(DndEvent.ToolMissing(ActorId.PLAYER, SrdItems.thievesTools)).actors

        // Then
        assertEquals(expected, actual)
    }
}
