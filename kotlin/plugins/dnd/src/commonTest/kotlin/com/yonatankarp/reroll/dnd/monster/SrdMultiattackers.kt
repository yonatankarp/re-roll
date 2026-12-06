package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.damage.DamageType

// Every shipped srd52 stat block (CC-BY) whose actions are all plain attacks and whose Multiattack is above 1, written
// by scratchpad gen-dnd-d8.mjs: numbers, attacks and the printed text, which the Multiattack sentence is read from.
object SrdMultiattackers {
    val apparatusOfTheCrab = Monster(
        monsterId("srd52:monster/apparatus-of-the-crab"), 20, 200, abilityScores(10, 10, 10, 10, 10, 10), 0,
        2,
        listOf(
            Monster.Action("Claw", Attack(8, listOf(printed("2d6", null, DamageType.Bludgeoning)))),
        ),
        null,
    )
    val avatarOfDeath = Monster(
        monsterId("srd52:monster/avatar-of-death"), 20, 50, abilityScores(16, 16, 16, 16, 16, 16), 3,
        2,
        listOf(
            Monster.Action("Reaping Scythe", Attack(30, listOf(printed("1d8", 3, DamageType.Slashing), printed("1d8", null, DamageType.Necrotic)))),
        ),
        null,
    )
    val animatedArmor = Monster(
        monsterId("srd52:monster/animated-armor"), 18, 33, abilityScores(14, 11, 13, 1, 3, 1), 2,
        2,
        listOf(
            Monster.Action("Slam", Attack(4, listOf(printed("1d6", 2, DamageType.Bludgeoning)))),
        ),
        "Medium Construct, Unaligned\nAC 18 Initiative +2\nHP 33 (6d8 + 6) Speed 25 ft.\nStr 14 +2 +2 " +
            "Int 1 −5 −5\nDex 11 +0 +0 Wis 3 −4 −4\nCon 13 +1 +1 Cha 1 −5 −5\nImmunities Poison, Psychic; " +
            "Charmed, Deafened, Exhaustion, Frightened, Paralyzed, Petrified, Poisoned Senses Blindsigh" +
            "t 60 ft.; Passive Perception 6 Languages None CR 1 (XP 200; PB +2)\nActions Multiattack. Th" +
            "e armor makes two Slam attacks. Slam. Melee Attack Roll: +4, reach 5 ft. Hit: 5 (1d6 + 2) " +
            "Bludgeoning damage.",
    )
    val fireElemental = Monster(
        monsterId("srd52:monster/fire-elemental"), 13, 93, abilityScores(10, 17, 16, 6, 10, 7), 3,
        2,
        listOf(
            Monster.Action("Burn", Attack(6, listOf(printed("2d6", 3, DamageType.Fire)))),
        ),
        "Large Elemental, Neutral\nAC 13 Initiative +3\nHP 93 (11d10 + 33) Speed 50 ft.\nStr 10 +0 +0 " +
            "Int 6 −2 −2\nDex 17 +3 +3 Wis 10 +0 +0\nCon 16 +3 +3 Cha 7 −2 −2\nResistances Bludgeoning, Pi" +
            "ercing, Slashing Immunities Fire, Poison; Exhaustion, Grappled, Paralyzed, Petrified, Pois" +
            "oned, Prone, Restrained, Unconscious Senses Darkvision 60 ft.; Passive Perception 10 Langu" +
            "ages Primordial (Ignan) CR 5 (XP 1,800; PB +3)\nTraits Fire Aura. At the end of each of the" +
            " elemental’s turns, each creature in a 10-foot Emanation originating from the elemental ta" +
            "kes 5 (1d10) Fire damage. Creatures and flammable objects in the Emanation start burning. " +
            "Fire Form. The elemental can move through a space as narrow as 1 inch without expending ex" +
            "tra movement to do so, and it can enter a creature’s space and stop there. The first time " +
            "it enters a creature’s space on a turn, that creature takes 5 (1d10) Fire damage. Illumina" +
            "tion. The elemental sheds Bright Light in a 30foot radius and Dim Light for an additional " +
            "30 feet.\nWater Susceptibility. The elemental takes 3 (1d6) Cold damage for every 5 feet th" +
            "e elemental moves in water or for every gallon of water splashed on it.\nActions Multiattac" +
            "k. The elemental makes two Burn attacks. Burn. Melee Attack Roll: +6, reach 5 ft. Hit: 10 " +
            "(2d6 + 3) Fire damage. If the target is a creature or a flammable object, it starts burnin" +
            "g.",
    )
    val fireGiant = Monster(
        monsterId("srd52:monster/fire-giant"), 18, 162, abilityScores(25, 9, 23, 10, 14, 13), 4,
        2,
        listOf(
            Monster.Action("Flame Sword", Attack(11, listOf(printed("4d6", 7, DamageType.Slashing), printed("3d6", null, DamageType.Fire)))),
            Monster.Action("Hammer Throw", Attack(11, listOf(printed("3d10", 7, DamageType.Bludgeoning), printed("1d8", null, DamageType.Fire)))),
        ),
        "Huge Giant, Lawful Evil\nAC 18 Initiative +3\nHP 162 (13d12 + 78) Speed 30 ft.\nStr 25 +7 +7 " +
            "Int 10 +0 +0\nDex 9 −1 +3 Wis 14 +2 +2\nCon 23 +6 +10 Cha 13 +1 +5\nSkills Athletics +11, Per" +
            "ception +6 Immunities Fire Senses Passive Perception 16 Languages Giant CR 9 (XP 5,000; PB" +
            " +4)\nActions Multiattack. The giant makes two attacks, using Flame Sword or Hammer Throw i" +
            "n any combination. Flame Sword. Melee Attack Roll: +11, reach 10 ft. Hit: 21 (4d6 + 7) Sla" +
            "shing damage plus 10 (3d6) Fire damage. Hammer Throw. Ranged Attack Roll: +11, range 60/24" +
            "0 ft. Hit: 23 (3d10 + 7) Bludgeoning damage plus 4 (1d8) Fire damage, and the target is pu" +
            "shed up to 15 feet straight away from the giant and has Disadvantage on the next attack ro" +
            "ll it makes before the end of its next turn.",
    )
    val fleshGolem = Monster(
        monsterId("srd52:monster/flesh-golem"), 9, 127, abilityScores(19, 9, 18, 6, 10, 5), 3,
        2,
        listOf(
            Monster.Action("Slam", Attack(7, listOf(printed("2d8", 4, DamageType.Bludgeoning), printed("1d8", null, DamageType.Lightning)))),
        ),
        "Medium Construct, Neutral\nAC 9 Initiative -1\nHP 127 (15d8 + 60) Speed 30 ft.\nStr 19 +4 +4 " +
            "Int 6 −2 −2\nDex 9 −1 −1 Wis 10 +0 +0\nCon 18 +4 +4 Cha 5 −3 −3\nImmunities Lightning, Poison" +
            "; Charmed, Exhaustion, Frightened, Paralyzed, Petrified, Poisoned Senses Darkvision 60 ft." +
            "; Passive Perception 10 Languages Understands Common plus one other language but can’t spe" +
            "ak CR 5 (XP 1,800; PB +3)\nTraits Aversion to Fire. If the golem takes Fire damage, it has " +
            "Disadvantage on attack rolls and ability checks until the end of its next turn. Berserk. W" +
            "henever the golem starts its turn Bloodied, roll 1d6. On a 6, the golem goes berserk. On e" +
            "ach of its turns while berserk, the golem attacks the nearest creature it can see. If no c" +
            "reature is near enough to move to and attack, the golem attacks an object. Once the golem " +
            "goes berserk, it remains so until it is destroyed or it is no longer Bloodied. The golem’s" +
            " creator, if within 60 feet of the berserk golem, can try to calm it by taking an action t" +
            "o make a DC 15 Charisma (Persuasion) check; the golem must be able to hear its creator. If" +
            " this check succeeds, the golem ceases being berserk until the start of its next turn, at " +
            "which point it resumes rolling for the Berserk trait again if it is still Bloodied. Immuta" +
            "ble Form. The golem can’t shape-shift. Lightning Absorption. Whenever the golem is subject" +
            "ed to Lightning damage, it regains a number of Hit Points equal to the Lightning damage de" +
            "alt. Magic Resistance. The golem has Advantage on saving throws against spells and other m" +
            "agical effects.\nActions Multiattack. The golem makes two Slam attacks. Slam. Melee Attack " +
            "Roll: +7, reach 5 ft. Hit: 13 (2d8 + 4) Bludgeoning damage plus 4 (1d8) Lightning damage.",
    )
    val violetFungus = Monster(
        monsterId("srd52:monster/violet-fungus"), 5, 18, abilityScores(3, 1, 10, 1, 3, 1), 2,
        2,
        listOf(
            Monster.Action("Rotting Touch", Attack(2, listOf(printed("1d8", null, DamageType.Necrotic)))),
        ),
        "Medium Plant, Unaligned\nAC 5 Initiative -5\nHP 18 (4d8) Speed 5 ft.\nStr 3 −4 −4 Int 1 −5 −5" +
            "\nDex 1 −5 −5 Wis 3 −4 −4\nCon 10 +0 +0 Cha 1 −5 −5\nImmunities Blinded, Charmed, Deafened, F" +
            "rightened Senses Blindsight 30 ft.; Passive Perception 6 Languages None CR 1/4 (XP 50; PB " +
            "+2)\nActions Multiattack. The fungus makes two Rotting Touch attacks. Rotting Touch. Melee " +
            "Attack Roll: +2, reach 10 ft. Hit: 4 (1d8) Necrotic damage.",
    )
    val gargoyle = Monster(
        monsterId("srd52:monster/gargoyle"), 15, 67, abilityScores(15, 11, 16, 6, 11, 7), 2,
        2,
        listOf(
            Monster.Action("Claw", Attack(4, listOf(printed("2d4", 2, DamageType.Slashing)))),
        ),
        "Medium Elemental, Chaotic Evil\nAC 15 Initiative +2\nHP 67 (9d8 + 27) Speed 30 ft., Fly 60 f" +
            "t.\nStr 15 +2 +2 Int 6 −2 −2\nDex 11 +0 +0 Wis 11 +0 +0\nCon 16 +3 +3 Cha 7 −2 −2\nSkills Stea" +
            "lth +4 Immunities Poison; Exhaustion, Petrified, Poisoned Senses Darkvision 60 ft.; Passiv" +
            "e Perception 10 Languages Primordial (Terran) CR 2 (XP 450; PB +2)\nTraits Flyby. The gargo" +
            "yle doesn’t provoke an Opportunity Attack when it flies out of an enemy’s reach.\nActions M" +
            "ultiattack. The gargoyle makes two Claw attacks. Claw. Melee Attack Roll: +4, reach 5 ft. " +
            "Hit: 7 (2d4 + 2) Slashing damage.",
    )
    val guardCaptain = Monster(
        monsterId("srd52:monster/guard-captain"), 18, 75, abilityScores(18, 14, 16, 12, 14, 13), 2,
        2,
        listOf(
            Monster.Action("Javelin", Attack(6, listOf(printed("3d6", 4, DamageType.Piercing)))),
            Monster.Action("Javelin (ranged)", Attack(6, listOf(printed("3d6", 4, DamageType.Piercing)))),
            Monster.Action("Longsword", Attack(6, listOf(printed("2d10", 4, DamageType.Slashing)))),
        ),
        "Medium or Small Humanoid, Neutral\nAC 18 Initiative +4\nHP 75 (10d8 + 30) Speed 30 ft.\nStr 1" +
            "8 +4 +4 Int 12 +1 +1\nDex 14 +2 +2 Wis 14 +2 +2\nCon 16 +3 +3 Cha 13 +1 +1\nSkills Athletics " +
            "+6, Perception +4 Gear Breastplate, Javelins (6), Longsword, Shield Senses Passive Percept" +
            "ion 14 Languages Common CR 4 (XP 1,100; PB +2)\nActions Multiattack. The guard makes two at" +
            "tacks, using Javelin or Longsword in any combination. Javelin. Melee or Ranged Attack Roll" +
            ": +6, reach 5 ft. or range 30/120 ft. Hit: 14 (3d6 + 4) Piercing damage. Longsword. Melee " +
            "Attack Roll: +6, reach 5 ft. Hit: 15 (2d10 + 4) Slashing damage.",
    )
    val hippogriff = Monster(
        monsterId("srd52:monster/hippogriff"), 11, 26, abilityScores(17, 13, 13, 2, 12, 8), 2,
        2,
        listOf(
            Monster.Action("Rend", Attack(5, listOf(printed("1d8", 3, DamageType.Slashing)))),
        ),
        "Large Monstrosity, Unaligned\nAC 11 Initiative +1\nHP 26 (4d10 + 4) Speed 40 ft., Fly 60 ft." +
            "\nStr 17 +3 +3 Int 2 −4 −4\nDex 13 +1 +1 Wis 12 +1 +1\nCon 13 +1 +1 Cha 8 −1 −1\nSkills Percep" +
            "tion +5 Senses Passive Perception 15 Languages None CR 1 (XP 200; PB +2)\nTraits Flyby. The" +
            " hippogriff doesn’t provoke an Opportunity Attack when it flies out of an enemy’s reach.\nA" +
            "ctions Multiattack. The hippogriff makes two Rend attacks. Rend. Melee Attack Roll: +5, re" +
            "ach 5 ft. Hit: 7 (1d8 + 3) Slashing damage.",
    )
    val hobgoblinCaptain = Monster(
        monsterId("srd52:monster/hobgoblin-captain"), 17, 58, abilityScores(15, 14, 14, 12, 10, 13), 2,
        2,
        listOf(
            Monster.Action("Greatsword", Attack(4, listOf(printed("2d6", 2, DamageType.Slashing), printed("1d6", null, DamageType.Poison)))),
            Monster.Action("Longbow", Attack(4, listOf(printed("1d8", 2, DamageType.Piercing), printed("2d4", null, DamageType.Poison)))),
        ),
        "Medium Fey (Goblinoid), Lawful Evil\nAC 17 Initiative +4\nHP 58 (9d8 + 18) Speed 30 ft.\nStr " +
            "15 +2 +2 Int 12 +1 +1\nDex 14 +2 +2 Wis 10 +0 +0\nCon 14 +2 +2 Cha 13 +1 +1\nGear Greatsword," +
            " Half Plate Armor, Longbow Senses Darkvision 60 ft.; Passive Perception 10 Languages Commo" +
            "n, Goblin CR 3 (XP 700; PB +2)\nTraits Aura of Authority. While in a 10-foot Emanation orig" +
            "inating from the hobgoblin, the hobgoblin and its allies have Advantage on attack rolls an" +
            "d saving throws, provided the hobgoblin doesn’t have the Incapacitated condition.\nActions " +
            "Multiattack. The hobgoblin makes two attacks, using Greatsword or Longbow in any combinati" +
            "on. Greatsword. Melee Attack Roll: +4, reach 5 ft. Hit: 9 (2d6 + 2) Slashing damage plus 3" +
            " (1d6) Poison damage. Longbow. Ranged Attack Roll: +4, range 150/600 ft. Hit: 6 (1d8 + 2) " +
            "Piercing damage plus 5 (2d4) Poison damage.",
    )
    val hydra = Monster(
        monsterId("srd52:monster/hydra"), 15, 184, abilityScores(20, 12, 20, 2, 10, 7), 3,
        5,
        listOf(
            Monster.Action("Bite", Attack(8, listOf(printed("1d10", 5, DamageType.Piercing)))),
        ),
        "Huge Monstrosity, Unaligned\nAC 15 Initiative +4\nHP 184 (16d12 + 80) Speed 40 ft., Swim 40 " +
            "ft.\nStr 20 +5 +5 Int 2 −4 −4\nDex 12 +1 +1 Wis 10 +0 +0\nCon 20 +5 +5 Cha 7 −2 −2\nSkills Per" +
            "ception +6 Immunities Blinded, Charmed, Deafened, Frightened, Stunned, Unconscious Senses " +
            "Darkvision 60 ft.; Passive Perception 16 Languages None CR 8 (XP 3,900; PB +3)\nTraits Hold" +
            " Breath. The hydra can hold its breath for 1 hour. Multiple Heads. The hydra has five head" +
            "s. Whenever the hydra takes 25 damage or more on a single turn, one of its heads dies. The" +
            " hydra dies if all its heads are dead. At the end of each of its turns when it has at leas" +
            "t one living head, the hydra grows two heads for each of its heads that died since its las" +
            "t turn, unless it has taken Fire damage since its last turn. The hydra regains 20 Hit Poin" +
            "ts when it grows new heads. Reactive Heads. For each head the hydra has beyond one, it get" +
            "s an extra Reaction that can be used only for Opportunity Attacks.\nActions Multiattack. Th" +
            "e hydra makes as many Bite attacks as it has heads. Bite. Melee Attack Roll: +8, reach 10 " +
            "ft. Hit: 10 (1d10 + 5) Piercing damage.",
    )
    val manticore = Monster(
        monsterId("srd52:monster/manticore"), 14, 68, abilityScores(17, 16, 17, 7, 12, 8), 2,
        3,
        listOf(
            Monster.Action("Rend", Attack(5, listOf(printed("1d8", 3, DamageType.Slashing)))),
            Monster.Action("Tail Spike", Attack(5, listOf(printed("1d8", 3, DamageType.Piercing)))),
        ),
        "Large Monstrosity, Lawful Evil\nAC 14 Initiative +3\nHP 68 (8d10 + 24) Speed 30 ft., Fly 50 " +
            "ft.\nStr 17 +3 +3 Int 7 −2 −2\nDex 16 +3 +3 Wis 12 +1 +1\nCon 17 +3 +3 Cha 8 −1 −1\nSenses Dar" +
            "kvision 60 ft.; Passive Perception 11 Languages Common CR 3 (XP 700; PB +2)\nActions Multia" +
            "ttack. The manticore makes three attacks, using Rend or Tail Spike in any combination. Ren" +
            "d. Melee Attack Roll: +5, reach 5 ft. Hit: 7 (1d8 + 3) Slashing damage. Tail Spike. Ranged" +
            " Attack Roll: +5, range 100/200 ft. Hit: 7 (1d8 + 3) Piercing damage.",
    )
    val owlbear = Monster(
        monsterId("srd52:monster/owlbear"), 13, 59, abilityScores(20, 12, 17, 3, 12, 7), 2,
        2,
        listOf(
            Monster.Action("Rend", Attack(7, listOf(printed("2d8", 5, DamageType.Slashing)))),
        ),
        "Large Monstrosity, Unaligned\nAC 13 Initiative +1\nHP 59 (7d10 + 21) Speed 40 ft., Climb 40 " +
            "ft.\nStr 20 +5 +5 Int 3 −4 −4\nDex 12 +1 +1 Wis 12 +1 +1\nCon 17 +3 +3 Cha 7 −2 −2\nSkills Per" +
            "ception +5 Senses Darkvision 60 ft.; Passive Perception 15 Languages None CR 3 (XP 700; PB" +
            " +2)\nActions Multiattack. The owlbear makes two Rend attacks. Rend. Melee Attack Roll: +7," +
            " reach 5 ft. Hit: 14 (2d8 + 5) Slashing damage.",
    )
    val sahuaginWarrior = Monster(
        monsterId("srd52:monster/sahuagin-warrior"), 12, 22, abilityScores(13, 11, 12, 12, 13, 9), 2,
        2,
        listOf(
            Monster.Action("Claw", Attack(3, listOf(printed("1d6", 1, DamageType.Slashing)))),
        ),
        "Medium Fiend, Lawful Evil\nAC 12 Initiative +0\nHP 22 (4d8 + 4) Speed 30 ft., Swim 40 ft.\nSt" +
            "r 13 +1 +1 Int 12 +1 +1\nDex 11 +0 +0 Wis 13 +1 +1\nCon 12 +1 +1 Cha 9 −1 −1\nSkills Percepti" +
            "on +5 Resistances Acid, Cold Senses Darkvision 120 ft.; Passive Perception 15 Languages Sa" +
            "huagin CR 1/2 (XP 100; PB +2)\nTraits Blood Frenzy. The sahuagin has Advantage on attack ro" +
            "lls against any creature that doesn’t have all its Hit Points. Limited Amphibiousness. The" +
            " sahuagin can breathe air and water, but it must be submerged at least once every 4 hours " +
            "to avoid suffocating outside water. Shark Telepathy. The sahuagin can magically control sh" +
            "arks within 120 feet of itself, using a special telepathy.\nActions Multiattack. The sahuag" +
            "in makes two Claw attacks. Claw. Melee Attack Roll: +3, reach 5 ft. Hit: 4 (1d6 + 1) Slash" +
            "ing damage.\nBonus Actions Aquatic Charge. The sahuagin swims up to its Swim Speed straight" +
            " toward an enemy it can see.",
    )
    val scout = Monster(
        monsterId("srd52:monster/scout"), 13, 16, abilityScores(11, 14, 12, 11, 13, 11), 2,
        2,
        listOf(
            Monster.Action("Shortsword", Attack(4, listOf(printed("1d6", 2, DamageType.Piercing)))),
            Monster.Action("Longbow", Attack(4, listOf(printed("1d8", 2, DamageType.Piercing)))),
        ),
        "Medium or Small Humanoid, Neutral\nAC 13 Initiative +2\nHP 16 (3d8 + 3) Speed 30 ft.\nStr 11 " +
            "+0 +0 Int 11 +0 +0\nDex 14 +2 +2 Wis 13 +1 +1\nCon 12 +1 +1 Cha 11 +0 +0\nSkills Nature +4, P" +
            "erception +5, Stealth +6, Survival +5 Gear Leather Armor, Longbow, Shortsword Senses Passi" +
            "ve Perception 15 Languages Common plus one other language CR 1/2 (XP 100; PB +2)\nActions M" +
            "ultiattack. The scout makes two attacks, using Shortsword and Longbow in any combination. " +
            "Shortsword. Melee Attack Roll: +4, reach 5 ft. Hit: 5 (1d6 + 2) Piercing damage. Longbow. " +
            "Ranged Attack Roll: +4, range 150/600 ft. Hit: 6 (1d8 + 2) Piercing damage.",
    )
    val toughBoss = Monster(
        monsterId("srd52:monster/tough-boss"), 16, 82, abilityScores(17, 14, 16, 11, 10, 11), 2,
        2,
        listOf(
            Monster.Action("Warhammer", Attack(5, listOf(printed("2d8", 3, DamageType.Bludgeoning)))),
            Monster.Action("Heavy Crossbow", Attack(4, listOf(printed("2d10", 2, DamageType.Piercing)))),
        ),
        "Medium or Small Humanoid, Neutral\nAC 16 Initiative +2\nHP 82 (11d8 + 33) Speed 30 ft.\nStr 1" +
            "7 +3 +5 Int 11 +0 +0\nDex 14 +2 +2 Wis 10 +0 +0\nCon 16 +3 +5 Cha 11 +0 +2\nGear Chain Mail, " +
            "Heavy Crossbow, Warhammer Senses Passive Perception 10 Languages Common plus one other lan" +
            "guage CR 4 (XP 1,100; PB +2)\nTraits Pack Tactics. The tough has Advantage on an attack rol" +
            "l against a creature if at least one of the tough’s allies is within 5 feet of the creatur" +
            "e and the ally doesn’t have the Incapacitated condition.\nActions Multiattack. The tough ma" +
            "kes two attacks, using Warhammer or Heavy Crossbow in any combination. Warhammer. Melee At" +
            "tack Roll: +5, reach 5 ft. Hit: 12 (2d8 + 3) Bludgeoning damage. If the target is a Large " +
            "or smaller creature, the tough pushes the target up to 10 feet straight away from itself. " +
            "Heavy Crossbow. Ranged Attack Roll: +4, range 100/400 ft. Hit: 13 (2d10 + 2) Piercing dama" +
            "ge.",
    )
    val troll = Monster(
        monsterId("srd52:monster/troll"), 15, 94, abilityScores(18, 13, 20, 7, 9, 7), 3,
        3,
        listOf(
            Monster.Action("Rend", Attack(7, listOf(printed("2d6", 4, DamageType.Slashing)))),
        ),
        "Large Giant, Chaotic Evil\nAC 15 Initiative +1\nHP 94 (9d10 + 45) Speed 30 ft.\nStr 18 +4 +4 " +
            "Int 7 −2 −2\nDex 13 +1 +1 Wis 9 −1 −1\nCon 20 +5 +5 Cha 7 −2 −2\nSkills Perception +5 Senses " +
            "Darkvision 60 ft.; Passive Perception 15 Languages Giant CR 5 (XP 1,800; PB +3)\nTraits Loa" +
            "thsome Limbs (4/Day). If the troll ends any turn Bloodied and took 15+ Slashing damage dur" +
            "ing that turn, one of the troll’s limbs is severed, falls into the troll’s space, and beco" +
            "mes a Troll Limb. The limb acts immediately after the troll’s turn. The troll has 1 Exhaus" +
            "tion level for each missing limb, and it grows replacement limbs the next time it regains " +
            "Hit Points. Regeneration. The troll regains 15 Hit Points at the start of each of its turn" +
            "s. If the troll takes Acid or Fire damage, this trait doesn’t function on the troll’s next" +
            " turn. The troll dies only if it starts its turn with 0 Hit Points and doesn’t regenerate." +
            "\nActions Multiattack. The troll makes three Rend attacks. Rend. Melee Attack Roll: +7, rea" +
            "ch 10 ft. Hit: 11 (2d6 + 4) Slashing damage.\nBonus Actions Charge. The troll moves up to h" +
            "alf its Speed straight toward an enemy it can see.",
    )
    val vampireFamiliar = Monster(
        monsterId("srd52:monster/vampire-familiar"), 15, 65, abilityScores(17, 16, 15, 10, 10, 14), 2,
        2,
        listOf(
            Monster.Action("Umbral Dagger", Attack(5, listOf(printed("1d4", 3, DamageType.Piercing), printed("3d4", null, DamageType.Necrotic)))),
            Monster.Action("Umbral Dagger (ranged)", Attack(5, listOf(printed("1d4", 3, DamageType.Piercing), printed("3d4", null, DamageType.Necrotic)))),
        ),
        "Medium or Small Humanoid, Neutral Evil\nAC 15 Initiative +5\nHP 65 (10d8 + 20) Speed 30 ft.," +
            " Climb 30 ft.\nStr 17 +3 +3 Int 10 +0 +0\nDex 16 +3 +5 Wis 10 +0 +2\nCon 15 +2 +2 Cha 14 +2 +" +
            "2\nSkills Perception +4, Persuasion +4, Stealth +7 Resistances Necrotic Immunities Charmed " +
            "(except from its vampire master) Gear Daggers (10) Senses Darkvision 60 ft.; Passive Perce" +
            "ption 14 Languages Common plus one other language CR 3 (XP 700; PB +2)\nTraits Vampiric Con" +
            "nection. While the familiar and its vampire master are on the same plane of existence, the" +
            " vampire can communicate with the familiar telepathically, and the vampire can perceive th" +
            "rough the familiar’s senses.\nActions Multiattack. The familiar makes two Umbral Dagger att" +
            "acks. Umbral Dagger. Melee or Ranged Attack Roll: +5, reach 5 ft. or range 20/60 ft. Hit: " +
            "5 (1d4 + 3) Piercing damage plus 7 (3d4) Necrotic damage. If the target is reduced to 0 Hi" +
            "t Points by this attack, the target becomes Stable but has the Poisoned condition for 1 ho" +
            "ur. While it has the Poisoned condition, the target has the Paralyzed condition.\nBonus Act" +
            "ions Deathless Agility. The familiar takes the Dash or Disengage action.",
    )
    val xorn = Monster(
        monsterId("srd52:monster/xorn"), 19, 84, abilityScores(17, 10, 22, 11, 10, 11), 3,
        4,
        listOf(
            Monster.Action("Bite", Attack(6, listOf(printed("4d6", 3, DamageType.Piercing)))),
            Monster.Action("Claw", Attack(6, listOf(printed("1d10", 3, DamageType.Slashing)))),
        ),
        "Medium Elemental, Neutral\nAC 19 Initiative +0\nHP 84 (8d8 + 48) Speed 20 ft., Burrow 20 ft." +
            "\nStr 17 +3 +3 Int 11 +0 +0\nDex 10 +0 +0 Wis 10 +0 +0\nCon 22 +6 +6 Cha 11 +0 +0\nSkills Perc" +
            "eption +6, Stealth +6 Immunities Poison; Paralyzed, Petrified, Poisoned Senses Darkvision " +
            "60 ft., Tremorsense 60 ft.; Passive Perception 16 Languages Primordial (Terran) CR 5 (XP 1" +
            ",800; PB +3)\nTraits Earth Glide. The xorn can burrow through nonmagical, unworked earth an" +
            "d stone. While doing so, the xorn doesn’t disturb the material it moves through. Treasure " +
            "Sense. The xorn can pinpoint the location of precious metals and stones within 60 feet of " +
            "itself.\nActions Multiattack. The xorn makes one Bite attack and three Claw attacks. Bite. " +
            "Melee Attack Roll: +6, reach 5 ft. Hit: 17 (4d6 + 3) Piercing damage. Claw. Melee Attack R" +
            "oll: +6, reach 5 ft. Hit: 8 (1d10 + 3) Slashing damage.\nBonus Actions Charge. The xorn mov" +
            "es up to its Speed or Burrow Speed straight toward an enemy it can sense.",
    )
    val archelon = Monster(
        monsterId("srd52:monster/archelon"), 17, 90, abilityScores(18, 16, 13, 4, 14, 6), 2,
        2,
        listOf(
            Monster.Action("Bite", Attack(6, listOf(printed("3d6", 4, DamageType.Piercing)))),
        ),
        "Huge Beast (Dinosaur), Unaligned\nAC 17 Initiative +3\nHP 90 (12d12 + 12) Speed 20 ft., Swim" +
            " 80 ft.\nStr 18 +4 +4 Int 4 −3 −3\nDex 16 +3 +3 Wis 14 +2 +2\nCon 13 +1 +1 Cha 6 −2 −2\nSkills" +
            " Stealth +5 Senses Passive Perception 12 Languages None CR 4 (XP 1,100; PB +2)\nTraits Amph" +
            "ibious. The archelon can breathe air and water.\nActions Multiattack. The archelon makes tw" +
            "o Bite attacks. Bite. Melee Attack Roll: +6, reach 5 ft. Hit: 14 (3d6 + 4) Piercing damage" +
            ".",
    )
    val blackBear = Monster(
        monsterId("srd52:monster/black-bear"), 11, 19, abilityScores(15, 12, 14, 2, 12, 7), 2,
        2,
        listOf(
            Monster.Action("Rend", Attack(4, listOf(printed("1d6", 2, DamageType.Slashing)))),
        ),
        "Medium Beast, Unaligned\nAC 11 Initiative +1\nHP 19 (3d8 + 6) Speed 30 ft., Climb 30 ft., Sw" +
            "im 30 ft.\nStr 15 +2 +2 Int 2 −4 −4\nDex 12 +1 +1 Wis 12 +1 +1\nCon 14 +2 +2 Cha 7 −2 −2\nSkil" +
            "ls Perception +5 Senses Darkvision 60 ft.; Passive Perception 15 Languages None CR 1/2 (XP" +
            " 100; PB +2)\nActions Multiattack. The bear makes two Rend attacks. Rend. Melee Attack Roll" +
            ": +4, reach 5 ft. Hit: 5 (1d6 + 2) Slashing damage.",
    )
    val giantEagle = Monster(
        monsterId("srd52:monster/giant-eagle"), 13, 26, abilityScores(16, 17, 13, 8, 14, 10), 2,
        2,
        listOf(
            Monster.Action("Rend", Attack(5, listOf(printed("1d4", 3, DamageType.Slashing), printed("1d6", null, DamageType.Radiant)))),
        ),
        "Large Celestial, Neutral Good\nAC 13 Initiative +3\nHP 26 (4d10 + 4) Speed 10 ft., Fly 80 ft" +
            ".\nStr 16 +3 +3 Int 8 −1 −1\nDex 17 +3 +3 Wis 14 +2 +2\nCon 13 +1 +1 Cha 10 +0 +0\nSkills Perc" +
            "eption +6 Resistances Necrotic, Radiant Senses Passive Perception 16 Languages Celestial; " +
            "understands Common and Primordial (Auran) but can’t speak them CR 1 (XP 200; PB +2)\nAction" +
            "s Multiattack. The eagle makes two Rend attacks.\nRend. Melee Attack Roll: +5, reach 5 ft. " +
            "Hit: 5 (1d4 + 3) Slashing damage plus 3 (1d6) Radiant damage.",
    )
    val giantShark = Monster(
        monsterId("srd52:monster/giant-shark"), 13, 92, abilityScores(23, 11, 21, 1, 10, 5), 3,
        2,
        listOf(
            Monster.Action("Bite", Attack(9, listOf(printed("3d10", 6, DamageType.Piercing)))),
        ),
        "Huge Beast, Unaligned\nAC 13 Initiative +3\nHP 92 (8d12 + 40) Speed 5 ft., Swim 60 ft.\nStr 2" +
            "3 +6 +6 Int 1 −5 −5\nDex 11 +0 +0 Wis 10 +0 +0\nCon 21 +5 +5 Cha 5 −3 −3\nSkills Perception +" +
            "3 Senses Blindsight 60 ft.; Passive Perception 13 Languages None CR 5 (XP 1,800; PB +3)\nTr" +
            "aits Water Breathing. The shark can breathe only underwater.\nActions Multiattack. The shar" +
            "k makes two Bite attacks. Bite. Melee Attack Roll: +9 (with Advantage if the target doesn’" +
            "t have all its Hit Points), reach 5 ft. Hit: 22 (3d10 + 6) Piercing damage.",
    )
    val hippopotamus = Monster(
        monsterId("srd52:monster/hippopotamus"), 14, 82, abilityScores(21, 7, 15, 2, 12, 4), 2,
        2,
        listOf(
            Monster.Action("Bite", Attack(7, listOf(printed("2d10", 5, DamageType.Piercing)))),
        ),
        "Large Beast, Unaligned\nAC 14 Initiative -2\nHP 82 (11d10 + 22) Speed 30 ft., Swim 30 ft.\nSt" +
            "r 21 +5 +7 Int 2 −4 −4\nDex 7 −2 −2 Wis 12 +1 +1\nCon 15 +2 +2 Cha 4 −3 −3\nSkills Perception" +
            " +3 Senses Passive Perception 13 Languages None CR 4 (XP 1,100; PB +2)\nTraits Hold Breath." +
            " The hippopotamus can hold its breath for 10 minutes.\nActions Multiattack. The hippopotamu" +
            "s makes two Bite attacks. Bite. Melee Attack Roll: +7, reach 5 ft. Hit: 16 (2d10 + 5) Pier" +
            "cing damage.",
    )
    val polarBear = Monster(
        monsterId("srd52:monster/polar-bear"), 12, 42, abilityScores(20, 14, 16, 2, 13, 7), 2,
        2,
        listOf(
            Monster.Action("Rend", Attack(7, listOf(printed("1d8", 5, DamageType.Slashing)))),
        ),
        "Large Beast, Unaligned\nAC 12 Initiative +2\nHP 42 (5d10 + 15) Speed 40 ft., Swim 40 ft.\nStr" +
            " 20 +5 +5 Int 2 −4 −4\nDex 14 +2 +2 Wis 13 +1 +1\nCon 16 +3 +3 Cha 7 −2 −2\nSkills Perception" +
            " +5, Stealth +4 Resistances Cold Senses Darkvision 60 ft.; Passive Perception 15 Languages" +
            " None CR 2 (XP 450; PB +2)\nActions Multiattack. The bear makes two Rend attacks. Rend. Mel" +
            "ee Attack Roll: +7, reach 5 ft. Hit: 9 (1d8 + 5) Slashing damage.",
    )
    val saberToothedTiger = Monster(
        monsterId("srd52:monster/saber-toothed-tiger"), 13, 52, abilityScores(18, 17, 15, 3, 12, 8), 2,
        2,
        listOf(
            Monster.Action("Rend", Attack(6, listOf(printed("2d6", 4, DamageType.Slashing)))),
        ),
        "Large Beast, Unaligned\nAC 13 Initiative +3\nHP 52 (7d10 + 14) Speed 40 ft.\nStr 18 +4 +6 Int" +
            " 3 −4 −4\nDex 17 +3 +5 Wis 12 +1 +1\nCon 15 +2 +2 Cha 8 −1 −1\nSkills Perception +5, Stealth " +
            "+7 Senses Darkvision 60 ft.; Passive Perception 15 Languages None CR 2 (XP 450; PB +2)\nTra" +
            "its Running Leap. With a 10-foot running start, the tiger can Long Jump up to 25 feet.\nAct" +
            "ions Multiattack. The tiger makes two Rend attacks. Rend. Melee Attack Roll: +6, reach 5 f" +
            "t. Hit: 11 (2d6 + 4) Slashing damage.\nBonus Actions Nimble Escape. The tiger takes the Dis" +
            "engage or Hide action.",
    )
    val triceratops = Monster(
        monsterId("srd52:monster/triceratops"), 14, 114, abilityScores(22, 9, 17, 2, 11, 5), 3,
        2,
        listOf(
            Monster.Action("Gore", Attack(9, listOf(printed("2d12", 6, DamageType.Piercing)))),
        ),
        "Huge Beast (Dinosaur), Unaligned\nAC 14 Initiative -1\nHP 114 (12d12 + 36) Speed 50 ft.\nStr " +
            "22 +6 +6 Int 2 −4 −4\nDex 9 −1 −1 Wis 11 +0 +0\nCon 17 +3 +3 Cha 5 −3 −3\nSenses Passive Perc" +
            "eption 10 Languages None CR 5 (XP 1,800; PB +3)\nActions Multiattack. The triceratops makes" +
            " two Gore attacks. Gore. Melee Attack Roll: +9, reach 5 ft. Hit: 19 (2d12 + 6) Piercing da" +
            "mage. If the target is Huge or smaller and the triceratops moved 20+ feet straight toward " +
            "it immediately before the hit, the target takes an extra 9 (2d8) Piercing damage and has t" +
            "he Prone condition.",
    )

