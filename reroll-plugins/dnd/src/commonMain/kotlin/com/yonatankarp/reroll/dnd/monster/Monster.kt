package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.Senses
import com.yonatankarp.reroll.dnd.creature.Stats
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.grid.ground.LightSensitivity
import com.yonatankarp.reroll.dnd.grid.ground.Passage
import com.yonatankarp.reroll.dnd.health.bloodiedAt
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.jvm.JvmInline
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape as GridShape

/**
 * A stat block: its printed Armor Class, Hit Points, ability scores and proficiency bonus, how many attacks its
 * Multiattack makes, its actions in the order printed ([printed]), its [text] as printed, which its
 * Multiattack sentence and its senses are read from, its printed [initiative], which need not be its Dexterity
 * modifier, its walking [speed] in feet, how it takes damage ([damageResponse]), the dice its hits deal besides when
 * the attack roll had Advantage ([advantageDamage]), as a goblin warrior's 1d4, the tactics it can take with its
 * Bonus Action ([bonusTactics]), as a goblin's Nimble Escape lets it Disengage, and its [creatureType], as a goblin's
 * Fey, or null for a stat block that prints none, the saving throws it is proficient in ([saves]), the conditions
 * it is immune to ([conditionImmunities]), whether it is immune to Exhaustion ([immuneToExhaustion]), the light that
 * hampers its rolls ([lightSensitivity]), if any, and the [rampage] its Bonus Action makes after it damages a creature
 * already Bloodied, where it prints one. Its [size], null where it prints none, limits what pushes, shoves and grapples
 * it; its other [speeds], in feet, are kept to be read, a Swim Speed playing in deep water. Underwater, it breathes when
 * it [breathesWater], else holds its breath for its printed [holdBreath] minutes, if it prints any, and it is not
 * fielded at all when it is [waterSusceptible], as a fire elemental is. Each printed action keeps its place, one
 * the rules leave out ([Told]) as well as one that plays, an attack ([Action]), a saving throw it forces
 * ([SaveAction]) or one that needs neither ([SureAction]), so an action is known by its printed place whatever is left out before it. Its [legendaryResistance],
 * where it prints one, turns a save it fails into a success, and its [legendary] actions, where it prints some that play,
 * are taken right after other creatures' turns. With [magicResistance] it has Advantage on saves against
 * spells, and with [packTactics] on attack rolls against a creature one of its allies stands beside. Its [parries] raise its Armor Class with its Reaction against an attack that hits it, and its [damageCuts]
 * cut the damage of one. Its [challenge] rating, null where it prints none, is kept to be read, and plays nothing yet.
 * Its [passage], where it prints one, lets it move through other creatures' spaces, as an air elemental's Air Form.
 * It plays [wholly] where nothing it prints is left out, which a form a spell gives must.
 * With [undeadFortitude] damage that drops it to 0 Hit Points may leave it at 1 instead, as a zombie's, and it regains
 * its [regeneration], where it prints one, as each of its turns starts while it has at least 1 Hit Point, but the turn
 * after it takes damage that stops it.
 */
