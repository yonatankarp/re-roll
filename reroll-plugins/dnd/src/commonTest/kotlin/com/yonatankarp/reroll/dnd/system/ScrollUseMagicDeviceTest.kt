package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Use Magic Device's Scrolls (srd52:feature/use-magic-device, anyScroll): a rogue, whose class has no spell list, reads
// any Spell Scroll; a level 1 spell with no check, a higher one after an Intelligence (Arcana) check against 10 plus
// the spell's level, whose failure wastes the scroll. The rogue on 5,5 beside goblin warriors on 5,4 and 6,4 (4 HP).
// The naturals 19 and 2 pass and fail DC 12 whatever the rogue's Arcana bonus, so the oracle needs none of it.

private val PLAYER = ActorId.PLAYER
private val AT_THE_GOBLIN = TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
private const val MADE_UP_MISSILE = "Spell Scroll (Made-up Missile)"

// The rogue pregen, its species granting Use Magic Device's Scrolls, carrying [scroll] and a shortsword.
private fun aRogueReadingAnyScroll(scroll: ContentId): Actor = carrying(thePlayer(SRD_ROGUE).readingAnyScroll(), SrdItems.shortsword, scroll)

private fun aPlainRogue(scroll: ContentId) = carrying(thePlayer(SRD_ROGUE), SrdItems.shortsword, scroll)

// The same creature, its species granting Use Magic Device's Scrolls.
private fun Actor.readingAnyScroll(): Actor {
    val build = checkNotNull(build)
    val trait = Feature(featureId("use-magic-device"), "Use Magic Device", listOf(Passive.AnyScroll), null, emptyList())
    val species = Species(build.species.id, build.species.speed, build.species.traits + trait)
    return copy(build = CharacterBuild.of(build.base, species, build.background, build.backgroundIncrease, build.levels).built())
}

// Whom each dart struck, each check's kind and DC, and the scrolls used up, in order.
private fun Played.told(): List<Any> = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.mapNotNull { event ->
    (event as? DndEvent.Damaged)?.actor ?: (event as? DndEvent.RollReported)?.against ?: event.takeIf { it is DndEvent.ItemUsed }
}

private val ARCANA_AGAINST_12 =
    DndEvent.RollReported.Against.Check(Dc.of(12), DndEvent.RollReported.Against.Check.Made.WithSkill(Skill.Arcana))

class ScrollUseMagicDeviceTest {
    @Test
    fun `a rogue with use magic device is offered the magic missile scroll no list of its own holds`() {
        // Given
        val expected = true

        // When
        val actual = facingTwoGoblins(aRogueReadingAnyScroll(A_SCROLL), hurtGoblin = 4).actionsOffered().any { it.startsWith("item:$A_SCROLL|") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue without use magic device is offered no scroll to read`() {
        // Given
        val expected = false

        // When
        val actual = facingTwoGoblins(aPlainRogue(A_SCROLL), hurtGoblin = 4).actionsOffered().any { it.startsWith("item:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 1 scroll is read reliably, with no check before its three darts`() {
        // Given
        val fight = facingTwoGoblins(aRogueReadingAnyScroll(A_SCROLL), hurtGoblin = 4)
        val expected = listOf(GOBLIN, GOBLIN, GOBLIN, DndEvent.ItemUsed(PLAYER, A_SCROLL))

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN), 1, 1, 1, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 2 scroll takes an intelligence arcana check against 12 first, and on a 19 its darts fly`() {
        // Given
        val fight = facingTwoGoblins(aRogueReadingAnyScroll(A_LEVEL_2_SCROLL), hurtGoblin = 4)
        val expected = listOf(ARCANA_AGAINST_12, GOBLIN, GOBLIN, GOBLIN, DndEvent.ItemUsed(PLAYER, A_LEVEL_2_SCROLL))

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN, A_LEVEL_2_SCROLL, MADE_UP_MISSILE), 19, 1, 1, 1, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `failing the arcana check on a 2 wastes the level 2 scroll and no dart flies`() {
        // Given
        val fight = facingTwoGoblins(aRogueReadingAnyScroll(A_LEVEL_2_SCROLL), hurtGoblin = 4)
        val expected = listOf(ARCANA_AGAINST_12, DndEvent.ItemUsed(PLAYER, A_LEVEL_2_SCROLL))

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN, A_LEVEL_2_SCROLL, MADE_UP_MISSILE), 2, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 1 wizard with use magic device checks arcana for a level 2 scroll of its own list above its slots`() {
        // Given
        val fight = facingTwoGoblins(carrying(aWizard(1).readingAnyScroll(), A_LEVEL_2_SCROLL), hurtGoblin = 4)
        val expected = listOf(ARCANA_AGAINST_12, DndEvent.ItemUsed(PLAYER, A_LEVEL_2_SCROLL))

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN, A_LEVEL_2_SCROLL, MADE_UP_MISSILE), 2, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 cleric with use magic device and level 2 slots checks arcana for a level 2 scroll off its list`() {
        // Given
        val fight = facingTwoGoblins(carrying(aCleric(3).readingAnyScroll(), A_LEVEL_2_SCROLL), hurtGoblin = 4)
        val expected = listOf(ARCANA_AGAINST_12, DndEvent.ItemUsed(PLAYER, A_LEVEL_2_SCROLL))

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN, A_LEVEL_2_SCROLL, MADE_UP_MISSILE), 2, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 3 wizard with use magic device reads the level 2 scroll of its own list with no check`() {
        // Given
        val fight = facingTwoGoblins(carrying(aWizard(3).readingAnyScroll(), A_LEVEL_2_SCROLL), hurtGoblin = 4)
        val expected = listOf(GOBLIN, GOBLIN, GOBLIN, DndEvent.ItemUsed(PLAYER, A_LEVEL_2_SCROLL))

        // When
        val actual = fight.played(reading(AT_THE_GOBLIN, A_LEVEL_2_SCROLL, MADE_UP_MISSILE), 1, 1, 1, rules = SCROLL_RULES).told()

        // Then
        assertEquals(expected, actual)
    }
}
