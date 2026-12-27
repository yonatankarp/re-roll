package com.yonatankarp.reroll.dnd.view

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState

/** A cart on the road, Armor Class 15 and 18 Hit Points, called by its id unless its map gives it a [name]. */
fun aCart(name: String? = null) =
    MapObject(MapObject.Id("supply-cart"), setOf(Square(3, 3)), 15, 18, emptySet(), emptySet(), emptySet(), null, false, name = name)

/** The roadside with [cart] on the road, left at [hp] Hit Points. */
fun theRoadsideWith(cart: MapObject, hp: Int = cart.maxHp): DndState {
    val road = checkNotNull(THE_ROADSIDE.combat)
    val combat = Combat(
        road.encounter, road.order, road.index, road.round, road.placement, road.terrain, road.options, road.loot,
        road.calmRounds, road.moved, road.partyShare, road.dropped, road.picture, road.plan, listOf(Combat.Thing(cart, hp)),
    )
    return DndState(THE_ROADSIDE.actors.values.toList(), THE_ROADSIDE.gold, THE_ROADSIDE.difficulty, combat)
}
