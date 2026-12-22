# Verification: Kotlin D&D: play notSelf on ally targeting (Bardic Inspiration, Divine Spark can't target their user)

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-22 17:06:49 UTC | full check | build | failed | 1 | 471.8s |
| 2 | 2026-12-22 17:09:02 UTC | full check | after fix 1 | passed | 0 | 28.3s |
| 3 | 2026-12-22 18:44:08 UTC | full check | build | passed | 0 | 30.4s |
| 4 | 2026-12-22 20:02:50 UTC | full check | build | passed | 0 | 33.6s |

## Run 1

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
es UP-TO-DATE
> Task :reroll-adapters:input:ui-compose:compileKotlinJvm FROM-CACHE
> Task :reroll-adapters:input:ui-compose:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmMainClasses
> Task :reroll-application:usecase:allTests
> Task :reroll-application:usecase:check
> Task :reroll-adapters:input:ui-compose:jvmJar
> Task :reroll-adapters:input:ui-compose:compileTestKotlinJvm FROM-CACHE
> Task :reroll-adapters:input:ui-compose:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:ui-compose:jvmTestClasses

> Task :reroll-adapters:output:content-yaml:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:save:compileTestKotlinJvm
> Task :reroll-adapters:output:save:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:save:jvmTestClasses
> Task :reroll-fixtures:system-d6-files:compileKotlinJvm
> Task :reroll-fixtures:system-d6-files:compileJvmMainJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmMainClasses
> Task :reroll-fixtures:system-d6-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:blackbox:compileKotlinJvm
> Task :reroll-adapters:input:blackbox:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmMainClasses
> Task :reroll-adapters:input:bot:compileKotlinJvm
> Task :reroll-adapters:input:blackbox:jvmJar UP-TO-DATE
> Task :reroll-adapters:input:bot:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmMainClasses
> Task :reroll-adapters:input:bot:jvmJar UP-TO-DATE

> Task :reroll-adapters:input:ui-compose:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:content-yaml:allTests
> Task :reroll-adapters:output:content-yaml:check
> Task :reroll-tools:cli:compileKotlin
> Task :reroll-tools:cli:compileJava NO-SOURCE
> Task :reroll-tools:cli:classes UP-TO-DATE
> Task :reroll-tools:cli:jar

> Task :reroll-adapters:output:save:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:save:allTests
> Task :reroll-adapters:output:save:check
> Task :reroll-tools:cli:compileTestKotlin
> Task :reroll-tools:cli:compileTestJava NO-SOURCE
> Task :reroll-tools:cli:testClasses UP-TO-DATE
> Task :reroll-fixtures:system-d6-files:compileTestKotlinJvm
> Task :reroll-fixtures:system-d6-files:compileJvmTestJava NO-SOURCE
> Task :reroll-fixtures:system-d6-files:jvmTestClasses
> Task :reroll-adapters:input:blackbox:compileTestKotlinJvm
> Task :reroll-adapters:input:blackbox:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:blackbox:jvmTestClasses
> Task :reroll-adapters:input:bot:compileTestKotlinJvm
> Task :reroll-adapters:input:bot:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:input:bot:jvmTestClasses

> Task :reroll-tools:cli:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:cli:check

> Task :reroll-fixtures:system-d6-files:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:input:blackbox:jvmTest

> Task :reroll-adapters:input:blackbox:allTests
> Task :reroll-adapters:input:blackbox:check
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:input:bot:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:input:bot:allTests
> Task :reroll-adapters:input:bot:check
> Task :reroll-tools:importer:compileKotlin
> Task :reroll-tools:importer:compileJava NO-SOURCE
> Task :reroll-tools:importer:classes UP-TO-DATE
> Task :reroll-tools:importer:jar
> Task :reroll-fixtures:system-d6-files:allTests
> Task :reroll-fixtures:system-d6-files:check
> Task :reroll-domain:run:compileTestKotlinJvm
> Task :reroll-domain:run:compileJvmTestJava NO-SOURCE
> Task :reroll-domain:run:jvmTestClasses
> Task :reroll-tools:importer:compileTestKotlin
> Task :reroll-tools:importer:compileTestJava NO-SOURCE
> Task :reroll-tools:importer:testClasses UP-TO-DATE

