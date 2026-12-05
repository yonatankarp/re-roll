package com.yonatankarp.reroll.story

class Clock(val id: ClockId, val max: Int, thresholds: List<ClockThreshold>) {
    val thresholds: List<ClockThreshold> = thresholds.toList()

    init {
        require(max >= 1) { "Clock $id needs a max of 1 or more, not $max" }
        for (threshold in this.thresholds) {
            require(threshold.value <= max) { "Clock $id: ${threshold.value} is above its max" }
        }
    }
}
