package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The attacks a turn offers: each action it can afford with the action still to spend, at each foe in the order still
// standing, in reach or range and not behind Total Cover, action by action and foe by foe; then moving, the tactics,
// then the end of the turn. The fights are set up by hand on open ground of 30 by 30, the first creature's turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val MOVE = Option(Option.Id("move"), "Move (30 ft left)")

private val LONGSWORD_KEY = "weapon:srd52:item/longsword"
private val SHORTBOW_KEY = "weapon:srd52:item/shortbow"
private val UNARMED_KEY = "unarmed-strike"

private fun DndState.offered(): List<Option> = requireNotNull(ARENA_RULES.nextDecision(this)).options

private fun atTheGoblin(vararg keys: String, target: ActorId = GOBLIN, looks: String = "unhurt") =
    keys.map { attackOption(it, target, looks) }

class AttackChoiceTest {
    @Test
    fun `the fighter beside a goblin may swing, shoot or strike it before its other choices`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = atTheGoblin(LONGSWORD_KEY, SHORTBOW_KEY) + SECOND_WIND_OPTION + atTheGoblin(UNARMED_KEY) + MOVE +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter 30 feet from a goblin may only shoot it`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin() to Square(5, 4))
        val expected = atTheGoblin(SHORTBOW_KEY) + SECOND_WIND_OPTION + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each action is offered at each foe in reach, foe by foe in the initiative order`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_ROGUE) to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(20, 20),
            aGoblin(GOBLIN_3) to Square(25, 25),
        )
        val expected = atTheGoblin("weapon:srd52:item/shortsword") +
            listOf(GOBLIN, GOBLIN_2, GOBLIN_3).map { attackOption(SHORTBOW_KEY, it, "unhurt") } +
            atTheGoblin(UNARMED_KEY) + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + studyOption(GOBLIN_3) + grapplingAndShoving(GOBLIN, dc = 9) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard beside a goblin may stab with or throw its dagger, shoot, strike, or cast its cantrips, magic missile, sleep or mage armor`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = atTheGoblin(
            "weapon:srd52:item/dagger", "throw:srd52:item/dagger", SHORTBOW_KEY, UNARMED_KEY, "spell:srd52:spell/fire-bolt",
            "spell:srd52:spell/ray-of-frost",
        ) + magicMissileOffers(GOBLIN) + SLEEP_OFFER + castAt(MAGE_ARMOR_KEY, PLAYER, "8 HP") + MOVE + THE_PLAYERS_TACTICS +
            studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN, dc = 9) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `90 feet off, fire bolt and magic missile reach the goblin and ray of frost does not, and mage armor is the wizard's own`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 22), aGoblin() to Square(5, 4))
        val expected = atTheGoblin(SHORTBOW_KEY, "spell:srd52:spell/fire-bolt") + magicMissileOffers(GOBLIN) +
            castAt(MAGE_ARMOR_KEY, PLAYER, "8 HP") + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric beside a goblin may also cast its spells, those with a slot while it has one`() {
        // Given: the cleric knows Sacred Flame, then Bless, Cure Wounds, Healing Word and Guiding Bolt, level 1 spells
        val fight = anArena(thePlayer(SRD_CLERIC) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = atTheGoblin("weapon:srd52:item/mace", SHORTBOW_KEY, UNARMED_KEY) +
            castAt(SACRED_FLAME_KEY, GOBLIN, "unhurt") + blessOffer() + castAt(CURE_WOUNDS_KEY, PLAYER, "10 HP") +
            castAt(HEALING_WORD_KEY, PLAYER, "10 HP") + atTheGoblin("spell:srd52:spell/guiding-bolt") + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN, dc = 11) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the fighter may slash or shoot it, which shows its hit points`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") } + MOVE +
            A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin diagonally beside the fighter may slash it`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(6, 5))
        val expected = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") } + MOVE +
            A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 10 feet from the fighter may only shoot it`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 6))
        val expected = listOf(attackOption("monster:1", PLAYER, "12 HP"), MOVE) + A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's shortbow reaches the fighter 80 feet off`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 20))
        val expected = listOf(attackOption("monster:1", PLAYER, "12 HP"), MOVE) + A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's shortbow does not reach the fighter 325 feet off`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 69), terrain = openGround(30, 75))
        val expected = listOf(MOVE) + A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin offers its scimitar at an ally beside it and its shortbow at both, foe by foe`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 10), anAlly(hp = 7) to Square(5, 3),
        )
        val expected = listOf(
            attackOption("monster:0", ALLY, "7 HP"), attackOption("monster:1", PLAYER, "12 HP"),
            attackOption("monster:1", ALLY, "7 HP"), MOVE,
        ) + A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent the fighter is offered no attack`() {
        // Given
        val spent = thePlayer(SRD_FIGHTER).copy(budget = Actor.Budget(action = false, bonusAction = true, reaction = true))
        val fight = anArena(spent to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(SECOND_WIND_OPTION, MOVE, PASS)

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned or incapacitated fighter may only end its turn`() {
        // Given
        val table = listOf(Condition.Stunned, Condition.Incapacitated)
        val expected = table.map { listOf(PASS) }

        // When
        val actual = table.map {
            anArena(
                thePlayer(SRD_FIGHTER, effects = listOf(given(it, by = PLAYER))) to Square(5, 5),
                aGoblin() to Square(5, 4),
            ).offered()
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled fighter may still attack, though not move`() {
        // Given
        val grappled = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Grappled, by = GOBLIN)))
        val fight = anArena(grappled to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = atTheGoblin(LONGSWORD_KEY, SHORTBOW_KEY) + SECOND_WIND_OPTION + atTheGoblin(UNARMED_KEY) +
            DODGE_OPTION + escapeOption(GOBLIN, 9) +
            DISENGAGE_OPTION + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe is shown wounded above half its hit points and bloodied at half or less`() {
        // Given: goblin warriors of 10 Hit Points at 6, 5 and 1
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 6) to Square(5, 4),
            aGoblin(GOBLIN_2, hp = 5) to Square(6, 4), aGoblin(GOBLIN_3, hp = 1) to Square(4, 4),
        )
        val looks = listOf(GOBLIN to "wounded", GOBLIN_2 to "bloodied", GOBLIN_3 to "bloodied")
        fun atEach(key: String) = looks.map { (goblin, note) -> attackOption(key, goblin, note) }
        val expected = atEach(LONGSWORD_KEY) + atEach(SHORTBOW_KEY) + SECOND_WIND_OPTION + atEach(UNARMED_KEY) + MOVE +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + studyOption(GOBLIN_3) +
            grapplingAndShoving(GOBLIN) + grapplingAndShoving(GOBLIN_2) + grapplingAndShoving(GOBLIN_3) + PASS

        // When
        val actual = fight.offered()

        // Then
        assertEquals(expected, actual)
    }

}
