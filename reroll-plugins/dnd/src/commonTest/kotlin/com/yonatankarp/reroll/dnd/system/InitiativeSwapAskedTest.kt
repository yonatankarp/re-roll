package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.INFERNAL_LEGACY
import com.yonatankarp.reroll.dnd.character.TIEFLING
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.lineage
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.form.Kept
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// As a fight starts, the hero with Alert is asked whether to swap Initiative with a willing ally: one of the living
// party who is neither down nor Incapacitated, in the party's order. Nothing is asked of a hero without Alert, of one
// Incapacitated, or with nobody willing.

private val FIRST = ActorId("companion-1")
private val SECOND = ActorId("companion-2")
private val THIRD = ActorId("companion-3")

private val KEEP = Option(Option.Id("decline"), "Keep your place")

private fun swapWith(ally: ActorId) = Option(Option.Id(ally.value), "Swap with ${ally.value}")

/** The question Alert asks the player, offering a swap with each of [allies]. */
private fun alertAsking(allies: List<ActorId>): List<Next<DndFrame, DndResume>> = listOf(
    Next.Ask(
        Decision(
            "dnd5.5e:reaction:player:initiative",
            ActorId.PLAYER,
            "Alert: swap Initiative with an ally?",
            listOf(KEEP) + allies.map(::swapWith),
            InitiativeSwap(ActorId.PLAYER, allies),
        ),
    ),
)

private val NOTHING_ASKED = emptyList<Next<DndFrame, DndResume>>()

/** The fighter pregen as the player, with [effects] on it, and three companions, as the party sets out. */
private fun aParty(
    player: Actor = thePlayer(SRD_FIGHTER),
    first: Actor = aCompanion(FIRST),
    second: Actor = aCompanion(SECOND),
    third: Actor = aCompanion(THIRD),
) = DndState(listOf(player, first, second, third))

private fun asked(party: DndState) = THE_RULES.startEncounter(ROADSIDE_FIGHT, NO_WAY_OUT, party, seeded("start-0")).next

private fun Actor.with(condition: Condition) = copy(effects = listOf(conditioned(condition)))

/** A made-up origin feat that only lets its bearer swap Initiative, under a name of its own. */
private val WATCHFUL = Feat(
    Feat.Id(requireNotNull(ContentId.parse("test:feat/watchful"))),
    Feature(Feature.Id(requireNotNull(ContentId.parse("test:feature/watchful"))), "Watchful", listOf(Passive.InitiativeSwap), null, emptyList()),
)

class InitiativeSwapAskedTest {
    @Test
    fun `a hero with alert is asked to keep its place or swap with each companion in the party's order`() {
        // Given
        val party = aParty()
        val expected = alertAsking(listOf(FIRST, SECOND, THIRD))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion down at 0 hit points first in the party is not offered`() {
        // Given
        val party = aParty(first = aDyingCompanion(FIRST))
        val expected = alertAsking(listOf(SECOND, THIRD))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion down in the middle of the party is not offered`() {
        // Given
        val party = aParty(second = aDyingCompanion(SECOND))
        val expected = alertAsking(listOf(FIRST, THIRD))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion down last in the party is not offered`() {
        // Given
        val party = aParty(third = aDyingCompanion(THIRD))
        val expected = alertAsking(listOf(FIRST, SECOND))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned companion is not offered`() {
        // Given
        val party = aParty(second = aCompanion(SECOND).with(Condition.Stunned))
        val expected = alertAsking(listOf(FIRST, THIRD))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone companion is still offered`() {
        // Given
        val party = aParty(second = aCompanion(SECOND).with(Condition.Prone))
        val expected = alertAsking(listOf(FIRST, SECOND, THIRD))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion dead of exhaustion is not offered`() {
        // Given
        val party = aParty(second = aCompanion(SECOND).copy(exhaustion = Actor.Exhaustion.of(6)))
        val expected = alertAsking(listOf(FIRST, THIRD))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every companion down nothing is asked`() {
        // Given
        val party = aParty(first = aDyingCompanion(FIRST), second = aDyingCompanion(SECOND), third = aDyingCompanion(THIRD))
        val expected = NOTHING_ASKED

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an incapacitated hero is asked nothing`() {
        // Given
        val party = aParty(player = thePlayer(SRD_FIGHTER).with(Condition.Incapacitated))
        val expected = NOTHING_ASKED

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone hero is still asked`() {
        // Given
        val party = aParty(player = thePlayer(SRD_FIGHTER).with(Condition.Prone))
        val expected = alertAsking(listOf(FIRST, SECOND, THIRD))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero swapping by another feature is asked in that feature's name`() {
        // Given: a human fighter taking Watchful, not Alert, as its Versatile feat
        val watchful = buildOf(
            abilityScores(15, 13, 14, 8, 12, 10),
            levels = listOf(
                level(
                    FIGHTER, skills(Skill.Perception, Skill.Survival), feats(DEFENSE),
                    weaponMastery("longsword", "shortbow", "dagger"), skills(Skill.Insight), feats(WATCHFUL),
                ),
            ),
        ).built()
        val party = aParty(player = thePlayer(SRD_FIGHTER).copy(build = watchful))
        val expected = "Watchful: swap Initiative with an ally?"

        // When
        val actual = asked(party).filterIsInstance<Next.Ask<DndFrame, DndResume>>().single().decision.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero without alert is asked nothing, and a companion with it keeps its place`() {
        // Given: the player is the tiefling without Alert, each companion the fighter with it
        val tiefling = buildOf(levels = listOf(level(FIGHTER, lineage(INFERNAL_LEGACY))), species = TIEFLING).built()
        val party = aParty(player = thePlayer(SRD_FIGHTER).copy(build = tiefling))
        val expected = NOTHING_ASKED

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion set apart is not offered`() {
        // Given
        val party = aParty().withApart(FIRST)
        val expected = alertAsking(listOf(SECOND, THIRD))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with alert set apart is asked nothing, as it is not in the fight`() {
        // Given
        val party = aParty().withApart(ActorId.PLAYER)
        val expected = NOTHING_ASKED

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with alert fights with every member set apart, so it is asked to swap with each of them`() {
        // Given
        val party = DndState(listOf(thePlayer(SRD_FIGHTER), aCompanion(FIRST), aCompanion(SECOND)))
            .withApart(ActorId.PLAYER).withApart(FIRST).withApart(SECOND)
        val expected = alertAsking(listOf(FIRST, SECOND))

        // When
        val actual = asked(party)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in a fight for those set apart a hero with alert apart is asked to swap only with the companion apart beside it`() {
        // Given
        val party = aParty().withApart(ActorId.PLAYER).withApart(SECOND)
        val expected = alertAsking(listOf(SECOND))

        // When
        val actual = THE_RULES.startEncounter(ROADSIDE_APART, NO_WAY_OUT, party, seeded("start-0")).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero with alert in a wolf's form keeping its features is asked to swap, and keeping none is not`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listOf(setOf(Kept.Features), emptySet()).map { keeps ->
            aParty(player = thePlayer(SRD_FIGHTER).inAWolfsForm(keeps)).initiativeSwap(apart = false) != null
        }

        // Then
        assertEquals(expected, actual)
    }
}
