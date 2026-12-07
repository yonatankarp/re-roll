package com.yonatankarp.reroll.yaml.adventure

/** The sounds a scene's file may name; `none` keeps it quiet. Only the words are read, to check what is written. */
internal enum class Ambience(val word: String) {
    Wind("wind"),
    Cave("cave"),
    Town("town"),
    Rain("rain"),
    Storm("storm"),
    Campfire("campfire"),
    Sea("sea"),
    Swamp("swamp"),
    Temple("temple"),
    Interior("interior"),
    None("none"),
}