> Task :reroll-domain:run:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-domain:run:allTests
> Task :reroll-domain:run:check

> Task :reroll-tools:importer:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-plugins:dnd:compileKotlinJvm
> Task :reroll-plugins:dnd:compileJvmMainJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmMainClasses
> Task :reroll-plugins:dnd:jvmJar UP-TO-DATE
> Task :reroll-tools:importer:check
> Task :reroll-adapters:output:dnd-view:compileKotlinJvm
> Task :reroll-adapters:output:dnd-view:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmMainClasses
> Task :reroll-adapters:output:dnd-view:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:compileTestKotlinJvm
> Task :reroll-adapters:output:dnd-view:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-view:jvmTestClasses

> Task :reroll-adapters:output:dnd-view:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-adapters:output:dnd-files:compileKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmMainJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmMainClasses
> Task :reroll-adapters:output:dnd-files:jvmJar UP-TO-DATE
> Task :reroll-adapters:output:dnd-view:allTests
> Task :reroll-adapters:output:dnd-view:check
> Task :reroll-app:installed:compileKotlinJvm
> Task :reroll-app:installed:compileJvmMainJava NO-SOURCE
> Task :reroll-app:installed:jvmMainClasses
> Task :reroll-app:installed:jvmJar UP-TO-DATE
> Task :reroll-app:desktop:compileKotlinJvm FROM-CACHE
> Task :reroll-app:desktop:compileJvmMainJava NO-SOURCE
> Task :reroll-app:desktop:jvmMainClasses
> Task :reroll-app:desktop:jvmJar
> Task :reroll-app:desktop:compileTestKotlinJvm FROM-CACHE
> Task :reroll-app:desktop:compileJvmTestJava NO-SOURCE
> Task :reroll-app:desktop:jvmTestClasses
> Task :reroll-tools:fidelity:compileKotlin
> Task :reroll-tools:fidelity:compileJava NO-SOURCE
> Task :reroll-tools:fidelity:classes UP-TO-DATE
> Task :reroll-tools:fidelity:jar
> Task :reroll-app:installed:compileTestKotlinJvm
> Task :reroll-app:installed:compileJvmTestJava NO-SOURCE
> Task :reroll-app:installed:jvmTestClasses
> Task :reroll-tools:notices:compileKotlin
> Task :reroll-tools:notices:compileJava NO-SOURCE
> Task :reroll-tools:notices:classes UP-TO-DATE
> Task :reroll-tools:notices:jar
> Task :reroll-app:headless:compileKotlinJvm
> Task :reroll-app:headless:compileJvmMainJava NO-SOURCE
> Task :reroll-app:headless:jvmMainClasses
> Task :reroll-app:headless:jvmJar UP-TO-DATE
> Task :reroll-tools:fidelity:compileTestKotlin
> Task :reroll-tools:fidelity:compileTestJava NO-SOURCE
> Task :reroll-tools:fidelity:testClasses

> Task :reroll-tools:notices:checkNotices
notices: THIRD_PARTY_NOTICES.md is current
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:notices:compileTestKotlin
> Task :reroll-tools:notices:compileTestJava NO-SOURCE
> Task :reroll-tools:notices:testClasses

> Task :reroll-app:desktop:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:fidelity:test

> Task :reroll-tools:fidelity:check

> Task :reroll-app:installed:jvmTest
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-tools:notices:test

