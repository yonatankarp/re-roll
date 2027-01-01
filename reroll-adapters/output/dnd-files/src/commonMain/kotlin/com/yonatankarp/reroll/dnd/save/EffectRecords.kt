package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.disease.Disease
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.system.Kinded

/**
 * What a story can make the D&D rules do, as a save holds it: each effect under its own name, each item it names read
 * by [item].
 */
internal class EffectRecords(private val item: (String) -> ContentId?) {
    fun write(effect: DndEffect): Kinded = when (effect) {
        DndEffect.GrantInspiration -> Kinded("grantInspiration", fieldsOf().fields)
        is DndEffect.Treasure -> Kinded(
            "treasure",
            fieldsOf("gold" to effect.gold.stored, "items" to texts(effect.items), "goldEach" to effect.goldEach.stored).fields,
        )
        is DndEffect.SpendGold -> Kinded("spendGold", fieldsOf("gold" to effect.gold.stored).fields)
        is DndEffect.VisitShop -> Kinded("visitShop", fieldsOf("shop" to effect.shop.stored).fields)
        DndEffect.ShortRest -> Kinded("shortRest", fieldsOf().fields)
        DndEffect.LongRest -> Kinded("longRest", fieldsOf().fields)
        is DndEffect.Surprise -> Kinded("surprise", fieldsOf("caught" to effect.caught.name.stored).fields)
        is DndEffect.AwardXp -> Kinded("awardXp", fieldsOf("amount" to effect.amount.stored).fields)
        DndEffect.LevelUp -> Kinded("levelUp", fieldsOf().fields)
        is DndEffect.Approval -> Kinded("approval", fieldsOf("by" to effect.by.stored).fields)
        is DndEffect.Drink -> Kinded("drink", fieldsOf("potion" to effect.potion.toString().stored).fields)
        is DndEffect.ChangeGear -> Kinded("changeGear", fieldsOf("change" to effect.change.stored).fields)
        is DndEffect.Douse -> Kinded("douse", fieldsOf("bearer" to effect.bearer.stored).fields)
        is DndEffect.CastBetween -> Kinded(
            "castBetween",
            fieldsOf("caster" to effect.caster.stored, "spell" to effect.spell.content.toString().stored, "ritual" to effect.ritual.stored).fields,
        )
        is DndEffect.SceneDamage -> Kinded("sceneDamage", effect.stored.fields)
        is DndEffect.GrantOption -> Kinded("grantOption", fieldsOf("option" to effect.option.toString().stored).fields)
        is DndEffect.SetApart -> Kinded("setApart", fieldsOf("who" to effect.who.stored).fields)
        is DndEffect.Rejoin -> Kinded("rejoin", fieldsOf("who" to effect.who.stored).fields)
        is DndEffect.Contagion -> Kinded(
            "contagion",
            fieldsOf(
                "disease" to effect.disease.toString().stored, "who" to effect.who.name.stored,
                "save" to effect.save?.let { fieldsOf("ability" to it.ability.name.stored, "dc" to it.dc.value.stored) },
            ).fields,
        )
        is DndEffect.StoryCondition -> Kinded(
            "storyCondition",
            fieldsOf(
                "condition" to effect.condition.name.stored, "of" to effect.of?.toString()?.stored, "who" to effect.who.name.stored,
                "save" to effect.save?.let { fieldsOf("ability" to it.ability.name.stored, "dc" to it.dc.value.stored) },
                "rounds" to effect.rounds?.stored, "repeats" to effect.repeats?.stored,
            ).fields,
        )
        is DndEffect.Environment -> Kinded(
            "environment",
            fieldsOf("effects" to texts(effect.effects), "hours" to effect.hours.stored, "minutes" to effect.minutes.stored).fields,
        )
    }

    fun read(name: String, fields: Fields): DndEffect? = READERS[name]?.invoke(fields)

