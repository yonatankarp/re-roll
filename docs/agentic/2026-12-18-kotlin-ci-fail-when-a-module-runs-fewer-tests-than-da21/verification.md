# Verification: Kotlin CI: fail when a module runs fewer tests than expected

| # | Time | Check | Round | Result | Exit | Duration |
|---|---|---|---|---|---|---|
| 1 | 2026-12-19 08:50:33 UTC | item 1 | build | failed | 1 | 0.4s |
| 2 | 2026-12-19 11:45:52 UTC | item 1 | build | failed | 1 | 13.7s |
| 3 | 2026-12-19 11:52:55 UTC | full check | build | failed | 1 | 65.0s |

## Run 1

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
Fetching distribution.
Downloading https://services.gradle.org/distributions/gradle-9.8.0-bin.zip

Attempt 1/1 failed. Reason: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 403 host is not on the allow list"
Exception in thread "main" java.io.IOException: Unable to tunnel through proxy. Proxy returns "HTTP/1.1 403 host is not on the allow list"
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling0(HttpURLConnection.java:1965)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.doTunneling(HttpURLConnection.java:1837)
	at java.base/sun.net.www.protocol.https.AbstractDelegateHttpsURLConnection.connect(AbstractDelegateHttpsURLConnection.java:185)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream0(HttpURLConnection.java:1377)
	at java.base/sun.net.www.protocol.http.HttpURLConnection.getInputStream(HttpURLConnection.java:1302)
	at java.base/java.net.HttpURLConnection.getResponseCode(HttpURLConnection.java:493)
	at java.base/sun.net.www.protocol.https.HttpsURLConnectionImpl.getResponseCode(HttpsURLConnectionImpl.java:307)
	at org.gradle.wrapper.Download.download(SourceFile:1)
	at org.gradle.wrapper.Install.forceFetch(SourceFile)
	at org.gradle.wrapper.Install.lambda$createDist$0(SourceFile:9)
	at org.gradle.wrapper.Install.createDist(SourceFile:24)
	at org.gradle.wrapper.GradleWrapperMain.lambda$prepareWrapper$0(SourceFile:2)
	at org.gradle.wrapper.GradleWrapperMain.main(SourceFile:2)

