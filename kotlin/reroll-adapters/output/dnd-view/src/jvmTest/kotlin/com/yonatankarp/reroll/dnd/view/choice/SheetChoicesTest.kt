package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.system.THE_RULEBOOK_WITH_COMPANIONS
import com.yonatankarp.reroll.dnd.system.THE_RULEBOOK_WITH_EVERY_SPECIES
import com.yonatankarp.reroll.dnd.system.THE_RULES_WITH_COMPANIONS
import com.yonatankarp.reroll.dnd.system.THE_RULES_WITH_EVERY_SPECIES
import com.yonatankarp.reroll.dnd.system.aNewRun
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.Playing
import com.yonatankarp.reroll.dnd.view.ShippedWords
import kotlin.test.Test
import kotlin.test.assertEquals

// Building a hero on the sheet, from the content companions are made from and with every species: each change it
// offers, named.

/** The sheet a hero is built on with every species to choose from, once [change] is made on it. */
private fun theSheetOnceChanged(change: String) = Playing(
    aNewRun(THE_RULES_WITH_EVERY_SPECIES),
    rules = THE_RULES_WITH_EVERY_SPECIES,
    view = DndView(THE_RULEBOOK_WITH_EVERY_SPECIES, ShippedWords),
).let { playing ->
    val (sheet, _) = playing.after(requireNotNull(playing.next()), "build")
    playing.after(sheet, change).second.labels().toMap()
}

class SheetChoicesTest {
    @Test
    fun `each change on the sheet names what it puts there`() {
        // Given
        val view = DndView(THE_RULEBOOK_WITH_COMPANIONS, ShippedWords)
        val playing = Playing(aNewRun(THE_RULES_WITH_COMPANIONS), rules = THE_RULES_WITH_COMPANIONS, view = view)
        val (sheet, _) = playing.after(requireNotNull(playing.next()), "build")
        val expected = mapOf(
            "next" to "Next",
            "accept" to "Begin the adventure",
            "at:class" to "Go to class",
            "species:srd52:species/orc" to "Species: Orc",
            "class:srd52:class/rogue" to "Class: Rogue",
            "background:srd52:background/criminal" to "Background: Criminal",
            "method:pointBuy" to "Buy the scores with points",
            "scores:str=14,dex=15,con=13,int=8,wis=12,cha=10" to "Scores: STR 14, DEX 15, CON 13, INT 8, WIS 12, CHA 10",
            "increase:str:2,con:1" to "+2 STR, +1 CON",
            "pick:skills=animalHandling|perception" to "Take Animal Handling, Perception",
            "pick:fighting-style=srd52:feat/two-weapon-fighting" to "Take Two-Weapon Fighting",
            "pick:weapon-mastery=srd52:item/club|srd52:item/heavy-crossbow|srd52:item/blowgun" to
                "Take Club, Heavy Crossbow, Blowgun",
        )

        // When
        val actual = playing.shown(sheet).labels().toMap().filterKeys(expected::containsKey)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf picks its lineage by name and the ability it casts with in full`() {
        // Given
        val expected = mapOf(
            "pick:elf-lineage=srd52:feature/elf-high-elf-lineage" to "Take High Elf",
            "pick:elf-spellcasting=int" to "Take Intelligence",
        )

        // When
        val actual = theSheetOnceChanged("species:srd52:species/elf").filterKeys(expected::containsKey)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a human picks a skill and an origin feat by name`() {
        // Given
        val expected = mapOf(
            "pick:human-skills=sleightOfHand" to "Take Sleight of Hand",
            "pick:human-feat=srd52:feat/magic-initiate-cleric" to "Take Magic Initiate (Cleric)",
        )

        // When
        val actual = theSheetOnceChanged("species:srd52:species/human").filterKeys(expected::containsKey)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric picks levelled spells with their levels and a way of its divine order by its id, shown by its name`() {
        // Given
        val expected = mapOf(
            "pick:spells=srd52:spell/shield-of-faith|srd52:spell/healing-word|srd52:spell/guiding-bolt|srd52:spell/bless" to
                "Take Shield of Faith (level 1), Healing Word (level 1), Guiding Bolt (level 1), Bless (level 1)",
            "pick:variant:srd52:feature/divine-order=thaumaturge" to "Take Thaumaturge",
        )

        // When
        val actual = theSheetOnceChanged("class:srd52:class/cleric").filterKeys(expected::containsKey)

        // Then
        assertEquals(expected, actual)
    }
}
