package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.jvm.JvmInline

/**
 * A thing on a fight's map that can be broken, as Breaking Objects has it: on the squares it stands [at], with its Armor
 * Class [ac] and its Hit Points [maxHp], the damage types it is written [immune] to, [resists] and is [vulnerable] to,
 * its damage [threshold] (null: none), and whether it [fills] its squares, a wall on them until it is destroyed.
 */
class MapObject(
    val id: Id,
    at: Set<Square>,
    val ac: Int,
    val maxHp: Int,
    immune: Set<DamageType>,
    resists: Set<DamageType>,
    vulnerable: Set<DamageType>,
    val threshold: Int?,
    val fills: Boolean,
) {
    val at: Set<Square> = at.toSet()
    val immune: Set<DamageType> = immune.toSet()
    val resists: Set<DamageType> = resists.toSet()
    val vulnerable: Set<DamageType> = vulnerable.toSet()

    init {
        require(this.at.isNotEmpty()) { "An object stands on at least one square" }
        require(ac >= 1) { "An object's Armor Class is 1 or more, not $ac" }
        require(maxHp >= 1) { "An object has 1 Hit Point or more, not $maxHp" }
        require(threshold == null || threshold >= 1) { "A damage threshold is 1 or more, not $threshold" }
    }

    /** The word a map names the object by, unique on its map. */
    @JvmInline
    value class Id(val value: String) {
        init {
            require(value.isNotBlank()) { "An object's id is a word" }
        }

        override fun toString(): String = value
    }

    /** How it takes damage: what is written of it, and Immunity to Poison and Psychic, which every object has. */
    val defences: DamageResponse
        get() = DamageResponse(emptyList(), resists, vulnerable, immune + DamageType.Poison + DamageType.Psychic, emptySet())

    override fun equals(other: Any?): Boolean = other is MapObject && other.id == id && other.at == at &&
        other.ac == ac && other.maxHp == maxHp && other.immune == immune && other.resists == resists &&
        other.vulnerable == vulnerable && other.threshold == threshold && other.fills == fills

    override fun hashCode(): Int = listOf(id, at, ac, maxHp, immune, resists, vulnerable, threshold, fills).hashCode()

    override fun toString(): String = "MapObject(id=$id, at=$at, ac=$ac, maxHp=$maxHp, immune=$immune, " +
        "resists=$resists, vulnerable=$vulnerable, threshold=$threshold, fills=$fills)"
}
