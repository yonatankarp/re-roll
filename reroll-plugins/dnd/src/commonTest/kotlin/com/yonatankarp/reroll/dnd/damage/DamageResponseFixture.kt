package com.yonatankarp.reroll.dnd.damage

/** A creature's defences for a test: none at all unless the test says otherwise. */
fun damageResponse(
    adjustments: List<Int> = emptyList(),
    resistances: Set<DamageType> = emptySet(),
    vulnerabilities: Set<DamageType> = emptySet(),
    immunities: Set<DamageType> = emptySet(),
    absorbs: Set<DamageType> = emptySet(),
    nonmagicalResistances: Set<DamageType> = emptySet(),
    nonmagicalImmunities: Set<DamageType> = emptySet(),
) = DamageResponse(adjustments, resistances, vulnerabilities, immunities, absorbs, nonmagicalResistances, nonmagicalImmunities)