<sandbox_violations>
bash(76503) deny(1) sysctl-read kern.iossupportversion
grep(76507) deny(1) sysctl-read kern.iossupportversion
head(76508) deny(1) sysctl-read kern.iossupportversion
git(76506) deny(1) sysctl-read kern.iossupportversion
git(76506) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
git(76506) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
dirname(76509) deny(1) sysctl-read kern.iossupportversion
sh(76510) deny(1) sysctl-read kern.iossupportversion
bash(76510) deny(1) sysctl-read kern.iossupportversion
uname(76512) deny(1) sysctl-read kern.iossupportversion
xargs(76515) deny(1) sysctl-read kern.iossupportversion
sed(76516) deny(1) sysctl-read kern.iossupportversion
tr(76517) deny(1) sysctl-read kern.iossupportversion
echo(76518) deny(1) sysctl-read kern.iossupportversion
echo(76519) deny(1) sysctl-read kern.iossupportversion
java(76510) deny(1) sysctl-read kern.iossupportversion
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(76510) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) system-info vfs.disk-space
java(76510) deny(1) network-outbound
</sandbox_violations>
```

## Run 2

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
Fetching distribution.
Downloading https://services.gradle.org/distributions/gradle-9.8.0-bin.zip
..............10%..............20%...............30%..............40%...............50%..............60%...............70%..............80%...............90%..............100%

Welcome to Gradle 9.8.0!

Here are the highlights of this release:
 - Java 27 support
 - Maven mirror settings reuse
 - Linked problem locations in build output

For more details see https://docs.gradle.org/9.8.0/release-notes.html

To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 

FAILURE: Build failed with an exception.

* Where:
Build file '/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build.gradle.kts' line: 1

* What went wrong:
Error resolving plugin [id: 'org.jetbrains.kotlin.multiplatform', version: '2.5.0', apply: false]
> A problem occurred configuring project ':build-logic'.
   > Could not resolve all artifacts for configuration 'classpath'.
      > Could not resolve org.gradle.kotlin:gradle-kotlin-dsl-plugins:6.7.6.
        Required by:
            buildscript of project ':build-logic' > org.gradle.kotlin.kotlin-dsl:org.gradle.kotlin.kotlin-dsl.gradle.plugin:6.7.6
         > Could not resolve org.gradle.kotlin:gradle-kotlin-dsl-plugins:6.7.6.
            > Could not get resource 'https://plugins.gradle.org/m2/org/gradle/kotlin/gradle-kotlin-dsl-plugins/6.7.6/gradle-kotlin-dsl-plugins-6.7.6.pom'.
               > Could not GET 'https://plugins-artifacts.gradle.org/org.gradle.kotlin/gradle-kotlin-dsl-plugins/6.7.6/7e0193fdeb5c5d9261fe31d877b4955ddcd86039a5f04466386c9befe063b8f1/gradle-kotlin-dsl-plugins-6.7.6.pom'.
                  > Received status code 403 from server: host is not on the allow list

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

BUILD FAILED in 13s

<sandbox_violations>
bash(61037) deny(1) sysctl-read kern.iossupportversion
grep(61042) deny(1) sysctl-read kern.iossupportversion
head(61043) deny(1) sysctl-read kern.iossupportversion
git(61041) deny(1) sysctl-read kern.iossupportversion
git(61041) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
git(61041) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
dirname(61044) deny(1) sysctl-read kern.iossupportversion
sh(61045) deny(1) sysctl-read kern.iossupportversion
bash(61045) deny(1) sysctl-read kern.iossupportversion
uname(61047) deny(1) sysctl-read kern.iossupportversion
xargs(61050) deny(1) sysctl-read kern.iossupportversion
sed(61051) deny(1) sysctl-read kern.iossupportversion
tr(61052) deny(1) sysctl-read kern.iossupportversion
echo(61053) deny(1) sysctl-read kern.iossupportversion
echo(61054) deny(1) sysctl-read kern.iossupportversion
java(61045) deny(1) sysctl-read kern.iossupportversion
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/.CFUserTextEncoding
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(61045) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) network-outbound
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
jspawnhelper(61168) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(61168) deny(1) system-info vfs.disk-space
chmod(61168) deny(1) sysctl-read kern.iossupportversion
java(61045) deny(1) system-info vfs.disk-space
java(61045) deny(1) system-info vfs.disk-space
jspawnhelper(61169) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) sysctl-read kern.iossupportversion
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(61169) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(61169) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(61169) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) system-info vfs.disk-space
java(61169) deny(1) network-outbound
java(61169) deny(1) system-info vfs.disk-space
</sandbox_violations>
```

## Run 3

Command: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`

End of the output:

```
NOTE: Picked up JDK_JAVA_OPTIONS: -Duser.home=/Users/yonatankarp-rudin/.sdlcopilot/check-home
Picked up JAVA_TOOL_OPTIONS: -javaagent:/Users/yonatankarp-rudin/Projects/SDLCopilot/node_modules/@anthropic-ai/sandbox-runtime/vendor/java-proxy-agent/srt-proxy-agent.jar -Djava.net.preferIPv4Stack=true
To honour the JVM settings for this build a single-use Daemon process will be forked. For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/gradle_daemon.html#sec:disabling_the_daemon in the Gradle documentation.
Daemon will be stopped at the end of the build 
> Task :build-logic:checkKotlinGradlePluginConfigurationErrors SKIPPED

> Task :build-logic:generateExternalPluginSpecBuilders UP-TO-DATE
Caught exception: Could not start the FSEvents stream: /Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin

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

