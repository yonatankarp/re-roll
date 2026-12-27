plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        commonMain.dependencies { api(project(":reroll-domain:kernel")) }
        commonTest.dependencies {
            // The fixture rule system, so the story is tested against a real one. Main code sees the kernel only.
            implementation(project(":reroll-fixtures:system-d6"))
        }
    }
}
