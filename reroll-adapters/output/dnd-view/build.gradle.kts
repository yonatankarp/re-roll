plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            // The D&D rule system, shown through the view the application asks of every rule system.
            api(project(":reroll-plugins:dnd"))
            api(project(":reroll-application:port"))
        }
    }
}

// The D&D rules' own test fixtures for their SRD content, pregens and fights, so what is shown is shown of the very runs
// the rules are tested on.
sharesDndFixtures(
    "system/CreationFixture.kt", "system/FightFixture.kt", "system/RunFixture.kt", "system/SrdItems.kt",
    "system/SrdPregens.kt", "system/LegendaryResistanceFixture.kt", "system/LegendaryActionsFixture.kt", "system/WandFixture.kt",
    "system/FlaskFixture.kt", "system/LaterRangerFixture.kt",
)