    private val READERS: Map<String, (Fields) -> DndEffect> = mapOf(
        "grantInspiration" to { _ -> DndEffect.GrantInspiration },
        "treasure" to { fields ->
            DndEffect.Treasure(fields.coins("gold"), fields.list("items", Item.value(item)), fields.coins("goldEach"))
        },
        "spendGold" to { fields -> DndEffect.SpendGold(fields.coins("gold")) },
        "visitShop" to { fields -> DndEffect.VisitShop(fields.record("shop") { it.shop(item) }) },
        "shortRest" to { _ -> DndEffect.ShortRest },
        "longRest" to { _ -> DndEffect.LongRest },
        "surprise" to { fields -> DndEffect.Surprise(fields.value("caught", ::side)) },
        "awardXp" to { fields -> DndEffect.AwardXp(fields.whole("amount")) },
        "levelUp" to { _ -> DndEffect.LevelUp },
        "approval" to { fields -> DndEffect.Approval(fields.whole("by")) },
        "drink" to { fields -> DndEffect.Drink(fields.value("potion", item)) },
        "douse" to { fields -> DndEffect.Douse(fields.actor("bearer")) },
        "changeGear" to { fields -> DndEffect.ChangeGear(fields.record("change") { it.oneOf(gearChanges(item)) }) },
        "castBetween" to { fields -> DndEffect.CastBetween(fields.actor("caster"), fields.value("spell", ::spellId), fields.truth("ritual")) },
        "sceneDamage" to { fields -> fields.sceneDamage() },
        "grantOption" to { fields -> DndEffect.GrantOption(fields.value("option", ContentId::parse)) },
        "setApart" to { fields -> DndEffect.SetApart(fields.actor("who")) },
        "rejoin" to { fields -> DndEffect.Rejoin(fields.actor("who")) },
        "contagion" to { fields ->
            DndEffect.Contagion(
                fields.value("disease", ContentId::parse), fields.value("who") { named(DndEffect.Contagion.Who.entries, it) },
                fields.recordOrNull("save") { Disease.Save(it.value("ability", ::ability), it.dc("dc")) },
            )
        },
        "storyCondition" to { fields ->
            DndEffect.StoryCondition(
                fields.value("condition", ::condition), fields.valueOrNull("of") { ContentId.parse(it)?.let(Monster::Id) },
                fields.value("who") { named(DndEffect.Contagion.Who.entries, it) },
                fields.recordOrNull("save") { Disease.Save(it.value("ability", ::ability), it.dc("dc")) },
                fields.wholeOrNull("rounds"), fields.recordOrNull("repeats") { it.repeatedSave() },
            )
        },
        "environment" to { fields ->
            DndEffect.Environment(fields.list("effects", Item.value(ContentId::parse)), fields.whole("hours"), fields.whole("minutes"))
        },
    )
}

/** A trap's or a hazard's damage as a save holds it: its dice, bonus, hits, type, whom it catches and its save. */
private val DndEffect.SceneDamage.stored: Stored.Record
    get() = fieldsOf(
        "dice" to dice.stored,
        "bonus" to bonus.stored,
        "hits" to when (val hits = hits) {
            is DndEffect.SceneDamage.Hits.Fixed -> tagged("fixed", "count" to hits.count.stored)
            is DndEffect.SceneDamage.Hits.Rolled -> tagged("rolled", "count" to hits.count.stored, "sides" to hits.sides.stored)
        },
        "type" to type.name.stored,
        "whom" to whom.name.stored,
        "save" to save?.let { fieldsOf("ability" to it.ability.name.stored, "dc" to it.dc.value.stored, "half" to it.half.stored) },
    )

private fun Fields.sceneDamage(): DndEffect.SceneDamage = DndEffect.SceneDamage(
    value("dice", DiceExpression::parse),
    whole("bonus"),
    record("hits") { it.oneOf(HITS) },
    value("type") { named(DamageType.entries, it) },
    value("whom") { named(DndEffect.SceneDamage.Whom.entries, it) },
    recordOrNull("save") { DndEffect.SceneDamage.Save(it.value("ability", ::ability), it.dc("dc"), it.truth("half")) },
)

private val HITS: Map<String, (Fields) -> DndEffect.SceneDamage.Hits> = mapOf(
    "fixed" to { fields -> DndEffect.SceneDamage.Hits.Fixed(fields.whole("count")) },
    "rolled" to { fields -> DndEffect.SceneDamage.Hits.Rolled(fields.whole("count"), fields.whole("sides")) },
)

/** A shop as a save holds it: its merchant, what it stocks, at what price and how many, and its discount. */
internal val Shop.stored: Stored.Record
    get() = fieldsOf(
        "merchant" to merchant.toString().stored,
        "stock" to objects(stock) {
            fieldsOf("item" to it.item.toString().stored, "price" to it.price?.stored, "quantity" to it.quantity?.stored)
        },
        "discount" to discount.stored,
    )

/** A shop, each item it stocks read by [item]. */
internal fun Fields.shop(item: (String) -> ContentId?): Shop = Shop(
    value("merchant", Merchant::parse),
    list("stock", Item.record { Shop.Stock(it.value("item", item), it.wholeOrNull("price")?.let(Coins::of), it.wholeOrNull("quantity")) }),
    whole("discount"),
)