> Task :reroll-tools:notices:check
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
> Task :reroll-app:installed:allTests
> Task :reroll-app:installed:check
> Task :reroll-app:headless:compileTestKotlinJvm
> Task :reroll-app:headless:compileJvmTestJava NO-SOURCE
> Task :reroll-app:headless:jvmTestClasses
> Task :reroll-app:headless:jvmTest UP-TO-DATE
> Task :reroll-app:headless:allTests
> Task :reroll-app:headless:check
> Task :reroll-adapters:output:dnd-files:compileTestKotlinJvm
> Task :reroll-adapters:output:dnd-files:compileJvmTestJava NO-SOURCE
> Task :reroll-adapters:output:dnd-files:jvmTestClasses
> Task :reroll-adapters:output:dnd-files:jvmTest UP-TO-DATE
> Task :reroll-adapters:output:dnd-files:allTests
> Task :reroll-adapters:output:dnd-files:check
> Task :reroll-tools:importer-dnd:compileKotlin
> Task :reroll-tools:importer-dnd:compileJava NO-SOURCE
> Task :reroll-tools:importer-dnd:classes
> Task :reroll-tools:importer-dnd:jar
> Task :reroll-tools:architecture:compileKotlin
> Task :reroll-tools:architecture:compileJava NO-SOURCE
> Task :reroll-tools:architecture:classes UP-TO-DATE
> Task :reroll-tools:architecture:jar
> Task :reroll-tools:importer-dnd:compileTestKotlin
> Task :reroll-tools:importer-dnd:compileTestJava NO-SOURCE
> Task :reroll-tools:importer-dnd:testClasses UP-TO-DATE
> Task :reroll-tools:architecture:compileTestKotlin
> Task :reroll-tools:architecture:compileTestJava NO-SOURCE
> Task :reroll-tools:architecture:testClasses UP-TO-DATE

> Task :reroll-tools:importer-dnd:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-plugins:dnd:compileTestKotlinJvm
> Task :reroll-plugins:dnd:compileJvmTestJava NO-SOURCE
> Task :reroll-plugins:dnd:jvmTestClasses

> Task :reroll-tools:architecture:test
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true

> Task :reroll-plugins:dnd:jvmTest UP-TO-DATE
> Task :reroll-plugins:dnd:allTests
> Task :reroll-plugins:dnd:check
> Task :reroll-tools:importer-dnd:check

> Task :reroll-tools:architecture:test

GeneratedDocsTest > the committed diagrams and package graph are what the code generates() FAILED
    org.opentest4j.AssertionFailedError at GeneratedDocsTest.kt:24

140 tests completed, 1 failed

> Task :reroll-tools:architecture:test FAILED
> Task :reroll-app:desktop:allTests
> Task :reroll-app:desktop:check
> Task :reroll-adapters:input:ui-compose:allTests
> Task :reroll-adapters:input:ui-compose:finalizeTestRoborazziJvm SKIPPED
> Task :reroll-adapters:input:ui-compose:check

FAILURE: Build failed with an exception.

* What went wrong:
Execution failed for task ':reroll-tools:architecture:test'.
> There were failing tests. See the report at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxywpanb-fbd2/kotlin/reroll-tools/architecture/build/reports/tests/test/index.html

* Try:
> Run with --scan to get full insights from a Build Scan (powered by Develocity).

