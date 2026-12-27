package com.yonatankarp.reroll.dnd.yaml

/**
 * The kinds the content knows of in each of its unions, played or not, so a kind the rules do not play is told as a
 * piece not played yet and only a kind nobody knows of is refused.
 */
internal object KnownKinds {
    /** Every kind of passive the content knows of. */
    val passives: Set<String> = setOf(
        "areaRider", "modifier", "stormStrength", "aura", "damageBurst", "fogBound", "deathBurst", "lightSensitive",
        "extraDamage", "packTactics", "moveThrough", "jump", "webWalker", "noOpportunityAttacks", "spellTurning",
        "evasion", "attackAdvantage", "immutableForm", "undeadFortitude", "magicResistance", "conditionImmunity",
        "regeneration", "criticalRange", "saveAdvantage", "restInspiration", "dropToOne", "deterAttackers", "fightOn",
        "whenDowned", "cantripRider", "seesOwnDarkness", "umbral", "seesInDarkness", "pactWeapon", "bonusTactics",
        "concentrationAdvantage", "spellRange", "singOut", "fueledSpell", "empoweredHealing", "stabilizeInspiration",
        "stopRegain", "castOption", "spellTypes", "extraTarget", "silentCasting", "spellBreaker", "counterRegain",
        "castsAs", "magicalAmbush", "potentCantrip", "ritualAdept", "reactiveSpell", "multiattack", "extraAttacks",
        "attackReplacement", "rerollOnes", "hideBehindLarger", "dazzledBy", "underwaterRevive", "featherFall",
        "teleportRider", "tacticRider", "fancyFootwork", "sneakyCasting", "castWith", "warBond", "secondSneak",
        "secondTurn", "hideAdvantage", "quietMiss", "hideInDim", "perceivedDisadvantage", "savageAttacker",
        "saveProficiency", "deathSaveAdvantage", "deathSaveRoll", "deathSaveHeal", "deathSaveRescue",
        "greatWeaponFighting", "restTempHp", "turnTempHp", "restExhaustion", "slowRegeneration", "slotRecovery",
        "slotToPoints", "pointsToSlot", "spellHealing", "maxHealingDice", "recoveryHeal", "restMeal", "restHours",
        "turnInspiration", "doubleMetamagic", "freeMetamagic", "energyMastery", "noSomatic", "noComponents",
        "empoweredSpells", "overcomeResistance", "damageRider", "armoredReduction", "armorDexMax", "firingInMelee",
        "bracing", "ignoreHalfCover", "healingRerolls", "maxHealingAtZero", "shakeOff", "healDieFloor", "chargeSaver",
        "anyScroll", "replicate", "partyInitiative", "replicateExtra", "replicateTransmute", "memorize", "tableTwice",
        "attunementSlots", "shopDiscount", "powerfulBuild", "saveRescue", "concentrationBreaker", "sentinel",
        "grappledAdvantage", "damageReroll", "helpSwap", "helpRange", "critInspiration", "avengeAlly",
        "opportunityDamage", "initiativeInspiration", "vigilant", "initiativeReroll", "sharpEye", "familiarHelp",
        "rideable", "allSkills", "dashBonus", "quickStand", "dodgeHeal", "dualWielder", "poleStrike", "shieldBash",
        "interposeShield", "peerlessAim", "saveReroll", "foretell", "wardPool", "creatureResistance", "mirrorDamage",
        "saveCounter", "preyBonus", "spellBackfire", "armorStrength", "spellDamageResistance", "sneakFloor",
        "holdTheLine", "vigilantDefender", "resistAll", "elvenAccuracy", "unshakableFocus", "slotRecall",
        "spellRerollOnes", "absorb", "onDamage", "ward", "spellImmunity", "reborn", "initiativeAdvantage",
        "noCriticals", "proneDeficiency", "dispelShutdown", "saveDisadvantage", "quickMount", "companionGear",
        "familiarForm", "lastingCompanion", "shareSpells", "subtleIllusions", "impersonation", "distract",
        "noExhaustion", "foeDisadvantage", "missileResistance", "missileMagnet", "soleWeapon", "fury", "berserk",
        "abduct", "shareSpace", "sculptor", "heads", "reactive", "stoneRestoration", "innateCondition", "severedLimbs",
        "thrownDamage", "longShots", "schoolCast", "checkRescue", "scoreFloor", "halfProficiency", "toolProficiency",
        "anyTool", "cancelDisadvantage", "naturalOne", "initiativeDie", "escapeAdvantage", "scalingFloor",
        "allySaveAdvantage", "healBonus", "tempHpBonus", "hitDieRolls", "maxDamageDice", "bloodiedDamage",
        "killAdvantage", "onKill", "helpRider", "sharedRecovery", "spellOverload", "chargeAttack", "formSpells",
        "castRider", "activationRider", "combatInspiration", "restItem", "standAsOne", "bloodiedFeast", "fastHands",
        "weaponRider", "deathStrike", "missRider", "alsoStrikes", "missReroll", "missBoost", "spellDamage", "hew",
        "attackSpeed", "firstTurnSpeed", "crossbowDualWielding", "languages", "summonBoost", "cunningSpeaker",
        "grappleDamage", "sneakOpening", "martialTraining", "weaponTraining", "armorTraining", "skillProficiency",
        "checkAbility", "initiativeRally", "scoreIncrease", "mountedCombatant", "extraMastery", "masterySwap",
        "strikeEffects", "farLobber", "pairedBand", "protectedMount", "steadySpeed", "trapShield",
    )

