package com.yonatankarp.reroll.dnd.state

/** What an effect changes about the creature it is on, other than giving it a condition. */
sealed interface Modifier {
    /** It regains no Hit Points while the effect lasts. */
    data object NoHealing : Modifier
}
