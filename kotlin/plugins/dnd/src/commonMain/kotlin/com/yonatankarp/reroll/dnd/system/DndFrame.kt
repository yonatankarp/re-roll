package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.kernel.frame.SystemFrame

/** A step the D&D rules run themselves. */
sealed interface DndFrame : SystemFrame {
    /** The player chose to play [pregen]. */
    class CharacterChosen(val pregen: Pregen) : DndFrame
}
