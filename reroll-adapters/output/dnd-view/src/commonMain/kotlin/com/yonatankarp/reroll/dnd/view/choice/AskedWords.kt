package com.yonatankarp.reroll.dnd.view.choice

import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.grid.Direction
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.AimArea
import com.yonatankarp.reroll.dnd.system.CastOn
import com.yonatankarp.reroll.dnd.system.ChooseCharacter
import com.yonatankarp.reroll.dnd.system.ChooseCommand
import com.yonatankarp.reroll.dnd.system.ChooseCondition
import com.yonatankarp.reroll.dnd.system.ChooseForm
import com.yonatankarp.reroll.dnd.system.ChooseGuidedSkill
import com.yonatankarp.reroll.dnd.system.ChooseHindrance
import com.yonatankarp.reroll.dnd.system.ChooseLeap
import com.yonatankarp.reroll.dnd.system.ChooseOrbType
import com.yonatankarp.reroll.dnd.system.ChooseRetarget
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.FightReads
import com.yonatankarp.reroll.dnd.system.GearChoice
import com.yonatankarp.reroll.dnd.system.HitOffer
import com.yonatankarp.reroll.dnd.system.InitiativeSwap
import com.yonatankarp.reroll.dnd.system.LevelChoice
import com.yonatankarp.reroll.dnd.system.LuckOffer
import com.yonatankarp.reroll.dnd.system.MakeHero
import com.yonatankarp.reroll.dnd.system.MissedAttack
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.Offering
import com.yonatankarp.reroll.dnd.system.PickTargets
import com.yonatankarp.reroll.dnd.system.Picking
import com.yonatankarp.reroll.dnd.system.PrepareChoice
import com.yonatankarp.reroll.dnd.system.Reaction
import com.yonatankarp.reroll.dnd.system.ReactionOffer
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.ShopChoice
import com.yonatankarp.reroll.dnd.system.ShortRestChoice
import com.yonatankarp.reroll.dnd.system.Trigger
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.dnd.system.maxHp
import com.yonatankarp.reroll.dnd.system.name
import com.yonatankarp.reroll.dnd.system.spells
import com.yonatankarp.reroll.dnd.view.words.Names
import com.yonatankarp.reroll.dnd.view.words.words
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option

/**
 * The words for each option of a decision asked outside a creature's turn, by the option's id, each worded from what
 * taking it does.
 */
internal class AskedWords(private val rulebook: Rulebook, private val names: Names, private val state: DndState) {
    private val build = BuildWords(names)
    private val reads = FightReads.of(rulebook)

    fun of(resume: ChooseCharacter): Map<Option.Id, String> = worded(resume.offered) { way ->
        when (way) {
            is ChooseCharacter.Way.OfPregen -> way.pregen.name
            is ChooseCharacter.Way.Ready -> "Ready hero: ${names.nameOf(way.characterClass.id.content)}"
            ChooseCharacter.Way.Build -> BUILD_A_HERO
        }
    }

    fun of(resume: GearChoice): Map<Option.Id, String> {
        val done = when (resume.step) {
            is DndFrame.GearStep -> "Carry on"
            is DndFrame.GearAtRest -> "Done"
        }
        return resume.changes.associate { it.option.id to it.option.label } + (resume.done.id to done)
    }

    fun of(resume: LevelChoice): Map<Option.Id, String> = worded(resume.offered, build::of)

    fun of(resume: MakeHero): Map<Option.Id, String> = resume.changes.associate { it.option.id to build.of(it) }

    fun of(resume: MissedAttack): Map<Option.Id, String> = worded(resume.offered) { answer ->
        when (answer) {
            MissedAttack.Answer.Reroll -> "Reroll with Heroic Inspiration"
            MissedAttack.Answer.Keep -> "Keep the miss"
        }
    }

    fun of(resume: InitiativeSwap): Map<Option.Id, String> = worded(resume.offered) { place ->
        when (place) {
            InitiativeSwap.Place.Keep -> "Keep your place"
            is InitiativeSwap.Place.SwapWith -> "Swap with ${names.of(place.ally, state)}"
        }
    }

    /** Each member a spell cast between fights would help, by name, then never mind. */
    fun of(resume: CastOn): Map<Option.Id, String> =
        resume.targets.associate { Option.Id(it.value) to names.of(it, state) } + (CastOn.NEVER_MIND.id to "Never mind")

