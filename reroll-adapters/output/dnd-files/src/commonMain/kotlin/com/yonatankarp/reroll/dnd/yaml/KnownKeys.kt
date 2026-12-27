package com.yonatankarp.reroll.dnd.yaml

/**
 * The keys the content knows of in the maps several readers read, each set in one place, so a key the rules do not play
 * is told alike by every reader of its map. A reader that reads one of them itself leaves it out ([without]); a key
 * one reader reads and another does not know of is no key of a set here.
 */
internal object KnownKeys {
    /** The keys of an activation beside its cost, targeting and resolution. */
    val activation = arrayOf(
        "trigger", "carrying", "minSlot", "whileIn", "afterAction", "beforeAction", "afterBonusAction", "afterCast",
        "unmoved", "bloodied", "oncePerTurn", "withShield", "weaponDie", "withExtraAttack", "weaponDamage", "emptyHanded",
        "withAttack", "endsAffliction", "oneTarget", "transfers", "keepsHidden", "selfEffects", "alsoSelf", "alsoAllies",
        "dismisses", "teleportAfter", "userEffects", "while", "whileAspect", "outOfCombat", "label", "projectiles",
        "distinct", "minLevel", "afterTargets", "afterUse", "anchor", "growsBy", "siphon", "remark", "area", "areas", "insteadOf",
        "shapes", "table",
    )

    /** The keys of a Reaction's trigger. */
    val trigger = arrayOf(
        "hitByAttack", "damaged", "seen", "targetedBySpell",
        "melee", "spellTargets", "spellCast", "teleports", "afterHit", "forgo", "alsoCompanion", "forgoAdvantage",
        "gainsAdvantage", "fixedRoll", "sneakAttack", "following", "ownTurn", "charge", "dealing", "withFeature", "near",
        "sameRoll", "marked", "replacesHit", "hitOnly", "critical", "onCritical", "allyAttacked", "allyHit", "holding",
        "attacked", "noAdvantage", "damagedBy", "before", "bloodied", "ranged", "within", "rolled", "struck",
        "missed", "foeHitsOther", "otherDamaged", "entersReach", "endsMove", "turnStart", "frightened", "ownSave",
        "allySave", "conditions", "endured", "dueledDamages", "turnEnds", "foeAttacks", "bySpell", "concentrationSave",
        "studied", "falls", "inspirationSpent", "hitDamages", "initiative", "commanded",
    )

    /** The keys of an amount that say how its dice are rolled. */
    val rolled = arrayOf("dice", "diceCount", "dieSize", "dieAtLeast", "reroll", "rerollOnes", "halfDice", "highest", "explode", "times")

    /** The keys of damage beside its amount and type. */
    val damage = arrayOf("types", "hurtDie", "vs", "except", "only", "rolledTypes", "tempHp", "shapeShifted")

    /** The keys of a targeting of some creatures beside their count, range and side. */
    val creatures = arrayOf(
        "creaturesBy", "creaturesPlus", "creatureTypes", "targetConditions", "diedWithin", "diedWithinRounds", "maxSize",
        "afflicted", "within", "withinEachOther",
    )

    /** The options of a targeting of some creatures, each played by none of its readers when true. */
    val creaturesWhenTrue = arrayOf(
        "dead", "dust", "bloodied", "swimmers", "downed", "reach", "notGrappledByUser",
        "inOwnSpace",
    )

    /** The keys of an `advantage` modifier beside what it is on. */
    val advantage = arrayOf("ability", "conditions", "skills", "with")

    /** The options of an `advantage` modifier. */
    val advantageWhenTrue = arrayOf("once", "magical", "casterOnly", "spellAttacks", "halfMove")

    /** The keys of a `bonus` modifier beside what it is added to, its amount and its options. */
    val bonusModifier = arrayOf("skill", "tool", "ability", "modes", "armor")

    /** The options of a `bonus` modifier. */
    val bonusModifierWhenTrue = arrayOf("once", "subtract", "melee", "ranged", "weapon", "concentration")

    /** The keys of an `actionLimit` modifier beside its options. */
    val actionLimit = arrayOf("speed", "spellFailure", "speedMax")

    /** The options of an `actionLimit` modifier. */
    val actionLimitWhenTrue = arrayOf(
        "oneAction", "noActions", "noReactions", "noOpportunityAttacks", "noDisengage", "noDash", "oneAttack", "noSpells",
        "noAttacks", "dodgeOnly", "cantripsOnly", "oneThing",
    )

    /**
     * The keys of a `modifier` effect beside its modifier and duration: how else it ends, and its options. Of them,
     * `immuneWith: <condition>` keeps it off a creature immune to that condition, and `endsWith: <condition>` makes it
     * last only while the target has that condition from the same application (so it is kept off one immune to it too).
     */
    val modifierEffect = arrayOf(
        "option", "hpAtMost", "hpAbove", "endsOnDamage", "endsOn", "saveOnDamage", "endSave", "immuneWith", "endsWith", "gone",
        "repeatSave", "whileTempHp", "endsInLight", "untilIncapacitated", "casterIncapacitated", "studyEnds", "choose",
        "pick",
    )

    /** The keys of a passive `modifier` beside its modifier and options. */
    val passiveModifier = arrayOf("armor", "while", "whileAspect")

    /** The options of a passive `modifier`. */
    val passiveModifierWhenTrue = arrayOf("bloodied", "concentrating")

    /** The keys of extra damage beside its dice that say how much it deals. */
    val extraDamageRolled = arrayOf("diceCount", "dieSize", "bonus")

    /** The keys of extra damage that say what it is dealt with, its type, and when and against whom it is dealt. */
    val extraDamage = arrayOf(
        "with", "type", "types", "ownTurn", "firstRound", "while", "against", "only", "whileCondition", "whileAspect",
        "targetCondition", "oneDieOf",
    )
}

/** These keys but [read], in their order, for a reader that reads those itself. */
internal fun Array<String>.without(vararg read: String): Array<String> = filterNot { it in read }.toTypedArray()
