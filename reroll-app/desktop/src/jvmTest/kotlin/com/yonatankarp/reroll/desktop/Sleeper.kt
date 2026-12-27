package com.yonatankarp.reroll.desktop

/** A program that answers nothing for half a minute, as a question that hangs. */
object Sleeper {
    @JvmStatic
    fun main(args: Array<String>) {
        Thread.sleep(30_000)
        print("false")
    }
}

/** A program that warns before its answer, as gsettings does where dconf is missing. */
object Warned {
    @JvmStatic
    fun main(args: Array<String>) {
        System.err.println("(gsettings:1): GLib-GIO-WARNING **: Using the memory GSettings backend.")
        print("false")
    }
}