    fun of(resume: MoveTo): Map<Option.Id, String> {
        val mover = state.actors[resume.actor]
        val paired = resume.walks.filter { it.shorter != null }.map { it.reach.square }.toSet()
        // The foes the party sees that [walk] gives an Opportunity Attack, as the board counts them.
        val provokes = { walk: Walk -> mover?.let { reads.provokedBy(state, it, walk).count { foe -> !names.unseen(foe, state) } } ?: 0 }
        return worded(resume.offered) { step ->
            when (step) {
                is MoveTo.Step.Walking -> when {
                    step.shorter -> walk(step.walk, ", the shorter way, gives ${opportunityAttacks(provokes(step.walk))}")
                    step.walk.reach.square in paired ->
                        walk(step.walk, ", the safer way" + provokes(step.walk).let { if (it > 0) ", gives ${opportunityAttacks(it)}" else "" })
                    else -> walk(step.walk)
                }
                MoveTo.Step.Stay -> "Stay where you are"
            }
        }
    }

    fun of(resume: PickTargets): Map<Option.Id, String> {
        val what = when (val picking = resume.picking) {
            is Picking.OfSpell -> names.nameOf(picking.spell.content)
            is Picking.OfFeature -> picking.name
            is Picking.OfScroll -> "Read ${names.nameOf(picking.scroll)}"
        }
        return worded(resume.offered) { offered ->
            when (offered) {
                PickTargets.Offered.Done -> "Cast $what (${resume.picked.size} of ${resume.count})"
                is PickTargets.Offered.Add -> {
                    val name = names.of(offered.candidate.id, state)
                    val hp = offered.candidate.hp
                    val aimed = if (offered.aimed > 0) ", ${offered.aimed} aimed" else ""
                    if (resume.darts) "One at $name ($hp HP$aimed)" else "Add $name ($hp HP)"
                }
                is PickTargets.Offered.TakeBack -> {
                    val name = names.of(offered.candidate.id, state)
                    if (resume.darts) "Take one back from $name" else "Remove $name"
                }
                PickTargets.Offered.Back -> SOMETHING_ELSE
            }
        }
    }

    /**
     * Each spell of the book to prepare as a level's spell is worded; keeping the prepared spells, or replacing each by
     * its name: "Replace Shield".
     */
    fun of(resume: PrepareChoice, options: List<Option>): Map<Option.Id, String> {
        val learned = state.actors[resume.actor]?.build?.learnedSpells.orEmpty().associateBy { it.id.toString() }
        return options.associate { option ->
            option.id to when (resume.mode) {
                PrepareChoice.Mode.Change ->
                    PrepareChoice.replaced(option.id)?.let { "Replace ${names.nameOf(it.content)}" } ?: PrepareChoice.KEEP.label
                PrepareChoice.Mode.Fill, is PrepareChoice.Mode.Replace ->
                    learned[option.id.value]?.let { build.of(Pick.LearnedSpell(it)) } ?: option.label
            }
        }
    }

    fun of(resume: ShopChoice): Map<Option.Id, String> = worded(resume.offered) { trade ->
        when (trade) {
            ShopChoice.Trade.Leave -> "Leave"
            is ShopChoice.Trade.Buy -> "Buy ${names.nameOf(trade.offer.item)}"
            is ShopChoice.Trade.Sell -> "Sell ${names.nameOf(trade.offer.item)}"
        }
    }

    fun of(resume: ShortRestChoice): Map<Option.Id, String> = worded(resume.offered) { next ->
        when (next) {
            is ShortRestChoice.Next.Spend -> "Spend a Hit Die (d${next.die.die.sides})"
            ShortRestChoice.Next.Finish -> "Finish resting"
            ShortRestChoice.Next.ChangeGear -> "Change gear"
        }
    }

    /** Each command by what it has the creature do on its next turn. */
    fun of(resume: ChooseCommand): Map<Option.Id, String> = worded(resume.offered) { command ->
        when (command) {
            Spell.Resolution.Save.OnFail.Commanded.Command.Halt -> "Halt: ${names.of(resume.target, state)} neither moves nor acts"
            Spell.Resolution.Save.OnFail.Commanded.Command.Grovel -> "Grovel: ${names.of(resume.target, state)} falls prone and does nothing more"
        }
    }