    /** Every kind of modifier the content knows of. */
    val modifiers: Set<String> = setOf(
        "bonus", "advantage", "disadvantage", "resistance", "vulnerability", "immunity", "retaliate", "strideDamage",
        "spheres", "stolenSpell", "conditionImmunity", "acFormula", "expertise", "checkFloor", "noAdvantageAgainst",
        "majesty", "seeInvisible", "sceneAid", "weather", "holds", "water", "lingeringDamage", "hitDamage", "size",
        "actionLimit", "castSave", "laughter", "prison", "dodgeSave", "hasted", "sealed", "caged", "aloft", "stuck",
        "moveDamage", "weakened", "exposed", "sightLimit", "outlined", "areaImmunity", "damageBonus", "movementMode",
        "grounded", "steadySpeed", "unhindered", "jumpBoost", "speedFloor", "waterWalk", "waterBreathing", "holdBreath",
        "unprovoking", "tremorsense", "noHealing", "deathWard", "bonusDash", "bonusDisengage", "darkvision", "sense",
        "sheds", "shrouded", "images", "sanctuary", "damageReduction", "grantedAction", "coating", "weaponSpell",
        "duel", "castHitDice", "wished", "confused", "channeled", "castRecoil", "prepared", "sheltered", "furious",
        "controlled", "pacified", "comprehension", "compelled", "anchored", "freeSpells", "voiceElsewhere",
        "thrownWeapon", "setScore", "mark", "commanded", "noExhaustion", "discerned", "disguise", "aspect",
        "spellTurning", "halfCover", "evasion", "keepMaxHp", "deathSaveAdvantage", "inspired", "healedMax",
        "turnTempHp", "blink", "bonded", "bane", "wardDice", "exhausted", "magicalAttacks",
    )

    /** Every kind of effect an activation's resolution may have. */
    val effects: Set<String> = setOf(
        "heal", "ordeal", "repose", "shortRest", "regain", "rechargeItem", "retypeHit", "escape", "drainReplicated",
        "rollTable", "channel", "recoil", "mishap", "untilLongRest", "createItems", "uncurse", "tempHp",
        "applyCondition", "removeCondition", "modifier", "forcedMove", "note", "allyHeal", "teleport", "carry", "dash",
        "disengage", "dodge", "hide", "extraAction", "cure", "zone", "polymorph", "dispel", "reduceDamage",
        "acAgainstHit", "commandFamiliar", "counter", "retribution", "reroll", "rollBonus", "replaceRoll", "succeed",
        "strike", "redirect", "drawAttack", "stickWeapon", "negateHit", "stealSpell", "foesTake", "endConcentration",
        "revertShape", "choose", "becomeMonster", "senseDeceptions", "realImage", "commandCompanion", "swapImage",
        "endOwn", "noCritical", "redirectMiss", "lift", "slowFall", "split", "swapPlaces", "swapInitiative",
        "inspiration", "resistTrigger", "summon", "disperse", "extraTurns", "drainMaxHp", "disintegrate", "drop",
        "sendAway", "hitDieHeal", "shapeShift", "randomAction", "weaponAttack", "copySpell", "stabilize", "disarm",
        "transference", "reincarnate", "clone", "moveZone", "forcedAttack", "slay", "concentrationSave", "behead",
        "splash", "exhaustion", "retain", "animate", "reactionAttack", "reactionMove", "raiseCorpse",
    )

    /** Every kind of resolution an activation may have. */
    val resolutions: Set<String> = setOf(
        "automatic", "attack", "save",
    )

    /** Every kind of choice the content knows of. */
    val choices: Set<String> = setOf(
        "subclass", "feat", "skills", "weaponMastery", "weapons", "tools", "spells", "spellAbility", "option",
        "variant",
    )
}
