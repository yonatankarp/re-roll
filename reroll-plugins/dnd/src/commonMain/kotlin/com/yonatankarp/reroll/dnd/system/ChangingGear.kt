package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.lessOne
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SceneAction
import com.yonatankarp.reroll.kernel.system.SystemResult

// Changing gear: after a find, only putting on what was just found, so the moment stays short; at rest, putting on
// and taking off anything carried, and attuning to a magic item or ending that; between a scene's choices, the same
// from the sheet, and drinking a potion.

// How many magic items a character can be attuned to at once, with no passive raising it.
private const val ATTUNEMENT_LIMIT = 3

/** How many magic items [this] creature can be attuned to at once: three, or as many as a passive of its allows. */
val Actor.attunementLimit: Int
    get() = build?.passives.orEmpty().filterIsInstance<Passive.AttunementSlots>().maxOfOrNull { it.count } ?: ATTUNEMENT_LIMIT

/** What the player's character is asked at [step]: what was found, or its gear at rest, and what it can change. */
internal fun gearStep(step: DndFrame.ChoosingGear, state: DndState, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val player = checkNotNull(state.actors[ActorId.PLAYER]) { "The player has no character" }
    val carried = player.inventory.items.size
    return when (step) {
        is DndFrame.GearStep -> {
            val choice = GearChoice(step, player.changes(rulebook, step.items))
            val gold = listOf(step.gold).filter { it > Coins.None }.map(Coins::toString)
            val names = step.items.map { rulebook.itemNamed(it).name }
            val told = (gold + names).joinToString(", ").ifEmpty { "nothing of value" }
            Decision("dnd5.5e:found:$carried:${step.step}", player.id, "Found: $told.", choice.options, choice)
        }
        is DndFrame.GearAtRest -> {
            val choice = GearChoice(step, player.changes(rulebook, found = null))
            val prompt = "Change your gear. You are attuned to ${player.attuned.size} of ${player.attunementLimit} items."
            Decision("dnd5.5e:gear:$carried:${step.step}", player.id, prompt, choice.options, choice)
        }
    }
}

/** The player's character makes [change] to its gear ([changing]), then chooses again after [step]. */
internal fun changedGear(
    change: GearChoice.Change,
    step: DndFrame.ChoosingGear,
    state: DndState,
    rulebook: Rulebook,
): SystemResult<DndEvent, DndFrame, DndResume> =
    SystemResult(events = state.actors.getValue(ActorId.PLAYER).changing(change, rulebook), next = listOf(Next.Run(again(step))))

/** The player's character makes [change] to its gear ([changing]), and nothing follows. */
internal fun changedGear(change: GearChoice.Change, state: DndState, rulebook: Rulebook): SystemResult<DndEvent, DndFrame, DndResume> =
    SystemResult(events = state.actors.getValue(ActorId.PLAYER).changing(change, rulebook))

/** [this] creature's gear once [change] is made, and a base Armor Class a spell gave it ended when it puts on armour. */
private fun Actor.changing(change: GearChoice.Change, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val armoured = change is GearChoice.Change.Equip && rulebook.armor(change.item) != null
    val ended = if (armoured) wardsEndedByArmour() else emptyList()
    return (listOf(changed(change, rulebook)) + ended).map { Occurrence.Own(it) }
}

/**
 * What this creature's gear is once [change] is made: putting on armour or a shield stows whatever of it was worn,
 * stowing puts the item in the pack, and attuning adds the item to those it is attuned to, last.
 */
private fun Actor.changed(change: GearChoice.Change, rulebook: Rulebook): DndEvent.GearChanged = when (change) {
    is GearChoice.Change.Equip -> DndEvent.GearChanged(id, stowedAfterEquipping(change.item, rulebook), attuned)
    is GearChoice.Change.Stow -> DndEvent.GearChanged(id, inventory.stowed + change.item, attuned)
    is GearChoice.Change.Attune -> DndEvent.GearChanged(id, inventory.stowed, attuned + change.item)
    is GearChoice.Change.Unattune -> DndEvent.GearChanged(id, inventory.stowed, attuned - change.item)
}

/**
 * Whether the player's character has anything worth changing at rest: anything to put on, or to attune to or end
 * attunement to. Gear it has at hand, which could only be stowed, is not worth asking about.
 */
