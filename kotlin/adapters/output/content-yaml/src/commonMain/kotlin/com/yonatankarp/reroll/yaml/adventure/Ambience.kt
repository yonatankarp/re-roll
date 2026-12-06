package com.yonatankarp.reroll.yaml.adventure

/** How a scene may sound, as its file names it; `None` keeps it quiet. Kept for the screen. */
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
