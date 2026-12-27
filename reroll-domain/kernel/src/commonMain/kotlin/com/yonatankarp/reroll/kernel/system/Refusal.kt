package com.yonatankarp.reroll.kernel.system

/**
 * The rules or the adventure refusing, on purpose, what they are handed: an answer a decision's resume has no frame
 * for, or an event that, folded where the run stands, cannot have happened, such as one naming a scene or a creature
 * that is not there. Only a run taken up from a damaged save meets one, and the engine catches this type by name to
 * refuse that save or answer; anything else thrown, a plain `require` failing included, is a bug and escapes.
 */
class Refusal(message: String) : IllegalArgumentException(message)
