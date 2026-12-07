package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.kernel.content.ContentId

/** Content that names its entries by [names] and its pregens' heroes by [heroes], each by the entry's id. */
class WordsOf(private val names: Map<String, String>, private val heroes: Map<String, String>) : ContentWords {
    override fun name(entry: ContentId): String? = names[entry.toString()]

    override fun hero(pregen: Pregen.Id): String? = heroes[pregen.content.toString()]
}

/** The names the shipped SRD rules and the goblin ambush give the entries the tests read, as their files print them. */
val SHIPPED_NAMES = mapOf(
    "srd52:background/acolyte" to "Acolyte",
    "srd52:background/soldier" to "Soldier",
    "srd52:class/cleric" to "Cleric",
    "srd52:class/fighter" to "Fighter",
    "srd52:class/wizard" to "Wizard",
    "srd52:feature/second-wind" to "Second Wind",
    "srd52:item/longsword" to "Longsword",
    "srd52:item/mace" to "Mace",
    "srd52:item/potion-of-healing" to "Potion of Healing",
    "srd52:item/ring-of-protection" to "Ring of Protection",
    "srd52:item/scale-mail" to "Scale Mail",
    "srd52:item/shortbow" to "Shortbow",
    "srd52:monster/goblin-warrior" to "Goblin Warrior",
    "goblin-ambush:monster/chief" to "Goblin Chief",
    "srd52:species/elf" to "Elf",
    "srd52:species/human" to "Human",
    "srd52:spell/bless" to "Bless",
    "srd52:spell/cure-wounds" to "Cure Wounds",
    "srd52:spell/guiding-bolt" to "Guiding Bolt",
    "srd52:spell/healing-word" to "Healing Word",
    "srd52:spell/sacred-flame" to "Sacred Flame",
)

/** The heroes the shipped SRD pregens are played as. */
val SHIPPED_HEROES = mapOf(
    "srd52:pregen/cleric" to "Dara Wynn",
    "srd52:pregen/fighter" to "Hollis Brand",
    "srd52:pregen/rogue" to "Nell Tanner",
    "srd52:pregen/wizard" to "Corin Vale",
)

/** The shipped content's words. */
val ShippedWords = WordsOf(SHIPPED_NAMES, SHIPPED_HEROES)
