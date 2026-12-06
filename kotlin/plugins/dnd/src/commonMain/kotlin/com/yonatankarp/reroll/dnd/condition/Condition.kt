package com.yonatankarp.reroll.dnd.condition

/** The fourteen conditions. */
enum class Condition {
    Blinded,
    Charmed,
    Deafened,
    Frightened,
    Grappled,
    Incapacitated,
    Invisible,
    Paralyzed,
    Petrified,
    Poisoned,
    Prone,
    Restrained,
    Stunned,
    Unconscious,
    ;

    /** It leaves the creature Incapacitated: Incapacitated itself, Paralyzed, Petrified, Stunned or Unconscious. */
    val incapacitates: Boolean get() = this in INCAPACITATING

    /** It leaves the creature no speed: Grappled, Restrained, or any condition that incapacitates. */
    val holdsInPlace: Boolean get() = this == Grappled || this == Restrained || incapacitates
}

private val INCAPACITATING = setOf(
    Condition.Incapacitated,
    Condition.Paralyzed,
    Condition.Petrified,
    Condition.Stunned,
    Condition.Unconscious,
)
