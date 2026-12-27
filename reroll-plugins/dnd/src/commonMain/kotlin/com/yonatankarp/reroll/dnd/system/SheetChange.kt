package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.character.Background
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.OriginPick
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.TextAnswer

/** Something the player does on the sheet, each offered under its own option. */
sealed interface SheetChange {
    val option: Option

    /** Look at the next part of the sheet, [section]. */
    data class Next(val section: Sheet.Section) : SheetChange {
        override val option: Option get() = Option(Option.Id("next"), "Next")
    }

    /** Begin the adventure as the hero on the sheet. */
    data object Accept : SheetChange {
        override val option: Option get() = Option(Option.Id("accept"), "Begin the adventure")
    }

    /** Look at [section]. */
    data class Look(val section: Sheet.Section) : SheetChange {
        override val option: Option get() = Option(Option.Id("at:${section.label}"), "Go to ${section.label}")
    }

    data class ChooseSpecies(val species: Species) : SheetChange {
        override val option: Option get() = Option(Option.Id("species:${species.id}"), "Species: ${species.id}")
    }

    data class ChooseClass(val characterClass: CharacterClass) : SheetChange {
        override val option: Option
            get() = Option(Option.Id("class:${characterClass.id}"), "Class: ${characterClass.id}")
    }

    data class ChooseBackground(val background: Background) : SheetChange {
        override val option: Option
            get() = Option(Option.Id("background:${background.id}"), "Background: ${background.id}")
    }

    data class ChooseMethod(val method: ScoreMethod) : SheetChange {
        override val option: Option
            get() = when (method) {
                ScoreMethod.Standard -> Option(Option.Id("method:standard"), "Use the standard array")
                ScoreMethod.PointBuy -> Option(Option.Id("method:pointBuy"), "Buy the scores with points")
            }
    }

    data class ChooseScores(val scores: AbilityScores) : SheetChange {
        override val option: Option
            get() = Option(
                Option.Id("scores:" + Ability.entries.joinToString(",") { "${it.code}=${scores[it].value}" }),
                "Scores: " + Ability.entries.joinToString(", ") { "${it.code.uppercase()} ${scores[it].value}" },
            )
    }

    /** Raise the background's abilities by [increase]. */
    data class ChooseIncrease(val increase: Map<Ability, Int>) : SheetChange {
        override val option: Option
            get() = Option(
                Option.Id("increase:" + increase.entries.joinToString(",") { (ability, amount) -> "${ability.code}:$amount" }),
                increase.entries.joinToString(", ") { (ability, amount) -> "+$amount ${ability.code.uppercase()}" },
            )
    }

    /** Answer the choice keyed [slot] with [picks], in order; the sheet fills any it can't take. */
    data class ChoosePicks(val slot: String, val picks: List<Pick>) : SheetChange {
        override val option: Option
            get() = Option(
                Option.Id("pick:$slot=" + picks.joinToString("|") { it.option.id.value }),
                "Take " + picks.joinToString(", ") { it.option.label },
            )
    }

    /** Call the hero [name], typed by the player: never offered, its option is the text typed to make it. */
    data class Name(val name: String) : SheetChange {
        init {
            require(TYPED.takes(name)) { "Not a name a hero can have: \"$name\"" }
        }

        override val option: Option get() = Option(Option.Id("$PREFIX$name"), name)

        companion object {
            /** What a typed change names the hero by: these first, then the name. */
            const val PREFIX = "name:"

            /** A hero's name: up to 40 characters, trimmed, printable. */
            val TYPED = TextAnswer("Name", 40)
        }
    }

    /** Answer the origin choice keyed [slot] with [picks], in order; the sheet fills any it can't take. */
    data class ChooseOriginPicks(val slot: String, val picks: List<OriginPick>) : SheetChange {
        override val option: Option
            get() = Option(
                Option.Id("pick:$slot=" + picks.joinToString("|") { it.option.id.value }),
                "Take " + picks.joinToString(", ") { it.option.label },
            )
    }
}

/** How an answer names the ability: its first three letters. */
internal val Ability.code: String
    get() = when (this) {
        Ability.Strength -> "str"
        Ability.Dexterity -> "dex"
        Ability.Constitution -> "con"
        Ability.Intelligence -> "int"
        Ability.Wisdom -> "wis"
        Ability.Charisma -> "cha"
    }