class Monster(
    private val armorClass: Int,
    private val hp: Int,
    private val abilities: AbilityScores,
    private val proficiency: Int,
    private val multiattack: Int,
    printed: List<Printed>,
    private val text: String?,
    val initiative: Int,
    speed: Int,
    val damageResponse: DamageResponse,
    val advantageDamage: DiceExpression?,
    bonusTactics: Set<Tactic>,
    val creatureType: CreatureType?,
    saves: Set<Ability> = emptySet(),
    conditionImmunities: Set<Condition> = emptySet(),
    val lightSensitivity: LightSensitivity? = null,
    rampage: Rampage? = null,
    val immuneToExhaustion: Boolean = false,
    speeds: Map<Movement, Int> = emptyMap(),
    size: Size? = null,
    val breathesWater: Boolean = false,
    val holdBreath: Int? = null,
    val waterSusceptible: Boolean = false,
    val legendaryResistance: LegendaryResistance? = null,
    legendary: Legendary? = null,
    val magicResistance: Boolean = false,
    val challenge: Challenge? = null,
    val passage: Passage? = null,
    val packTactics: Boolean = false,
    shapes: List<Shape> = emptyList(),
    printedFor: Map<Int, List<String>> = emptyMap(),
    taken: String? = null,
    val wholly: Boolean = true,
    val undeadFortitude: Boolean = false,
    val regeneration: Regeneration? = null,
) {
    private val ownSpeed = speed
    private val ownSpeeds: Map<Movement, Int> = speeds.toMap()
    private val ownSize = size
    private val ownRampage = rampage
    private val ownLegendary = legendary
    private val whole: List<Printed> = printed.toList()
    private val printedFor: Map<Int, List<String>> = printedFor.mapValues { (_, it) -> it.toList() }

    /** The shapes it prints, the one it starts in first; none for a stat block that never changes its shape. */
    val shapes: List<Shape> = shapes.toList()

    /** The shape it is in: the one [taken], else the first it prints; null for one printing none. */
    val shape: Shape? = taken?.let { name -> this.shapes.find { it.name == name } } ?: this.shapes.firstOrNull()

    // Another shape than the one it starts in, whose own numbers it plays; in the first, its stat block's are the shape's.
    private val other: Shape? = shape?.takeIf { it != this.shapes.first() }

    // The places of the actions printed for other shapes than the one it is in, each then out of its reach.
    private val outOfShape: Set<Int> = shape?.let { now -> this.printedFor.filterValues { now.name !in it }.keys }.orEmpty()

    private val printed: List<Printed> =
        whole.mapIndexed { place, it -> if (place in outOfShape) Told(it.name, attackWithTheAction = it.inARoutine) else it }

    /** Its walking speed in feet, in the shape it is in. */
    val speed: Int = other?.speed ?: ownSpeed

    /** Its other speeds in feet, in the shape it is in. */
    val speeds: Map<Movement, Int> = other?.speeds ?: ownSpeeds

    /** Its size in the shape it is in, null where it prints none. */
    val size: Size? = other?.size ?: ownSize

    /** The Rampage it makes in the shape it is in, where it prints one and its attack is in reach. */
    val rampage: Rampage? = ownRampage?.takeIf { it.attack !in outOfShape }

    /** Its Legendary Actions in the shape it is in, each option making an action out of its reach told. */
    val legendary: Legendary? = ownLegendary?.leavingOut(outOfShape)

    // How many attacks its Multiattack makes in the shape it is in: one in a shape that makes none.
    private val attacks: Int = if (other?.multiattack == false) 1 else multiattack

    /** The printed actions it plays, in the order printed. */
    val actions: List<Action> = this.printed.filterIsInstance<Action>()

    /** The printed actions that force a saving throw on its turn and play, by their places, in the order printed. */
    val saveActions: Map<Int, SaveAction> =
        this.printed.withIndex().mapNotNull { (place, it) -> (it as? SaveAction)?.takeIf { it.reaction == null }?.let { place to it } }.toMap()

    /** The Reactions that force a saving throw on the creature that set them off, by their places, in the order printed. */
    val saveReactions: Map<Int, SaveAction> =
        this.printed.withIndex().mapNotNull { (place, it) -> (it as? SaveAction)?.takeIf { it.reaction != null }?.let { place to it } }.toMap()

    /** The Reactions it raises its Armor Class with against a hit, as a Parry, by their places, in the order printed. */
    val parries: Map<Int, Parry> =
        this.printed.withIndex().mapNotNull { (place, it) -> (it as? Parry)?.let { place to it } }.toMap()

    /** The Reactions it hands an attack on to an ally with, as Redirect Attack, by their places, in the order printed. */
    val redirects: Map<Int, Redirect> =
        this.printed.withIndex().mapNotNull { (place, it) -> (it as? Redirect)?.let { place to it } }.toMap()

    /** The Reactions it cuts a hit's damage with, as Deflect Missile, by their places, in the order printed. */
    val damageCuts: Map<Int, DamageCut> =
        this.printed.withIndex().mapNotNull { (place, it) -> (it as? DamageCut)?.let { place to it } }.toMap()

    /** The printed actions that play with no attack roll and no save, by their places, in the order printed. */
    val sureActions: Map<Int, SureAction> =
        this.printed.withIndex().mapNotNull { (place, it) -> (it as? SureAction)?.let { place to it } }.toMap()

    /** How often each of its actions that recharges can be used, attack or save, in the order printed. */
    val recharges: List<Action.Uses.Recharge> = this.printed.mapNotNull { usesOf(it) as? Action.Uses.Recharge }

    val bonusTactics: Set<Tactic> = bonusTactics.toSet()

    private val saves: Set<Ability> = saves.toSet()

    private val conditionImmunities: Set<Condition> = conditionImmunities.toSet()

    init {
        require(taken == null || this.shapes.any { it.name == taken }) { "A monster takes only a shape it prints, not $taken" }
        require(hp >= 1) { "A monster has at least 1 Hit Point, not $hp" }
        require(multiattack >= 1) { "A Multiattack makes at least 1 attack, not $multiattack" }
        require(holdBreath == null || holdBreath >= 1) { "A creature holds its breath a minute or more, not $holdBreath" }
        val rampage = this.rampage
        val legendary = this.legendary
        require(rampage == null || (action(rampage.attack)?.uses == null && action(rampage.attack) != null)) {
            "A Rampage makes an attack the stat block plays every turn"
        }
        require(legendary == null || legendary.played.all { (_, it) -> (action(it.makes) ?: saveAction(it.makes)) != null && usesAt(it.makes) == null }) {
            "A legendary action makes an attack or a save the stat block plays every turn"
        }
    }

    /**
     * Its numbers from the stat block alone. The Armor Class is the better of the printed one and 10 plus the
     * Dexterity modifier, since a monster wears no armour the rules know of; each action is known by its place.
     */
    fun stats(): Stats {
        // Every attack a stat block prints costs its action, and one of limited use one of its uses too.
        val known = printed.mapIndexedNotNull { place, action ->
            (action as? Action)?.let {
                val cost = if (it.uses == null) KnownAction.Cost.Action else KnownAction.Cost.ActionAndUse
                KnownAction(KnownAction.Id.Printed(place), it.attack, cost)
            }
        }
        // A Multiattack routine is read against every attack printed with the action alone, played or not, the attacks
        // of limited use left out; a step that names one left out is skipped, never refilled.
        val routineAttacks = printed.mapIndexedNotNull { place, action ->
            (KnownAction.Id.Printed(place) to action.name).takeIf { action.inARoutine }
        }
        val played = known.map { it.id }.toSet()
        // A shape that makes no Multiattack makes no routine.
        val routines = multiattackRoutines(text, multiattack, routineAttacks)?.takeIf { attacks == multiattack }
            ?.filterKeys { it in played }
            ?.mapValues { (_, steps) -> steps.filter { it in played } }
        return Stats(
            abilities = abilities,
            proficiency = proficiency,
            maxHp = hp,
            armorClass = maxOf(armorClass, UNARMORED + abilities[Ability.Dexterity].modifier),
            actions = known,
            multiattack = attacks,
            routines = routines,
        )
    }

    /**
     * This stat block with its save and sure actions at [places] left out, each told by its name, and each legendary option
     * making one of them told with it; itself where none is.
     */
    fun leavingOut(places: Set<Int>): Monster =
        if (places.none { it in saveActions || it in saveReactions || it in sureActions }) {
            this
        } else {
            rebuilt(
                whole.mapIndexed { place, it -> if ((it is SaveAction || it is SureAction) && place in places) Told(it.name, attackWithTheAction = false) else it },
                ownLegendary?.leavingOut(places), shape?.name, wholly = false,
            )
        }

    /** This stat block in its shape named [name]; null where it prints no shape so named. */
    fun inShape(name: String): Monster? = if (shapes.none { it.name == name }) null else rebuilt(whole, ownLegendary, name)

    // This stat block with [printed] actions and [legendary] actions, in the shape [taken], played [wholly] or not.
    private fun rebuilt(printed: List<Printed>, legendary: Legendary?, taken: String?, wholly: Boolean = this.wholly) = Monster(
        armorClass, hp, abilities, proficiency, multiattack, printed, text, initiative, ownSpeed, damageResponse, advantageDamage, bonusTactics,
        creatureType, saves, conditionImmunities, lightSensitivity, ownRampage, immuneToExhaustion, ownSpeeds, ownSize, breathesWater,
        holdBreath, waterSusceptible, legendaryResistance, legendary, magicResistance = magicResistance, challenge = challenge,
        passage = passage, packTactics = packTactics, shapes = shapes, printedFor = printedFor, taken = taken, wholly = wholly,
        undeadFortitude = undeadFortitude, regeneration = regeneration,
    )

    /** Whether it is legendary: it prints Legendary Resistance or Legendary Actions. */
    val isLegendary: Boolean get() = legendaryResistance != null || legendary != null

    /** Its action printed at [place], the first being 0; null where none is printed there or it is left out. */
    fun action(place: Int): Action? = printed.getOrNull(place) as? Action

    /**
     * What its action whose uses are counted in a pool [counts] is called, in whichever of its shapes it is printed,
     * its Rampage as "Rampage"; null where none is.
     */
    fun actionSpending(counts: (Pool) -> Boolean): String? =
        whole.firstOrNull { printed -> usesOf(printed)?.pool?.let(counts) == true }?.name
            ?: RAMPAGE.takeIf { ownRampage?.uses?.pool?.let(counts) == true }

    /**
     * The pools of its actions of limited use, in whichever of its shapes each is printed, that finishing [rest] gives
     * back: one that recharges after either rest, one used so many times a day after a Long Rest alone.
     */
    fun poolsBackAfter(rest: Rest): List<Pool> = (whole.mapNotNull(::usesOf) + listOfNotNull(ownRampage?.uses))
        .filter { uses ->
            when (uses) {
                is Action.Uses.Recharge -> true
                is Action.Uses.PerDay -> rest == Rest.Long
            }
        }
        .map { it.pool }

    /** What its action printed at [place] is called, whether it plays or is told; null where none is printed there. */
    fun nameAt(place: Int): String? = printed.getOrNull(place)?.name

    /** Its action or Reaction printed at [place] that forces a saving throw; null where none that plays is printed there. */
    fun saveAction(place: Int): SaveAction? = printed.getOrNull(place) as? SaveAction

    /** Its action printed at [place] that plays with no roll and no save; null where none that plays is printed there. */
    fun sureAction(place: Int): SureAction? = printed.getOrNull(place) as? SureAction

    /** The place of its action printed as [name], the first such; null where it prints none so called. */
    fun placeOf(name: String): Int? = printed.indexOfFirst { it.name == name }.takeIf { it >= 0 }

    /** How often its action printed at [place] can be used, attack or save, where that is limited; null otherwise. */
    fun usesAt(place: Int): Action.Uses? = printed.getOrNull(place)?.let(::usesOf)

    /** What it adds to a saving throw of [ability]: the ability's modifier, and its proficiency bonus where it prints the save. */
    fun saveModifier(ability: Ability): Int = abilities[ability].modifier + if (ability in saves) proficiency else 0

    /** Whether it is immune to [condition], so it is never given it. */
    fun immuneTo(condition: Condition): Boolean = condition in conditionImmunities

    /**
     * Its actions as it knows them at [current] Hit Points: as [stats] gives them, each attack dealing the damage it
     * prints for while the monster is not Bloodied ([Action.unbloodiedDamage]) while it has more than half its Hit
     * Points: more than half its Hit Point [maximum], the printed one unless its effects raise it.
     */
    fun actionsAt(current: Int, maximum: Int = hp): List<KnownAction> {
        val bloodied = bloodiedAt(current, maximum)
        return stats().actions.zip(actions) { known, played ->
            val unbloodied = played.unbloodiedDamage
            if (unbloodied == null || bloodied) known else KnownAction(known.id, known.attack.dealing(unbloodied), known.cost)
        }
    }

    /** The senses its text prints. */
    fun senses(): Senses = printedSenses(text)

    /** How content names a stat block. */
    @JvmInline
    value class Id(private val id: ContentId) {
        /** The content entry it names. */
        val content: ContentId get() = id

        override fun toString(): String = id.toString()
    }

    /**
     * Legendary Resistance: [perDay] times, or [inLair] times in its lair where it prints a higher count there, when it
     * fails a saving throw, it can choose to succeed instead.
     */
    data class LegendaryResistance(val perDay: Int, val inLair: Int? = null) {
        init {
            require(perDay >= 1) { "Legendary Resistance is used at least once a day, not $perDay" }
            require(inLair == null || inLair >= perDay) { "Legendary Resistance is used no fewer times in its lair, not $inLair" }
        }

        /** How many times a day it is used, in its lair or not. */
        fun most(inItsLair: Boolean): Int = if (inItsLair) inLair ?: perDay else perDay
    }

    /**
     * Regeneration: [hp] Hit Points regained as each of its turns starts, except the turn after it takes damage of a type
     * it is [stoppedBy], as a troll's after Acid or Fire.
     */
    class Regeneration(val hp: Int, stoppedBy: Set<DamageType>) {
        init {
            require(hp >= 1) { "Regeneration regains at least 1 Hit Point, not $hp" }
        }

        val stoppedBy: Set<DamageType> = stoppedBy.toSet()

        override fun equals(other: Any?): Boolean = other is Regeneration && other.hp == hp && other.stoppedBy == stoppedBy

        override fun hashCode(): Int = 31 * hp + stoppedBy.hashCode()

        override fun toString(): String = "Regeneration(hp=$hp, stoppedBy=$stoppedBy)"
    }

    /**
     * Legendary Actions: [uses] of them between two of its own turns, or [usesInLair] in its lair where it prints a
     * higher count there, each taken right after another creature's turn,
     * one at a time, and all back as its own turn starts. Its [options], each at its printed place, are played
     * ([Option.Makes]) or told ([Option.Told]), so each is known by its place whatever is told before it; one of them
     * at least plays.
     */
    class Legendary(val uses: Int, options: List<Option>, val usesInLair: Int? = null) {
        val options: List<Option> = options.toList()

        /** The options that play, by their printed places, in the order printed. */
        val played: List<Pair<Int, Option.Makes>> =
            this.options.withIndex().mapNotNull { (place, it) -> (it as? Option.Makes)?.let { place to it } }

        init {
            require(uses >= 1) { "Legendary Actions are used at least once a round, not $uses" }
            require(usesInLair == null || usesInLair >= uses) { "Legendary Actions are used no fewer times in its lair, not $usesInLair" }
            require(played.isNotEmpty()) { "Legendary Actions have an option that plays" }
        }

        /** How many it takes between two of its own turns, in its lair or not. */
        fun most(inItsLair: Boolean): Int = if (inItsLair) usesInLair ?: uses else uses

        /**
         * These Legendary Actions with each option making a printed action at [places] told; itself where none does,
         * and null where no option is left that plays.
         */
        fun leavingOut(places: Set<Int>): Legendary? = when {
            played.none { (_, it) -> it.makes in places } -> this
            played.all { (_, it) -> it.makes in places } -> null
            else -> Legendary(uses, options.map { if (it is Option.Makes && it.makes in places) Option.Told else it }, usesInLair)
        }

        /** One of its legendary options, which keeps its place whether it plays or is told. */
        sealed interface Option {
            /** An option the rules leave out, each piece of it told as it is read. */
            data object Told : Option

            /**
             * An option that makes the stat block's action printed at [makes] (the first being 0), an attack or a save it
             * forces, at no further cost: first moving up to half its Speed where it [moves], and taken only once
             * between two of its own turns where it is [oncePerRound]; [name] is what it is called.
             */
            data class Makes(val name: String, val makes: Int, val oncePerRound: Boolean, val moves: Boolean) : Option {
                init {
                    require(name.isNotEmpty()) { "A legendary action has a name" }
                    require(makes >= 0) { "A legendary action's attack is printed at a place of 0 or more, not $makes" }
                }
            }
        }
    }

    /**
     * A shape a shape-changer prints, as a werewolf's wolf, known by its [name]: in it, its [size] and walking [speed]
     * where it prints them, its other [speeds] where it prints them, and no Multiattack where it makes none
     * ([multiattack]); its stat block's own otherwise.
     */
    class Shape(val name: String, val size: Size? = null, val speed: Int? = null, speeds: Map<Movement, Int>? = null, val multiattack: Boolean = true) {
        val speeds: Map<Movement, Int>? = speeds?.toMap()

        init {
            require(name.isNotEmpty()) { "A shape has a name" }
        }

        override fun equals(other: Any?): Boolean = other is Shape && other.name == name && other.size == size &&
            other.speed == speed && other.speeds == speeds && other.multiattack == multiattack

        override fun hashCode(): Int = listOf(name, size, speed, speeds, multiattack).hashCode()

        override fun toString(): String = "Shape(name=$name, size=$size, speed=$speed, speeds=$speeds, multiattack=$multiattack)"
    }

    /** A way a stat block moves besides walking, at a speed of its own. */
    enum class Movement { Fly, Swim, Climb, Burrow }

    /**
     * One of its printed actions, which keeps its place whether the rules play it ([Action], [SaveAction]) or leave it
     * out ([Told]).
     */
    sealed interface Printed {
        /** What it is called, which its Multiattack sentence names. */
        val name: String
    }

    /**
     * A printed action the rules leave out, each piece of it told: what it is called, and whether it is an attack that
     * costs the action alone ([attackWithTheAction]), which a Multiattack sentence may name.
     */
    class Told(override val name: String, val attackWithTheAction: Boolean) : Printed {
        init {
            require(name.isNotEmpty()) { "An action has a name" }
        }
    }

    /**
     * One of its printed actions that plays by forcing a saving throw on foes within [feet], only those it sees where it
     * prints that ([seen]), up to [count] of them, each other one within [within] feet of the first where it prints that
     * (null for none), as Chain Lightning's leaps, or, with an [area], on every creature the area catches, aimed at a
     * foe it sees within [feet]: what it is called, the [save] it forces, how often it can be used where that is limited
     * ([uses]; null for every turn), and whether it is a spell its Spellcasting casts ([spell]), so nothing barred from
     * spells makes it. One that is a [reaction] is taken with the Reaction alone when it is set off, on the one creature
     * that set it off, never on its turn.
     */
    class SaveAction(
        override val name: String,
        val feet: Int,
        val save: Save,
        val uses: Action.Uses? = null,
        val spell: Boolean = false,
        val count: Int = 1,
        val within: Int? = null,
        val area: Area? = null,
        val seen: Boolean = false,
        val reaction: Reaction? = null,
    ) : Printed {
        init {
            require(name.isNotEmpty()) { "An action has a name" }
            require(feet >= 1) { "A save action reaches at least 1 foot, not $feet" }
            require(count >= 1) { "A save action reaches at least one foe, not $count" }
            require(within == null || within >= 1) { "Foes kept within some feet of the first are within 1 foot or more, not $within" }
            require(reaction == null || (count == 1 && within == null && area == null)) { "A Reaction's save is forced on the one that set it off" }
        }

        /** What sets off a save a stat block forces with its Reaction, on the creature whose doing it is. */
        sealed interface Reaction {
            /** Within how many feet of the monster the creature that sets it off is. */
            val within: Int

            /**
             * A creature the monster sees, and that sees it, starting its turn within [within] feet of it, as a chain
             * devil's Unnerving Gaze.
             */
            data class TurnStart(override val within: Int) : Reaction {
                init {
                    require(within >= 1) { "A Reaction is set off within 1 foot or more, not $within" }
                }
            }

            /** A creature within [within] feet of the monster dealing it damage. */
            data class Damaged(override val within: Int) : Reaction {
                init {
                    require(within >= 1) { "A Reaction is set off within 1 foot or more, not $within" }
                }
            }
        }

        /**
         * The area a save action fills, as its [shape] lies on the grid: from its user toward the point aimed at
         * ([fromItself]: a cone or a line), round its user wherever it is aimed ([fromItself] too: an emanation), or round the
         * point aimed at (a sphere or a cube).
         */
        sealed interface Area {
            val shape: GridShape
            val fromItself: Boolean

            /** A cone [length] feet long from its user. */
            data class Cone(val length: Int) : Area {
                override val shape get() = GridShape.Cone(length)
                override val fromItself get() = true
            }

            /** A line [length] feet long and [width] feet wide from its user. */
            data class Line(val length: Int, val width: Int) : Area {
                override val shape get() = GridShape.Line(length, width)
                override val fromItself get() = true
            }

            /**
             * An emanation [radius] feet out from its user every way, which catches every creature in it but its user,
             * or where [seeing] only those that see its user.
             */
            data class Emanation(val radius: Int, val seeing: Boolean = false) : Area {
                override val shape get() = GridShape.Emanation(radius)
                override val fromItself get() = true
            }

            /** A sphere of [radius] feet round the point aimed at. */
            data class Sphere(val radius: Int) : Area {
                override val shape get() = GridShape.Sphere(radius)
                override val fromItself get() = false
            }

            /** A cube [side] feet across round the point aimed at. */
            data class Cube(val side: Int) : Area {
                override val shape get() = GridShape.Cube(side)
                override val fromItself get() = false
            }
        }
    }

    /**
     * One of its printed actions that plays with no attack roll and no saving throw: what it is called, the part of its
     * turn it takes ([bonusAction]: the Bonus Action, or else the action), what it [does], how often it can be used where
     * that is limited ([uses]; null for every turn), and the spell its Spellcasting casts with it, if it is one ([spell]),
     * so nothing barred from spells makes it, and a Reaction to that spell, as Shield to Magic Missile, may answer it.
     */
    class SureAction(
        override val name: String,
        val does: Does,
        val bonusAction: Boolean = false,
        val uses: Action.Uses? = null,
        val spell: Spell.Id? = null,
    ) : Printed {
        init {
            require(name.isNotEmpty()) { "An action has a name" }
        }

        /** What a sure action does, and to whom. */
        sealed interface Does {

            /**
             * One foe it sees takes the [damage], rolled for each of its [projectiles] in turn, as Magic Missile's darts
             * all strike the one creature.
             */
            class Deals(val feet: Int, damage: List<Damage>, val projectiles: Int = 1) : Does {
                val damage: List<Damage> = damage.toList()

                init {
                    require(feet >= 1) { "A sure action reaches at least 1 foot, not $feet" }
                    require(this.damage.isNotEmpty()) { "A sure action's damage has at least one part" }
                    require(projectiles >= 1) { "A sure action throws at least one projectile, not $projectiles" }
                }
            }

            /** One creature of its side regains the [amount] in Hit Points, itself included unless [notSelf]. */
            class Heal(val feet: Int, val amount: Amount, val notSelf: Boolean = false) : Does {
                init {
                    require(feet >= 1) { "A sure action reaches at least 1 foot, not $feet" }
                }
            }

            /**
             * One foe Restrained by the action it prints as [heldBy] is pulled up to [pulls] feet straight toward it, as an
             * ettercap reels in the one its Web Strand holds.
             */
            data class Pull(val feet: Int, val pulls: Int, val heldBy: String) : Does {
                init {
                    require(feet >= 1) { "A sure action reaches at least 1 foot, not $feet" }
                    require(pulls >= 1) { "A pull moves a creature at least 1 foot, not $pulls" }
                    require(heldBy.isNotEmpty()) { "A pull names the action that holds its target" }
                }
            }

            /**
             * The monster itself, where [feet] is null, or else one creature of its side within [feet], itself too, gains
             * [condition] for [minutes] while the monster keeps Concentration on it, ended early right after the one who
             * has it does any of the deeds it is [endedBy], as an imp's Invisibility.
             */
            class Gives(val feet: Int?, val condition: Condition, val minutes: Int, endedBy: Set<Deed>) : Does {
                val endedBy: Set<Deed> = endedBy.toSet()

                init {
                    require(feet == null || feet >= 1) { "A sure action reaches at least 1 foot, not $feet" }
                    require(minutes >= 1) { "A condition lasts at least a minute, not $minutes" }
                }
            }

            /** The monster itself takes its shape named [shape], as a werewolf's Shape-Shift into its wolf. */
            data class ShapeShift(val shape: String) : Does {
                init {
                    require(shape.isNotEmpty()) { "A shift names the shape it takes" }
                }
            }
        }
    }

    /**
     * One of its printed Reactions that plays, as a Parry: when an attack roll hits it, it adds [bonus] to its Armor
     * Class against that attack, possibly causing it to miss; only against a melee attack where it is [melee]. Where it
     * [lasts], as a mage's Shield, the bonus holds until the start of its next turn, against every attack. Where it
     * [strikesWith] an attack, as a pirate captain's Riposte, it makes that attack printed at its place against the
     * attacker once the bonus turns the hit into a miss, if the attacker is within its reach. It is used as often as its
     * [uses] allow, where they are limited. What it is called is [name].
     */
    data class Parry(
        override val name: String,
        val bonus: Int,
        val melee: Boolean,
        val lasts: Boolean = false,
        val uses: Action.Uses? = null,
        val strikesWith: Int? = null,
    ) : Printed {
        init {
            require(name.isNotEmpty()) { "A Reaction has a name" }
            require(bonus >= 1) { "A Parry adds 1 or more to Armor Class, not $bonus" }
            require(strikesWith == null || strikesWith >= 0) { "A Parry strikes with an attack at a place, not $strikesWith" }
        }
    }

    /**
     * One of its printed Reactions that plays, as a goblin boss's Redirect Attack: when a creature it sees makes an
     * attack roll against it, it swaps places with a Small or Medium ally within 5 feet, who becomes the attack's target
     * instead. What it is called is [name].
     */
    data class Redirect(override val name: String) : Printed {
        init {
            require(name.isNotEmpty()) { "A Reaction has a name" }
        }
    }

    /**
     * One of its printed Reactions that plays, as Deflect Missile: when an attack roll hits it, it cuts the damage that
     * attack deals by [amount], rolled; only against a ranged attack where it is [ranged], and only against an attack
     * that deals a type of damage it is printed [against], where it is printed against any. It is used as often as its
     * [uses] allow, where they are limited. What it is called is [name].
     */
    class DamageCut(
        override val name: String,
        val amount: Amount,
        val ranged: Boolean,
        against: Set<DamageType>,
        val uses: Action.Uses? = null,
    ) : Printed {
        val against: Set<DamageType> = against.toSet()

        init {
            require(name.isNotEmpty()) { "A Reaction has a name" }
        }
    }

    /**
     * A saving throw a stat block forces: of [ability] against its printed [dc], the [damage] a failure takes, rolled
     * once, and on a success half of it, rounded down, where [halved], or else none; the conditions a failure gives
     * besides ([afflicts]), each once; and the [immunity] a success leaves, if any.
     */
    class Save(
        val ability: Ability,
        val dc: Dc,
        damage: List<Damage>,
        val halved: Boolean,
        afflicts: List<Afflict> = emptyList(),
        val immunity: Immunity? = null,
    ) {
        val damage: List<Damage> = damage.toList()

        val afflicts: List<Afflict> = afflicts.toList()

        init {
            require(this.damage.isNotEmpty() || this.afflicts.isNotEmpty()) { "A save action deals damage or gives a condition" }
            require(this.afflicts.map { it.condition }.distinct().size == this.afflicts.size) { "A failed save gives each condition once" }
            require(
                this.afflicts.all { tied ->
                    val root = tied.endsWith?.let { root -> this.afflicts.find { it.condition == root } }
                    tied.endsWith == null || (root != null && root.condition != tied.condition && (root.failedBy ?: 0) <= (tied.failedBy ?: 0))
                },
            ) { "A condition a failed save gives ends only with another it gives on every such failure" }
        }
    }

    /**
     * What a successful save leaves: the target is immune to the same action for [minutes], from the creature that
     * forced it, or from every creature of its stat block where it is [kin].
     */
    data class Immunity(val minutes: Int, val kin: Boolean = false) {
        init {
            require(minutes >= 1) { "An immunity lasts a minute or more, not $minutes" }
        }
    }

    /**
     * A condition a failed save gives: [condition], for as long as it [lasts], saved against again at the end of each of
     * the target's turns where it [repeats], a success ending it, and ended by any damage the target takes where it
     * [endsOnDamage], by another creature's action where it can be [shaken] off, and with the other condition of the
     * same save it [endsWith], where tied; given only on a failure by [failedBy] or more, where that is set, as the
     * pseudodragon's Unconscious on a failure by 5 or more.
     */
    data class Afflict(
        val condition: Condition,
        val lasts: Lasting,
        val repeats: Boolean = false,
        val endsOnDamage: Boolean = false,
        val shaken: Boolean = false,
        val endsWith: Condition? = null,
        val failedBy: Int? = null,
    ) {
        init {
            require(failedBy == null || failedBy >= 1) { "A failure by a margin is by 1 or more, not $failedBy" }
        }
    }

    /** How long a condition a stat block's failed save gives lasts. */
    sealed interface Lasting {
        /** Until the start of the giver's next turn. */
        data object UntilItsNextTurnStarts : Lasting

        /** Until the end of the giver's next turn. */
        data object UntilItsNextTurnEnds : Lasting

        /** Until the end of the target's own next turn. */
        data object UntilTheTargetsNextTurnEnds : Lasting

        /**
         * Until the end of the turn it is given in, as a chain devil's Unnerving Gaze frightens the creature whose turn
         * is starting until that turn ends.
         */
        data object UntilTheTurnEnds : Lasting

        /** For [minutes], while the giver keeps Concentration on it where it is [concentration]. */
        data class Minutes(val minutes: Int, val concentration: Boolean = false) : Lasting {
            init {
                require(minutes >= 1) { "A condition lasts a minute or more, not $minutes" }
            }
        }
    }

    /**
     * One of its printed actions that plays: what it is called, which its Multiattack sentence names, the attack it makes, how
     * often it can be used where that is limited ([uses]; null for an action it can take every turn), and the damage
     * its hits deal in place of the attack's while the monster is not Bloodied, where it prints more then, as a
     * swarm's bites do ([unbloodiedDamage]; null for one that deals the same), and whether a hit of it leaves a creature
     * it drops to 0 Hit Points Stable ([stabilizes]), as a phase spider's Bite does, and whether it may not target a
     * creature the monster grapples ([sparesItsGrappled]), as a giant crocodile's Tail spares the one its Bite holds,
     * and the [grapple] a hit of it leaves on its target, where it grapples (null for one that grapples nothing), and
     * whether it is a spell attack ([spell]), which casts a spell, as one its Spellcasting casts does, so nothing barred
     * from spells makes it, and how many [projectiles] its spell attack throws, each its own attack roll, as Scorching
     * Ray's rays are (1 for one attack), the [burst] a spell attack's shard goes off in, hit or miss, where it prints
     * one (null for none), and the damage a hit deals in place of the attack's on an [occasional] moment its stat block
     * prints (null for one that prints none), and whether it is made only at a creature the monster can see ([seen]), and
     * what else a hit of it leaves on its target, after its damage, in the order its stat block prints ([onHit]; none for
     * one that leaves nothing). An attack that grapples may deal no damage, its hit grappling in place of it.
     */
    class Action(
        override val name: String,
        val attack: Attack,
        val uses: Uses? = null,
        unbloodiedDamage: List<Damage>? = null,
        val stabilizes: Boolean = false,
        val sparesItsGrappled: Boolean = false,
        val grapple: Grapple? = null,
        val spell: Boolean = false,
        val projectiles: Int = 1,
        val burst: Burst? = null,
        val occasional: Occasional? = null,
        val seen: Boolean = false,
        onHit: List<OnHit> = emptyList(),
    ) : Printed {
        val unbloodiedDamage: List<Damage>? = unbloodiedDamage?.toList()

        val onHit: List<OnHit> = onHit.toList()

        init {
            require(name.isNotEmpty()) { "An action has a name" }
            require(attack.damage.isNotEmpty() || grapple != null) { "An attack deals damage or grapples on a hit" }
            require(this.unbloodiedDamage == null || this.unbloodiedDamage.isNotEmpty()) {
                "An attack deals at least one kind of damage while its monster is not Bloodied"
            }
            require(projectiles >= 1) { "An attack throws at least one projectile, not $projectiles" }
            require(spell || projectiles == 1) { "Only a spell attack throws several projectiles" }
            require(spell || burst == null) { "Only a spell attack bursts" }
            require(grapple == null || this.onHit.isEmpty()) { "A hit that grapples leaves nothing else but what the grapple holds" }
        }

        /**
         * What a hit leaves on its target besides its damage, each given after the damage is dealt, in its printed order,
         * and none of them to a creature immune to it.
         */
        sealed interface OnHit {
            /** The target is knocked Prone, only where it is no larger than the [largest] size printed, if one is. */
            data class KnockedProne(val largest: Size? = null) : OnHit

            /**
             * The target has [condition] for as long as it [lasts]: until the start or the end of the monster's next
             * turn, or the end of the target's own next turn. Neither Prone, which [KnockedProne] gives, nor Grappled,
             * which a [Grapple] gives.
             */
            data class Afflicted(val condition: Condition, val lasts: Lasting) : OnHit {
                init {
                    require(condition != Condition.Prone && condition != Condition.Grappled) { "A hit gives $condition otherwise" }
                    require(lasts !is Lasting.Minutes) { "A condition a hit gives lasts until a turn starts or ends, not $lasts" }
                }
            }

            /**
             * The target is pushed [feet] straight away from the monster, only where it is no larger than the [largest]
             * size printed, if one is.
             */
            data class PushedAway(val feet: Int, val largest: Size? = null) : OnHit {
                init {
                    require(feet >= 1) { "A push moves a creature at least 1 foot, not $feet" }
                }
            }

            /**
             * The next attack roll against the target has Advantage, whoever makes it, if made before the moment it
             * [lasts] to: the start or the end of the monster's next turn, or the end of the target's own next turn.
             */
            data class OpenToTheNextAttack(val lasts: Lasting) : OnHit {
                init {
                    require(lasts !is Lasting.Minutes) { "Advantage a hit gives lasts until a turn starts or ends, not $lasts" }
                }
            }

            /**
             * The target's next attack roll has Disadvantage, if made before the moment it [lasts] to: the start or the
             * end of the monster's next turn, or the end of the target's own next turn.
             */
            data class HampersItsNextAttack(val lasts: Lasting) : OnHit {
                init {
                    require(lasts !is Lasting.Minutes) { "Disadvantage a hit gives lasts until a turn starts or ends, not $lasts" }
                }
            }

            /** At the end of the target's next turn, before the monster's next turn ends, it takes [dice] of [type], once. */
            data class DamageAtItsTurnEnd(val dice: DiceExpression, val type: DamageType) : OnHit
        }

        /**
         * What a spell attack's shard does as it explodes, hit or miss, as Ice Knife's: the target and each other creature
         * within [radius] feet of it save with [ability] against the printed [dc], a failure taking the [damage], rolled
         * once, and a success none.
         */
        class Burst(val radius: Int, val ability: Ability, val dc: Dc, damage: List<Damage>) {
            val damage: List<Damage> = damage.toList()

            init {
                require(radius >= 1) { "A burst reaches 1 foot or more, not $radius" }
                require(this.damage.isNotEmpty()) { "A burst deals damage" }
            }
        }

        /**
         * The [damage] a hit deals in place of the attack's [on] a moment its stat block prints more for: against a
         * target that is Bloodied, or when the attack roll had Advantage.
         */
        class Occasional(val on: On, damage: List<Damage>) {
            val damage: List<Damage> = damage.toList()

            init {
                require(this.damage.isNotEmpty()) { "An attack deals at least one kind of damage on its occasion" }
            }

            /** When a hit deals the occasion's damage. */
            enum class On { BloodiedTarget, Advantage }
        }

        /**
         * The Grapple a hit leaves: the target Grappled by the monster, escaped against the [escape] DC its stat block
         * prints, only where the target is no larger than the [largest] size it prints, if it prints one. Each grappling
         * action holds one creature, letting go of the one before as it grapples another. The target also has each
         * condition [whileHeld] for as long as the grapple holds it, unless it is immune to that condition.
         */
        data class Grapple(val escape: Dc, val largest: Size? = null, val whileHeld: Set<Condition> = emptySet())

        /** How often an action can be used: as many times as its [pool] holds, at [most], before it comes back. */
        sealed interface Uses {
            val pool: Pool
            val most: Int

            /**
             * Once, then again when a d6 rolled at the start of each of the monster's turns shows [least] or more, as
             * "Recharge 5–6" says.
             */
            data class Recharge(override val pool: Pool, val least: Int) : Uses {
                override val most: Int get() = 1

                init {
                    require(least in LOWEST_RECHARGE..Die.D6.sides) { "A recharge comes back on a d6 of 2 to 6, not $least" }
                }
            }

            /** [most] times, back only after a Long Rest. */
            data class PerDay(override val pool: Pool, override val most: Int) : Uses {
                init {
                    require(most >= 1) { "An action used so many times a day is used at least once, not $most" }
                }
            }
        }
    }
}

private const val UNARMORED = 10

// Whether a Multiattack routine may name a printed action: an attack that costs the action alone, played or not.
private val Monster.Printed.inARoutine: Boolean
    get() = when (this) {
        is Monster.Action -> uses == null
        is Monster.Told -> attackWithTheAction
        is Monster.SaveAction, is Monster.SureAction, is Monster.Parry, is Monster.DamageCut, is Monster.Redirect -> false
    }

// How often a printed action can be used, where that is limited.
private fun usesOf(printed: Monster.Printed): Monster.Action.Uses? = when (printed) {
    is Monster.Action -> printed.uses
    is Monster.SaveAction -> printed.uses
    is Monster.SureAction -> printed.uses
    is Monster.DamageCut -> printed.uses
    is Monster.Parry -> printed.uses
    is Monster.Redirect, is Monster.Told -> null
}

private const val LOWEST_RECHARGE = 2

private const val RAMPAGE = "Rampage"
