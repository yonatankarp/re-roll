plugins {
    id("reroll.kotlin-multiplatform")
}

kotlin {
    sourceSets {
        // The composition root: the one place that names use cases, adapters and a rule system together. It wires d6,
        // the test rule system, so this program is a harness for the engine and never ships.
        jvmMain.dependencies {
            // The generic line and D&D's, as the game that ships wires them.
            implementation(project(":reroll-app:installed"))
            implementation(project(":reroll-application:usecase"))
            implementation(project(":reroll-adapters:output:content-yaml"))
            implementation(project(":reroll-adapters:output:save"))
            implementation(project(":reroll-adapters:output:save-json"))
            implementation(project(":reroll-adapters:input:bot"))
            implementation(project(":reroll-adapters:input:blackbox"))
            implementation(project(":reroll-fixtures:system-d6-files"))
        }
        jvmTest.dependencies {
            // D&D's own types, which the tests of its runs read.
            implementation(project(":reroll-adapters:output:dnd-files"))
            implementation(project(":reroll-adapters:output:dnd-view"))
            // The black-box cases are JSON, which the YAML reader reads as it is.
            implementation(libs.snakeyaml.engine.kmp)
        }
    }
}

// The repository, whose testing/d6 holds the d6 packs, whose plugins holds the D&D rules and adventures as they ship, whose testing/blackbox holds the recorded
// black-box cases, whose testing/bot holds the dice its bot's runs rolled, whose testing/dnd-views holds the D&D views recorded, and whose
// testing/dnd-legendary holds a test adventure whose fight fields an srd52 monster with Legendary Actions, and whose testing/dnd-flee holds one whose only
// way on is a fight a lone hero is outlasted in.
val repository: File = rootDir
testsReadRepository(
    "testing/d6/rules", "testing/d6/adventures", "plugins/rules", "plugins/adventures", "testing/blackbox",
    "testing/bot", "testing/dnd-views", "testing/dnd-legendary", "testing/dnd-flee",
)

// The random bot over the d6 packs: ./gradlew :reroll-app:headless:bot --args="[runs] [adventure] [--seed-prefix=<prefix>]".
tasks.register<JavaExec>("bot") {
    description = "Plays the d6 adventures with the random bot and reports what it found."
    group = "application"
    val main = kotlin.jvm().compilations.getByName("main")
    classpath = main.output.allOutputs + main.runtimeDependencyFiles
    mainClass = "com.yonatankarp.reroll.headless.BotKt"
    workingDir = repository
}

// The bot over the D&D adventures as they ship: ./gradlew :reroll-app:headless:dndBot --args="[runs] [adventure] [--seed-prefix=<prefix>] [--difficulty=<option>] [--smart] [--rests] [--check] [--bands=<file>]".
tasks.register<JavaExec>("dndBot") {
    description = "Plays the shipped D&D adventures with the bot and reports what it found."
    group = "application"
    val main = kotlin.jvm().compilations.getByName("main")
    classpath = main.output.allOutputs + main.runtimeDependencyFiles
    mainClass = "com.yonatankarp.reroll.headless.DndBotKt"
    workingDir = repository
}

// The D&D adventures played with no window, in words or as JSON lines: ./gradlew -q --console=plain :reroll-app:headless:play --args="goblin-ambush [--seed=<seed>] [--difficulty=<option>] [--saves=<folder>] [--script=<file>|-]".
tasks.register<JavaExec>("play") {
    description = "Plays a shipped D&D adventure with no window, in words or, under --script, as JSON lines."
    group = "application"
    val main = kotlin.jvm().compilations.getByName("main")
    classpath = main.output.allOutputs + main.runtimeDependencyFiles
    mainClass = "com.yonatankarp.reroll.headless.PlayKt"
    workingDir = repository
    standardInput = System.`in`
}

// The D&D plugins checked, those the game ships and the books beside them: ./gradlew :reroll-app:headless:checkPack.
tasks.register<JavaExec>("checkPack") {
    description = "Checks the D&D plugins and the books beside them, exiting 1 on anything broken."
    group = "verification"
    val main = kotlin.jvm().compilations.getByName("main")
    classpath = main.output.allOutputs + main.runtimeDependencyFiles
    mainClass = "com.yonatankarp.reroll.headless.CheckPackKt"
    workingDir = repository
}

// The black-box cases recorded afresh from their starting inputs, each rewritten where it differs:
// ./gradlew :reroll-app:headless:recordBlackBox [--args="--check"].
tasks.register<JavaExec>("recordBlackBox") {
    description = "Records the black-box cases afresh, rewriting those that differ; --check only tells them, exiting 1."
    group = "verification"
    val main = kotlin.jvm().compilations.getByName("main")
    classpath = main.output.allOutputs + main.runtimeDependencyFiles
    mainClass = "com.yonatankarp.reroll.headless.RecordBlackBoxKt"
    workingDir = repository
}

// The soak, outside check: many seeds of every D&D adventure, shipped and in the books beside them, each run ended saved,
// taken up again and played again: ./gradlew :reroll-app:headless:soak.
tasks.register<JavaExec>("soak") {
    description = "Plays many seeds of every D&D adventure, saving, loading and replaying each, exiting 1 on any failure."
    group = "verification"
    val main = kotlin.jvm().compilations.getByName("main")
    classpath = main.output.allOutputs + main.runtimeDependencyFiles
    mainClass = "com.yonatankarp.reroll.headless.SoakKt"
    workingDir = repository
}
