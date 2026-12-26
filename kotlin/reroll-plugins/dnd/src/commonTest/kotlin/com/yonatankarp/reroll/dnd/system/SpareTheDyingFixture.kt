package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

// Spare the Dying (SRD 5.2.1): an Action, 15 feet, a creature at 0 Hit Points and not dead becomes Stable with no
// check; the range doubles at levels 5, 11 and 17. The cleric casts it from 5,5 at a dying ally, a goblin far off on
// 25,25.

internal const val SPARE_THE_DYING_KEY = "spell:srd52:spell/spare-the-dying"

internal val SPARE_THE_DYING = Spell(
    spellId("spare-the-dying"), Spell.Level.of(0), 15,
    Automatic.Gives(Spell.Side.Allies, Spell.Targets.Creatures(1), Automatic.Stabilize),
    doublesRange = true,
)

/** The cleric pregen as the player at [level], with Spare the Dying beside Sacred Flame. */
fun theClericSparing(level: Int = 1): Actor = thePlayer(SRD_CLERIC).copy(
    build = clericPregen(level, cantrips = listOf(SACRED_FLAME, SPARE_THE_DYING)).built(),
)

/** The cleric's turn at [level] on 5,5 with [ally] on [at] and a goblin far off. */
fun theClericSparing(ally: Actor, at: Square, level: Int = 1): DndState =
    anArena(theClericSparing(level) to Square(5, 5), ally to at, aGoblin() to Square(25, 25))
