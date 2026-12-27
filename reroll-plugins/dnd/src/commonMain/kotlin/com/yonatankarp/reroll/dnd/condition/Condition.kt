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

    /** Attack rolls against a creature with it have Advantage: Paralyzed, Petrified, Restrained, Stunned or Unconscious. */
    val opensToAttacks: Boolean get() = this in OPENING

    /**
     * A creature with it has Disadvantage on its attack rolls: Poisoned, Prone or Restrained. Being Frightened does too
     * only while the creature sees what it fears, and being Blinded only past its Blindsight, so neither is one.
     */
    val hampersAttacks: Boolean get() = this in HAMPERING

    /** It is given by a creature, which a creature with it fears or is charmed by: Frightened or Charmed. */
    val sourced: Boolean get() = this == Frightened || this == Charmed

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

private val OPENING = setOf(
    Condition.Paralyzed,
    Condition.Petrified,
    Condition.Restrained,
    Condition.Stunned,
    Condition.Unconscious,
)

private val HAMPERING = setOf(Condition.Poisoned, Condition.Prone, Condition.Restrained)
