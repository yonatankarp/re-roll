package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.Stats
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

// Expected values are the TypeScript game's: scratchpad oracle-dnd-d8.ts (deriveStats(...).multiattack and .routines,
// TS multiattackRoutines). Each routine is written as "the chosen attack=[the attacks it makes]", an attack by its
// place as monster:<place>, as TypeScript names them.
class MultiattackRoutinesTest {
    private class Texted(val count: Int, val names: List<String>, val text: String, val expected: String)

    private fun described(stats: Stats): String {
        fun id(action: KnownAction.Id) = when (action) {
            is KnownAction.Id.Printed -> "monster:${action.index}"
        }
        val routines = stats.routines?.entries?.joinToString(", ", "{", "}") { (chosen, made) ->
            "${id(chosen)}=${made.joinToString(", ", "[", "]") { id(it) }}"
        }
        return "multiattack ${stats.multiattack} routines $routines"
    }

    @Test
    fun everyShippedMultiattackMakesTheAttacksTheTypeScriptGameReads() {
        // Given: every shipped stat block whose actions are all plain attacks and whose Multiattack is above 1
        val table = listOf(
            "apparatus-of-the-crab" to "multiattack 2 routines null",
            "avatar-of-death" to "multiattack 2 routines null",
            "animated-armor" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "fire-elemental" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "fire-giant" to
                "multiattack 2 routines {monster:0=[monster:0, monster:0], monster:1=[monster:1, monster:1]}",
            "flesh-golem" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "violet-fungus" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "gargoyle" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "guard-captain" to
                "multiattack 2 routines {monster:0=[monster:0, monster:0], monster:1=[monster:1, monster:1], monster:2=[monster:2, monster:2]}",
            "hippogriff" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "hobgoblin-captain" to
                "multiattack 2 routines {monster:0=[monster:0, monster:0], monster:1=[monster:1, monster:1]}",
            "hydra" to "multiattack 5 routines {monster:0=[monster:0, monster:0, monster:0, monster:0, monster:0]}",
            "manticore" to
                "multiattack 3 routines {monster:0=[monster:0, monster:0, monster:0], monster:1=[monster:1, monster:1, monster:1]}",
            "owlbear" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "sahuagin-warrior" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "scout" to "multiattack 2 routines {monster:0=[monster:0, monster:0], monster:1=[monster:1, monster:1]}",
            "tough-boss" to
                "multiattack 2 routines {monster:0=[monster:0, monster:0], monster:1=[monster:1, monster:1]}",
            "troll" to "multiattack 3 routines {monster:0=[monster:0, monster:0, monster:0]}",
            "vampire-familiar" to
                "multiattack 2 routines {monster:0=[monster:0, monster:0], monster:1=[monster:1, monster:1]}",
            "xorn" to
                "multiattack 4 routines {monster:0=[monster:0, monster:1, monster:1, monster:1], monster:1=[monster:0, monster:1, monster:1, monster:1]}",
            "archelon" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "black-bear" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "giant-eagle" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "giant-shark" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "hippopotamus" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "polar-bear" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "saber-toothed-tiger" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            "triceratops" to "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
        )
        val expected = table.map { (name, routines) -> "$name $routines" }

        // When
        val actual = table.map { (name, _) -> "$name ${described(SrdMultiattackers.all.getValue(name).stats())}" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun aPrintedSentenceIsReadAsTheTypeScriptGameReadsIt() {
        // Given: made-up stat blocks, each attack 1d6 slashing at +3: no text, no Multiattack sentence, a sentence
        // naming no attack, "two X and one Y", a choice of routines, attacks left to fill, the word in capitals, the
        // sentence ending the text or running into the next, a ranged copy, more attacks named than the count, names
        // inside longer words, a name that is not a whole word, a full stop with no space after it, six of an attack,
        // a count in capitals, no room left for the others, more named than the count with others left, and names in
        // another case
        val table = listOf(
            Texted(
                3, listOf("Bite"),
                "",
                "multiattack 3 routines null",
            ),
            Texted(
                2, listOf("Bite", "Claw"),
                "Keen Smell. It smells well. Bite. Melee Attack Roll: +3.",
                "multiattack 2 routines null",
            ),
            Texted(
                2, listOf("Bite", "Claw"),
                "Multiattack. The beast makes two attacks. Bite. Claw.",
                "multiattack 2 routines {monster:0=[monster:0], monster:1=[monster:1]}",
            ),
            Texted(
                3, listOf("Bite", "Claw", "Tail"),
                "Multiattack. The beast makes two Claw attacks and one Bite attack. Tail. Melee.",
                "multiattack 3 routines {monster:0=[monster:0, monster:1, monster:1], monster:1=[monster:0, monster:1, monster:1], monster:2=[monster:2]}",
            ),
            Texted(
                2, listOf("Claws", "Tail", "Hurl Flame"),
                "Multiattack (Dragon Form Only). It makes one Claws attack and one Tail attack, or it makes two Hurl Flame attacks. Claws.",
                "multiattack 2 routines {monster:0=[monster:0, monster:1], monster:1=[monster:0, monster:1], monster:2=[monster:2, monster:2]}",
            ),
            Texted(
                3, listOf("Bite", "Claw", "Sting"),
                "Multiattack.  The beast makes one Bite attack and uses Claw or Sting\nfor the others. Bite.",
                "multiattack 3 routines {monster:0=[monster:0, monster:1, monster:2], monster:1=[monster:0, monster:1, monster:2], monster:2=[monster:0, monster:2, monster:1]}",
            ),
            Texted(
                2, listOf("Rend"),
                "MULTIATTACK. The bear makes TWO rend attacks.",
                "multiattack 2 routines null",
            ),
            Texted(
                4, listOf("Slam"),
                "Multiattack. The golem makes four Slam attacks.",
                "multiattack 4 routines {monster:0=[monster:0, monster:0, monster:0, monster:0]}",
            ),
            Texted(
                2, listOf("Slam"),
                "Multiattack. The golem makes two Slam attacks.Slam.",
                "multiattack 2 routines {monster:0=[monster:0, monster:0]}",
            ),
            Texted(2, listOf("Spear", "Spear (ranged)", "Shield Bash"), "Multiattack. The guard makes two Spear attacks and one Shield Bash attack.", "multiattack 2 routines {monster:0=[monster:0, monster:0, monster:2], monster:1=[monster:1, monster:1, monster:2], monster:2=[monster:0, monster:0, monster:2]}"),
            Texted(
                2, listOf("Bite", "Claw"),
                "Multiattack. The beast makes two Bite attacks and two Claw attacks.",
                "multiattack 2 routines {monster:0=[monster:0, monster:0, monster:1, monster:1], monster:1=[monster:0, monster:0, monster:1, monster:1]}",
            ),
            Texted(
                2, listOf("Rend", "Bite"),
                "Multiattack. The beast makes two Rending attacks and one Bites attack.",
                "multiattack 2 routines {monster:0=[monster:0], monster:1=[monster:1]}",
            ),
            Texted(
                2, listOf("Claw (+1)", "Bite"),
                "Multiattack. The beast makes one Claw (+1) attack and one Bite attack.",
                "multiattack 2 routines {monster:0=[monster:0], monster:1=[monster:1]}",
            ),
            Texted(
                3, listOf("Bite", "Claw"),
                "Multiattack. The beast makes two Claw attacks.Then one Bite attack. Bite.",
                "multiattack 3 routines {monster:0=[monster:0, monster:1, monster:1], monster:1=[monster:0, monster:1, monster:1]}",
            ),
            Texted(
                3, listOf("Bite", "Claw"),
                "Multiattack. The beast makes one Bite attack and six Claw attacks.",
                "multiattack 3 routines {monster:0=[monster:0, monster:1, monster:1, monster:1, monster:1, monster:1, monster:1], monster:1=[monster:0, monster:1, monster:1, monster:1, monster:1, monster:1, monster:1]}",
            ),
            Texted(
                4, listOf("Bite", "Claw"),
                "Multiattack. The beast makes one Bite attack and Two Claw attacks.",
                "multiattack 4 routines {monster:0=[monster:0, monster:1, monster:1], monster:1=[monster:0, monster:1, monster:1]}",
            ),
            Texted(
                2, listOf("Bite", "Claw"),
                "Multiattack. The beast makes two Bite attacks and uses Claw.",
                "multiattack 2 routines {monster:0=[monster:0, monster:0], monster:1=[monster:1, monster:1]}",
            ),
            Texted(
                3, listOf("Bite", "Claw", "Sting"),
                "Multiattack. The beast makes two Bite attacks and two Claw attacks, using Sting too.",
                "multiattack 3 routines {monster:0=[monster:0, monster:0, monster:1, monster:1], monster:1=[monster:0, monster:0, monster:1, monster:1], monster:2=[monster:2, monster:2, monster:2]}",
            ),
            Texted(
                3, listOf("Rend", "Bite"),
                "Multiattack. The bear makes two rend attacks and one BITE attack.",
                "multiattack 3 routines {monster:0=[monster:0, monster:0, monster:1], monster:1=[monster:0, monster:0, monster:1]}",
            ),
        )
        val expected = table.map { it.expected }

        // When
        val actual = table.map { row ->
            val actions = row.names.map {
                Monster.Action(it, Attack(3, listOf(printed("1d6", null, DamageType.Slashing))))
            }
            val monster = Monster(
                monsterId("test:monster/made-up"), 12, 10, abilityScores(), 2, row.count, actions, row.text,
            )
            described(monster.stats())
        }

        // Then
        assertEquals(expected, actual)
    }
}
