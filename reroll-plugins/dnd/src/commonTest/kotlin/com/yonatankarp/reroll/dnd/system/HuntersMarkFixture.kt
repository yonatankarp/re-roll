package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.Investigation
import com.yonatankarp.reroll.dnd.ability.Skill.Nature
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.RANGER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.HUNTERS_MARK
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

// A level 1 orc ranger, as the first companion drawn: Dexterity 17, Wisdom 14, Athletics, Investigation and Nature,
// mastering the rapier and the heavy crossbow, knowing Hunter's Mark, in scale mail with a shield (Armor Class 18), at 12
// Hit Points, as the player on 5,5; a goblin warrior beside it on 5,4 and another on 9,5.

/** The ranger as a pregen, for the player to be. */
val SRD_RANGER = pregen(
    "ranger", "Orc Ranger",
    buildOf(
        abilityScores(8, 15, 13, 10, 14, 12), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
        listOf(level(RANGER, skills(Athletics, Investigation, Nature), weaponMastery("rapier", "heavy-crossbow"), spells(HUNTERS_MARK))),
        species = ORC,
    ).built(),
    "rapier", "heavy-crossbow", "scale-mail", "shield",
)

/** The rules with the ranger, every SRD weapon and armour, and the goblins. */
val RANGER_RULEBOOK: Rulebook =
    when (
        val result = Rulebook.of(
            listOf(SRD_RANGER), EVERY_SRD_ARMOUR, EVERY_SRD_WEAPON, SRD_SHIELDS, SRD_MONSTERS, SrdItems.catalogue,
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    }

val RANGER_RULES = DndSystem(RANGER_RULEBOOK)

/** What [choice] is worth to the creature whose turn it is, as the ranger's rules weigh it. */
fun DndState.worthToTheRanger(choice: TurnChoice): Double? {
    val actor = actors.getValue(checkNotNull(combat).current)
    return Judge(this, actor, RANGER_RULEBOOK).worth(actor, choice)
}

/** What the policy answers on the turn this fight is on, by the ranger's rules. */
fun DndState.rangersAnswer(): Option.Id =
    RANGER_RULES.policy(requireNotNull(RANGER_RULES.nextDecision(this)), this, noDice())

/** Hunter's Mark as the source of what it leaves. */
val MARKING: ActiveEffect.Source = ActiveEffect.Source.of("spell:srd52:spell/hunter-s-mark")

/** What the ranger's Hunter's Mark leaves on a foe cast in the first round: 1d6 Force on its hits, an hour at most. */
val MARKED_BY_THE_RANGER = ActiveEffect(
    MARKING, ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.Marked(DiceExpression.of("1d6"), DamageType.Force)),
    ActiveEffect.Lasts.WhileConcentrating, ActiveEffect.RunsOut(ActorId.PLAYER, 601),
)

/** The ranger at 12 Hit Points, having spent [spent], concentrating on [concentratingOn]. */
fun aRanger(spent: Actor.Spent = Actor.Spent.Nothing, concentratingOn: ActiveEffect.Source? = null): Actor =
    thePlayer(SRD_RANGER, hp = 12).copy(spent = spent, concentratingOn = concentratingOn)

/** [this] ranger with [features] besides its class's: a rapier of 1d8 and its Dexterity's 3. */
fun Actor.knowing(vararg features: Feature): Actor = copy(build = aRangerBuiltWith(*features))

/** The ranger, having spent a level 1 slot on Hunter's Mark, concentrating on it. */
fun aRangerMarking(): Actor = aRanger(Actor.Spent(mapOf(Actor.Resource.SpellSlot(1) to 1)), MARKING)

/** [ranger] on 5,5 beside [goblin] on 5,4, [other] on 9,5, the ranger's turn. */
fun theRangerBesideTheGoblins(ranger: Actor = aRanger(), goblin: Actor = aGoblin(), other: Actor = aGoblin(GOBLIN_2)): DndState =
    anArena(ranger to Square(5, 5), goblin to Square(5, 4), other to Square(9, 5))

/** The ranger having marked the goblin beside it with a slot, on its next turn. */
fun theRangerAndItsMarkedGoblin(): DndState =
    theRangerBesideTheGoblins(aRangerMarking(), aGoblin(effects = listOf(MARKED_BY_THE_RANGER)))
