package com.yonatankarp.reroll.dnd.view.shop

import com.yonatankarp.reroll.application.port.input.shown.Shop
import com.yonatankarp.reroll.dnd.formula.Numbers
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseForm
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.dnd.system.HitPointsChoice
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.system.chargesLeft
import com.yonatankarp.reroll.dnd.system.numbers
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.charges
import com.yonatankarp.reroll.dnd.view.words.coins
import com.yonatankarp.reroll.dnd.view.words.summaryOf
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending

/**
 * A merchant's stall, drawn in place of the shop's choice: every ware stocked, in the order stocked, tradeable when it
 * is offered, else saying why not; and each thing the hero can sell, once each, saying how many it has when more than
 * one. No stall for any other decision.
 */
internal class Stalls(private val rulebook: Rulebook, private val names: Names) {
    fun of(pending: Pending<DndFrame, DndResume>, state: DndState): Shop? = when (pending) {
        is Pending.OfStory -> null
        is Pending.OfSystem -> when (val resume = pending.decision.resume) {
            is ShopChoice -> stall(resume, state)
            is ChooseCharacter, is GearChoice, is LevelChoice, is HitPointsChoice, is MakeHero, is TurnOf, is MissedAttack,
            is InitiativeSwap, is CastOn, is ChooseCommand, is ChooseCondition, is ChooseForm, is ChooseHindrance, is MoveTo, is PickTargets, is ShortRestChoice, is AimArea,
            is ChooseOrbType, is ChooseLeap, is ChooseRetarget, is ReactionOffer, is LuckOffer, is HitOffer, is PrepareChoice,
            -> null
        }
    }

    private fun stall(choice: ShopChoice, state: DndState): Shop {
        val shop = choice.step.shop
        val player = state.actors[ActorId.PLAYER]
        val numbers = player?.numbers(rulebook)
        val sold = state.shopBought[shop.merchant].orEmpty()
        val buying = mutableMapOf<ContentId, Option.Id>()
        val selling = mutableListOf<Pair<ShopChoice.Offer, Option.Id>>()
        for ((trade, option) in choice.offered) {
            when (trade) {
                ShopChoice.Trade.Leave -> Unit
                is ShopChoice.Trade.Buy -> buying[trade.offer.item] = option.id
                is ShopChoice.Trade.Sell -> selling += trade.offer to option.id
            }
        }
        val buy = shop.stock.map { stock ->
            val option = buying[stock.item]
            val left = stock.quantity?.let { quantity -> quantity - sold.count { it == stock.item } }
            val note = when {
                left == 0 -> "Sold out"
                option == null -> "Not enough gold"
                else -> left?.let { "$it left" }
            }
            val price = rulebook.item(stock.item)?.let { shop.priceOf(stock, it) }
            Shop.Ware(names.nameOf(stock.item), summary(stock.item, numbers), price?.let(::coins).orEmpty(), note, option)
        }
        val carried = player?.inventory?.items.orEmpty()
        val sell = selling.map { (offer, option) ->
            val count = carried.count { it == offer.item }
            // The first copy is the one sold, with the charges it has left.
            val left = player?.chargesLeft(offer.item, rulebook)?.take(1).orEmpty()
            Shop.Ware(
                offer.name + charges(left, rulebook.item(offer.item)?.charges?.most), summary(offer.item, numbers), coins(offer.price),
                "You have $count".takeIf { count > 1 },
                option,
            )
        }
        return Shop(shop.merchant.toString(), coins(state.gold), buy, sell, choice.offered.first { it.what == ShopChoice.Trade.Leave }.option.id)
    }

    private fun summary(item: ContentId, numbers: Numbers?): String = numbers?.let { rulebook.summaryOf(item, it) }.orEmpty()
}
