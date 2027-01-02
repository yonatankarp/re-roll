package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Icon
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.atHand
import com.yonatankarp.reroll.dnd.system.attunementLimit
import com.yonatankarp.reroll.dnd.system.changes
import com.yonatankarp.reroll.dnd.system.chargesLeft
import com.yonatankarp.reroll.dnd.system.dousingBetween
import com.yonatankarp.reroll.dnd.system.drinking
import com.yonatankarp.reroll.dnd.system.lightHeld
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.view.words.ContentWords
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.charges
import com.yonatankarp.reroll.dnd.view.words.coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.math.roundToInt

/**
 * What a character carries, as its sheet lists it: the party's gold on the player's sheet, the weight carried against
 * what its Strength allows, how many magic items it is attuned to once it carries one that needs it, then each item
 * once, in the order it came by it, pictured as a weapon, armour, a potion or other gear, saying whether it is worn or
 * attuned, and on the living player's sheet the change its rules
 * allow to it, putting on before taking off, attuning or ending that, drinking a potion, and putting out the light it
 * holds outside a fight, each with when it can be made.
 */
internal class EquipmentRows(private val rulebook: Rulebook, private val names: Names, private val words: ContentWords) {
    fun of(actor: Actor, build: CharacterBuild, state: DndState): List<Sheet.Row> {
        val player = actor.id == ActorId.PLAYER
        // The dead change no gear: their rows show its state and offer nothing.
        val offers = player && !actor.isDead
        val changes = if (offers) actor.changes(rulebook, found = null) else emptyList()
        val atHand = actor.atHand()
        val items = actor.inventory.items.distinct().map { item ->
            val count = actor.inventory.items.count { it == item }
            val label = names.nameOf(item) + (if (count > 1) " ×$count" else "") +
                charges(actor.chargesLeft(item, rulebook), rulebook.item(item)?.charges?.most) +
                if (usable(build, item)) "" else " (can't use)"
            val gear = rulebook.weapon(item) != null || rulebook.armor(item) != null || rulebook.shield(item) != null
            val attunes = rulebook.item(item)?.attunement == true
            if (gear) {
                val answer = changes.firstOrNull { it.item == item }?.let { change ->
                    Sheet.Answer(change.option.id, change.label, GEAR_HINT)
                }
                val icon = if (rulebook.weapon(item) != null) Icon.Weapon else Icon.Armor
                Sheet.Row(label, if (item in atHand) "Equipped" else "In pack", words.text(item), answer = answer, icon = icon)
            } else if (attunes) {
                val attuned = item in actor.attuned
                val answer = when {
                    !offers -> null
                    attuned -> Sheet.Answer(GearChoice.unattuning(item), "End attunement", ATTUNE_HINT)
                    actor.attuned.size < actor.attunementLimit -> Sheet.Answer(GearChoice.attuning(item), "Attune", ATTUNE_HINT)
                    else -> Sheet.Answer(GearChoice.attuning(item), "Attune", "Already attuned to ${actor.attunementLimit} items")
                }
                Sheet.Row(label, if (attuned) "Attuned" else "Not attuned", words.text(item), answer = answer, icon = Icon.Gear)
            } else {
                val potion = rulebook.item(item)?.healing != null
                val answer = when {
                    offers && potion ->
                        Sheet.Answer(drinking(item), "Drink", if (actor.hp >= actor.maxHp(rulebook)) FULL_HINT else DRINK_HINT)
                    offers && state.combat == null && item == actor.lightHeld(rulebook) ->
                        Sheet.Answer(dousingBetween(actor.id), "Put out your ${rulebook.item(item)?.name ?: names.nameOf(item)}", null)
                    else -> null
                }
                Sheet.Row(label, "", words.text(item), answer = answer, icon = if (potion) Icon.Potion else Icon.Gear)
            }
        }
        val attuning = actor.attuned.isNotEmpty() || actor.inventory.items.any { rulebook.item(it)?.attunement == true }
        val attunement = Sheet.Row("Attunement", "${actor.attuned.size} of ${actor.attunementLimit}").takeIf { attuning }
        return listOfNotNull(Sheet.Row("Gold", coins(state.gold)).takeIf { player }, carrying(actor, build), attunement) + items
    }

    /** Whether the character can use [item]: a weapon its classes are trained with, armour or a shield it is trained in. */
    private fun usable(build: CharacterBuild, item: ContentId): Boolean {
        rulebook.weapon(item)?.let { weapon -> return build.classes.any { it.weaponTraining.covers(weapon) } }
        rulebook.armor(item)?.let { return build.armorTraining.covers(it) }
        rulebook.shield(item)?.let { return build.armorTraining.shields }
        return true
    }

    /** The weight carried against what its Strength and size allow, and what going over does to its Speed. */
    private fun carrying(actor: Actor, build: CharacterBuild): Sheet.Row {
        val carried = actor.inventory.items.sumOf { words.weight(it) ?: 0.0 }
        val perStrength = words.size(build.species.id)?.let(CAPACITY::get) ?: LARGER_THAN_LARGE
        val capacity = build.abilities[Ability.Strength].value * perStrength
        val note = when {
            carried > capacity * 2 -> "Too heavy to move"
            carried > capacity -> "Over capacity: Speed 5 feet"
            else -> null
        }
        return Sheet.Row("Carrying", "${pounds(carried)} of ${pounds(capacity)} lb", note = note)
    }

    /** A change's word on its row: putting on or taking off. */
    private val GearChoice.Change.label: String
        get() = when (this) {
            is GearChoice.Change.Equip -> "Equip"
            is GearChoice.Change.Stow -> "Stow"
            is GearChoice.Change.Attune -> "Attune"
            is GearChoice.Change.Unattune -> "End attunement"
        }

    private companion object {
        const val GEAR_HINT = "Change gear between choices, outside a fight"
        const val ATTUNE_HINT = "Attune where the party can rest"
        const val DRINK_HINT = "Drink between choices, or on your turn in a fight"
        const val FULL_HINT = "Already at full health"

        /** Pounds carried for each point of Strength, by size. */
        val CAPACITY = mapOf("tiny" to 7.5, "small" to 15.0, "medium" to 15.0, "large" to 30.0)
        const val LARGER_THAN_LARGE = 60.0
    }
}

/** A weight to a tenth of a pound, without a tenth when it is whole: "3", "47.5". */
private fun pounds(weight: Double): String {
    val tenths = (weight * 10).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
}
