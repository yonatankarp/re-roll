plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    // Only the use cases play a session's run on (its PlaysTheRun members): the drivers call them to.
    compilerOptions { optIn.add("com.yonatankarp.reroll.application.port.input.play.PlaysTheRun") }
    sourceSets {
        // The use cases implement the ports. Only a composition root (reroll-app/) depends on this module in main code.
        commonMain.dependencies { api(project(":reroll-application:port")) }
        commonTest.dependencies {
            // The fixture rule system, so the use cases are tested over a real run. Main code names no rule system.
            implementation(project(":reroll-fixtures:system-d6"))
            // The d6 adventures several modules' tests share.
            implementation(project(":reroll-fixtures:test-kit"))
        }
    }
}
