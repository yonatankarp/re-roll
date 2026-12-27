plugins {
    id("reroll.kotlin-multiplatform")
}

// What several modules' tests share: the hand-built d6 adventures and the small fakes. Nothing that ships depends on it.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":reroll-fixtures:system-d6"))
            api(project(":reroll-application:port"))
        }
    }
}
