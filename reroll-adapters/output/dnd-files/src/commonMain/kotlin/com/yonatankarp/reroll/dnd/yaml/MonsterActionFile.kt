package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

// The nearest an attack reaches, in feet.
private const val NEAREST = 5

// The lowest a recharge comes back on: a d6 of 2 or more.
private const val LOWEST_RECHARGE = 2

/**
 * A stat block's action at its place: the action the rules play of it, or, where it is left out, its name and whether
 * it is an attack that costs the action alone, which a Multiattack may name. The rules play an attack that costs the
 * action, a weapon attack or a spell attack (`type: spell`, which casts a spell, each of its `projectiles` its own attack
 * roll), at one foe within a number of feet (one of up to a count there, and only one its monster sees where it
 * prints `seen`) and with Disadvantage past its normal range where it prints one, with its
 * printed bonus to hit and its damage, and nothing else on a hit or a miss but a hit that leaves a creature it drops to 0
 * Hit Points Stable, where it prints that (`stabilize` on a hit), or a hit that grapples its target and nothing else,
 * at the escape DC written beside it (`escapeDc` on the hit's `applyCondition: grappled`), holding one creature at a time where it is
 * written to keep its effects on one (`oneTarget`), or a hit whose other effects all play, as [MONSTER_ON_HIT] says,
 * each after the damage in its printed order; one printed not to target a creature its monster
 * grapples (`notGrappledByUser` on its targeting) spares that one. One that also spends a use of a pool is of
 * limited use: it recharges on its printed `recharge` number, or else is used its `perDay` times (once where it prints
 * neither); a `recharge` or `perDay` with no pool to count it in is told and the action left out, as is one printing
 * both, whose pool would both recharge and count down. A rider on a hit or a miss that only adds to what the attack
 * does is told and left off, and the attack plays without it, as it does without keeping those riders on one creature
 * at a time; one that may soften it, and does not play, is told by its kind and leaves the action out, which would
 * otherwise play stronger than printed. An action printed for some shapes keeps their names, and plays only while its
 * stat block is in one of them. A Shape-Shift into a shape named [shapes] does not print is told by its shape. One set off by damage (`trigger.afterDamage`) is read as a Rampage
 * ([RAMPAGE_ACTIVATION]) and keeps its place as an action left out of the attacks; one set off by a kill
 * (`trigger.afterKill`) is told by it and left out at its place, whatever else it writes. A Reaction that adds to its
 * monster's Armor Class against a hit is read as a Parry ([parryActivation]), with the attack back it makes among its
 * [attacks] by name, as a Riposte's, told and left out where any piece of it does not play; one that cuts the damage of a hit, as Deflect Missile
 * ([DAMAGE_CUT_ACTIVATION]), its uses as an attack's, the same way, as is one that forces a save on the creature that
 * set it off ([SAVE_REACTION_ACTIVATION]), or hands an attack on to an ally ([REDIRECT_ACTIVATION]), used as often as
 * its Reaction allows. Any other action, and one with any other piece the
 * rules do not play, is left out, and each piece told. An action that forces a saving throw is read as [SAVE_ACTIVATION] says, its uses as an
 * attack's, and one that lands with no roll and no save as [SURE_ACTIVATION] says, its uses as an attack's too;
 * `spell: true` beside a save says it casts a spell, as the spell's id (`spell: srd52:spell/magic-missile`) beside a
 * sure action does, and beside an attack it says again what the attack's `type` says, a spell attack or not; `spell`
 * beside any other action, or written the other way beside one of these, is told and leaves it out. Its name, and the
 * name of each shape it is printed for, may be anything but empty.
 */
