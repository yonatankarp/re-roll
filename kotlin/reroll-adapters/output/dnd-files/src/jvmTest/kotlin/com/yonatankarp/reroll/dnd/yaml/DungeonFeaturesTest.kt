package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.FeatureCheck
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FILE = "dungeon-features/f.yaml"

private const val ID = "a:dungeon-feature/f"

private val THIEVES_TOOLS = requireNotNull(ContentId.parse("srd52:item/thieves-tools"))

/** The dungeon feature a:dungeon-feature/f, asking [check] as written, or none when it is null. */
private fun aFeature(check: String?) =
    "{ id: '$ID', name: F, source: Test, text: T${check?.let { ", check: $it" }.orEmpty()} }"

// A dungeon feature asks the check a scene's check against it is made with: its skill, or its ability alone. What the
// rules do not play of it is told, and the check plays without it.
class DungeonFeaturesTest {
    @Test
    fun `a feature naming a skill and that skill's own ability asks the skill's check`() {
        // Given
        val expected: FeatureCheck = FeatureCheck.WithSkill(Skill.Perception)

        // When
        val actual = readOf<DungeonFeatureEntry>(FILE, ID, aFeature("{ skill: perception, ability: wis }")).check

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature naming only an ability asks that ability's plain check`() {
        // Given
        val expected: FeatureCheck = FeatureCheck.OfAbility(Ability.Constitution)

        // When
        val actual = readOf<DungeonFeatureEntry>(FILE, ID, aFeature("{ ability: con }")).check

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature asking no check has none`() {
        // Given
        val expected: FeatureCheck? = null

        // When
        val actual = readOf<DungeonFeatureEntry>(FILE, ID, aFeature(null)).check

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill beside another ability than its own is told and the ability's plain check asked`() {
        // Given
        val expected = FeatureCheck.OfAbility(Ability.Dexterity) to listOf(NotPlayedYet("check.skill", "skill"))

        // When
        val feature = readOf<DungeonFeatureEntry>(FILE, ID, aFeature("{ skill: athletics, ability: dex }"))
        val actual = feature.check to feature.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the check acts on is told and the skill's check asked`() {
        // Given
        val expected = FeatureCheck.WithSkill(Skill.Athletics) to listOf(NotPlayedYet("check.about", "about"))

        // When
        val feature = readOf<DungeonFeatureEntry>(FILE, ID, aFeature("{ skill: athletics, ability: str, about: [heavy, stuck] }"))
        val actual = feature.check to feature.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tool a check is made with is kept beside the skill and only what it acts on told`() {
        // Given
        val expected = FeatureCheck.WithSkill(Skill.SleightOfHand, THIEVES_TOOLS) to listOf(NotPlayedYet("check.about", "about"))

        // When
        val feature = readOf<DungeonFeatureEntry>(
            FILE, ID, aFeature("{ skill: sleightOfHand, ability: dex, tool: '$THIEVES_TOOLS', about: [lock] }"),
        )
        val actual = feature.check to feature.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check of an ability alone keeps its tool too`() {
        // Given
        val expected: FeatureCheck = FeatureCheck.OfAbility(Ability.Dexterity, THIEVES_TOOLS)

        // When
        val actual = readOf<DungeonFeatureEntry>(FILE, ID, aFeature("{ ability: dex, tool: '$THIEVES_TOOLS' }")).check

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill beside another ability than its own keeps the tool on the ability's check`() {
        // Given
        val expected: FeatureCheck = FeatureCheck.OfAbility(Ability.Intelligence, THIEVES_TOOLS)

        // When
        val actual = readOf<DungeonFeatureEntry>(
            FILE, ID, aFeature("{ skill: sleightOfHand, ability: int, tool: '$THIEVES_TOOLS' }"),
        ).check

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature names the tool its check is made with so the content must hold it`() {
        // Given
        val expected = listOf(THIEVES_TOOLS)

        // When
        val actual = readOf<DungeonFeatureEntry>(FILE, ID, aFeature("{ ability: dex, tool: '$THIEVES_TOOLS' }")).references

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check naming no ability is refused`() {
        // Given
        val expected = listOf("0.check.ability: must be one of \"str\", \"dex\", \"con\", \"int\", \"wis\", \"cha\"")

        // When
        val actual = toldOf(FILE, aFeature("{ skill: perception }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what a check acts on is one of the words the content knows`() {
        // Given
        val expected = listOf(
            "0.check.about.0: must be one of \"lock\", \"stuck\", \"wall\", \"climb\", \"water\", \"gap\", \"trap\", " +
                "\"heavy\", \"chase\", \"influence\", \"truth\", \"beast\", \"hidden\", \"lore\", \"way\"",
        )

        // When
        val actual = toldOf(FILE, aFeature("{ ability: wis, about: [door] }"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `how much of a feature plays is one of three words`() {
        // Given
        val expected = listOf("0.automation: must be one of \"full\", \"partial\", \"text\"")

        // When
        val actual = toldOf(FILE, "{ id: '$ID', name: F, source: Test, text: T, automation: none }")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature with its page, its library and how much of it plays reads with nothing told`() {
        // Given
        val expected = emptyList<NotPlayedYet>()

        // When
        val actual = readOf<DungeonFeatureEntry>(
            FILE, ID,
            "{ id: '$ID', name: F, source: Test, page: 133, library: ['b/0133'], automation: full, text: T, check: { ability: wis } }",
        ).notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature names its source and carries its rules text`() {
        // Given
        val expected = listOf("0.source: missing, expected text", "0.text: missing, expected text")

        // When
        val actual = toldOf(FILE, "{ id: '$ID', name: F }")

        // Then
        assertEquals(expected, actual)
    }
}
