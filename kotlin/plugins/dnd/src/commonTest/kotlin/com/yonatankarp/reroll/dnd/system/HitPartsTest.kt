package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Attacks of several parts, made up on a goblin warrior's Scimitar: a goblin's 1d4 with Advantage goes with the first
// part only, parts of one type are added together and dealt at once, and a part rolling below 0 counts as 0. And a
// petrified creature's Resistance still meets its Vulnerability, and Savage Attacker never rolls a spell twice.

private val PLAYER = ActorId.PLAYER

private fun aMadeUpGoblinOnTheFighter(name: String, fighterHp: Int? = null) = anArena(
    aGoblin(statBlock = testMonster(name)) to Square(5, 4), thePlayer(SRD_FIGHTER, hp = fighterHp) to Square(5, 5),
)

/** The fighter pregen at level 1 answering Fire Bolt, though no class of its casts, in its gear. */
private val A_FIGHTER_KNOWING_FIRE_BOLT = pregen(
    "fighter", "Human Fighter",
    buildOf(
        abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1),
        listOf(level(FIGHTER, skills(Perception, Survival), feats(DEFENSE), skills(Insight), spells(FIRE_BOLT))),
    ).built(),
    "longsword", "shortbow", "chain-mail", "shield",
)

class HitPartsTest {
    @Test
    fun `a goblin's d4 with advantage goes with the first part only`() {
        // Given: 2 on the d4 and 4 on the d6 make 8 Slashing, then 3 Poison
        val expected = Dealt(
            listOf(damagedBy(PLAYER, 8, DamageType.Slashing), damagedBy(PLAYER, 3, DamageType.Poison)),
            listOf(2, 4, 3),
        )

        // When
        val actual = dealtIn(aMadeUpGoblinOnTheFighter("two-part"), GOBLIN, SCIMITAR, PLAYER, 2, 4, 3, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit with advantage rolls every part's dice twice, the d4s first`() {
        // Given: the fighter at 30 takes 2 + 1 + 4 + 3 + 2 Slashing and 2 + 1 Poison
        val expected = Dealt(
            listOf(
                damagedBy(PLAYER, 12, DamageType.Slashing, critical = true),
                damagedBy(PLAYER, 3, DamageType.Poison, critical = true),
            ),
            listOf(2, 1, 4, 3, 2, 1),
        )

        // When
        val actual = dealtIn(
            aMadeUpGoblinOnTheFighter("two-part", fighterHp = 30), GOBLIN, SCIMITAR, PLAYER, 2, 1, 4, 3, 2, 1,
            critical = true, edge = Edge.Advantage,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two parts of one type are dealt at once`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 9, DamageType.Slashing)), listOf(4, 3))

        // When
        val actual = dealtIn(aMadeUpGoblinOnTheFighter("same-type"), GOBLIN, SCIMITAR, PLAYER, 4, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `parts rolling below 0 count as 0, so only the poison hurts`() {
        // Given: 1 - 3 and 3 - 3 Slashing, then 2 Poison
        val expected = Dealt(listOf(damagedBy(PLAYER, 2, DamageType.Poison)), listOf(1, 3, 2))

        // When
        val actual = dealtIn(aMadeUpGoblinOnTheFighter("weak"), GOBLIN, SCIMITAR, PLAYER, 1, 3, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part below 0 takes nothing from another of its type`() {
        // Given: 1 - 3 counts as 0 and 4 - 3 is 1 Slashing, then 2 Poison
        val expected =
            Dealt(listOf(damagedBy(PLAYER, 1, DamageType.Slashing), damagedBy(PLAYER, 2, DamageType.Poison)), listOf(1, 4, 2))

        // When
        val actual = dealtIn(aMadeUpGoblinOnTheFighter("weak"), GOBLIN, SCIMITAR, PLAYER, 1, 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `parts at 1 each are added before they are dealt`() {
        // Given: 4 - 3 and 4 - 3 Slashing, then 2 Poison
        val expected =
            Dealt(listOf(damagedBy(PLAYER, 2, DamageType.Slashing), damagedBy(PLAYER, 2, DamageType.Poison)), listOf(4, 4, 2))

        // When
        val actual = dealtIn(aMadeUpGoblinOnTheFighter("weak"), GOBLIN, SCIMITAR, PLAYER, 4, 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a petrified goblin vulnerable to slashing halves, then doubles`() {
        // Given: 7 is 6
        val stone = aGoblin(effects = listOf(given(Condition.Petrified, by = GOBLIN)), statBlock = testMonster("slash-vulnerable"))
        val fight = anArena(thePlayer(SRD_FIGHTER).copy(usedThisTurn = listOf(SAVAGE_ATTACKER_MARK)) to Square(5, 5), stone to Square(5, 4))
        val expected = Dealt(listOf(damagedBy(GOBLIN, 6, DamageType.Slashing)), listOf(4))

        // When
        val actual = dealtIn(fight, PLAYER, LONGSWORD, GOBLIN, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `savage attacker never rolls a spell twice`() {
        // Given
        val fight = anArena(thePlayer(A_FIGHTER_KNOWING_FIRE_BOLT) to Square(5, 10), aGoblin(hp = 30) to Square(5, 4))
        val expected = Dealt(listOf(damagedBy(GOBLIN, 7, DamageType.Fire)), listOf(7))

        // When
        val actual = dealtIn(fight, PLAYER, CAST_FIRE_BOLT, GOBLIN, 7)

        // Then
        assertEquals(expected, actual)
    }
}
