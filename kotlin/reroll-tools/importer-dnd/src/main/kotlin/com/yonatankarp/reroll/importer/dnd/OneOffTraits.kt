package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value

// Traits that are one of a kind, or nearly: the ones the general readers do not know, read from their own wording.

private val labelAside = JsRegex("""\s*\(.*$""")

/** A label without its aside: "Bite (Wolf Form Only)" is Bite. */
internal fun nameOfLabel(label: String): String = labelAside.replace(label, "")

/**
 * Traits a grid fight never needs, beyond the ones the general readers know: winding keys, senses for things far off,
 * coming back days later, water and mirrors the map does not have, coven spells, heights the grid does not have.
 */
val NO_COMBAT_ONE_OFF = JsRegex(
    "^(?:Wind-Up Operation|Chardalyn Sense|Next of the Seven|Detect Intelligence|Mist Walker|Water Bound|Invisible in Water|" +
        "Water Susceptibility|Transparent|Skeletonize|Cavities|Troll Spawn|Blight Seeds|Unholy Regrowth|Far Realm Parasite|" +
        "Reborn by Blood|Coven Magic|Jiangshi Weaknesses|Fear of Its Own Reflection|Susceptible to Holy Symbols|" +
        "Confer Fire Resistance|Shape Control)$",
)

/**
 * The variant a stat block that names several plays as ("(Hunter Only)"): every one of its effects can be played,
 * where another's Temporary Hit Points ride a save that cannot give them.
 */
const val VARIANT = "Hunter"

// Played by another entry, with what is left out where something is.
private val PLAYED_BY = mapOf(
    "Ooze Cube" to "creatures walking into it, who meet its Engulf",
    "Reactive Heads" to "",
    "Animal Lordship" to "the other variants, as a $VARIANT is played",
)
private val variantOnly = JsRegex("""\((?:Forager|Hunter|Sage) Only\)$""")
private val randomBoon = JsRegex("""\brandom boon\b""")
private val nowUndead = JsRegex("""\bis now Undead\b""")

/** The one-of-a-kind trait [label] names, read from [text]; null where none of its wording is known. */
fun oneOffTrait(label: String, text: String): OneOff? {
    val name = nameOfLabel(label)
    val passives = traitPassives(name, text)
    if (passives != null) {
        // A comeback with a random boon keeps only the comeback.
        val boon = if (randomBoon.test(text)) {
            listOf("partial: $name: left out its random boon${if (nowUndead.test(text)) " and becoming Undead" else ""}")
        } else {
            emptyList()
        }
        return OneOff(emptyList(), passives, traitNotes(name) + boon)
    }
    if (NO_COMBAT_ONE_OFF.test(name)) return OneOff(emptyList(), emptyList(), listOf("no combat use: $label"))
    val left = PLAYED_BY[name]
    if (left != null) return OneOff(emptyList(), emptyList(), if (left.isNotEmpty()) listOf("partial: $name: left out $left") else emptyList())
    // Another variant's effect than the one played.
    if (variantOnly.test(label) && "($VARIANT Only)" !in label) {
        return OneOff(emptyList(), emptyList(), listOf("no combat use: $label (another variant)"))
    }
    return null
}

private val TRAIT_LEFT_OUT = mapOf(
    "Bloodied Wild Magic" to "dealing Force damage instead",
    "Spiteful Escape" to "its anathema",
    "Reflective Carapace" to "turning a spell back on its caster",
    "Lightning Conduit" to "passing the damage on and regaining Lightning Discharge",
    "Multiple Heads" to "a turn's total damage, as one hit of it kills a head",
    "Aberrant Surge" to "the odd rolls' Force damage, as every roll is taken as Temporary Hit Points",
    "False Appearance" to "telling it apart by a check",
)

private fun traitNotes(name: String): List<String> = listOfNotNull(TRAIT_LEFT_OUT[name]?.let { "partial: $name: left out $it" })

private fun whileBloodied(passive: Value.Mapping): Value.Mapping = passive.with("bloodied" to true.flag)

private fun saveOf(ability: String, dc: String, onFail: List<Value>, onSuccess: List<Value> = emptyList()): Value.Mapping = mapping(
    "kind" to "save".text,
    "ability" to ability.text,
    "dc" to mapping("base" to dc.toDouble().number, "add" to sequence()),
    "damage" to sequence(),
    "onSuccessDamage" to "none".text,
    "onFail" to Value.Sequence(onFail),
    "onSuccess" to Value.Sequence(onSuccess),
)

