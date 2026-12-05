package com.yonatankarp.reroll.story

/** [from] names [reference], which the adventure never declares. */
data class UnknownReference(val reference: Reference, val from: ReferenceOrigin) : Finding
