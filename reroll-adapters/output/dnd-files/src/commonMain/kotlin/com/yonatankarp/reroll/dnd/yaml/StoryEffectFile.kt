package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// The effects a story may ask of D&D that the rules do not play yet.
private val UNPLAYED = setOf(
    "castBetween", "changeGear", "coat", "pickItemSkill", "replicate", "replicateMenu", "storeSpell",
    "study", "swap",
).map { "$DND:$it" }.toSet()

// The environmental effects the party is in from now on, and the hours and minutes it spends in them, none unless
// written.
private val environment: Reads<DndEffect.Environment> = Keys.map {
    val effects = required("effects", Values.list(Values.contentId))
    val hours = optional("hours", Values.whole(least = 0)) ?: 0.takeUnless { has("hours") }
    val minutes = optional("minutes", Values.whole(least = 0)) ?: 0.takeUnless { has("minutes") }
    if (effects != null && hours != null && minutes != null) DndEffect.Environment(effects, hours, minutes) else null
}

// The option granted the player's character. A choice among options and a grant to the whole party are not played
// yet, and refuse the part.
private val grant: Reads<DndEffect.GrantOption> = Keys.map {
    refusingNotPlayed("from", "party")
    required("option", Values.contentId)?.let(DndEffect::GrantOption)
}

private val WHO = mapOf("party" to DndEffect.Contagion.Who.Party, "player" to DndEffect.Contagion.Who.Player)

// The disease the party is exposed to, reaching its living characters, or the player's alone, the party unless written,
// with the save its source gives, or the disease's own unless written.
private val contagion: Reads<DndEffect.Contagion> = Keys.map {
    val disease = required("disease", Values.contentId)
    val who = optional("who", Values.oneOf(WHO)) ?: DndEffect.Contagion.Who.Party.takeUnless { has("who") }
    val save = optional("save", DISEASE_SAVE)
    if (disease != null && who != null && (save != null || !has("save"))) DndEffect.Contagion(disease, who, save) else null
}

// A condition left for the party's next fight: on the player's character unless written, given by the stat block it
// is `of`, which a fear and a charm must name and no other condition may, with the save each one it reaches makes,
// lasting the whole fight unless its rounds are written, with the save at the end of each turn that ends it, if written.
// One the rules do not play from a story is told.
private val storyCondition: Reads<DndEffect.StoryCondition> = Keys.map {
    val condition = required("condition", Values.oneOf(Words.conditions))
    val sourced = condition?.sourced == true
    val of = when {
        sourced -> required("of", Values.contentId)
        condition == null -> optional("of", Values.contentId)
        has("of") -> optional("of", Values.contentId).let { refuse("of", Problem.InvalidInput) }
        else -> null
    }
    val who = optional("who", Values.oneOf(WHO + ("companions" to DndEffect.Contagion.Who.Companions)))
        ?: DndEffect.Contagion.Who.Player.takeUnless { has("who") }
    val save = optional("save", DISEASE_SAVE)
    val rounds = optional("rounds", Values.whole(least = 1))
    val repeats = optional("repeats", DISEASE_SAVE)?.let { ActiveEffect.RepeatedSave(it.ability, it.dc) }
    val wellWritten = (of != null || !sourced && !has("of")) && who != null && (save != null || !has("save")) &&
        (rounds != null || !has("rounds")) && (repeats != null || !has("repeats"))
    condition?.takeIf { wellWritten }?.let { DndEffect.StoryCondition(it, of?.let(Monster::Id), checkNotNull(who), save, rounds, repeats) }
        ?.also { if (!it.plays) tellAt("condition", it.condition.name.lowercase()) }
}

// How much a living companion's approval moves, more or less than 0: below 0 it disapproves.
private val approval: Reads<DndEffect.Approval> = Keys.map {
    required("by", Values.whole())?.let { by -> if (by == 0) refuse("by", Problem.InvalidInput) else DndEffect.Approval(by) }
}

private val SIDES = mapOf("party" to Actor.Side.Party, "enemies" to Actor.Side.Enemy)

// The party's members by the ids they play by: the player's character and the companions that join it, seven at most
// in a party of eight.
private val MEMBERS: Map<String, ActorId> =
    mapOf("player" to ActorId.PLAYER) + (1..MOST_COMPANIONS).associate { "companion-$it" to ActorId("companion-$it") }

private const val MOST_COMPANIONS = 7

// The member of the party set apart from the rest, or brought back to it, named by `who`.
private fun <E : DndEffect> member(effect: (ActorId) -> E): Reads<E> = Keys.map { required("who", Values.oneOf(MEMBERS))?.let(effect) }

/**
 * The D&D effect called [name], with [args] as written, or null when D&D has no such effect. Each is a map of its own
 * keys and no other; gold is written in gold pieces.
 */
internal fun readStoryEffect(name: String, args: Yaml): Decoded<DndEffect>? = when (name) {
    "$DND:grantInspiration" -> storyPart(args, Keys.map { DndEffect.GrantInspiration })
    "$DND:treasure" -> storyPart(args, treasure)
    "$DND:spendGold" -> storyPart(args, Keys.map { required("gold", Gold.whole(least = 1))?.let(DndEffect::SpendGold) })
    "$DND:shop" -> storyPart(args, shop)
    "$DND:shortRest" -> storyPart(args, Keys.map { DndEffect.ShortRest })
    "$DND:longRest" -> storyPart(args, Keys.map { DndEffect.LongRest })
    "$DND:surprise" -> storyPart(args, Keys.map { required("side", Values.oneOf(SIDES))?.let(DndEffect::Surprise) })
    "$DND:awardXp" -> storyPart(args, Keys.map { required("amount", Values.whole(least = 1))?.let(DndEffect::AwardXp) })
    "$DND:levelUp" -> storyPart(args, Keys.map { DndEffect.LevelUp })
    "$DND:approval" -> storyPart(args, approval)
    "$DND:drink" -> storyPart(args, Keys.map { required("item", Values.contentId)?.let(DndEffect::Drink) })
    "$DND:sceneDamage" -> storyPart(args, sceneDamage)
    "$DND:environment" -> storyPart(args, environment)
    "$DND:grantOption" -> storyPart(args, grant)
    "$DND:contagion" -> storyPart(args, contagion)
    "$DND:condition" -> storyPart(args, storyCondition)
    "$DND:setApart" -> storyPart(args, member(DndEffect::SetApart))
    "$DND:rejoin" -> storyPart(args, member(DndEffect::Rejoin))
    in UNPLAYED -> notPlayedPart(name)
    else -> null
}

// A merchant's wares: its name, the stock, one item or more, and a discount of 0 to 100 percent, none unless written.
private val shop: Reads<DndEffect.VisitShop> = Keys.map {
    val merchant = required("merchant", Values.words)?.let(Merchant::of)
    val stock = required("stock", Values.list(stock, atLeastOne = true))
    val discount = optional("discount", Values.whole(least = 0, most = WHOLE)) ?: 0.takeUnless { has("discount") }
    if (merchant != null && stock != null && discount != null) DndEffect.VisitShop(Shop(merchant, stock, discount)) else null
}

// One item on sale: at its own cost unless a price in gold pieces is written, and so many of it, without end unless written.
private val stock: Reads<Shop.Stock> = Keys.map {
    val item = required("item", Values.contentId)
    val price = optional("price", Gold.price)
    val quantity = optional("quantity", Values.whole(least = 1))
    val wellWritten = (price != null || !has("price")) && (quantity != null || !has("quantity"))
    item?.takeIf { wellWritten }?.let { Shop.Stock(it, price, quantity) }
}

private const val WHOLE = 100