    /** Each of them, by its name after the plugin. */
    val all: Map<String, Monster> = linkedMapOf(
        "apparatus-of-the-crab" to apparatusOfTheCrab,
        "avatar-of-death" to avatarOfDeath,
        "animated-armor" to animatedArmor,
        "fire-elemental" to fireElemental,
        "fire-giant" to fireGiant,
        "flesh-golem" to fleshGolem,
        "violet-fungus" to violetFungus,
        "gargoyle" to gargoyle,
        "guard-captain" to guardCaptain,
        "hippogriff" to hippogriff,
        "hobgoblin-captain" to hobgoblinCaptain,
        "hydra" to hydra,
        "manticore" to manticore,
        "owlbear" to owlbear,
        "sahuagin-warrior" to sahuaginWarrior,
        "scout" to scout,
        "tough-boss" to toughBoss,
        "troll" to troll,
        "vampire-familiar" to vampireFamiliar,
        "xorn" to xorn,
        "archelon" to archelon,
        "black-bear" to blackBear,
        "giant-eagle" to giantEagle,
        "giant-shark" to giantShark,
        "hippopotamus" to hippopotamus,
        "polar-bear" to polarBear,
        "saber-toothed-tiger" to saberToothedTiger,
        "triceratops" to triceratops,
    )
}
