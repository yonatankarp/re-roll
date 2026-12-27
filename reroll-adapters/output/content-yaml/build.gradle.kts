plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        jvmMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
        }
        commonMain.dependencies {
            // What is read is the kernel's plugin manifests and content, and the story's adventures, and what is
            // opened is a run of one, through the application's port ContentSource. Only the ports are read, never
            // the use cases: whoever wires the source sets each adventure out at its table.
            api(project(":reroll-domain:kernel"))
            api(project(":reroll-domain:story"))
            api(project(":reroll-application:port"))
            implementation(libs.snakeyaml.engine.kmp)
        }
        // The fixture rule system, which a run of scanned plugins is chosen for. Main code names no rule system.
        jvmTest.dependencies {
            implementation(project(":reroll-fixtures:system-d6"))
            // The fakes several modules' tests share.
            implementation(project(":reroll-fixtures:test-kit"))
        }
    }
}

// The repository's shipped plugins, which the tests scan as they are.
testsReadRepository("plugins/rules", "plugins/adventures", "kotlin/testing/d6/rules", "kotlin/testing/d6/adventures")
