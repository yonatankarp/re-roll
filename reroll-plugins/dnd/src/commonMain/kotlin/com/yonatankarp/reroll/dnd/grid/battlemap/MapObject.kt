package com.yonatankarp.reroll.dnd.grid.battlemap

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.jvm.JvmInline

/**
 * A thing on a fight's map that can be broken, as Breaking Objects has it: on the squares it stands [at], with its Armor
 * Class [ac] and its Hit Points [maxHp], the damage types it is written [immune] to, [resists] and is [vulnerable] to,
 * its damage [threshold] (null: none), whether it [fills] its squares, a wall on them until it is destroyed, and the
 * [burst] it goes off in when it is (null: none), and the [name] the player knows it by, as a sentence names it after a
 * verb ("the north power line"; null: called by its id). A [door] fills its squares, walls on them only while it is shut,
 * and stands as written until the fight opens or shuts it; one Locked opens to a Strength (Athletics) check against its [forceDc] (null:
 * only by breaking it).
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
    val burst: Burst? = null,
    val name: String? = null,
    val door: Door? = null,
    val forceDc: Dc? = null,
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
        require(name == null || name.isNotBlank()) { "An object's name is words" }
        require(door == null || fills) { "A door fills its squares" }
        require(forceDc == null || door != null) { "Only a door is forced" }
    }

    /** The word a map names the object by, unique on its map. */
    @JvmInline
    value class Id(val value: String) {
        init {
            require(value.isNotBlank()) { "An object's id is a word" }
        }

        override fun toString(): String = value
    }

    /**
     * What goes off as the object is destroyed: every creature within [radius] feet of every one of its squares, not
     * behind Total Cover from all of them, makes a saving throw of [save] against [dc], taking the [damage] of [type] on
     * a failure, and half of it on a success where the burst does [half] damage, none otherwise.
     */
    data class Burst(val radius: Int, val save: Ability, val dc: Dc, val damage: DiceExpression, val type: DamageType, val half: Boolean) {
        init {
            require(radius >= 1) { "A burst reaches 1 foot or more, not $radius" }
        }
    }

    /** How a door stands: open, shut, or shut and locked. */
    enum class Door { Open, Closed, Locked }

    /** The same door standing [to]. */
    internal fun standing(to: Door): MapObject {
        check(door != null) { "$id is no door" }
        return MapObject(id, at, ac, maxHp, immune, resists, vulnerable, threshold, fills, burst, name, to, forceDc)
    }

    /** How it takes damage: what is written of it, and Immunity to Poison and Psychic, which every object has. */
    val defences: DamageResponse
        get() = DamageResponse(emptyList(), resists, vulnerable, immune + DamageType.Poison + DamageType.Psychic, emptySet())

    override fun equals(other: Any?): Boolean = other is MapObject && other.id == id && other.at == at &&
        other.ac == ac && other.maxHp == maxHp && other.immune == immune && other.resists == resists &&
        other.vulnerable == vulnerable && other.threshold == threshold && other.fills == fills && other.burst == burst &&
        other.name == name && other.door == door && other.forceDc == forceDc

    override fun hashCode(): Int = listOf(id, at, ac, maxHp, immune, resists, vulnerable, threshold, fills, burst, name, door, forceDc).hashCode()

    override fun toString(): String = "MapObject(id=$id, at=$at, ac=$ac, maxHp=$maxHp, immune=$immune, " +
        "resists=$resists, vulnerable=$vulnerable, threshold=$threshold, fills=$fills, burst=$burst, name=$name, door=$door, forceDc=$forceDc)"
}
