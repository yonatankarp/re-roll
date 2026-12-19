plugins {
    id("reroll.kotlin-jvm")
}

dependencies {
    // The kernel's text hash, which a draft is known by.
    implementation(project(":reroll-domain:kernel"))
    // The drafts and rules files read back, for approve.
    implementation(libs.snakeyaml.engine.kmp)
}

// The pages written for the importer's tests, and what reading them gives.
testsReadRepository("kotlin/testing/importer")
