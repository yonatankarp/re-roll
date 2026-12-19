plugins {
    id("reroll.kotlin-jvm")
}

dependencies {
    // The kernel's text hash, which a draft is known by.
    implementation(project(":reroll-domain:kernel"))
    // The tests write their values as YAML text, read here into the importer's values.
    testImplementation(libs.snakeyaml.engine.kmp)
}

// The pages written for the importer's tests, and what reading them gives.
testsReadRepository("kotlin/testing/importer")