private fun auraOf(name: String, radius: Double, area: Value.Mapping): Value.Mapping =
    mapping("kind" to "aura".text, "name" to name.text, "zone" to "area".text, "radius" to radius.number, "area" to area)

private fun applyCondition(condition: String, duration: Value, endsOnDamage: Boolean = false): Value.Mapping = mapping(
    "kind" to "applyCondition".text,
    "condition" to condition.text,
    "duration" to duration,
    "repeatSave" to false.flag,
    "endsOnDamage" to endsOnDamage.flag,
)

// The damage type of the spells a cast rider is printed for.
private val SPELL_DAMAGE = mapOf("Witch Bolt" to "lightning")

private val bloodiedSurvivor = JsRegex("""\bregains (\d+) Hit Points at the start of each of its turns if it is Bloodied\b""")
private val metabolism = JsRegex(
    """^At the start of each of its turns, if [^.]+ has at least 1 Hit Point, it regains (\d+) Hit Points and can end one condition on itself\b""",
)
private val whileBloodiedHas = JsRegex("""^While Bloodied, [^.,]+? has (.+?)\.?$""")
private val advantageOnSaves = JsRegex("^Advantage on saving throws$")
private val conditionImmunities = JsRegex("""^Immunity to the (.+?) conditions?$""")
private val listBreak = JsRegex(""",? and |, """)
private val resistances = JsRegex("""^Resistance to (.+?) damage$""")
private val fortitude = JsRegex(
    """^If damage reduces [^.]+ to 0 Hit Points, it makes a Constitution saving throw with a DC of 5 plus the damage taken,? unless the damage is (\w+) or from a Critical Hit\b""",
)
private val sleepless = JsRegex("""\bmagic can[’']t put [^.]+ to sleep\b""", "i")
private val charmSaves = JsRegex("""Advantage on saving throws (?:it makes )?to avoid or end the Charmed condition""", "i")
private val proneDeficiency = JsRegex(
    """^If [^.]+ receives the Prone condition, roll a die\. On an odd number, it has the Incapacitated condition\. At the end of each of its turns, [^.]+ makes a DC (\d+) (\w+) saving throw\b""",
)
private val dispelled = JsRegex(
    """^If targeted by dispel magic, [^.]+ must succeed on a Constitution saving throw against the caster[’']s spell save DC or fall unconscious\b""",
    "i",
)
private val firstInInitiative = JsRegex("""\bat the start of combat\b[^.]*\bhas advantage on its initiative roll\b""", "i")
private val castSurge = JsRegex(
    """^When [^.]+ casts ([^,]+), roll (1d\d+)\. On an even number, [^.]+ gains a number of Temporary Hit Points equal to the number rolled\.""",
)
private val otherCreatures = JsRegex("""\bup to (\w+) other creatures\b""")
private val slowedByDamage = JsRegex(
    """^If (?:the|an?) [^.]+? takes (\w+) damage, (?:until the end of its next turn, )?its Speed decreases by (\d+) feet(?: until the end of its next turn)?( and it has Disadvantage on saving throws)?""",
)
private val wardedUnlessIncapacitated = JsRegex("""^Attack rolls against [^.]+ are made with Disadvantage unless [^.]+ has the Incapacitated condition\.?$""")
private val berserk = JsRegex("""^Whenever [^.]+ starts its turn Bloodied, roll 1d6\. On a 6, [^.]+ goes berserk\b""")
private val charmWeakness = JsRegex("""^[^.]+ has Disadvantage on saving throws to avoid or end the Charmed condition\.?$""")
private val difficultGround = JsRegex("""^The ground in a (\d+)-foot Emanation originating from [^.]+ is Difficult Terrain\.?$""")
private val barbs = JsRegex(
    """^At the start of each of its turns, [^.]+? deals (\d+ \(\d+d\d+(?: \+ \d+)?\)) (\w+) damage to any creature it is grappling or any creature grappling it\b""",
)
private val babble = JsRegex(
    """^[^.]+ babbles [^.]* while it doesn[’']t have the Incapacitated condition\. (\w+) Saving Throw: DC (\d+), any creature that starts its turn within (\d+) feet of\b""",
)
private val frighteningAppearance = JsRegex(
    """^(\w+) Saving Throw: DC (\d+), any ((?:\w+ or )?\w+) that starts its turn within (\d+) feet of [^.]+?\. Failure: The target has the (\w+) condition until the start of its next turn\. Success: The target is immune\b""",
)
private val deathCurse = JsRegex(
    """^(\w+) Saving Throw: DC (\d+), each creature in a (\d+)-foot Emanation originating from [^.]+? when it dies\. Failure: The target is cursed\. While cursed, the target has the ((?:\w+ and )?\w+) conditions?\b""",
)
private val cursedEscape = JsRegex(
    """\bdrops to 1 Hit Point and teleports to [^.]+?\..*?\beach creature within (\d+) feet of the space it left is cursed\. Until the curse ends, a creature has Disadvantage on ability checks and saving throws\b""",
)
private val manyHeads = JsRegex(
    """^The [^.]+ has (\w+) heads\. Whenever [^.]+ takes (\d+) damage or more on a single turn, one of its heads dies\..*?\bgrows (\w+) heads for each of its heads that died\b[^.]*?\bunless it has taken (\w+) damage\b.*?\bregains (\d+) Hit Points\b""",
    "s",
)
private val missileProof = JsRegex(
    """^If [^.]+ is targeted by a Magic Missile spell or a spell that requires a ranged attack roll, roll 1d6\. On a 1[–-]5, [^.]+ is unaffected\. On a 6, [^.]+ is unaffected\b""",
)
private val unhurtBy = JsRegex("""^If [^.]+ is subjected to (\w+) damage, it is unhurt\b""", "i")
private val succumbs = JsRegex(
    """^If reduced to 0 Hit Points, [^.]+ succumbs to lycanthropy\. Her statistics are replaced by those of the (\w+) stat block\b.*\brevives\b[^.]*\bwith all her Hit Points\b""",
    "s",
)
private val revivesWithBoon = JsRegex(
    """^If damage reduces [^.]+ to 0 Hit Points, it receives a random boon\..*\brevives at the start of its next turn with half its Hit Points\b""",
    "s",
)

