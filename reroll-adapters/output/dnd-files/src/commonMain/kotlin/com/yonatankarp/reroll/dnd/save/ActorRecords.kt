package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.system.Rulebook
import com.yonatankarp.reroll.dnd.system.spells
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Fields.Item
import com.yonatankarp.reroll.save.record.Stored

/**
 * A creature in the run as a save holds it: everything the state keeps of it, the character it plays written by
 * [builds], and the monster it is and the items it carries by their ids, which the [rulebook] must hold.
 */
internal class ActorRecords(private val builds: BuildRecords, private val rulebook: Rulebook) {
    fun write(actor: Actor): Stored.Record = fieldsOf(
        "id" to actor.id.value.stored,
        "side" to actor.side.name.stored,
        "hp" to actor.hp.stored,
        "tempHp" to actor.tempHp.stored,
        "deathSaves" to fieldsOf("successes" to actor.deathSaves.successes.stored, "failures" to actor.deathSaves.failures.stored),
        "effects" to objects(actor.effects) { it.stored },
        "exhaustion" to actor.exhaustion.levels.stored,
        "budget" to fieldsOf(
            "action" to actor.budget.action.stored,
            "bonusAction" to actor.budget.bonusAction.stored,
            "reaction" to actor.budget.reaction.stored,
        ),
        "usedThisTurn" to objects(actor.usedThisTurn) { it.stored },
        "spent" to actor.spent.stored,
        "inventory" to fieldsOf("items" to texts(actor.inventory.items), "stowed" to texts(actor.inventory.stowed)),
        "build" to actor.build?.let(builds::write),
        "heroicInspiration" to actor.heroicInspiration.stored,
        "monster" to actor.monster?.toString()?.stored,
        "concentratingOn" to actor.concentratingOn?.toString()?.stored,
        "pregen" to actor.pregen?.toString()?.stored,
        // Written only once it is attuned to something, so a save from before attunement played reads the same.
        "attuned" to texts(actor.attuned).takeIf { actor.attuned.isNotEmpty() },
        "name" to actor.name?.stored,
        // Written only once a story granted it something, so a save from before granting played reads the same.
        "granted" to texts(actor.granted).takeIf { actor.granted.isNotEmpty() },
        // Written only once it caught a disease, so a save from before diseases played reads the same.
        "diseases" to objects(actor.diseases) { it.stored }.takeIf { actor.diseases.isNotEmpty() },
        // Written only while it has an ordeal's penalty.
        "ordeal" to actor.ordeal.stored.takeIf { actor.ordeal > 0 },
        // Written only once it chose what to prepare, so a save from before choosing played reads the same.
        "prepared" to actor.prepared?.let(::texts),
        // Written only while a light it carries is out and keeps fuel apart.
        "fuelKept" to Stored.Record(actor.fuelKept.map { (item, hours) -> item.toString() to hours.stored }.toMap())
            .takeIf { actor.fuelKept.isNotEmpty() },
        // Written only while a copy of a charged item it carries has spent some: the charges each copy has left.
        "charges" to Stored.Record(
            actor.chargesSpent.map { (item, spent) ->
                val most = rulebook.item(item)?.charges?.most ?: 0
                item.toString() to Stored.Listed(spent.map { (most - it).stored })
            }.toMap(),
        ).takeIf { actor.chargesSpent.isNotEmpty() },
    )

    fun read(fields: Fields): Actor = Actor(
        fields.value("id", ::storedActorId),
        fields.value("side", ::side),
        fields.whole("hp"),
        fields.whole("tempHp"),
        fields.record("deathSaves") { Actor.DeathSaves(it.whole("successes"), it.whole("failures")) },
        fields.list("effects", Item.record { it.activeEffect() }),
        Actor.Exhaustion.of(fields.whole("exhaustion")),
        fields.record("budget") { Actor.Budget(it.truth("action"), it.truth("bonusAction"), it.truth("reaction")) },
        fields.list("usedThisTurn", Item.record { it.turnMark() }),
        fields.spent("spent"),
        fields.record("inventory") { Actor.Inventory(it.list("items", Item.value(::item)), it.list("stowed", Item.value(::item))) },
        fields.recordOrNull("build", builds::read),
        fields.truth("heroicInspiration"),
        fields.valueOrNull("monster", ::monster),
        fields.valueOrNull("concentratingOn", ::storedSource),
        fields.valueOrNull("pregen", ::pregen),
        fields.listOrNull("attuned", Item.value(::item)).orEmpty(),
        fields.valueOrNull("name", ::name),
        fields.listOrNull("granted", Item.value(ContentId::parse)).orEmpty(),
        fields.listOrNull("diseases", Item.record { it.infection(::disease) }).orEmpty(),
        fields.wholeOrNull("ordeal") ?: 0,
        fields.listOrNull("prepared", Item.value(::spellId)),
        fields.mapOrNull("fuelKept", ::item, Item.whole).orEmpty(),
        chargesSpent(fields),
    ).also(::preparedAsItMay).also(::carriesItsLight).also(::keepsFuelItCarries).also(::knowsItsSpellsLight).also(::inOneForm)
        .also(::inOneShapeOfItsOwn)
        .also(::attunedOnlyAlive)