> Configure project :reroll-app:desktop
w: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/reroll-app/desktop/build.gradle.kts:24:44: 'val currentOs: String' is deprecated. currentOs is deprecated and will be removed in a future release. You might need to replace currentOs with these explicit dependencies:
implementation("org.jetbrains.compose.ui:ui:<composeVersion>")
implementation("org.jetbrains.compose.foundation:foundation:<composeVersion>")
implementation("org.jetbrains.compose.material:material:<composeVersion>")
Compose now publishes an artifact containing binaries for all supported desktop operating systems. During packaging, binaries for non-target operating systems are automatically removed.

> Configure project :reroll-adapters:input:ui-compose
w: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/reroll-adapters/input/ui-compose/build.gradle.kts:49:44: 'val currentOs: String' is deprecated. currentOs is deprecated and will be removed in a future release. You might need to replace currentOs with these explicit dependencies:
implementation("org.jetbrains.compose.ui:ui:<composeVersion>")
implementation("org.jetbrains.compose.foundation:foundation:<composeVersion>")
implementation("org.jetbrains.compose.material:material:<composeVersion>")
Compose now publishes an artifact containing binaries for all supported desktop operating systems. During packaging, binaries for non-target operating systems are automatically removed.

[Incubating] Problems report is available at: file:///Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/build/reports/problems/problems-report.html

FAILURE: Build failed with an exception.

* What went wrong:
Could not determine the dependencies of task ':reroll-adapters:input:ui-compose:compileAndroidMain'.
> SDK location not found. Define a valid SDK location with an ANDROID_HOME environment variable or by setting the sdk.dir path in your project's local properties file at '/Users/yonatankarp-rudin/.sdlcopilot/worktrees/t-mxtfng2q-da21/kotlin/local.properties'.

* Try:
> Run with --stacktrace option to get the stack trace.
> Run with --info or --debug option to get more log output.
> Run with --scan to get full insights from a Build Scan (powered by Develocity).
> Get more help at https://help.gradle.org.

Deprecated Gradle features were used in this build, making it incompatible with Gradle 10.

You can use '--warning-mode all' to show the individual deprecation warnings and determine if they come from your own scripts or plugins.

For more on this, please refer to https://docs.gradle.org/9.8.0/userguide/command_line_interface.html#sec:command_line_warnings in the Gradle documentation.

BUILD FAILED in 1m 4s
9 actionable tasks: 9 up-to-date

<sandbox_violations>
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) network-outbound
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) file-read-data /Users/yonatankarp-rudin/.sdlcopilot/worktrees
java(65075) deny(1) file-read-data /Users/yonatankarp-rudin
java(65075) deny(1) mach-lookup com.apple.FSEvents
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
jspawnhelper(65230) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) sysctl-read kern.iossupportversion
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) mach-lookup com.apple.CoreServices.coreservicesd
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) mach-lookup com.apple.DiskArbitration.diskarbitrationd
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) mach-lookup com.apple.DiskArbitration.diskarbitrationd
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Java/JavaVirtualMachines
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java_home(65230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java_home(65230) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java_home(65230) deny(1) system-info vfs.disk-space
java_home(65230) deny(1) system-info vfs.disk-space
jspawnhelper(65231) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) sysctl-read kern.iossupportversion
java(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(65231) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(65231) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(65231) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) system-info vfs.disk-space
java(65231) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(65075) deny(1) system-info vfs.disk-space
jspawnhelper(65232) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) sysctl-read kern.iossupportversion
java(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(65232) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(65232) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(65232) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) system-info vfs.disk-space
java(65232) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(65075) deny(1) system-info vfs.disk-space
jspawnhelper(65233) deny(1) sysctl-read kern.iossupportversion
jspawnhelper(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) sysctl-read kern.iossupportversion
java(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/net.java.openjdk.java.plist
java(65233) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/ByHost/.GlobalPreferences.773C0F8D-E125-5CC8-875D-F0BB99B08519.plist
java(65233) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences.plist
java(65233) deny(1) file-read-data /Users/yonatankarp-rudin/Library/Preferences/.GlobalPreferences_m.plist
java(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) system-info vfs.disk-space
java(65233) deny(1) mach-lookup com.apple.SystemConfiguration.configd
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
java(65075) deny(1) system-info vfs.disk-space
</sandbox_violations>
```