    /** Each condition a spell may give by its name, as Blinded. */
    fun of(resume: ChooseCondition): Map<Option.Id, String> = worded(resume.offered) { it.name }

    /** Each form by its stat block's name, as Frog. */
    fun of(resume: ChooseForm): Map<Option.Id, String> = worded(resume.offered) { names.nameOf(it.content) }

    /** Each ability a mark may hinder by its name, as Strength. */
    fun of(resume: ChooseHindrance): Map<Option.Id, String> = worded(resume.offered) { it.name }

    /** Each skill a spell may guide by its name, as Sleight of Hand. */
    fun of(resume: ChooseGuidedSkill): Map<Option.Id, String> = worded(resume.offered) { it.words }

    /** Each type an orb may be by its name, as Fire. */
    fun of(resume: ChooseOrbType): Map<Option.Id, String> = worded(resume.offered) { it.name }

    /** Each creature an orb may leap to, named, with its Hit Points: "Leap to Goblin Warrior 2 (7 HP)". */
    fun of(resume: ChooseLeap): Map<Option.Id, String> = worded(resume.offered) { id ->
        "Leap to ${names.of(id, state)} (${state.actors[id]?.hp ?: 0} HP)"
    }

    /**
     * A Luck Point's two answers as the rules word them, spending one first: one spent on a foe's attack roll names the
     * foe that rolls with Disadvantage.
     */
    fun of(resume: LuckOffer): Map<Option.Id, String> {
        val attacker = (resume.roll as? DndFrame.AttackRoll)?.attacker?.takeIf { resume.test == Passive.Lucky.Test.Attacked }
        val spend = resume.options.first()
        return resume.options.associate { option ->
            val spent = attacker?.takeIf { option == spend }?.let { "Spend a Luck Point: ${names.of(it, state)} rolls with Disadvantage" }
            option.id to (spent ?: option.label)
        }
    }

    /**
     * Each Reaction by what it does, a spell named with its slot ("Cast Shield (level 1 slot)") and, striking back, the
     * creature it strikes ("Cast Hellish Rebuke at Goblin (level 1 slot)"), then letting it pass.
     */
    fun of(resume: ReactionOffer): Map<Option.Id, String> = worded(resume.offered) { answer ->
        when (answer) {
            is ReactionOffer.Answer.Take -> when (val reaction = answer.reaction) {
                is Reaction.Cast -> {
                    val at = when (val trigger = resume.trigger) {
                        is Trigger.Hit, is Trigger.Targeted, is Trigger.DamageRolled -> ""
                        is Trigger.Damaged -> " at ${names.of(trigger.source, state)}"
                    }
                    "Cast ${names.nameOf(reaction.spell.content)}$at (level ${reaction.slot.value} slot)"
                }
                is Reaction.Feature -> {
                    val feature = names.nameOf(reaction.feature.content)
                    when (val trigger = resume.trigger) {
                        is Trigger.Hit -> "Use $feature: ${names.of(trigger.source, state)} rolls again"
                        is Trigger.Damaged -> "Use $feature on ${names.of(trigger.source, state)}"
                        is Trigger.Targeted -> "Use $feature on ${names.of(trigger.source, state)}"
                        is Trigger.DamageRolled -> {
                            // What the feature does to the damage, by its own kind of dodge; a feature the rules don't
                            // hold is offered by its name alone.
                            val passives = rulebook.feature(reaction.feature)?.passives.orEmpty()
                            val does = when {
                                Passive.HalvesAHit in passives -> ": halve the damage"
                                passives.any { it is Passive.CutsAHit } -> ": reduce the damage"
                                else -> ""
                            }
                            "Use $feature$does"
                        }
                    }
                }
            }
            ReactionOffer.Answer.Decline -> when (resume.trigger) {
                is Trigger.Hit -> "Take the hit"
                is Trigger.DamageRolled -> "Take the damage"
                is Trigger.Damaged, is Trigger.Targeted -> "Let it pass"
            }
        }
    }

    /** Each feature the attacker may use on its hit by name and the creature hit ("Use Fire’s Burn on Goblin"), then going on. */
    fun of(resume: HitOffer): Map<Option.Id, String> = worded(resume.offered) { answer ->
        when (answer) {
            is HitOffer.Answer.Use -> "Use ${names.nameOf(answer.feature.content)} on ${names.of(resume.hit.target, state)}"
            HitOffer.Answer.Decline -> "Go on with the hit"
        }
    }

