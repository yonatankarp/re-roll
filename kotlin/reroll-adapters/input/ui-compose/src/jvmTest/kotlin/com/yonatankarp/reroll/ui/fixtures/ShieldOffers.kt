package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed

/** The goblin chief in the fight on the road. */
val THE_CHIEF = ActorId("rearguard:chief-1")

/** Oren, the party's cleric, in the fight on the road. */
val OREN = ActorId("companion-3")

/** What the wizard is asked while the chief's attack hits Corin Vale. */
const val THE_HIT_ASKED = "An attack roll of 14 hits you (AC 12). Use your Reaction?"

/** What the player is asked while the chief's attack hits Oren. */
const val OREN_ASKED = "Use your Reaction?"

/** The heading the Shield offer stands under while the chief's attack hits Oren. */
const val OREN_IS_HIT = "Oren is hit"

/**
 * The fight on the road as first recorded, on the goblin chief's turn: while its attack hits [target] and the player is
 * asked whether to cast Shield, the chief marked as making the attack, [target] as the one hit, and no one else marked;
 * with no [target], once the offer is answered, no one marked.
 */
fun theChiefsHitOn(target: ActorId?): Combat {
    val fight = RecordedView.of("combat-first-turn").combat
    val fighters = fight.fighters.map { fighter ->
        val strike = when (fighter.id) {
            THE_CHIEF -> Combat.Fighter.Strike.Attacker.takeIf { target != null }
            target -> Combat.Fighter.Strike.Target
            else -> null
        }
        with(fighter) {
            Combat.Fighter(
                id, name, side, acting = id == THE_CHIEF, details, square, picture,
                health = health, conditions = conditions, kind = kind, armour = armour, dying = dying, strike = strike,
            )
        }
    }
    return Combat(fight.title, fighters, fight.board)
}

/**
 * A walk standing in the fight on the road while the chief's attack hits [target], the player asked [prompt] whether to
 * cast Shield or take the hit, the options under [heading], none for the hero's own.
 */
fun aWalkWhileShieldIsAsked(target: ActorId = ActorId.PLAYER, prompt: String = THE_HIT_ASKED, heading: String? = null): Walk {
    val choices = listOf(
        ChoiceGroup(
            heading,
            listOf(
                ChoiceGroup.Choice(Option.Id("cast:srd52:spell/shield"), "Cast Shield (level 1 slot)", null),
                ChoiceGroup.Choice(Option.Id("decline"), "Take the hit", null),
            ),
        ),
    )
    val here = Stop(THE_FIGHT_READS, listOf(Line(Line.Kind.Scene, THE_FIGHT_READS)), choices, picture = FIGHT_PAINTED, prompt = prompt)
    return Walk(mapOf(FIGHTING to here), Seed("1"), FIGHTING, RecordedView.of("sheet-in-a-fight").party, fight = theChiefsHitOn(target))
}

/**
 * The fight on the road on the goblin chief's turn as [theChiefsHitOn] draws it once the offer is answered, with Corin
 * Vale chosen once as a target in its place, so the hero's token is ringed as the one hit is and nothing else is marked.
 */
fun theWizardChosenOnTheChiefsTurn(): Combat {
    val fight = theChiefsHitOn(null)
    val fighters = fight.fighters.map { fighter ->
        if (fighter.id != ActorId.PLAYER) fighter
        else with(fighter) { Combat.Fighter(id, name, side, acting, details, square, picture, chosen = 1, health = health, conditions = conditions, kind = kind, armour = armour, dying = dying) }
    }
    return Combat(fight.title, fighters, fight.board)
}