private fun traitPassives(name: String, text: String): List<Value>? {
    // "regains 10 Hit Points at the start of each of its turns if it is Bloodied and has at least 1 Hit Point"
    bloodiedSurvivor.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { hp ->
        return listOf(whileBloodied(mapping("kind" to "regeneration".text, "hp" to hp.toDouble().number, "stoppedBy" to sequence())))
    }
    // "At the start of each of its turns, if … has at least 1 Hit Point, it regains 10 Hit Points and can end one
    // condition on itself."
    metabolism.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { hp ->
        return listOf(mapping("kind" to "regeneration".text, "hp" to hp.toDouble().number, "stoppedBy" to sequence(), "cures" to true.flag))
    }
    val bloodied = whileBloodiedHas.find(text)?.groupValues?.get(1).orEmpty()
    if (advantageOnSaves.test(bloodied)) {
        return listOf(
            mapping(
                "kind" to "saveAdvantage".text,
                "abilities" to Value.Sequence(listOf("str", "dex", "con", "int", "wis", "cha").map { it.text }),
                "conditions" to sequence(),
                "bloodied" to true.flag,
            ),
        )
    }
    conditionImmunities.find(bloodied)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { immune ->
        return listBreak.split(immune).mapNotNull { word ->
            conditionOf(word)?.let { whileBloodied(mapping("kind" to "conditionImmunity".text, "condition" to it.text)) }
        }
    }
    resistances.find(bloodied)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { resists ->
        return damageTypesNamedIn(resists).map { damage ->
            whileBloodied(mapping("kind" to "modifier".text, "modifier" to mapping("kind" to "resistance".text, "damage" to damage.text)))
        }
    }
    // The save against dropping to 0 Hit Points under another name, with the damage that gets through.
    val fortitudeType = damageTypeOf(fortitude.find(text)?.groups?.get(1))
    if (fortitudeType != null && name != "Undead Fortitude") {
        return listOf(mapping("kind" to "undeadFortitude".text, "except" to sequence(fortitudeType.text)))
    }
    // "Magic can't put it to sleep", alone or after Advantage on saves against the Charmed condition.
    if (sleepless.test(text)) {
        val charm = if (charmSaves.test(text)) {
            listOf(mapping("kind" to "saveAdvantage".text, "abilities" to sequence(), "conditions" to sequence("charmed".text)))
        } else {
            emptyList()
        }
        return charm + mapping("kind" to "spellImmunity".text, "spells" to sequence("srd52:spell/sleep".text))
    }
    // Falling Prone may leave it Incapacitated until it saves.
    val deficient = proneDeficiency.find(text)
    val deficientAbility = deficient?.groups?.get(2)?.let { abilityByName[it] }
    if (deficient != null && deficientAbility != null) {
        return listOf(
            mapping("kind" to "proneDeficiency".text, "ability" to deficientAbility.text, "dc" to deficient.groupValues[1].toDouble().number),
        )
    }
    if (dispelled.test(text)) return listOf(mapping("kind" to "dispelShutdown".text, "condition" to "unconscious".text))
    // Advantage on initiative at the start of combat: a monster stands still until the fight starts.
    if (firstInInitiative.test(text)) return listOf(mapping("kind" to "initiativeAdvantage".text))
    // Temporary Hit Points on an even roll when it casts a spell.
    val surge = castSurge.find(text)
    val surgeType = damageTypeOf(SPELL_DAMAGE[surge?.groups?.get(1).orEmpty()])
    if (surge != null && !surge.groups[2].isNullOrEmpty() && surgeType != null) {
        return listOf(
            mapping(
                "kind" to "castRider".text,
                "damage" to surgeType.text,
                "effects" to sequence(mapping("kind" to "tempHp".text, "amount" to mapping("dice" to surge.groupValues[2].text))),
            ),
        )
    }
    if (name == "Evocation Sculptor") {
        val others = otherCreatures.find(text)?.groups?.get(1)
        return listOf(mapping("kind" to "sculptor".text, "creatures" to (countOf(others) ?: 1.0).number))
    }
    // Damage of a type slows it, sometimes with Disadvantage on saves.
    val slowed = slowedByDamage.find(text)
    val slowedType = damageTypeOf(slowed?.groups?.get(1))
    if (slowed != null && slowedType != null) {
        val modifiers = listOf<Value>(
            mapping(
                "kind" to "bonus".text,
                "to" to "speed".text,
                "amount" to flat(slowed.groupValues[2].toDouble()),
                "subtract" to true.flag,
            ),
        ) + listOfNotNull(slowed.groups[3]?.takeIf { it.isNotEmpty() }?.let { mapping("kind" to "disadvantage".text, "on" to "saves".text) })
        return listOf(mapping("kind" to "onDamage".text, "damage" to sequence(slowedType.text), "modifiers" to Value.Sequence(modifiers)))
    }
    if (wardedUnlessIncapacitated.test(text)) return listOf(mapping("kind" to "ward".text, "suppressed" to "incapacitated".text))
    if (berserk.test(text)) return listOf(mapping("kind" to "berserk".text))
    if (charmWeakness.test(text)) return listOf(mapping("kind" to "saveDisadvantage".text, "conditions" to sequence("charmed".text)))
    // "The ground in a 10-foot Emanation originating from it is Difficult Terrain."
    difficultGround.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { ground ->
        return listOf(auraOf(name, ground.toDouble(), mapping("difficult" to true.flag)))
    }
    // Damage at the start of each of its turns to any creature it grapples or that grapples it.
    val barbed = barbs.find(text)
    val barbType = damageTypeOf(barbed?.groups?.get(2))
    if (barbed != null && !barbed.groups[1].isNullOrEmpty() && barbType != null) {
        return listOf(
            auraOf(
                name,
                5.0,
                mapping(
                    "when" to "ownerTurnStart".text,
                    "grappling" to true.flag,
                    "resolution" to automaticOf(emptyList(), listOf(mapping("amount" to amountIn(barbed.groupValues[1]), "type" to barbType.text))),
                ),
            ),
        )
    }
    // A babble that confuses those that start their turns near it.
    val babbling = babble.find(text)
    val babbleAbility = babbling?.groups?.get(1)?.let { abilityByName[it] }
    if (babbling != null && babbleAbility != null) {
        return listOf(
            auraOf(
                name,
                babbling.groupValues[3].toDouble(),
                mapping(
                    "when" to "turnStart".text,
                    "awake" to true.flag,
                    // A failure confuses its next turn, as the roll this one makes is already behind it.
                    "resolution" to saveOf(babbleAbility, babbling.groupValues[2], riderEffects(text)),
                ),
            ),
        )
    }
    // A sight that frightens those of some types that start their turns near it, until their next turn.
    val appearance = frighteningAppearance.find(text)
    val appearanceAbility = appearance?.groups?.get(1)?.let { abilityByName[it] }
    val appearanceCondition = conditionOf(appearance?.groups?.get(5))
    if (appearance != null && appearanceAbility != null && appearanceCondition != null) {
        return listOf(
            auraOf(
                name,
                appearance.groupValues[4].toDouble(),
                mapping(
                    "when" to "turnStart".text,
                    "creatureTypes" to Value.Sequence(appearance.groupValues[3].lowercase().split(" or ").map { it.text }),
                    "resolution" to saveOf(
                        appearanceAbility,
                        appearance.groupValues[2],
                        listOf(applyCondition(appearanceCondition, mapping("until" to "itsNextTurnStart".text))),
                        listOf(
                            mapping(
                                "kind" to "modifier".text,
                                "modifier" to mapping("kind" to "areaImmunity".text),
                                "duration" to mapping("minutes" to 1440.number),
                            ),
                        ),
                    ),
                ),
            ),
        )
    }
    // A curse on everyone near when it dies.
    val curse = deathCurse.find(text)
    val curseAbility = curse?.groups?.get(1)?.let { abilityByName[it] }
    if (curse != null && curseAbility != null) {
        val onFail = curse.groupValues[4].split(" and ").mapNotNull { word ->
            conditionOf(word)?.let { applyCondition(it, mapping("text" to "until the curse ends".text)) }
        }
        return listOf(
            mapping(
                "kind" to "deathBurst".text,
                "name" to name.text,
                "radius" to curse.groupValues[3].toDouble().number,
                "resolution" to saveOf(curseAbility, curse.groupValues[2], onFail),
            ),
        )
    }
    // Going away instead of dying, cursing those near with Disadvantage on checks and saves.
    cursedEscape.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { escape ->
        val effects = listOf("checks", "saves").map { on ->
            mapping(
                "kind" to "modifier".text,
                "modifier" to mapping("kind" to "disadvantage".text, "on" to on.text),
                "duration" to mapping("text" to "until the curse ends".text),
            )
        }
        return listOf(mapping("kind" to "deathBurst".text, "name" to name.text, "radius" to escape.toDouble().number, "resolution" to automaticOf(effects)))
    }
    // Heads that die to enough damage in a turn and grow back unless a damage type stops them.
    val heads = manyHeads.find(text)
    if (heads != null) {
        val stop = damageTypeOf(heads.groups[4])
        return listOf(
            mapping(
                "kind" to "heads".text,
                "heads" to (countOf(heads.groups[1]) ?: 1.0).number,
                "damage" to heads.groupValues[2].toDouble().number,
                "regrow" to (countOf(heads.groups[3]) ?: 1.0).number,
                "heal" to heads.groupValues[5].toDouble().number,
                "stoppedBy" to Value.Sequence(listOfNotNull(stop?.text)),
            ),
        )
    }
    // Unaffected by a Magic Missile or a spell's ranged attack, whatever the roll.
    if (missileProof.test(text)) {
        return listOf(mapping("kind" to "spellImmunity".text, "spells" to sequence("srd52:spell/magic-missile".text), "rangedAttacks" to true.flag))
    }
    val unhurtType = damageTypeOf(unhurtBy.find(text)?.groups?.get(1))
    if (unhurtType != null) {
        return listOf(mapping("kind" to "modifier".text, "modifier" to mapping("kind" to "immunity".text, "damage" to unhurtType.text)))
    }
    // Coming back at once, as another stat block or as itself.
    succumbs.find(text)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }?.let { becomes ->
        return listOf(mapping("kind" to "reborn".text, "monster" to "monster-manual:monster/${becomes.lowercase()}".text, "hp" to "full".text))
    }
    if (revivesWithBoon.test(text)) return listOf(mapping("kind" to "reborn".text, "hp" to "half".text))
    return null
}
