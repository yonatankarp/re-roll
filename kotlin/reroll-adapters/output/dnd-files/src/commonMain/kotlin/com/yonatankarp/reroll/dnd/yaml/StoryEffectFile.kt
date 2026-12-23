package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.yaml.plugin.Decoded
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

private val SIDES = mapOf("party" to Actor.Side.Party, "enemies" to Actor.Side.Enemy)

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
    "$DND:drink" -> storyPart(args, Keys.map { required("item", Values.contentId)?.let(DndEffect::Drink) })
    "$DND:sceneDamage" -> storyPart(args, sceneDamage)
    "$DND:environment" -> storyPart(args, environment)
    "$DND:grantOption" -> storyPart(args, grant)
    "$DND:contagion" -> storyPart(args, contagion)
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
