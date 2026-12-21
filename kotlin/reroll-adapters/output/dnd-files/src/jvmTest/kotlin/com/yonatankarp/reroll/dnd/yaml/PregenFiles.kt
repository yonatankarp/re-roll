package com.yonatankarp.reroll.dnd.yaml

/**
 * The pregen a:pregen/x of the adventure a: a human soldier who takes a Fighter level gaining [hitPointGain] Hit Points
 * and picks [answers], with [build] written after the rest of its build and [keys] after its equipment.
 */
fun aPregen(answers: String = "", hitPointGain: String = "10", build: String = "", keys: String = "") =
    "{ id: 'a:pregen/x', name: X, build: { baseAbilities: { str: 15, dex: 13, con: 14, int: 8, wis: 12, cha: 10 }, " +
        "speciesId: 'srd52:species/human', backgroundId: 'srd52:background/soldier', backgroundIncrease: { str: 2, con: 1 }, " +
        "levels: [{ classId: 'srd52:class/fighter', hitPointGain: $hitPointGain, answers: [$answers] }]" +
        "${if (build.isEmpty()) "" else ", $build"} }, equipment: ['srd52:item/longsword']${if (keys.isEmpty()) "" else ", $keys"} }"

/** The pregen a:pregen/x, picking [answers] at its level, as D&D reads it. */
fun aPregenPicking(answers: String): PregenEntry = readOf("pregens/p.yaml", "a:pregen/x", aPregen(answers))

/** What the author of the adventure a is told of the pregen [written]. */
fun toldOfAPregen(written: String): List<String> = toldOf("pregens/p.yaml", written)