internal fun printedAction(shapes: List<String>, attacks: Map<String, Int> = emptyMap()): Reads<PrintedRead> = Keys.map {
    val toldBefore = told
    val name = required("name", PRINTED_NAME)
    // A sure action names the spell it casts; every other action says only whether it casts one.
    val named = resolvesWithoutARoll(written("activation")) && written("spell") is Yaml.Text
    val spell = if (named) null else optional("spell", Values.trueOrFalse)
    val castsSpell = if (named) optional("spell", Values.contentId)?.let(Spell::Id) else null
    val recharge = optional("recharge", Values.whole(least = LOWEST_RECHARGE, most = Die.D6.sides))
    val perDay = optional("perDay", Values.whole(least = 1))
    val printedFor = optional("shapes", Values.list(PRINTED_NAME, atLeastOne = true))
    fun printedRead(printed: Monster.Printed, rampage: ReadRampage?, unmarked: Boolean = false) = PrintedRead(printed, rampage, unmarked, printedFor)
    notPlayed("rolled")
    if (setOffByAKill(written("activation"))) {
        // shortcut: a Rampage set off by the monster's kill (`trigger.afterKill`) is told and left out, weaker than
        // printed; upgrade when it plays (owed by #336).
        tellAt("activation.trigger.afterKill", "afterKill")
        leaveTheRest()
        return@map name?.let { printedRead(Monster.Told(it, attackWithTheAction = false), rampage = null) }
    }
    if (setOffByDamage(written("activation"))) {
        val rampage = required("activation", RAMPAGE_ACTIVATION)
        if (recharge != null) tellAt("recharge", "recharge")
        val played = rampage?.takeIf { told == toldBefore }?.let { ReadRampage(Monster.Action.Uses.PerDay(it.pool, perDay ?: 1), it.makes) }
        return@map name?.let { printedRead(Monster.Told(it, attackWithTheAction = false), played) }
    }
    if (parries(written("activation"))) {
        val parry = required("activation", parryActivation(attacks))
        if (spell != null) tellAt("spell", "spell")
        val uses = usesOf(parry?.pool, recharge, perDay)
        val plays = parry?.takeIf { told == toldBefore }
        return@map name?.let {
            printedRead(
                plays?.let { Monster.Parry(name, it.bonus, it.melee, it.lasts, uses, it.strikesWith) } ?: Monster.Told(name, attackWithTheAction = false),
                rampage = null,
            )
        }
    }
    if (redirects(written("activation"))) {
        val plays = required("activation", REDIRECT_ACTIVATION) == true
        if (spell != null) tellAt("spell", "spell")
        if (recharge != null) tellAt("recharge", "recharge")
        if (perDay != null) tellAt("perDay", "perDay")
        return@map name?.let {
            printedRead(if (plays && told == toldBefore) Monster.Redirect(name) else Monster.Told(name, attackWithTheAction = false), rampage = null)
        }
    }
    if (reactsBySave(written("activation"))) {
        val reaction = required("activation", SAVE_REACTION_ACTIVATION)
        val uses = usesOf(reaction?.pool, recharge, perDay)
        val plays = reaction?.takeIf { told == toldBefore }
        return@map name?.let {
            printedRead(
                plays?.let { Monster.SaveAction(name, it.feet, it.save, uses, spell = spell == true, seen = it.seen, reaction = it.reaction) }
                    ?: Monster.Told(name, attackWithTheAction = false),
                rampage = null,
                unmarked = plays != null && spell == null,
            )
        }
    }
    if (cutsDamage(written("activation"))) {
        val cut = required("activation", DAMAGE_CUT_ACTIVATION)
        if (spell != null) tellAt("spell", "spell")
        val uses = usesOf(cut?.pool, recharge, perDay)
        val plays = cut?.takeIf { told - toldBefore == it.leftOff }
        return@map name?.let {
            printedRead(
                plays?.let { Monster.DamageCut(name, it.amount, it.ranged, it.against, uses) } ?: Monster.Told(name, attackWithTheAction = false),
                rampage = null,
            )
        }
    }
    if (resolvesBySave(written("activation"))) {
        val save = required("activation", SAVE_ACTIVATION)
        val uses = usesOf(save?.pool, recharge, perDay)
        val plays = save?.takeIf { told == toldBefore }
        return@map name?.let {
            printedRead(
                plays?.let { Monster.SaveAction(name, it.feet, it.save, uses, spell = spell == true, count = it.count, within = it.within, area = it.area?.printedAs(name), seen = it.seen) } ?: Monster.Told(name, attackWithTheAction = false),
                rampage = null,
                unmarked = plays != null && spell == null,
            )
        }
    }
    if (resolvesWithoutARoll(written("activation"))) {
        if (spell == true) tellAt("spell", "spell")
        val sure = required("activation", SURE_ACTIVATION)
        val uses = usesOf(sure?.pool, recharge, perDay)
        val shift = sure?.does as? Monster.SureAction.Does.ShapeShift
        if (shift != null && shift.shape !in shapes) tellAt("activation.resolution.effects.0.shape", "shapeShift")
        val plays = sure?.takeIf { told == toldBefore }
        return@map name?.let {
            printedRead(
                plays?.let { Monster.SureAction(name, it.does, it.bonusAction, uses, spell = castsSpell) } ?: Monster.Told(name, attackWithTheAction = false),
                rampage = null,
                unmarked = plays != null && spell == null && castsSpell == null,
            )
        }
    }
    val attack = required("activation", ATTACK_ACTIVATION)
    // The mark beside a spell attack says what its `type` does; one the attack's type gives the lie to is told.
    if (spell != null && spell != attack?.spell) tellAt("spell", "spell")
    val withTheAction = attacksWithTheAction(written("activation"))
    val uses = usesOf(attack?.pool, recharge, perDay)
    val plays = attack?.takeIf { told - toldBefore == it.ridersLeftOff }
    name?.let {
        printedRead(
            plays?.let { Monster.Action(name, it.attack, uses, it.unbloodied, it.stabilizes, it.sparesItsGrappled, it.grapple, it.spell, it.projectiles, it.burst, it.occasional, it.seen, it.onHit) } ?: Monster.Told(name, withTheAction),
            rampage = null,
        )
    }
}