BUILD FAILED in 7m 51s
182 actionable tasks: 123 executed, 29 from cache, 30 up-to-date
```

## Run 2

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
ml: 323.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
4198 not played yet: 4198 pieces of content
Library coverage: no books

BUILD SUCCESSFUL in 10s
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxywpanb-fbd2/kotlin

> Task :build-logic:extractPrecompiledScriptPluginPlugins UP-TO-DATE
> Task :build-logic:compilePluginsBlocks UP-TO-DATE
> Task :build-logic:generatePrecompiledScriptPluginAccessors UP-TO-DATE
> Task :build-logic:generateScriptPluginAdapters UP-TO-DATE
> Task :build-logic:compileKotlin UP-TO-DATE
> Task :build-logic:compileJava NO-SOURCE
> Task :build-logic:pluginDescriptors UP-TO-DATE
> Task :build-logic:processResources UP-TO-DATE
> Task :build-logic:classes UP-TO-DATE
> Task :build-logic:jar UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 78 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1937 | 1898 | ok |
| :reroll-adapters:output:content-yaml | 395 | 375 | ok |
| :reroll-adapters:output:dnd-files | 1113 | 1097 | ok |
| :reroll-adapters:output:dnd-view | 310 | 310 | ok |
| :reroll-adapters:output:github-releases | 31 | 31 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 75 | 71 | ok |
| :reroll-app:headless | 180 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 422 | 416 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 5071 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:cli | 19 | 19 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 139 | 139 | ok |
| :reroll-tools:importer-dnd | 368 | 368 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 7s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 3

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
Checked 3 plugins: goblin-ambush, haunted-house, srd52
0 issues
4198 not played yet: 4198 pieces of content
Library coverage: no books

BUILD SUCCESSFUL in 11s
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxywpanb-fbd2/kotlin

> Task :build-logic:extractPrecompiledScriptPluginPlugins UP-TO-DATE
> Task :build-logic:compilePluginsBlocks UP-TO-DATE
> Task :build-logic:generatePrecompiledScriptPluginAccessors UP-TO-DATE
> Task :build-logic:generateScriptPluginAdapters UP-TO-DATE
> Task :build-logic:compileKotlin UP-TO-DATE
> Task :build-logic:compileJava NO-SOURCE
> Task :build-logic:pluginDescriptors UP-TO-DATE
> Task :build-logic:processResources UP-TO-DATE
> Task :build-logic:classes UP-TO-DATE
> Task :build-logic:jar UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 78 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1937 | 1898 | ok |
| :reroll-adapters:output:content-yaml | 395 | 375 | ok |
| :reroll-adapters:output:dnd-files | 1113 | 1097 | ok |
| :reroll-adapters:output:dnd-view | 310 | 310 | ok |
| :reroll-adapters:output:github-releases | 31 | 31 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 75 | 71 | ok |
| :reroll-app:headless | 180 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 422 | 416 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 5071 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:cli | 19 | 19 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 139 | 139 | ok |
| :reroll-tools:importer-dnd | 368 | 368 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 7s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## Run 4

Command: `cd kotlin && ./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain && RE_ROLL_ROOTS=plugins ./gradlew :reroll-app:headless:checkPack && ./gradlew verifyTestCounts -PtestCountLabel=macOS`

End of the output:

```
rules/srd52/spells/core.yaml: 323.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.0: lift is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.resolution.effects.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 323.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 324.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.targeting.side: any is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.willing: willing is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 325.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 326.activation.trigger.targetedBySpell: targetedBySpell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.school: illusion is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.ritual: ritual is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.targeting: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.resolution.effects.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.conditions: conditions is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.grants: grants is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 327.activation.area.noSpells: noSpells is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.0: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 328.activation.resolution.onFail.2: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 329: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 330.activation.resolution.onHit.0.modifier: outlined is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.school: enchantment is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.0: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 331.activation.resolution.onFail.1: modifier is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.0: forcedMove is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1.duration: duration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.resolution.onFail.1: applyCondition is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.activation.shapes: shapes is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 332.lasting: lasting is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 333.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334.outOfCombat: utility is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 334: spell is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.school: conjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.shape: wall is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.targeting.area.width: width is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.drifts: drifts is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.schedule: schedule is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.activation.area.carries: carries is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 335.castRounds: castRounds is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.school: evocation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.targeting.area.shape: ring is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.0: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.resolution.onFail.1: zone is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area: area is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.when: when is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.resolution: resolution is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.activation.area.enters: enters is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 336.upcast.perSlotLevel: addDice is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.school: abjuration is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.0.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.modifier.amount: amount is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.1.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.modifier: bonded is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.2.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.3.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.4.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.5.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.6.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.7.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.8.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.9.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.10.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.11.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.12.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.13.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.14.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.modifier: resistance is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.resolution.effects.15.casterIncapacitated: casterIncapacitated is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 337.activation.oneTarget: oneTarget is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.school: transmutation is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.components: components is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.scene: scene is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338.outOfCombat: castingTime is not played yet
[srd52] plugins/rules/srd52/spells/core.yaml: 338: spell is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.0.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/bard.yaml: 0.levels.1.choices: choices is not played yet
[srd52] plugins/rules/srd52/subclasses/fighter.yaml: 0.levels.1.choices: choices is not played yet
Checked 3 plugins: goblin-ambush, haunted-house, srd52
0 issues
4198 not played yet: 4198 pieces of content
Library coverage: no books

