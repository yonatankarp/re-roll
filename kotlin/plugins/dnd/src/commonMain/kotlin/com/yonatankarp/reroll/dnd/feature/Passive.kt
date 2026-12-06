package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.rest.Rest

/** Something a feature does all the time, without being used. */
sealed interface Passive {
    /** A bonus to Armor Class while wearing armour of any type, as the Defense fighting style's +1. */
    data class ArmorClassInArmor(val bonus: Int) : Passive

    /** The proficiency bonus added to Initiative, as Alert's. */
    data object ProficiencyToInitiative : Passive

    /** Once a turn, a weapon's damage dice are rolled twice and the higher kept, as the Savage Attacker feat's. */
    data object SavageAttacker : Passive

    /** Heroic Inspiration as each [rest] ends, as a human's Resourceful trait gives after a Long Rest. */
    data class InspirationAfterRest(val rest: Rest) : Passive

    /** Attack rolls land as Critical Hits on a d20 of [from] or more, as Improved Critical's 19. */
    data class CriticalRange(val from: D20Face) : Passive

    /** The extra attack with a Light weapon in the other hand keeps the ability modifier, as Two-Weapon Fighting's. */
    data object TwoWeaponFighting : Passive
}