// How often an action that spends a use of [pool] can be used: on its [recharge] number, or else [perDay] times (once where
// it prints neither); null for one that spends no use, with a `recharge` or `perDay` written beside it told, as is a
// `perDay` beside a `recharge`.
private fun Keys.usesOf(pool: Pool?, recharge: Int?, perDay: Int?): Monster.Action.Uses? = when {
    !spendsAUse(written("activation")) -> {
        if (recharge != null) tellAt("recharge", "recharge")
        if (perDay != null) tellAt("perDay", "perDay")
        null
    }
    recharge != null && perDay != null -> tellAt("perDay", "perDay")
    else -> pool?.let { recharge?.let { least -> Monster.Action.Uses.Recharge(it, least) } ?: Monster.Action.Uses.PerDay(it, perDay ?: 1) }
}

/**
 * A printed action as read: what it plays as at its place, the [rampage] it is where it is one that plays, and whether
 * it is a save or sure action that plays with no `spell` key written ([unmarked]), which may yet be a spell it casts,
 * and the [shapes] it is printed for, where it names any.
 */
internal class PrintedRead(val printed: Monster.Printed, val rampage: ReadRampage?, val unmarked: Boolean = false, val shapes: List<String>? = null)

// An attack as read, with how many riders it plays without, each told, the pool a use of it spends, if any, the
// damage it deals while its monster is not Bloodied, where it prints more then, whether its hit stabilizes, whether
// it spares a creature its monster grapples, the grapple its hit leaves, if it grapples, whether it casts a spell, how
// many projectiles it throws, the burst its spell goes off in, if it prints one that plays, the damage it deals in
// place of its own against a Bloodied target or with Advantage, whether it is made only at a creature its monster sees,
// and what else its hit leaves.
private class ReadAttack(
    val attack: Attack,
    val ridersLeftOff: Int,
    val pool: Pool?,
    val unbloodied: List<Damage>?,
    val stabilizes: Boolean,
    val sparesItsGrappled: Boolean,
    val grapple: Monster.Action.Grapple?,
    val spell: Boolean,
    val projectiles: Int,
    val burst: Monster.Action.Burst?,
    val occasional: Monster.Action.Occasional?,
    val seen: Boolean,
    val onHit: List<Monster.Action.OnHit>,
)

// The name of a printed action or shape, which may be anything but empty.
internal val PRINTED_NAME: Reads<String> = { value, at, found ->
    Values.text(value, at, found)?.let { if (it.isEmpty()) null.also { found.flaws += Flaw(at, Problem.TooShort(1)) } else it }
}