internal fun Actor.hasGearToChange(rulebook: Rulebook): Boolean =
    changes(rulebook, found = null).any { change ->
        when (change) {
            is GearChoice.Change.Equip, is GearChoice.Change.Attune, is GearChoice.Change.Unattune -> true
            is GearChoice.Change.Stow -> false
        }
    }

/**
 * What this creature can change of its gear, item by item in the order it first came by each, once each: putting on
 * what is in its pack and it can use, any weapon, and armour or a shield it is trained with, but not a second suit of
 * the armour or a second of the shield it already has on, which would only change places with it; then, at rest,
 * putting what it has at hand in the pack, and attuning to a magic item that needs it and lets it attune while it is
 * attuned to fewer than three, or ending its attunement to one. After a find, only what was [found] is offered, and only to be put on.
 */
fun Actor.changes(rulebook: Rulebook, found: List<ContentId>?): List<GearChoice.Change> {
    val training = build?.armorTraining
    val atHand = atHand()
    return inventory.items.distinct().filter { found == null || it in found }.flatMap { item ->
        val armor = rulebook.armor(item)
        val weapon = rulebook.weapon(item) != null
        val shield = rulebook.shield(item) != null
        val wearable = when {
            weapon -> true
            armor != null -> training?.covers(armor) == true && item !in atHand
            shield -> training?.shields == true && item !in atHand
            else -> false
        }
        val name = rulebook.itemNamed(item).name
        val equip = if (item in inventory.stowed && wearable) listOf(GearChoice.Change.Equip(item, name)) else emptyList()
        val worn = (weapon || armor != null || shield) && item in atHand
        val stow = if (found == null && worn) listOf(GearChoice.Change.Stow(item, name)) else emptyList()
        val attunement = when {
            found != null || rulebook.item(item)?.attunement != true -> emptyList()
            item in attuned -> listOf(GearChoice.Change.Unattune(item, name))
            attuned.size < attunementLimit && mayAttuneTo(rulebook.itemNamed(item)) -> listOf(GearChoice.Change.Attune(item, name))
            else -> emptyList()
        }
        equip + stow + attunement
    }
}

/**
 * What the player may change of its gear between a scene's choices, outside a fight, as from its sheet: one change for
 * each item, as the sheet's row has one button, putting on before taking off, attuning only where the scene leaves time
 * to rest; then drinking each potion that heals it carries, while it is hurt. None before it has a character.
 */
internal fun sceneGearActions(state: DndState, rulebook: Rulebook): List<SceneAction<DndEffect>> {
    val player = state.actors[ActorId.PLAYER]
    if (state.combat != null || player?.build == null) return emptyList()
    val rows = mutableSetOf<ContentId>()
    val changes = player.changes(rulebook, found = null).filter { rows.add(it.item) }
        .map { SceneAction(it.option, DndEffect.ChangeGear(it), needsRest = it.takesARest) }
    val hurt = player.hp < player.maxHp(rulebook)
    val drinks = player.inventory.items.distinct().filter { hurt && rulebook.item(it)?.healing != null }.map { potion ->
        SceneAction(Option(drinking(potion), "Drink ${rulebook.itemNamed(potion).name}"), DndEffect.Drink(potion))
    }
    return changes + drinks
}

/** The answer, between a scene's choices, that has the player drink [potion]. */
fun drinking(potion: ContentId): Option.Id = Option.Id("drink:$potion")

/** The pack once [item] is taken out of it and put on: putting on armour or a shield stows whatever of it was worn. */
internal fun Actor.stowedAfterEquipping(item: ContentId, rulebook: Rulebook): List<ContentId> {
    val replaced = when {
        rulebook.armor(item) != null -> atHand().filter { rulebook.armor(it) != null }
        rulebook.shield(item) != null -> atHand().filter { rulebook.shield(it) != null }
        else -> emptyList()
    }
    return inventory.stowed.lessOne(item) + replaced
}

/** The same moment to choose, once more. */
private fun again(step: DndFrame.ChoosingGear): DndFrame.ChoosingGear = when (step) {
    is DndFrame.GearStep -> DndFrame.GearStep(step.step + 1, step.gold, step.items)
    is DndFrame.GearAtRest -> DndFrame.GearAtRest(step.step + 1)
}
