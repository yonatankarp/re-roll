plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        // The rule systems the game is installed with, wired once for every composition root: the generic line that
        // binds a rule system into a content source whose tables save as JSON, and D&D's line over it. It names no
        // test rule system, so the game that ships can depend on it without the fixtures.
        jvmMain.dependencies {
            api(project(":reroll-application:usecase"))
            api(project(":reroll-adapters:output:content-yaml"))
            api(project(":reroll-adapters:output:save"))
            implementation(project(":reroll-adapters:output:save-json"))
            // D&D, read from its files, saved through its records and shown through its view.
            implementation(project(":reroll-adapters:output:dnd-files"))
            implementation(project(":reroll-adapters:output:dnd-view"))
        }
    }
}

// The repository, whose plugins/rules holds the SRD 5.2 a test reads its content beside.
testsReadRepository("plugins/rules")
