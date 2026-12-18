plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        // The plugin's one dependency: the seam it implements.
        commonMain.dependencies { api(project(":reroll-domain:kernel")) }
    }
}
