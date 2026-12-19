plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // What a save stores, in no encoding: the values a format writes, a reader of them whose refusals are the
            // application's SaveFlaw, and the seam a rule system implements to have its own things stored. Every save
            // format and every rule system's save code depends on this module; it depends on no serialization library.
            api(project(":reroll-application:port"))
        }
    }
}