    /**
     * The charges spent from each copy of the charged items it carries, read from what each copy has left. Refuses an
     * item with no charges or one it doesn't carry, a count for each copy it carries but one, one outside none to the
     * item's charges, and an item whose copies are all full, which keeps no entry.
     */
    private fun chargesSpent(fields: Fields): Map<ContentId, List<Int>> {
        val left = fields.mapOrNull("charges", ::item, Item.list(Item.whole)).orEmpty()
        val items = fields.record("inventory") { it.list("items", Item.value(::item)) }
        return left.mapValues { (item, counts) ->
            val most = requireNotNull(rulebook.item(item)?.charges?.most) { "$item has no charges" }
            require(counts.size == items.count { it == item }) { "$item has a count for each copy carried" }
            require(counts.all { it in 0..most } && counts.any { it < most }) { "$item's copies have 0 to $most charges, not all full" }
            counts.map { most - it }
        }
    }

    /** Refuses [actor] dead and still attuned: attunement ends at death, so no run leaves one so. */
    private fun attunedOnlyAlive(actor: Actor) {
        require(!actor.isDead || actor.attuned.isEmpty()) { "${actor.id.value} is dead and still attuned" }
    }

    /**
     * Refuses [actor] as no run could have left it, preparing what its spellbooks do not hold or more than their
     * tables prepare, or with no character to prepare from.
     */
    private fun preparedAsItMay(actor: Actor) {
        val prepared = actor.prepared ?: return
        require(actor.build?.prepares(prepared) == true) { "${actor.id.value} can't prepare $prepared" }
    }

    /**
     * Refuses [actor] holding a light burning in hand that no item it carries sheds, or with no burn time left, or more
     * than that item burns once lit (a flask of its fuel's hours, or its own): a light is lit only from one it carries,
     * and burns down from there.
     */
    private fun carriesItsLight(actor: Actor) {
        val held = actor.effects.filter { it.source == CARRIED_LIGHT }.mapNotNull { (it.what as? ActiveEffect.What.Changes)?.modifier as? Modifier.Lit }
        val lights = actor.inventory.items.mapNotNull { rulebook.item(it) }.filter { it.sheds != null }
        require(held.all { lit -> lights.any { it.sheds == lit.glow && (lit.fuelLeft ?: Int.MAX_VALUE) <= (it.burnHours ?: 0) } }) {
            "${actor.id.value} holds a light it doesn't carry"
        }
    }

    /**
     * Refuses [actor] keeping fuel apart for an item it doesn't carry, for one that burns no fuel, as a torch, or more
     * than a flask of its fuel burns in it: only a lamp put out keeps what it had left.
     */
    private fun keepsFuelItCarries(actor: Actor) {
        require(
            actor.fuelKept.all { (item, hours) ->
                item in actor.inventory.items && hours <= (rulebook.item(item)?.fuel?.hours ?: 0)
            },
        ) { "${actor.id.value} keeps fuel in a light it can't" }
    }

    /**
     * Refuses a character holding a spell's light that it didn't cast, or cast from a spell it doesn't know: a light
     * spell lights only its own caster, who casts it from what it knows.
     */
    private fun knowsItsSpellsLight(actor: Actor) {
        if (actor.build == null) return
        val lights = actor.effects.filter { it.source.ofASpell && (it.what as? ActiveEffect.What.Changes)?.modifier is Modifier.Lit }
        val known = actor.spells(rulebook).flatMap { listOf(ActiveEffect.Source.ofSpell(it.id), ActiveEffect.Source.ofSpell(it.id, free = true)) }
        require(lights.all { it.caster == actor.id && it.source in known }) { "${actor.id.value} holds a spell's light it didn't cast" }
    }

    /** Refuses [actor] in two forms at once: a creature takes one form at a time, and a new one ends the last. */
    private fun inOneForm(actor: Actor) {
        require(actor.effects.count { (it.what as? ActiveEffect.What.Changes)?.modifier is Modifier.Form } <= 1) { "${actor.id.value} is in two forms" }
    }

