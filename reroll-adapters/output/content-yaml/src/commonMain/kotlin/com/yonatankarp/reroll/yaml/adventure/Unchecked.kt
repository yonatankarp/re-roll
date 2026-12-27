package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.check.Check

/** A check the rule system would not read, standing in for itself so the rest of its choice is checked. */
internal data object Unchecked : Check