private val ATTACK_ACTIVATION: Reads<ReadAttack> = Keys.map {
    val cost = required("cost", Values.list(COST_PART))
    val targeting = required("targeting", ATTACK_REACH)
    val reach = targeting?.reach
    val attack = required("resolution", ATTACK)
    // Keeping its effects on one creature at a time only bears on its riders: a grapple that plays holds one creature
    // per action anyway, and otherwise it is left off with them.
    val toldBefore = told
    if (attack?.grapple != null) optional("oneTarget", Values.trueOrFalse) else notPlayed("oneTarget")
    val oneTarget = told - toldBefore
    // A spell attack's projectiles are each its own attack roll at the one target; any other attack's are left out.
    val spell = attack?.spell == true
    val projectiles = if (spell) optional("projectiles", Values.whole(least = 1)) else null
    notPlayed(*KnownKeys.activation.without(*if (spell) arrayOf("oneTarget", "projectiles") else arrayOf("oneTarget")))
    // Every attack a stat block prints that the rules play costs the action, and a use of one pool besides where it is
    // of limited use.
    val pools = cost?.mapNotNull { it.pool }.orEmpty()
    val turns = cost?.mapNotNull { it.turn }.orEmpty()
    val action = cost?.takeIf { turns == listOf(Feature.Activation.Cost.Action) && pools.size <= 1 && turns.size + pools.size == it.size }
    // A cost of parts each read, other than the action alone, is told as a whole; a part told already says enough.
    if (cost != null && action == null && cost.size == partsOf(written("cost"))) tellAt("cost", "cost")
    val feet = when (reach) {
        is Feature.Activation.Reach.Foe -> reach.feet
        null -> null
        Feature.Activation.Reach.Itself, is Feature.Activation.Reach.Ally, is Feature.Activation.Reach.BloodiedAllies ->
            tellAt("targeting", "targeting")
    }
    if (feet != null && feet < NEAREST) refuse("targeting", Problem.TooSmall(NEAREST))
    // A normal range reaches short of the farthest the attack reaches.
    val normal = attack?.normal
    val fits = feet != null && (normal == null || normal < feet)
    if (feet != null && feet >= NEAREST && !fits) refuse("resolution.attack.normalRange", Problem.TooBig(feet - 1))
    if (action != null && feet != null && feet >= NEAREST && fits && attack != null) {
        val ridersLeftOff = attack.ridersLeftOff
        ReadAttack(
            attack.at(Attack.Range(feet, normal)), ridersLeftOff + if (ridersLeftOff > 0) oneTarget else 0, pools.singleOrNull(),
            attack.unbloodied, attack.stabilizes, targeting?.sparesItsGrappled == true,
            attack.grapple, attack.spell, projectiles ?: 1, attack.burst, attack.occasional, (reach as? Feature.Activation.Reach.Foe)?.seen == true,
            attack.onHit,
        )
    } else {
        null
    }
}

// An attack roll as a stat block prints it, waiting for how far it reaches, with how many riders it plays without, the
// damage it deals while its monster is not Bloodied, where it prints more then, whether its hit stabilizes, whether it
// can land a Critical Hit, the escape DC of the grapple its hit leaves, if it grapples, whether it casts a spell, the
// burst its spell goes off in, if it prints one that plays, the damage it deals in place of its own against a
// Bloodied target or with Advantage, where it prints more then, and what else its hit leaves, where it all plays.
private class UnrangedAttack(
    private val bonus: Int,
    private val damage: List<Damage>,
    val normal: Int?,
    val ridersLeftOff: Int,
    val unbloodied: List<Damage>?,
    val stabilizes: Boolean,
    private val canCrit: Boolean,
    val grapple: Monster.Action.Grapple?,
    val spell: Boolean,
    val burst: Monster.Action.Burst?,
    val occasional: Monster.Action.Occasional?,
    val onHit: List<Monster.Action.OnHit>,
) {
    fun at(range: Attack.Range): Attack = Attack(bonus, damage, range, canCrit)
}

// Riders on a hit or a miss that only add to what the attack does, to the one it targets or for the attacker: each is
// told and left off, and the attack plays without it, weaker than printed and never stronger. A hit's own effects
// (`onHit`) are read apart, as one may play.
private val RIDERS = arrayOf(
    "onMiss", "onHitSave", "onHitOncePerTurn", "drain", "missDamage", "burst", "natural20",
    "breaksConcentration", "vs", "leap",
)

