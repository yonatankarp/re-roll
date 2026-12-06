package com.yonatankarp.reroll.dnd.equipment

/**
 * The weapons a class is proficient with: whole categories, and with [martialOnlyWith], only the martial weapons that
 * have one of those properties, as a Rogue's Finesse or Light ones.
 */
class WeaponTraining(categories: Set<Weapon.Category>, martialOnlyWith: Set<Weapon.Property>?) {
    private val categories: Set<Weapon.Category> = categories.toSet()
    private val martialOnlyWith: Set<Weapon.Property>? = martialOnlyWith?.toSet()

    init {
        require(this.martialOnlyWith?.isEmpty() != true) { "A limit on martial weapons names at least one property" }
    }

    /** Whether the class is proficient with [weapon]: its category is trained, and a martial one meets the limit. */
    fun covers(weapon: Weapon): Boolean {
        if (weapon.category !in categories) return false
        val limit = martialOnlyWith ?: return true
        return when (weapon.category) {
            Weapon.Category.Simple -> true
            Weapon.Category.Martial -> weapon.properties.any { it in limit }
        }
    }
}
