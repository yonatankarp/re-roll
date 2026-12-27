package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.equipment.Item
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option

// A Spell Scroll read in a fight: the wizard on 5,5 beside goblin warriors on 5,4 and 6,4, carrying the SRD's Spell
// Scroll of Magic Missile; a scroll of Magic Missile made up at level 2, above a level 1 wizard's slots; and a scroll of
// Bless made up for a cleric, a spell that makes no darts.

/** The SRD's Spell Scroll of Magic Missile. */
val A_SCROLL: ContentId = SrdItems.scrollOfMagicMissile

/** A scroll made up holding Magic Missile written at level 2, so a level 1 wizard checks before it reads it. */
val A_LEVEL_2_SCROLL: ContentId = requireNotNull(ContentId.parse("test:item/spell-scroll-made-up-missile"))

/** A scroll made up holding Bless. */
val A_SCROLL_OF_BLESS: ContentId = requireNotNull(ContentId.parse("test:item/spell-scroll-made-up-bless"))

private val MAGIC_MISSILE_AT_LEVEL_2 = Spell(MAGIC_MISSILE.id, Spell.Level.of(2), MAGIC_MISSILE.range, MAGIC_MISSILE.resolves)

/** The book of a run with the SRD's pregens, monsters and gear, and the two scrolls made up. */
val SCROLL_RULEBOOK: Rulebook = when (
    val result = Rulebook.of(
        listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
        SrdItems.catalogue + mapOf(
            A_LEVEL_2_SCROLL to Item("Spell Scroll (Made-up Missile)", null, null, spell = MAGIC_MISSILE_AT_LEVEL_2),
            A_SCROLL_OF_BLESS to Item("Spell Scroll (Bless)", null, null, spell = BLESS),
        ),
    )
) {
    is Rulebook.Result.Built -> result.rulebook
    is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
}

/** The rules of [SCROLL_RULEBOOK]. */
val SCROLL_RULES = DndSystem(SCROLL_RULEBOOK)

/** [reader] carrying [items] at hand, the [stowed] ones in its pack. */
fun carrying(reader: Actor, vararg items: ContentId, stowed: List<ContentId> = emptyList()): Actor =
    reader.copy(inventory = Actor.Inventory(items.toList(), stowed))

/** [reader] on 5,5 on its turn, a goblin warrior of [goblin] Hit Points on 5,4 and one of [hurtGoblin] on 6,4. */
fun facingTwoGoblins(reader: Actor, goblin: Int = 10, hurtGoblin: Int = 10): DndState =
    anArena(reader to Square(5, 5), aGoblin(hp = goblin) to Square(5, 4), aGoblin(GOBLIN_2, hp = hurtGoblin) to Square(6, 4))

/** The options of this turn, by id, but its tactics, its move, its flight and its end. */
fun DndState.actionsOffered(): List<String> = checkNotNull(SCROLL_RULES.nextDecision(this)).options.map { it.id.value }
    .filterNot { it.startsWith("tactic:") || it == "move" || it == "pass" || it == "flee" }

/** The option of reading [scroll], named [name], with its darts going as [aim] (an id) says, in [words]. */
fun readingOption(aim: String, words: String, scroll: ContentId = A_SCROLL, name: String = "Spell Scroll (Magic Missile)") =
    Option(Option.Id("item:$scroll|$aim"), "Read $name: $words")

/** The player reading [scroll], named [name], its darts going as [aim] says. */
fun reading(aim: TurnChoice.Cast.Aim, scroll: ContentId = A_SCROLL, name: String = "Spell Scroll (Magic Missile)"): DndFrame =
    DndFrame.TakeAction(ActorId.PLAYER, TurnChoice.Read(scroll, name, aim))