BUILD SUCCESSFUL in 12s
61 actionable tasks: 19 executed, 42 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home -Djava.io.tmpdir=/Users/yonatankarp-rudin/.sdlcopilot/check-home/tmp -Djava.awt.headless=true
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.9.4/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinCompilerVersion
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE

Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxywpanb-fbd2/kotlin
> Task :build-logic:extractPrecompiledScriptPluginPlugins UP-TO-DATE
> Task :build-logic:compilePluginsBlocks UP-TO-DATE
> Task :build-logic:generatePrecompiledScriptPluginAccessors UP-TO-DATE
> Task :build-logic:generateScriptPluginAdapters UP-TO-DATE
> Task :build-logic:compileKotlin UP-TO-DATE
> Task :build-logic:compileJava NO-SOURCE
> Task :build-logic:pluginDescriptors UP-TO-DATE
> Task :build-logic:processResources UP-TO-DATE
> Task :build-logic:classes UP-TO-DATE
> Task :build-logic:jar UP-TO-DATE

> Task :verifyTestCounts
### Kotlin test counts (macOS)

| Module | Ran | Floor | Status |
|---|---|---|---|
| :reroll-adapters:input:blackbox | 80 | 80 | ok |
| :reroll-adapters:input:bot | 78 | 74 | ok |
| :reroll-adapters:input:ui-compose | 1937 | 1898 | ok |
| :reroll-adapters:output:content-yaml | 395 | 375 | ok |
| :reroll-adapters:output:dnd-files | 1113 | 1097 | ok |
| :reroll-adapters:output:dnd-view | 310 | 310 | ok |
| :reroll-adapters:output:github-releases | 31 | 31 | ok |
| :reroll-adapters:output:save | 46 | 46 | ok |
| :reroll-adapters:output:save-json | 115 | 113 | ok |
| :reroll-app:desktop | 75 | 71 | ok |
| :reroll-app:headless | 180 | 173 | ok |
| :reroll-app:installed | 1 | 1 | ok |
| :reroll-application:usecase | 422 | 416 | ok |
| :reroll-domain:kernel | 252 | 250 | ok |
| :reroll-domain:run | 268 | 268 | ok |
| :reroll-domain:story | 204 | 204 | ok |
| :reroll-fixtures:system-d6 | 22 | 22 | ok |
| :reroll-fixtures:system-d6-files | 94 | 94 | ok |
| :reroll-plugins:dnd | 5071 | 4650 | ok |
| :reroll-tools:architecture | 140 | 136 | ok |
| :reroll-tools:cli | 19 | 19 | ok |
| :reroll-tools:fidelity | 18 | 18 | ok |
| :reroll-tools:importer | 139 | 139 | ok |
| :reroll-tools:importer-dnd | 368 | 368 | ok |
| :reroll-tools:notices | 8 | 8 | ok |


BUILD SUCCESSFUL in 9s
11 actionable tasks: 2 executed, 9 up-to-date
Consider enabling configuration cache to speed up this build: https://docs.gradle.org/9.9.4/userguide/configuration_cache_enabling.html
```

## CI only

Steps CI runs that the lab's checks can't:

- `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test` (ci.yml / check (macos-latest); pull request, push to main, manual): other, Node 26 comes from nvm under the user's HOME and isn't available in the check sandbox's empty HOME; the repo also asks that npm test not run locally.
- `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test` (ci.yml / check (ubuntu-latest); pull request, push to main, manual): different OS, Runs on Linux.
- `npm run typecheck && npm run lint && npm run format:check && npm run check-pack:fixtures && npm test` (ci.yml / check (windows-latest); pull request, push to main, manual): different OS, Runs on Windows.
- `./gradlew check --continue -Proborazzi.test.verify=true, checkPack, verifyTestCounts` (ci.yml / kotlin (ubuntu-latest); pull request, push to main, manual): different OS, Linux-only screenshot comparison and Android compile with the runner's Android SDK.
- `./gradlew check --continue -x :reroll-adapters:input:ui-compose:compileAndroidMain, checkPack, verifyTestCounts` (ci.yml / kotlin (windows-latest); pull request, push to main, manual): different OS, Runs on Windows.
- `./gradlew :reroll-app:headless:soak` (ci.yml / nightly (ubuntu-latest); nightly, manual): different OS, Nightly soak on Linux.
- `kotlin-release.yml installers` (ci.yml / installers; manual): other, Builds the game's installers on each OS only when requested, not a check of this change.
- `record-screenshots.yml` (record-screenshots.yml; manual): needs secrets, Records and commits UI pictures to a branch with a GitHub token.
