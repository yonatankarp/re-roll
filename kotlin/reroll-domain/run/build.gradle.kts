plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        commonMain.dependencies { api(project(":reroll-domain:story")) }
        commonTest.dependencies {
            // The fixture rule system, so a run is tested against a real one. Main code sees the kernel and story only.
            implementation(project(":reroll-fixtures:system-d6"))
            // The d6 adventures several modules' tests share.
            implementation(project(":reroll-fixtures:test-kit"))
        }
    }
}
