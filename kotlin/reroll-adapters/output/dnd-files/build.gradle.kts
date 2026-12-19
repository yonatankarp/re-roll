plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The D&D rule system, read through the seams the YAML adapter asks of a rule system, and stored through
            // the one every save format asks of it, in no encoding.
            api(project(":reroll-plugins:dnd"))
            api(project(":reroll-adapters:output:content-yaml"))
            api(project(":reroll-adapters:output:save"))
        }
        commonTest.dependencies {
            // The golden save is the JSON a D&D save is written as, so the tests write and read it through the JSON
            // format; the module itself never names it.
            implementation(project(":reroll-adapters:output:save-json"))
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

// The D&D rules' own test fixtures for their SRD content, pregens and replayed fights, so a save is made of the very runs
// the rules are tested on, and what is read of the shipped files is compared with the content the rules are tested on.
sharesDndFixtures(
    "system/CreationFixture.kt", "system/FightFixture.kt", "system/ReplayFixture.kt", "system/RunFixture.kt",
    "system/ShippedFightReplays.kt", "system/FighterFightReplays.kt", "system/RogueFightReplays.kt", "system/SrdItems.kt",
    "system/SrdPregens.kt",
)

// The shipped plugins, whose content the tests read as it ships.
testsReadRepository("plugins/rules", "plugins/adventures")
