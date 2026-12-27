package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.spellcasting.ACID_ARROW
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence

// Casters with spell slots, and what casting a levelled spell spends and deals. The cleric pregen (Guiding Bolt, a
// level 1 spell attack at +5, 4d6 Radiant and 1d6 more for each higher slot level) and the wizard pregen (Acid Arrow
// from level 3, a level 2 spell attack, 4d4 Acid and 1d4 more) at goblin warriors (Armor Class 15).

const val GUIDING_BOLT_KEY = "spell:srd52:spell/guiding-bolt"
const val ACID_ARROW_KEY = "spell:srd52:spell/acid-arrow"
val CAST_GUIDING_BOLT = KnownAction.Id.Cast(GUIDING_BOLT.id)
val CAST_ACID_ARROW = KnownAction.Id.Cast(ACID_ARROW.id)

/** So many slots spent of each level given, as level to count. */
fun slotsSpent(vararg levels: Pair<Int, Int>): Actor.Spent =
    Actor.Spent(levels.associate { (level, count) -> Actor.Resource.SpellSlot(level) to count })

/**
 * [spent], and from level 2 both uses of Channel Divinity, so its Divine Spark stays out of the spell and policy choices
 * these tests weigh.
 */
fun withChannelDivinitySpent(level: Int, spent: Actor.Spent): Actor.Spent =
    if (level >= 2) spent.plus(Actor.Resource.of("cleric-channel-divinity"), 2) else spent

/**
 * The cleric pregen at [level], 1 to 5, having spent [spent] and Channel Divinity, with Heroic Inspiration if
 * [inspired].
 */
fun aCleric(level: Int, spent: Actor.Spent = Actor.Spent.Nothing, inspired: Boolean = false): Actor =
    thePlayer(SRD_CLERIC)
        .copy(build = clericPregen(level).built(), spent = withChannelDivinitySpent(level, spent), heroicInspiration = inspired)

/** The wizard pregen at [level], 1 to 5, having spent [spent]. */
fun aWizard(level: Int, spent: Actor.Spent = Actor.Spent.Nothing): Actor =
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(level).built(), spent = spent)

/**
 * The cleric pregen at [level] knowing only Bless and Guiding Bolt, no cantrip and no healing, having spent [spent] and
 * Channel Divinity.
 */
fun aClericKnowingOnlyBlessAndGuidingBolt(level: Int, spent: Actor.Spent = Actor.Spent.Nothing): Actor = thePlayer(SRD_CLERIC)
    .copy(
        build = clericPregen(level, levelled = listOf(BLESS, GUIDING_BOLT), cantrips = emptyList()).built(),
        spent = withChannelDivinitySpent(level, spent),
    )

/** The cleric pregen at [level] knowing [spell] instead of Guiding Bolt, having spent [spent] and Channel Divinity. */
fun aClericKnowing(spell: Spell, level: Int, spent: Actor.Spent = Actor.Spent.Nothing): Actor =
    thePlayer(SRD_CLERIC).copy(build = clericPregen(level, spell).built(), spent = withChannelDivinitySpent(level, spent))

/** The turn's option to cast the spell named [key] at [target], unhurt, with a higher [slot] when one is chosen. */
fun castingOption(key: String, target: ActorId, slot: Int? = null, looks: String = "unhurt") = Option(
    Option.Id("$key|${target.value}" + slot?.let { "|$it" }.orEmpty()),
    "$key: ${target.value} ($looks)" + slot?.let { " (level $it slot)" }.orEmpty(),
)

/** The options of this turn that cast the spell named [key]. */
fun DndState.castingOffered(key: String): List<Option> =
    checkNotNull(ARENA_RULES.nextDecision(this)).options.filter { it.id.value.startsWith("$key|") }

/** What a run of frames came to: every event of every frame run, the state they leave, and what was asked, if anything. */
data class Played(val events: List<Occurrence<DndEvent>>, val state: DndState, val asked: DndResume? = null)

/**
 * [first] run in this state by [rules] on dice showing [faces] in turn, then every frame it gives, depth first, until
 * nothing is left to run or a decision is asked that [answering] gives no answer to.
 */
fun DndState.played(
    first: DndFrame,
    vararg faces: Int,
    rules: DndSystem = ARENA_RULES,
    answering: (Decision<DndFrame, DndResume>, DndState) -> Option.Id? = { _, _ -> null },
): Played {
    val dice = ScriptedDice(faces.toList())
    val events = mutableListOf<Occurrence<DndEvent>>()
    var state = this
    val stack = ArrayDeque(listOf(first))
    while (stack.isNotEmpty()) {
        val result = rules.runFrame(stack.removeFirst(), state, dice)
        events += result.events
        state = result.events.filterIsInstance<Occurrence.Own<DndEvent>>().fold(state) { folded, it ->
            rules.applyEvent(folded, it.event)
        }
        val frames = result.next.map {
            when (it) {
                is Next.Run -> it.frame
                is Next.Ask -> it.decision.let { asked -> answering(asked, state)?.let(asked::answered) ?: return Played(events, state, asked.resume) }
            }
        }
        frames.asReversed().forEach(stack::addFirst)
    }
    return Played(events, state)
}

/** The player taking [choice] on its turn. */
fun casting(choice: TurnChoice.Use): DndFrame = DndFrame.TakeAction(ActorId.PLAYER, choice)

/** The player's mark that it has spent the one spell slot it may spend a turn. */
val THE_TURNS_SLOT: Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.OncePerTurnUsed(ActorId.PLAYER, Actor.TurnMark.of("slotSpent")))

/** The slot of [level] spent by the player. */
fun slotSpent(level: Int): Occurrence<DndEvent> =
    Occurrence.Own(DndEvent.ResourceSpent(ActorId.PLAYER, Actor.Resource.SpellSlot(level), 1))
