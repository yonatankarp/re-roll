plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        commonMain.dependencies { api(project(":reroll-domain:kernel")) }
    }
}