private val ATTACK: Reads<UnrangedAttack> = kinded(
    mapOf(
        "attack" to {
            val roll = required("attack", ATTACK_ROLL)
            // An attack deals damage, or leaves effects on a hit in its place: with neither it is refused.
            val damage = required("damage", Values.list(PICKED_DEALT, atLeastOne = leaves(written("onHit")).isEmpty()))
            // An Oathbow's sworn enemy also puts Disadvantage on the bearer's other attacks, so it is never left off.
            notPlayed("sworn")
            val plays = roll != null && damage != null && allPlayed
            val toldBefore = told
            // More damage while the attacker is not Bloodied, against a Bloodied target or with Advantage plays; after a
            // charge it is a rider, told and left off.
            val alt = optional("altDamage", ALT_DAMAGE)?.let { (occasion, more) ->
                damage?.let { printed -> printed.withPartsOf(more)?.let { occasion to it } ?: tellAt("altDamage.damage", "altDamage") }
            }
            val unbloodied = alt?.takeIf { (occasion, _) -> occasion == AltOccasion.NotBloodied }?.second
            val occasional = alt?.let { (occasion, dealt) -> occasion.on?.let { Monster.Action.Occasional(it, dealt) } }
            val onHit = leaves(written("onHit"))
            // A hit that only stabilizes, or only grapples at the escape DC written beside it, with the conditions that
            // last while it holds, plays whole; one with other effects plays them where every one of them does, as
            // [MONSTER_ON_HIT] says, and is a rider told whole beside it otherwise.
            val grappling = grapplesHolding(onHit, damaging = leaves(written("damage")).isNotEmpty())
            val grapple = when {
                onHit.all(::stabilizes) -> null.also { optional("onHit", Values.list(STABILIZE)) }
                grappling -> optional("onHit", Values.list(HELD))?.let(::grappleOf)
                else -> null
            }
            val leftOnAHit = if (onHit.all(::stabilizes) || grappling) emptyList() else required("onHit", MONSTER_ON_HIT).orEmpty()
            // A spell attack's burst plays where every piece of it does; any other attack's is a rider, as is a burst
            // with a piece the rules do not play, told and left off.
            val bursting = roll?.spell == true
            val burst = if (bursting) optional("burst", BURST) else null
            notPlayed(*if (bursting) RIDERS.without("burst") else RIDERS)
            val ridersLeftOff = told - toldBefore
            softening(onHit, "onHit", stabilizing = true)
            listOf("onMiss", "onHitOncePerTurn").forEach { softening(leaves(written(it)), it, stabilizing = false) }
            val save = written("onHitSave") as? Yaml.Mapping
            listOf("onFail", "onSuccess").forEach { softening(leaves(save?.get(it)), "onHitSave.$it", stabilizing = false) }
            // A natural 20's own hit effects and save, checked as the attack's are.
            val natural20 = written("natural20") as? Yaml.Mapping
            softening(leaves(natural20?.get("onHit")), "natural20.onHit", stabilizing = false)
            val natural20Save = natural20?.get("onHitSave") as? Yaml.Mapping
            listOf("onFail", "onSuccess").forEach {
                softening(leaves(natural20Save?.get(it)), "natural20.onHitSave.$it", stabilizing = false)
            }
            // A hit written with no damage plays only for the grapple it leaves; with none that plays, the hit is told.
            val idle = leaves(written("damage")).isEmpty() && grapple == null
            if (idle && onHit.all(::stabilizes)) tellAt("onHit", "onHit")
            if (plays && !idle) {
                UnrangedAttack(
                    roll.bonus, damage, roll.normal, ridersLeftOff, unbloodied, onHit.any(::stabilizes), roll.canCrit, grapple, roll.spell, burst,
                    occasional, leftOnAHit,
                )
            } else {
                null
            }
        },
    ),
    KnownKinds.resolutions,
)

/**
 * A spell attack's burst as a stat block prints it, as Ice Knife's: the `radius` in feet round its target, the `ability`
 * saved with, against the printed `dc` (`dc.base`, with nothing added), and the `damage` a failure takes, a success
 * taking none. A success that takes half (`half: true`), a burst that spares or names other creatures (`others`,
 * `everyone`, `dropped`), a `dc.add` and a damage piece the rules do not play are each told, and the burst is left off.
 */
private val BURST: Reads<Monster.Action.Burst> = Keys.map {
    val radius = required("radius", Values.whole(least = 1))
    val ability = required("ability", Values.oneOf(Words.abilities))
    val dc = required("dc", BURST_DC)
    val damage = required("damage", Values.list(DEALT, atLeastOne = true))
    notPlayedWhenTrue("half")
    notPlayed("others", "everyone", "dropped")
    if (radius != null && ability != null && dc != null && damage != null && allPlayed) Monster.Action.Burst(radius, ability, dc, damage) else null
}

