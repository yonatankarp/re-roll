package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor.DeathSaves.Companion.MOST
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.jvm.JvmInline

/**
 * A creature in the run: its side, its Hit Points (never below 0; the maximum is its statistics', so every event that
 * raises them carries an amount already kept under it), its Temporary Hit Points, its Death Saving Throws, the
 * effects on it in the order they came, its levels of Exhaustion, what is left of its turn, what it has spent, what
 * it carries, the [build] of the character it plays or the stat block of the [monster] it is, whether it has
 * Heroic Inspiration, the spell it is concentrating on, the name it goes by, the diseases it has caught, the [ordeal]
 * of coming back from the dead, the spells of its spellbook it has chosen to prepare, and the fuel kept in each lamp
 * it carries that is out.
 */
class Actor(
    val id: ActorId,
    val side: Side,
    val hp: Int,
    val tempHp: Int,
    val deathSaves: DeathSaves,
    effects: List<ActiveEffect>,
    val exhaustion: Exhaustion,
    val budget: Budget,
    usedThisTurn: List<TurnMark>,
    val spent: Spent,
    val inventory: Inventory,
    /** The character it plays: null for the player before one is chosen, and for a creature with no build. */
    val build: CharacterBuild?,
    val heroicInspiration: Boolean,
    /** The monster it is: null for a character. */
    val monster: Monster.Id?,
    /** The spell it is concentrating on, the source of the effects it keeps up: null when it concentrates on none. */
    val concentratingOn: ActiveEffect.Source? = null,
    /** The pregen whose character it plays: null for a hero built on the sheet and for a creature with no build. */
    val pregen: Pregen.Id? = null,
    attuned: List<ContentId> = emptyList(),
    /** What the party calls it: a character's name, a companion's from the party it joined; null for a monster. */
    val name: String? = null,
    granted: List<ContentId> = emptyList(),
    diseases: List<Infection> = emptyList(),
    /** What coming back from the dead takes off its D20 Tests, 1 less after each Long Rest it finishes: 0 for none. */
    val ordeal: Int = 0,
    prepared: List<Spell.Id>? = null,
    fuelKept: Map<ContentId, Int> = emptyMap(),
    chargesSpent: Map<ContentId, List<Int>> = emptyMap(),
) {
    val effects: List<ActiveEffect> = effects.toList()

    /**
     * The charges spent from each copy of a charged item it carries, as a wand's, one for each copy in the order it
     * carries them; an item none of whose copies has spent any has no entry.
     */
    val chargesSpent: Map<ContentId, List<Int>> = chargesSpent.mapValues { it.value.toList() }

    /** The magic items it is attuned to, in the order it attuned to them. */
    val attuned: List<ContentId> = attuned.toList()

    /** The character options a story granted it, as a supernatural gift, in the order granted. */
    val granted: List<ContentId> = granted.toList()

    /** The diseases it has caught, each once, in the order caught. */
    val diseases: List<Infection> = diseases.toList()

    /**
     * The spells of its classes' spellbooks it has chosen to prepare, in the order it prepared them; null until it
     * chooses, when it prepares those its build does by default.
     */
    val prepared: List<Spell.Id>? = prepared?.toList()

    /**
     * What it has done this turn that it may do only once a turn, in the order it did it, each time it did it. It is
     * cleared as its own turn starts and as the fight ends, never as another creature's turn starts, so it may also hold
     * a mark set on another creature's turn, as its Regeneration stopped by the Acid or Fire damage it took then
     * ([TurnMark.REGENERATION_STOPPED]), which its next turn reads as it starts.
     */
    val usedThisTurn: List<TurnMark> = usedThisTurn.toList()

    /** The whole hours of fuel left in each light it carries that burns fuel, as a lamp burns Oil, while it is out. */
    val fuelKept: Map<ContentId, Int> = fuelKept.toMap()

    init {
        require(hp >= 0) { "Hit Points can't be $hp" }
        require(tempHp >= 0) { "Temporary Hit Points can't be $tempHp" }
        require(ordeal >= 0) { "An ordeal's penalty can't be $ordeal" }
        require(build == null || monster == null) { "A creature is a character or a monster, not both" }
        require(this.fuelKept.values.all { it >= 1 }) { "A light kept out keeps some fuel" }
        require(this.chargesSpent.values.all { spent -> spent.all { it >= 0 } && spent.any { it > 0 } }) {
            "An item's entry of charges spent has some spent, and none fewer than none"
        }
    }

    internal fun copy(
        hp: Int = this.hp,
        tempHp: Int = this.tempHp,
        deathSaves: DeathSaves = this.deathSaves,
        effects: List<ActiveEffect> = this.effects,
        exhaustion: Exhaustion = this.exhaustion,
        budget: Budget = this.budget,
        usedThisTurn: List<TurnMark> = this.usedThisTurn,
        spent: Spent = this.spent,
        inventory: Inventory = this.inventory,
        build: CharacterBuild? = this.build,
        heroicInspiration: Boolean = this.heroicInspiration,
        concentratingOn: ActiveEffect.Source? = this.concentratingOn,
        pregen: Pregen.Id? = this.pregen,
        attuned: List<ContentId> = this.attuned,
        name: String? = this.name,
        granted: List<ContentId> = this.granted,
        diseases: List<Infection> = this.diseases,
        prepared: List<Spell.Id>? = this.prepared,
        ordeal: Int = this.ordeal,
        fuelKept: Map<ContentId, Int> = this.fuelKept,
        chargesSpent: Map<ContentId, List<Int>> = this.chargesSpent,
    ) = Actor(
        id = id,
        side = side,
        hp = hp,
        tempHp = tempHp,
        deathSaves = deathSaves,
        effects = effects,
        exhaustion = exhaustion,
        budget = budget,
        usedThisTurn = usedThisTurn,
        spent = spent,
        inventory = inventory,
        build = build,
        heroicInspiration = heroicInspiration,
        monster = monster,
        concentratingOn = concentratingOn,
        pregen = pregen,
        attuned = attuned,
        name = name,
        granted = granted,
        diseases = diseases,
        prepared = prepared,
        ordeal = ordeal,
        fuelKept = fuelKept,
        chargesSpent = chargesSpent,
    )

    enum class Side { Party, Enemy }

    /**
     * A [disease] caught: the Long Rests before its symptoms set in ([onset]), and the saves made against it since they
     * did: those [saved] and [failed], and the successes in a row ([streak]).
     */
    data class Infection(val disease: ContentId, val onset: Int, val saved: Int = 0, val failed: Int = 0, val streak: Int = 0) {
        init {
            require(onset >= 0 && saved >= 0 && failed >= 0) { "A disease's onset and saves are 0 or more" }
            require(streak in 0..saved) { "Successes in a row are 0 to the $saved made, not $streak" }
        }
    }

    /** Successes and failures of Death Saving Throws: 0 to 3 of each. */
    data class DeathSaves(val successes: Int, val failures: Int) {
        init {
            require(successes in 0..MOST) { "Death save successes are 0 to $MOST, not $successes" }
            require(failures in 0..MOST) { "Death save failures are 0 to $MOST, not $failures" }
        }

        /** One more of each as given, three at most. */
        internal fun plus(successes: Int, failures: Int) =
            DeathSaves(minOf(MOST, this.successes + successes), minOf(MOST, this.failures + failures))

        companion object {
            /** Three of either: three successes make a dying character Stable, three failures kill it. */
            const val MOST = 3

            val None = DeathSaves(0, 0)

            /** What becoming Stable leaves: three successes and no failure. */
            val Stable = DeathSaves(MOST, 0)
        }
    }

    /** Levels of Exhaustion: 0 to 6, and the sixth kills. */
    @JvmInline
    value class Exhaustion private constructor(val levels: Int) {
        /** [change] more levels, or fewer when below 0, kept to 0 to 6. */
        internal operator fun plus(change: Int) =
            Exhaustion((levels.toLong() + change).coerceIn(0L, DEADLY.toLong()).toInt())

        val isDeadly: Boolean get() = levels == DEADLY

        /** What it takes off every D20 Test: 2 for each level. */
        val d20Penalty: Int get() = D20_PENALTY_PER_LEVEL * levels

        companion object {
            private const val D20_PENALTY_PER_LEVEL = 2

            fun parse(levels: Int): Exhaustion? = if (levels in 0..DEADLY) Exhaustion(levels) else null

            fun of(levels: Int): Exhaustion =
                requireNotNull(parse(levels)) { "Exhaustion is 0 to $DEADLY, not $levels" }
        }
    }

    /** Which of its turn's action, Bonus Action and Reaction it still has. */
    data class Budget(val action: Boolean, val bonusAction: Boolean, val reaction: Boolean) {
        enum class Part { Action, BonusAction, Reaction }

        companion object {
            /** A turn with its action, Bonus Action and Reaction all still to use. */
            val Whole = Budget(action = true, bonusAction = true, reaction = true)
        }

        internal fun without(part: Part) = when (part) {
            Part.Action -> copy(action = false)
            Part.BonusAction -> copy(bonusAction = false)
            Part.Reaction -> copy(reaction = false)
        }
    }

    /**
     * Something a creature may do only once a turn, as making the Attack action or a once-a-turn feature, or what befell
     * it that its next turn reads, as its Regeneration stopped: one known by its name, or an attack with a Light weapon,
     * which an off-hand attack waits on.
     */
    sealed interface TurnMark {
        /** A once-a-turn thing known by its name. */
        @JvmInline
        value class Named private constructor(private val name: String) : TurnMark {
            override fun toString(): String = name

            companion object {
                fun parse(name: String): Named? = if (name.isNotBlank()) Named(name) else null

                fun of(name: String): Named = requireNotNull(parse(name)) { "A turn mark has a name" }
            }
        }

        /** An attack with the Light weapon of [action]. */
        data class LightAttack(val action: KnownAction.Id) : TurnMark

        companion object {
            fun parse(name: String): TurnMark? = Named.parse(name)

            fun of(name: String): TurnMark = Named.of(name)

            /** A creature bearing the mark of the creature whose turn it is dropped this turn. */
            val MARK_DROPPED: TurnMark = Named.of("markDropped")

            /** Damage that stops its Regeneration was taken since its own turn last started. */
            val REGENERATION_STOPPED: TurnMark = Named.of("regenerationStopped")
        }
    }

    /**
     * Something a creature spends and gets back: its Hit Dice, a level of spell slot, or any other pool, as a feature's
     * uses. Each is named as the content names it: "hitDice", "slot:1" to "slot:9", or the pool's own name.
     */
    sealed interface Resource {
        /** The Hit Point Dice it spends to heal while resting, counted from its first level up. */
        data object HitDice : Resource {
            override fun toString(): String = "hitDice"
        }

        /** Its spell slots of one [level], 1 to 9. */
        data class SpellSlot(val level: Int) : Resource {
            init {
                require(level in 1..HIGHEST_SLOT) { "Spell slots are of level 1 to $HIGHEST_SLOT, not $level" }
            }

            override fun toString(): String = "slot:$level"
        }

        /** Any other resource, by its non-blank name. */
        class Pool internal constructor(private val name: String) : Resource {
            override fun equals(other: Any?): Boolean = other is Pool && other.name == name

            override fun hashCode(): Int = name.hashCode()

            override fun toString(): String = name

            /** Whether it is a pool of a form's stat block, kept apart from its bearer's own under the form's name. */
            internal val ofAForm: Boolean get() = name.startsWith(FORM)
        }

        companion object {
            /** What a form's pool's name starts with, before the form's stat block and the pool's own name. */
            internal const val FORM = "form:"

            /** The resource [name] names; null for a blank name. */
            fun parse(name: String): Resource? {
                val level = name.removePrefix(SLOT).takeIf { name.startsWith(SLOT) }?.toIntOrNull()
                return when {
                    name.isBlank() -> null
                    name == HitDice.toString() -> HitDice
                    level != null && level in 1..HIGHEST_SLOT -> SpellSlot(level)
                    else -> Pool(name)
                }
            }

            fun of(name: String): Resource = requireNotNull(parse(name)) { "A resource has a name" }

            private const val SLOT = "slot:"
            private const val HIGHEST_SLOT = 9
        }
    }

    /** How much of each resource it has spent: more than none of each listed. */
    class Spent(counts: Map<Resource, Int>) {
        /** How much of each resource listed it has spent. */
        val counts: Map<Resource, Int> = counts.toMap()

        init {
            require(this.counts.values.all { it > 0 }) { "A resource listed as spent is spent at least once" }
        }

        /** How much of [resource] it has spent: none when it is not listed. */
        operator fun get(resource: Resource): Int = counts[resource] ?: 0

        internal fun plus(resource: Resource, amount: Int): Spent {
            if (amount > Int.MAX_VALUE - this[resource]) throw Refusal("Can't spend past ${Int.MAX_VALUE} of $resource")
            return Spent(counts + (resource to this[resource] + amount))
        }

        /** What [restoring] gives back of [resource]; a resource with nothing left spent is not listed. */
        internal fun restored(resource: Resource, restoring: DndEvent.ResourceRestored.Restoring): Spent {
            val back = when (restoring) {
                DndEvent.ResourceRestored.Restoring.All -> this[resource]
                is DndEvent.ResourceRestored.Restoring.Uses -> restoring.count
            }
            val left = this[resource] - back
            return Spent(if (left > 0) counts + (resource to left) else counts - resource)
        }

        /**
         * What is still spent once [rest] is over: a Long Rest gives back every Hit Die and spell slot and every use of
         * a form's stat block, one it has left among them, as a stat block's uses come back on one, and either rest what
         * it recharges of each of the features' [uses]. The stat blocks it plays now give back theirs as the rest ends
         * (`statBlockPoolsBack`).
         * shortcut: a Short Rest gives back none of a Recharge of a form it has left, where a stat block's Recharge comes
         * back on any rest (weaker); upgrade when a form's pool keeps its recharge.
         */
        internal fun afterRest(rest: Rest, uses: List<Feature.Uses>): Spent {
            val kept = when (rest) {
                Rest.Short -> this
                Rest.Long -> Spent(
                    counts.filterKeys {
                        when (it) {
                            Resource.HitDice, is Resource.SpellSlot -> false
                            is Resource.Pool -> !it.ofAForm
                        }
                    },
                )
            }
            return uses.fold(kept) { spent, pool ->
                val restoring = when (pool.recharges[rest]) {
                    null -> null
                    Feature.Uses.Recharge.One -> DndEvent.ResourceRestored.Restoring.Uses(1)
                    Feature.Uses.Recharge.All -> DndEvent.ResourceRestored.Restoring.All
                }
                if (restoring == null) spent else spent.restored(Resource.of(pool.pool.name), restoring)
            }
        }

        override fun equals(other: Any?): Boolean = other is Spent && other.counts == counts

        override fun hashCode(): Int = counts.hashCode()

        override fun toString(): String = "Spent($counts)"

        companion object {
            val Nothing: Spent = Spent(emptyMap())
        }
    }

    /** What it carries, in the order it came by it, and which of those are stowed in its pack rather than at hand. */
    class Inventory(items: List<ContentId>, stowed: List<ContentId>) {
        val items: List<ContentId> = items.toList()
        val stowed: List<ContentId> = stowed.toList()

        override fun equals(other: Any?): Boolean = other is Inventory && other.items == items && other.stowed == stowed

        override fun hashCode(): Int = listOf(items, stowed).hashCode()

        override fun toString(): String = "Inventory(items=$items, stowed=$stowed)"
    }

    /** What it takes off every D20 Test: its Exhaustion's penalty and its [ordeal]'s. */
    val d20Penalty: Int get() = exhaustion.d20Penalty + ordeal

    /** At 0 Hit Points. */
    val isDown: Boolean get() = hp == 0

    /** One of the player's companions: a character of the party but the player's, no creature. */
    val isCompanion: Boolean get() = side == Side.Party && id != ActorId.PLAYER && monster == null

    /**
     * Dead: at six levels of Exhaustion whatever its Hit Points, or at 0 Hit Points and either an enemy, which dies
     * there, or with three failed Death Saving Throws.
     */
    val isDead: Boolean get() =
        exhaustion.isDeadly || (hp == 0 && (side == Side.Enemy || deathSaves.failures >= MOST))

    /** Whether an effect on it gives it [condition]. */
    fun has(condition: Condition): Boolean = conditions.any { it == condition }

    /** A condition on it leaves it Incapacitated. */
    val isIncapacitated: Boolean get() = conditions.any { it.incapacitates }

    /** A condition on it leaves it no speed. */
    val isHeldInPlace: Boolean get() = conditions.any { it.holdsInPlace }

    /** It has the Unconscious condition, or is at 0 Hit Points, which leaves it Unconscious too. */
    val isUnconscious: Boolean get() = has(Condition.Unconscious) || isDown

    /** Attack rolls against it have Advantage from a condition on it. */
    val isOpenToAttacks: Boolean get() = conditions.any { it.opensToAttacks }

    /** Its own attack rolls have Disadvantage from a condition on it. */
    val isHamperedInAttacks: Boolean get() = conditions.any { it.hampersAttacks }

    /** How many effects on it mark it as having taken [tactic]: each Dash adds its speed again. */
    fun took(tactic: Tactic): Int = effects.count { it.what == ActiveEffect.What.Took(tactic) }

    /** The Stealth total it hid with, which a Search must reach to find it: null while it is not hidden. */
    val hiddenAt: Dc?
        get() = effects.firstNotNullOfOrNull { effect ->
            when (val what = effect.what) {
                is ActiveEffect.What.Hidden -> what.stealth
                is ActiveEffect.What.Has, is ActiveEffect.What.Changes, is ActiveEffect.What.Took,
                ActiveEffect.What.HoldingBreath, ActiveEffect.What.Suffocated,
                -> null
            }
        }

    /** An effect on it stops it regaining Hit Points. */
    val cannotHeal: Boolean get() = effects.any { it.what == ActiveEffect.What.Changes(Modifier.NoHealing) }

    private val conditions: List<Condition>
        get() = effects.mapNotNull { effect ->
            when (val what = effect.what) {
                is ActiveEffect.What.Has -> what.condition
                is ActiveEffect.What.Changes, is ActiveEffect.What.Took, is ActiveEffect.What.Hidden,
                ActiveEffect.What.HoldingBreath, ActiveEffect.What.Suffocated,
                -> null
            }
        }

    override fun equals(other: Any?): Boolean = other is Actor && other.id == id && other.side == side &&
        other.hp == hp && other.tempHp == tempHp && other.deathSaves == deathSaves && other.effects == effects &&
        other.exhaustion == exhaustion && other.budget == budget && other.usedThisTurn == usedThisTurn &&
        other.spent == spent && other.inventory == inventory && other.build == build &&
        other.heroicInspiration == heroicInspiration && other.monster == monster &&
        other.concentratingOn == concentratingOn && other.pregen == pregen && other.attuned == attuned && other.name == name &&
        other.granted == granted &&
        other.diseases == diseases && other.ordeal == ordeal && other.prepared == prepared &&
        other.fuelKept == fuelKept && other.chargesSpent == chargesSpent

    override fun hashCode(): Int = listOf(
        id, side, hp, tempHp, deathSaves, effects, exhaustion, budget, usedThisTurn, spent, inventory, build,
        heroicInspiration, monster, concentratingOn, pregen, attuned, name, granted, diseases, ordeal, prepared, fuelKept,
        chargesSpent,
    ).hashCode()

    override fun toString(): String =
        "Actor(id=$id, side=$side, hp=$hp, tempHp=$tempHp, deathSaves=$deathSaves, effects=$effects, " +
            "exhaustion=${exhaustion.levels}, budget=$budget, usedThisTurn=$usedThisTurn, spent=$spent, " +
            "inventory=$inventory, build=$build, heroicInspiration=$heroicInspiration, monster=$monster, " +
            "concentratingOn=$concentratingOn, pregen=$pregen, attuned=$attuned, name=$name, granted=$granted, " +
            "diseases=$diseases, " +
            "ordeal=$ordeal, prepared=$prepared, fuelKept=$fuelKept, chargesSpent=$chargesSpent)"

    /** A dying party member with three successes and fewer than three failures: no more Death Saving Throws. */
    val isStable: Boolean get() =
        side == Side.Party && hp == 0 && deathSaves.successes >= MOST && deathSaves.failures < MOST
}

private const val DEADLY = 6
