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

    companion object {
        /** Every condition, from the one that hampers a creature most to the one that hampers it least. */
        val worstFirst: List<Condition> = listOf(
            Paralyzed, Petrified, Stunned, Unconscious, Incapacitated, Restrained, Blinded, Charmed, Frightened,
            Poisoned, Grappled, Prone, Deafened, Invisible,
        )
    }
}

private val INCAPACITATING = setOf(
    Condition.Incapacitated,
    Condition.Paralyzed,
    Condition.Petrified,
    Condition.Stunned,
    Condition.Unconscious,
)
