package com.yonatankarp.reroll.dnd.yaml

/** The feature a:feature/x of the adventure a, named X, with [keys] written after its name, text and automation. */
fun aFeatureWith(keys: String): FeatureEntry =
    readOf("features/f.yaml", "a:feature/x", "{ id: 'a:feature/x', name: X, text: T, automation: full, $keys }")

/** What the author of the adventure a is told of the feature a:feature/x with [keys] written after the rest. */
fun toldOfAFeatureWith(keys: String): List<String> =
    toldOf("features/f.yaml", "{ id: 'a:feature/x', name: X, text: T, automation: full, $keys }")

/** The passives of a feature whose own are [passives], each written as a map. */
fun aFeatureWithPassives(vararg passives: String): FeatureEntry = aFeatureWith("passives: [${passives.joinToString()}]")
