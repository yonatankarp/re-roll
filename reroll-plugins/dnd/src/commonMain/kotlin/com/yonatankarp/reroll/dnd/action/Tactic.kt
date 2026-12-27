package com.yonatankarp.reroll.dnd.action

/**
 * One of the actions anyone can take in a fight besides attacking, each leaving its mark on the creature: Dash for as
 * much movement again, Disengage so that leaving a foe's reach provokes no Opportunity Attack, and Dodge so that
 * attacks against it have Disadvantage, each until its next turn; and Hide, whose mark a successful Stealth check
 * leaves until it gives itself away by attacking.
 */
enum class Tactic { Dash, Disengage, Dodge, Hide }
