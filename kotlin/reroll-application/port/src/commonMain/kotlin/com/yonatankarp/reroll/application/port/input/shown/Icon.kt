package com.yonatankarp.reroll.application.port.input.shown

/**
 * A small picture a rule system puts beside what it shows, such as a line of the journal, a thing carried, or a
 * tile of making a hero; each is named for what it pictures, never for what a rule system means by it.
 */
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

    /** Two figures standing side by side. */
    Figures,

    /** A quill. */
    Quill,

    /** An anvil. */
    Anvil,

    /** A sword over a shield. */
    SwordAndShield,

    /** An arrow in a target. */
    Bullseye,

    /** A wand among sparks. */
    Wand,

    /** A mask over the eyes. */
    Mask,

    /** A heart over an open hand. */
    HeartInHand,

    /** A double-headed axe. */
    Axe,

    /** A lute. */
    Lute,

    /** A sun. */
    Sun,

    /** A sprout. */
    Sprout,

    /** Two swords crossed. */
    CrossedSwords,

    /** A lotus. */
    Lotus,

    /** A closed helm. */
    Helm,

    /** A drawn bow. */
    Bow,

    /** A dagger. */
    Dagger,

    /** A spiral in a ring. */
    Spiral,

    /** An eye with a slit pupil. */
    Eye,

    /** A pointed hat. */
    PointedHat,

    /** A wing. */
    Wing,

    /** A dragon's head. */
    DragonHead,

    /** A braided beard. */
    Beard,

    /** A leaf. */
    Leaf,

    /** A mushroom. */
    Mushroom,

    /** A standing stone. */
    StandingStone,

    /** A clover. */
    Clover,

    /** A laurel wreath. */
    Laurel,

    /** A face with tusks. */
    Tusks,

    /** A pair of horns. */
    Horns,
}
