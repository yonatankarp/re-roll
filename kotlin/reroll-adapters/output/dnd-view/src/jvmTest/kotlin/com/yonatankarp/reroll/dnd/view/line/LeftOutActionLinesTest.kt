package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.action
import com.yonatankarp.reroll.dnd.monster.printed
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.ROADSIDE_GOBLIN_2
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.SRD_ARMOUR
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_MONSTERS
import com.yonatankarp.reroll.dnd.system.SRD_SHIELDS
import com.yonatankarp.reroll.dnd.system.SRD_WEAPONS
import com.yonatankarp.reroll.dnd.system.SrdItems
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An action a stat block prints after one the rules leave out is named as printed: the roadside's goblin warriors
// played from a stat block shaped as the SRD's wererat's, whose Bite, printed first, is left out, and whose Scratch
// (+4, 5 feet, 1d4 + 2 Slashing) plays at its printed place, the second.

private val GOBLIN_WARRIOR = requireNotNull(ContentId.parse("srd52:monster/goblin-warrior"))
private val A_WERERAT = Monster(
    12, 33, abilityScores(10, 15, 12, 11, 10, 8), 2, 2,
    listOf(Monster.Told("Bite", attackWithTheAction = true), action("Scratch", 4, 5, printed("1d4", 2, DamageType.Slashing))),
    null,
    initiative = 2, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null,
    bonusTactics = emptySet(), creatureType = CreatureType.Monstrosity,
)

private val RULEBOOK = when (
    val result = Rulebook.of(
        listOf(SRD_FIGHTER), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS + (Monster.Id(GOBLIN_WARRIOR) to A_WERERAT),
        SrdItems.catalogue,
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

class LeftOutActionLinesTest {
    @Test
    fun `a scratch printed after a bite left out is named as printed`() {
        // Given
        val roll = DndEvent.RollReported(
            ROADSIDE_GOBLIN_2, D20Face.of(15), 19,
            DndEvent.RollReported.Against.Attack(ActorId.PLAYER, 21, AttackOutcome.Miss, KnownAction.Id.Printed(1)),
        )
        val expected = "Goblin Warrior 2 uses Scratch on Hollis Brand: rolled 15, total 19 against AC 21, miss."

        // When
        val actual = DndView(RULEBOOK, ShippedWords).line(Occurrence.Own(roll), THE_ROADSIDE)

        // Then
        assertEquals(expected, actual)
    }
}