// A burst's DC as a stat block prints it: a whole number, at least 1. One with anything added to it is told, whatever its
// base, as a spell's DC worked out from its caster is written with a base of 0.
private val BURST_DC: Reads<Dc> = Keys.map {
    val base = optional("base", Values.whole())
    notPlayed("add", "min")
    when {
        base == null -> tellWhole("dc")
        !allPlayed -> null
        base < 1 -> refuse("base", Problem.TooSmall(1))
        else -> Dc.of(base)
    }
}

// A hit's effect that leaves a creature it drops to 0 Hit Points Stable, written as its kind alone.
private val STABILIZE: Reads<Unit> = Keys.map { required("kind", Values.oneOf(mapOf("stabilize" to Unit))) }

// A hit's effect that grapples its target, or that gives a condition lasting while that grapple holds, written as
// [grapplesHolding] says, each other piece checked there: its condition, and for the grapple its escape DC and the
// largest size it holds, if written.
private val HELD: Reads<Pair<Condition, Monster.Action.Grapple?>> = Keys.map {
    required("kind", Values.oneOf(mapOf("applyCondition" to Unit)))
    val condition = required("condition", Values.oneOf(Words.conditions))
    val escape = optional("escapeDc", Values.whole(least = 1))
    val largest = optional("maxSize", Values.oneOf(Words.sizeOf))
    leaveTheRest()
    condition?.let { it to escape?.let { dc -> Monster.Action.Grapple(Dc.of(dc), largest) } }
}

// The one grapple among a hit's effects, holding the other conditions while it holds.
private fun grappleOf(pieces: List<Pair<Condition, Monster.Action.Grapple?>>): Monster.Action.Grapple? =
    pieces.firstNotNullOfOrNull { it.second }?.copy(whileHeld = pieces.filter { it.second == null }.map { it.first }.toSet())

// Whether a hit's effects only grapple its target, as [grapplesAlone] says of the one grapple among them, and give
// conditions that last only while that grapple holds, each as [heldWith] says.
private fun grapplesHolding(effects: List<Yaml>, damaging: Boolean): Boolean {
    val grapple = effects.singleOrNull(::grapplesAlone) as? Yaml.Mapping ?: return false
    return effects.filter { it !== grapple }.all { heldWith(grapple, it, damaging) }
}

// Whether [effect] gives a condition other than Grappled that lasts only while [grapple] holds: written `endsWith:
// grappled` (it lasts only while the target has that condition from the same hit; `immuneWith`, which only keeps it off
// a creature immune to that one, is not a tie and is told), at the grapple's size limit or none where it has none, its time or
// none, no repeated save, not ended by damage, and no other piece. One tied to another condition stays told, as a hit
// that only grapples gives no other condition to tie it to.
// shortcut: a tied Blinded on a hit that deals damage stays told, as the one printed (a Smother) grapples in place of
// its damage; upgrade when the data writes that hit without damage.
private fun heldWith(grapple: Yaml.Mapping, effect: Yaml, damaging: Boolean): Boolean {
    if (effect !is Yaml.Mapping || kindOf(effect) != "applyCondition" || effect["condition"].says("grappled")) return false
    val duration = effect["duration"]
    return effect["endsWith"].says("grappled") && effect.entries.all { (key, _) -> key in HELD_PIECES } &&
        Words.conditions.keys.any { effect["condition"].says(it) } &&
        !(damaging && effect["condition"].says("blinded")) &&
        effect["maxSize"] == grapple["maxSize"] &&
        (duration == null || (minutesOf(duration) != null && minutesOf(duration) == minutesOf(grapple["duration"]))) &&
        effect["repeatSave"].let { it == null || it == Yaml.TrueOrFalse(false) } &&
        effect["endsOnDamage"].let { it == null || it == Yaml.TrueOrFalse(false) }
}

private val HELD_PIECES = setOf("kind", "condition", "endsWith", "maxSize", "duration", "repeatSave", "endsOnDamage")

// The minutes a time written as minutes alone holds, or null.
private fun minutesOf(duration: Yaml?): Yaml? =
    (duration as? Yaml.Mapping)?.takeIf { it.entries.map { entry -> entry.first } == listOf("minutes") }?.get("minutes")

