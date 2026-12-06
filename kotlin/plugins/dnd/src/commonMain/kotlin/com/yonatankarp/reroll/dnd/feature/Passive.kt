package com.yonatankarp.reroll.dnd.feature

/** Something a feature does all the time, without being used. */
sealed interface Passive {
    /** A bonus to Armor Class while wearing armour of any type, as the Defense fighting style's +1. */
    data class ArmorClassInArmor(val bonus: Int) : Passive

    /** The proficiency bonus added to Initiative, as Alert's. */
    data object ProficiencyToInitiative : Passive
}
