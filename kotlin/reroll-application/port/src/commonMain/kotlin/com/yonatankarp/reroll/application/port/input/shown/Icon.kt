package com.yonatankarp.reroll.application.port.input.shown

/** A small picture a rule system puts beside what it shows, such as a line of the journal or a thing carried. */
enum class Icon {
    /** An attack that struck. */
    Hit,

    /** An attack that missed. */
    Miss,

    /** A spell cast. */
    Spell,

    /** A roll that reached what it had to. */
    Success,

    /** A roll that fell short. */
    Failure,

    /** A short rest, of an hour or so. */
    ShortRest,

    /** A long rest, through a night. */
    LongRest,

    /** A weapon carried. */
    Weapon,

    /** Armour or a shield carried. */
    Armor,

    /** A potion carried. */
    Potion,

    /** Any other thing carried. */
    Gear,
}