// Whether a hit's effect only grapples its target, until it escapes or the grapple ends: the Grappled condition with
// its escape DC (`escapeDc`, a number; without it the grapple is a rider, told) and no other piece but a size limit, a
// time written in minutes, no repeated save, not ended by damage, and ended when its grappler is Incapacitated, which
// every grapple is. A grapple ends when it is escaped, so a time written beside it is not kept.
private fun grapplesAlone(effect: Yaml): Boolean {
    if (effect !is Yaml.Mapping || kindOf(effect) != "applyCondition" || !effect["condition"].says("grappled")) return false
    val duration = effect["duration"]
    return effect["escapeDc"] is Yaml.Number && effect.entries.all { (key, _) -> key in GRAPPLE_PIECES } &&
        effect["maxSize"].let { size -> size == null || Words.sizes.any { size.says(it) } } &&
        (duration == null || (duration is Yaml.Mapping && duration.entries.map { it.first } == listOf("minutes"))) &&
        effect["repeatSave"].let { it == null || it == Yaml.TrueOrFalse(false) } &&
        effect["endsOnDamage"].let { it == null || it == Yaml.TrueOrFalse(false) }
}

private val GRAPPLE_PIECES = setOf("kind", "condition", "escapeDc", "maxSize", "duration", "repeatSave", "endsOnDamage", "casterIncapacitated")

private fun stabilizes(effect: Yaml): Boolean = effect is Yaml.Mapping && effect.entries.size == 1 && kindOf(effect) == "stabilize"

// Each rider effect written under [key] that may soften what the attack does, told by its kind at its place, which
// leaves the action out: a hit's stabilizing plays where [stabilizing] says it may, and none other does.
private fun Keys.softening(effects: List<Yaml>, key: String, stabilizing: Boolean) = effects.forEachIndexed { place, effect ->
    if (!adds(effect) && !(stabilizing && stabilizes(effect))) tellAt("$key.$place", kindOf(effect) ?: key)
}

// Whether a rider effect only adds to what the attack does: a condition, a push or pull or an area it leaves, or a
// modifier that hinders its target, marks it, hurts it later or keeps it from healing. Immunity to an area holds only
// against the save of the action that gives it, left off with it. Any other may soften the attack, as a stabilizing.
private fun adds(effect: Yaml): Boolean = when (kindOf(effect)) {
    "applyCondition", "forcedMove", "zone" -> true
    "modifier" -> when (val modifier = (effect as? Yaml.Mapping)?.get("modifier")) {
        is Yaml.Mapping -> when (kindOf(modifier)) {
            "actionLimit", "lingeringDamage", "mark", "noHealing", "areaImmunity" -> true
            "advantage" -> modifier["on"].says("attacksAgainst")
            "disadvantage" -> modifier["on"].says("attacks")
            "bonus" -> modifier["subtract"] == Yaml.TrueOrFalse(true)
            else -> false
        }
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
    }
    else -> false
}

private fun kindOf(written: Yaml): String? = when (written) {
    is Yaml.Mapping -> (written["kind"] as? Yaml.Text)?.text
    is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
}

// The items of a list as written, or none where it is no list.
private fun leaves(written: Yaml?): List<Yaml> = when (written) {
    is Yaml.Sequence -> written.items
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> emptyList()
}

// A stat block attack's damage: as [DEALT] reads it, or of whichever of `types` its creature picks on each use, each
// written once, its `type` among them. A `types` empty, of a type the rules do not know, written twice or leaving out
// the `type` beside it is refused.
internal val PICKED_DEALT: Reads<Damage> = Keys.map {
    val amount = required("amount", AMOUNT)
    val type = optional("type", Values.oneOf(Words.damageTypes))
    val types = optional("types", Values.list(Values.oneOf(Words.damageTypes), atLeastOne = true)).orEmpty()
    notPlayed(*KnownKeys.damage.filter { it != "types" }.toTypedArray())
    if (!has("type")) tellWhole("damage")
    val names = types.map { it.name.lowercase() }
    when {
        types.distinct() != types -> refuse("types", Problem.InvalidInput)
        type != null && types.isNotEmpty() && type !in types -> refuse("type", Problem.NotOneOf(names))
    }
    if (amount != null && type != null && allPlayed) Damage(amount, type, types) else null
}

