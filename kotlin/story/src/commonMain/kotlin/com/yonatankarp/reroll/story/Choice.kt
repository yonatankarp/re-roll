package com.yonatankarp.reroll.story

/** Something the player may do in a scene, on offer while its [condition] holds. */
class Choice(val id: ChoiceId?, val condition: Condition?, val effects: Effects)