    /**
     * Refuses [actor] in two shapes at once, or in a shape another creature gave it, or in a shape with no stat block to
     * print it: a monster shifts its own shape, and a new shift ends the last.
     */
    private fun inOneShapeOfItsOwn(actor: Actor) {
        val shapes = actor.effects.filter { (it.what as? ActiveEffect.What.Changes)?.modifier is Modifier.Shape }
        require(shapes.isEmpty() || actor.monster != null) { "${actor.id.value} is in a shape with no stat block" }
        require(shapes.size <= 1) { "${actor.id.value} is in two shapes" }
        require(shapes.all { it.caster == actor.id }) { "${actor.id.value} is in a shape it didn't take" }
    }

    /** A name [text] gives, which is never blank. */
    fun name(text: String): String? = text.takeIf(String::isNotBlank)

    /** The stat block [text] names, which the rulebook must hold. */
    fun monster(text: String): Monster.Id? = ContentId.parse(text)?.let(Monster::Id)?.takeIf { rulebook.monster(it) != null }

    /** The item [text] names, which the rulebook must hold: the rules name each item a creature carries. */
    fun item(text: String): ContentId? = ContentId.parse(text)?.takeIf { rulebook.item(it) != null }

    /** The disease [text] names, which the rulebook must hold: the rules name each disease a creature caught. */
    fun disease(text: String): ContentId? = ContentId.parse(text)?.takeIf { rulebook.disease(it) != null }

    /** The pregen [text] names, which the rulebook must hold. */
    fun pregen(text: String): Pregen.Id? =
        ContentId.parse(text)?.let(Pregen::Id)?.takeIf { id -> rulebook.pregens.any { it.id == id } }
}

internal fun side(name: String): Actor.Side? = named(Actor.Side.entries, name)

/** A disease caught, as a save holds it: the disease, the Long Rests to its onset and the saves made against it. */
internal val Actor.Infection.stored: Stored.Record
    get() = fieldsOf(
        "disease" to disease.toString().stored,
        "onset" to onset.stored,
        "saved" to saved.stored,
        "failed" to failed.stored,
        "streak" to streak.stored,
    )

/** A disease caught, the disease it names read by [disease]. */
internal fun Fields.infection(disease: (String) -> ContentId?): Actor.Infection =
    Actor.Infection(value("disease", disease), whole("onset"), whole("saved"), whole("failed"), whole("streak"))

/** What is spent is written as how many of each resource, under its name. */
internal val Actor.Spent.stored: Stored.Record
    get() = fieldsOf(*counts.entries.map { (resource, count) -> resource.toString() to count.stored }.toTypedArray())

/** What is spent of each resource, in the object under [key]. */
internal fun Fields.spent(key: String): Actor.Spent = Actor.Spent(map(key, Actor.Resource::parse, Item.whole))

internal val Actor.TurnMark.stored: Stored.Record
    get() = when (this) {
        is Actor.TurnMark.Named -> tagged("named", "name" to toString().stored)
        is Actor.TurnMark.LightAttack -> tagged("lightAttack", "action" to action.stored)
    }

internal fun Fields.turnMark(): Actor.TurnMark = oneOf(TURN_MARKS)

private val TURN_MARKS: Map<String, (Fields) -> Actor.TurnMark> = mapOf(
    "named" to { fields -> fields.value("name", Actor.TurnMark.Named::parse) },
    "lightAttack" to { fields -> Actor.TurnMark.LightAttack(fields.record("action") { it.knownAction() }) },
)

internal val KnownAction.Id.stored: Stored.Record
    get() = when (this) {
        is KnownAction.Id.Printed -> tagged("printed", "index" to index.stored)
        is KnownAction.Id.Wielded -> tagged("wielded", "weapon" to weapon.toString().stored)
        is KnownAction.Id.Thrown -> tagged("thrown", "weapon" to weapon.toString().stored)
        KnownAction.Id.UnarmedStrike -> tagged("unarmedStrike")
        is KnownAction.Id.Cast -> tagged("cast", "spell" to spell.toString().stored)
    }

internal fun Fields.knownAction(): KnownAction.Id = oneOf(KNOWN_ACTIONS)

private val KNOWN_ACTIONS: Map<String, (Fields) -> KnownAction.Id> = mapOf(
    "printed" to { fields -> KnownAction.Id.Printed(fields.whole("index")) },
    "wielded" to { fields -> KnownAction.Id.Wielded(fields.value("weapon", ContentId::parse)) },
    "thrown" to { fields -> KnownAction.Id.Thrown(fields.value("weapon", ContentId::parse)) },
    "unarmedStrike" to { _ -> KnownAction.Id.UnarmedStrike },
    "cast" to { fields -> KnownAction.Id.Cast(fields.value("spell", ::spellId)) },
)

internal fun spellId(text: String): Spell.Id? = ContentId.parse(text)?.let(Spell::Id)
