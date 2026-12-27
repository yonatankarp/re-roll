package com.yonatankarp.reroll.application.port.input.play

/**
 * Marks what plays a [Session]'s run on: answering, taking back, suggesting, playing again and writing it as a save.
 * Only the use cases opt in, so a driver plays a run through them, never by calling the session: the compiler refuses
 * the call anywhere else, and the architecture check refuses opting in anywhere else.
 */
@RequiresOptIn(level = RequiresOptIn.Level.ERROR, message = "A run is played through the use cases, never by calling its session.")
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION)
annotation class PlaysTheRun
