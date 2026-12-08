package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CHAMPION
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.fighterPregenWith
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.progression.Xp
import com.yonatankarp.reroll.dnd.spellcasting.SpellSlots
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Levelling up played as the engine plays it: the story's effect applied, then the frames it gives run off a stack,
// each frame's own next ones before those after it, every decision answered as the test says.

/** A party out of any fight: the player, then [others], with the player's character on [xp] points. */
fun aPartyOf(player: Actor, vararg others: Actor, xp: Int = 0) =
    DndState(listOf(player) + others, xp = Xp.of(xp))

/** The player playing [build], at its full Hit Points unless [hp] says otherwise. */
fun thePlayerPlaying(build: CharacterBuild, hp: Int? = null): Actor =
    thePlayer(SRD_FIGHTER).copy(build = build, hp = hp ?: build.maxHp)

/** A companion [id] playing [build], at its full Hit Points unless [hp] says otherwise, with [failures] failed saves. */
fun aCompanionPlaying(
    build: CharacterBuild,
    id: ActorId = ALLY,
    hp: Int? = null,
    deathSaves: Actor.DeathSaves = Actor.DeathSaves.None,
    exhaustion: Int = 0,
): Actor = aCompanion(id, build = build, hp = hp ?: build.maxHp).copy(
    deathSaves = deathSaves,
    exhaustion = Actor.Exhaustion.of(exhaustion),
)

/** The player as [pregen] at level 1, at its full Hit Points unless [hp] says otherwise. */
fun thePlayerAsPregen(pregen: Pregen, hp: Int? = null): Actor = thePlayerPlaying(pregen.build, hp)

/** The wizard pregen at level 1 knowing no levelled spell, only its cantrips. */
fun aWizardKnowingNoLevelledSpell(): CharacterBuild = wizardPregen(1, levelled = emptyList()).built()

/** The fighter pregen at level 2 of a fighter class whose content stops at level 2. */
fun aFighterOfAShortClass(): CharacterBuild {
    val short = characterClass(
        "test:class/short-fighter", CharacterClass.HitDie.D10,
        levels = mapOf(Level.of(1) to SpellSlots.None, Level.of(2) to SpellSlots.None),
    )
    return buildOf(abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, emptyMap(), levels(short, 2)).built()
}

/** The fighter pregen at level 20, the Champion from its third. */
fun aFighterAtLevel20(): CharacterBuild = fighterPregenWith(CHAMPION, fighterLevels = 20).built()

/** What playing an effect out gave: the state after, each decision asked in order, and everything that happened. */
class PlayedOut(
    val state: DndState,
    val asked: List<Decision<DndFrame, DndResume>>,
    val events: List<Occurrence<DndEvent>>,
)

/** How a test answers a decision, in the state it is asked in. */
typealias Answering = (Decision<DndFrame, DndResume>, DndState) -> Option.Id

/** The first option of every decision. */
val THE_FIRST_OPTION: Answering = { decision, _ -> decision.options.first().id }

/** The option at [index] of every decision, or its last when it has fewer. */
fun theOptionAt(index: Int): Answering = { decision, _ -> decision.options[minOf(index, decision.options.size - 1)].id }

/** [effect] played out from this state on [dice], each decision answered by [answer]. */
fun DndState.playing(
    effect: DndEffect,
    dice: Dice = noDice(),
    answer: Answering = THE_FIRST_OPTION,
): PlayedOut {
    val first = THE_RULES.applyEffect(effect, this, dice)
    return playedOut(this.after(first.events), first.next, dice, answer, first.events)
}

/** [frame] played out from this state on [dice] and everything it leads to, each decision answered by [answer]. */
fun DndState.playingOut(
    frame: DndFrame,
    dice: Dice = noDice(),
    answer: Answering = THE_FIRST_OPTION,
): PlayedOut = playedOut(this, listOf(Next.Run(frame)), dice, answer, emptyList())

private fun playedOut(
    start: DndState,
    next: List<Next<DndFrame, DndResume>>,
    dice: Dice,
    answer: Answering,
    before: List<Occurrence<DndEvent>>,
): PlayedOut {
    var state = start
    val asked = mutableListOf<Decision<DndFrame, DndResume>>()
    val events = before.toMutableList()
    val stack = ArrayDeque(next.reversed())
    while (stack.isNotEmpty()) {
        when (val step = stack.removeLast()) {
            is Next.Run -> {
                val result = THE_RULES.runFrame(step.frame, state, dice)
                events += result.events
                state = state.after(result.events)
                stack.addAll(result.next.reversed())
            }
            is Next.Ask -> {
                asked += step.decision
                stack.addLast(Next.Run(step.decision.answered(answer(step.decision, state))))
            }
        }
    }
    return PlayedOut(state, asked, events)
}

/** Each level the events took, by whom, as what it answered and the Hit Points it left. */
val PlayedOut.advances: List<DndEvent.CharacterAdvanced>
    get() = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
        .filterIsInstance<DndEvent.CharacterAdvanced>()