// The occasions an attack's stat block prints more damage for that play: while its monster is not Bloodied, against a
// Bloodied target, and with Advantage, each but the first a moment of the hit ([on]).
private enum class AltOccasion(val on: Monster.Action.Occasional.On?) {
    NotBloodied(null),
    TargetBloodied(Monster.Action.Occasional.On.BloodiedTarget),
    Advantage(Monster.Action.Occasional.On.Advantage),
}

// The damage an attack deals on an occasion its stat block prints (`altDamage`), with the occasion: while its monster is
// not Bloodied, when the target is Bloodied or with Advantage, which play; after a charge, told and left off. A charge
// prints the feet moved straight first (`feet`), which no other occasion may print; it is checked and not kept, as the
// charge is told.
private val ALT_DAMAGE: Reads<Pair<AltOccasion, List<Damage>>> = Keys.map {
    val occasion = required(
        "when",
        Values.oneOf(
            mapOf(
                "notBloodied" to AltOccasion.NotBloodied,
                "targetBloodied" to AltOccasion.TargetBloodied,
                "advantage" to AltOccasion.Advantage,
            ),
            setOf("charge"),
        ),
    )
    if (writtenText("when") == "charge") required("feet", Values.whole(least = 1))
    val damage = required("damage", Values.list(DEALT, atLeastOne = true))
    if (occasion != null && damage != null && allPlayed) occasion to damage else null
}

// The printed damage with each part of [more] in place of the printed part of its type; null where [more] deals a type
// the attack does not print, which has no part to take the place of, where either lists a type more than once, which
// leaves no one part to take the place of another, or where a printed part's type is picked on each use.
private fun List<Damage>.withPartsOf(more: List<Damage>): List<Damage>? = when {
    hasARepeatedType() || more.hasARepeatedType() || any { it.types.isNotEmpty() } -> null
    more.all { part -> any { it.type == part.type } } -> map { printed -> more.firstOrNull { it.type == printed.type } ?: printed }
    else -> null
}

private fun List<Damage>.hasARepeatedType(): Boolean = map { it.type }.distinct().size < size

// The printed bonus of a weapon or spell attack, the normal range past which it has Disadvantage where one is printed,
// whether it can land a Critical Hit (`noCritical: true` says not, a Kotlin-only key), and whether it is a spell attack,
// which casts a spell, as a stat block's Spellcasting does; one worked out from an ability is not played yet.
private class AttackRoll(val bonus: Int, val normal: Int?, val canCrit: Boolean, val spell: Boolean)

private val ATTACK_ROLL: Reads<AttackRoll> = Keys.map {
    val spell = required("type", Values.oneOf(mapOf("weapon" to false, "spell" to true)))
    notPlayed("ability")
    val bonus = optional("flatBonus", Values.whole())
    val normal = optional("normalRange", Values.whole(least = NEAREST))
    val noCritical = optional("noCritical", Values.trueOrFalse)
    notPlayed("proficient", "itemBonus", "bypassCover", "unarmed", "finesse", "shadowAdvantage")
    if (!has("flatBonus") && !has("ability")) tellWhole("ability")
    bonus?.takeIf { allPlayed && spell != null }?.let { AttackRoll(it, normal, canCrit = noCritical != true, spell = spell == true) }
}

// Whether an action as written is an attack that costs the action alone, read from its activation as it stands.
private fun attacksWithTheAction(activation: Yaml?): Boolean = when (activation) {
    is Yaml.Mapping -> {
        val cost = when (val parts = activation["cost"]) {
            is Yaml.Sequence -> parts.items.singleOrNull()
            null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        val kind = when (val resolution = activation["resolution"]) {
            is Yaml.Mapping -> resolution["kind"]
            null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
        }
        cost.says("action") && kind.says("attack")
    }
    null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

// Whether an action as written spends a use of a pool, read from its activation's cost as it stands.
private fun spendsAUse(activation: Yaml?): Boolean = when (activation) {
    is Yaml.Mapping -> when (val parts = activation["cost"]) {
        is Yaml.Sequence -> parts.items.any { part ->
            when (part) {
                is Yaml.Mapping -> part["resource"] != null
                is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
            }
        }
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
    }
    null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

private fun Yaml?.says(word: String): Boolean = when (this) {
    is Yaml.Text -> text == word
    null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> false
}

// How many parts are written in a list, or none where it is no list.
internal fun partsOf(written: Yaml?): Int = when (written) {
    is Yaml.Sequence -> written.items.size
    null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> 0
}
