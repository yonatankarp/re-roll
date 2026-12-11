package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.shop.Merchant
import com.yonatankarp.reroll.dnd.shop.Shop
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.system.Kinded
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.save.record.Stored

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
        is DndEffect.Drink -> Kinded("drink", fieldsOf("potion" to effect.potion.toString().stored).fields)
        is DndEffect.ChangeGear -> Kinded("changeGear", fieldsOf("change" to effect.change.stored).fields)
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
        "drink" to { fields -> DndEffect.Drink(fields.value("potion", item)) },
        "changeGear" to { fields -> DndEffect.ChangeGear(fields.record("change") { it.oneOf(gearChanges(item)) }) },
    )
}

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

