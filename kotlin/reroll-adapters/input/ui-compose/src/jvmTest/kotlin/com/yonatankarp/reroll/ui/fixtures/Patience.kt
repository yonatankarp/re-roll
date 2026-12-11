package com.yonatankarp.reroll.ui.fixtures

/**
 * How long a test waits, in milliseconds, for the screen to show what it waits for: far past Compose's own second, so
 * work on another thread finishes in time on a loaded machine, while a wait for what never comes still fails.
 */
const val PATIENCE = 15_000L
