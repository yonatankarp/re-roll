package com.yonatankarp.reroll.installed

/** What is told of a [root] that leads outside the storage, and how to have it read. */
fun outsideNotice(root: String): String = "$root is a link outside this folder and is not read; clone it in instead (cp -c -R)"