    /**
     * Each creature an attack whose target is gone may go to, as the attack is offered on a turn: "Scorching Ray: Goblin
     * Warrior 2 (wounded)", a party member by its Hit Points.
     */
    fun of(resume: ChooseRetarget): Map<Option.Id, String> = worded(resume.offered) { id ->
        val actor = state.actors.getValue(id)
        val looks = if (actor.side == Actor.Side.Party) "${actor.hp} HP" else Wounds.of(actor.hp, actor.maxHp(rulebook)).name.lowercase()
        "${names.actionOf(resume.attacker, resume.action, state)}: ${names.of(id, state)} ($looks)"
    }

    /**
     * Each square by its name on the map, or for a cube from the caster by the way it lies from the caster, with whom
     * the area catches there by name.
     */
    fun of(resume: AimArea): Map<Option.Id, String> {
        val caster = state.actors.getValue(resume.actor)
        val fromItself = caster.spells(rulebook).find { it.id == resume.spell }
            ?.let { (it.resolves as? Spell.Resolution.Save)?.area is Spell.Resolution.Save.Cube } == true
        val origin = state.combat?.placement?.positions?.get(resume.actor)
        fun where(square: Square): String =
            origin?.takeIf { fromItself }?.let { Direction.between(it, square) }?.let(::wayOf) ?: square.name
        return worded(resume.offered) { aimed ->
            when (aimed) {
                is AimArea.Aimed.At -> "${where(aimed.aim.square)}: ${catches(caster, aimed.aim.caught)}"
                AimArea.Aimed.Back -> SOMETHING_ELSE
            }
        }
    }

    /**
     * Whom an area catches, the caster's own side named apart: "catches Goblin Warrior 1 and Goblin Warrior 2", "catches
     * Goblin Warrior 1, and also Hollis", "catches only your side: Hollis", or "catches nobody".
     */
    private fun catches(caster: Actor, caught: List<ActorId>): String {
        val (own, foes) = caught.partition { state.actors.getValue(it).side == caster.side }
        return when {
            caught.isEmpty() -> "catches nobody"
            own.isEmpty() -> "catches ${listed(foes)}"
            foes.isEmpty() -> "catches only your side: ${listed(own)}"
            else -> "catches ${listed(foes)}, and also ${listed(own)}"
        }
    }

    /** [caught] by name: "Goblin Warrior 1", or "Goblin Warrior 1, Goblin Warrior 2 and Goblin Warrior 3". */
    private fun listed(caught: List<ActorId>): String {
        val named = caught.map { names.of(it, state) }
        return if (named.size == 1) named.single() else "${named.dropLast(1).joinToString(", ")} and ${named.last()}"
    }

    /** The way to a neighbouring square in words, as "North-east". */
    private fun wayOf(direction: Direction): String = when (direction) {
        Direction.North -> "North"
        Direction.NorthEast -> "North-east"
        Direction.East -> "East"
        Direction.SouthEast -> "South-east"
        Direction.South -> "South"
        Direction.SouthWest -> "South-west"
        Direction.West -> "West"
        Direction.NorthWest -> "North-west"
    }

    /** A square walked to, how far it is, and whom the walk drags along. */
    private fun walk(walk: Walk, way: String = ""): String {
        val dragging = if (walk.dragged.isEmpty()) "" else
            ", dragging ${walk.dragged.joinToString(" and ") { names.of(it.actor, state) }}"
        return "${walk.reach.square.name} (${walk.reach.feet} ft$dragging$way)"
    }

    /** Each option [offered], worded by what taking it does. */
    private fun <T> worded(offered: List<Offering<T>>, words: (T) -> String): Map<Option.Id, String> =
        offered.associate { it.option.id to words(it.what) }

    private companion object {
        const val BUILD_A_HERO = "Build a hero yourself"
        const val SOMETHING_ELSE = "Choose something else"
    }
}

/** [count] Opportunity Attacks, as "an Opportunity Attack" or "2 Opportunity Attacks". */
internal fun opportunityAttacks(count: Int): String = if (count == 1) "an Opportunity Attack" else "$count Opportunity Attacks"
