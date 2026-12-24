plugins {
    id("reroll.kotlin-jvm")
}

dependencies {
    // The kernel's text hash, which a draft is known by.
    implementation(project(":reroll-domain:kernel"))
    // The drafts and rules files read back, for approve.
    implementation(libs.snakeyaml.engine.kmp)
    // A model's answers and its server's replies, read as strict JSON.
    implementation(libs.kotlinx.serialization.json)
    // The library coverage the rulings index reads: its entities, their index and each heading's verdict.
    api(project(":reroll-adapters:output:content-yaml"))
}

// The pages written for the importer's tests, and what reading them gives.
testsReadRepository("kotlin/testing/importer")
