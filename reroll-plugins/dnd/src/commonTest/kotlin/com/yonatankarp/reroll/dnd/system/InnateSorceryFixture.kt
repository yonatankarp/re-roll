package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.SORCERER
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.incarnateSorcerer
import com.yonatankarp.reroll.dnd.character.incarnateWithoutInnateSorcery
import com.yonatankarp.reroll.dnd.character.sorcererFromTheWizard
import com.yonatankarp.reroll.dnd.character.sorcererThenWizard
import com.yonatankarp.reroll.dnd.feature.INNATE_SORCERY
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

// A level 1 sorcerer made from the wizard pregen (Charisma 10, spell attack +2, spell save DC 10), at 8 Hit Points, with
// a dagger, knowing Fire Bolt, Ray of Frost and Magic Missile, as the player on 5,5; a goblin warrior 20 feet off on
// 5,9, or beside it on 5,4.

/** The sorcerer as a pregen, for the player to be. */
val SRD_SORCERER = pregen("sorcerer", "Human Sorcerer", sorcererFromTheWizard().built(), "dagger")

/** The sorcerer that learned Ray of Frost at a wizard level, Fire Bolt and Magic Missile at its sorcerer level. */
val SRD_SORCERER_THEN_WIZARD = pregen("sorcerer-wizard", "Human Sorcerer", sorcererThenWizard().built(), "dagger")

/** The sorcerer at level 7, with Font of Magic's seven Sorcery Points and Sorcery Incarnate. */
val SRD_SORCERER_INCARNATE = pregen("sorcerer-incarnate", "Human Sorcerer", incarnateSorcerer().built(), "dagger")

/** The level 7 sorcerer of a class that grants Sorcery Incarnate but not Innate Sorcery. */
val SRD_SORCERER_INCARNATE_ONLY =
    pregen("sorcerer-incarnate-only", "Human Sorcerer", incarnateWithoutInnateSorcery().built(), "dagger")

/** The sorcerer's Innate Sorcery, on itself. */
val UNLEASHING = TurnChoice.UseFeature(ActorId.PLAYER, INNATE_SORCERY.id, 0, "Innate Sorcery")

val INNATE_SORCERY_OPTION = Option(Option.Id("feature:srd52:feature/innate-sorcery:0|player"), "Innate Sorcery")

val INNATE_SORCERY_SOURCE: ActiveEffect.Source = ActiveEffect.Source.of("feature:srd52:feature/innate-sorcery:0")

/** The sorcerer, as [pregen], at 8 Hit Points with [effects] on it, [budget] of its turn left, having spent [spent]. */
fun aSorcerer(
    vararg effects: ActiveEffect,
    budget: Actor.Budget = Actor.Budget.Whole,
    spent: Actor.Spent = Actor.Spent.Nothing,
    pregen: Pregen = SRD_SORCERER,
): Actor = thePlayer(pregen, effects.toList(), hp = 8).copy(budget = budget, spent = spent)

/** [sorcerer] on 5,5 and [goblin] 20 feet off on 5,9, the sorcerer's turn. */
fun aGoblinOffFromTheSorcerer(sorcerer: Actor = aSorcerer(), goblin: Actor = aGoblin()): DndState =
    anArena(sorcerer to Square(5, 5), goblin to Square(5, 9))

/** [sorcerer] on 5,5 beside [goblin] on 5,4, the sorcerer's turn. */
fun aGoblinBesideTheSorcerer(sorcerer: Actor = aSorcerer(), goblin: Actor = aGoblin()): DndState =
    anArena(sorcerer to Square(5, 5), goblin to Square(5, 4))

/** What Innate Sorcery leaves on the sorcerer, running out as its turn comes round in [round]. */
fun unleashed(round: Int): List<ActiveEffect> = listOf(
    Modifier.AdvantageOnSpellAttacksOf(SORCERER.id),
    Modifier.SpellSaveDcBonusFor(SORCERER.id, 1),
).map { modifier ->
    ActiveEffect(
        INNATE_SORCERY_SOURCE, ActorId.PLAYER, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilEnded,
        ActiveEffect.RunsOut(ActorId.PLAYER, round),
    )
}
