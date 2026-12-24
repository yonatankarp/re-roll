package com.yonatankarp.reroll.dnd.character

/** What keeps a character from Martial Arts' benefits (SRD 5.2.1 Monk, Martial Arts), in the order it is named. */
enum class MartialArtsBar {
    /** It wears armour. */
    Armour,

    /** It holds a Shield. */
    Shield,

    /** A weapon to hand is no Monk weapon. */
    NonMonkWeapon,
}
