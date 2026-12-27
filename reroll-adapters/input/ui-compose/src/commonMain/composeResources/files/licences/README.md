# Licences

About shows these texts, which the licences of the native code inside skiko, and of the Java libraries the Store keeps
tokens in the system's keychain with, ask to be carried with the game's binaries. Each is copied unchanged from the file at the commit Skia pins, as `kotlin/THIRD_PARTY_LIBRARIES.md` lists
them:

| File | Component | Copied from |
| --- | --- | --- |
| `skia.txt` | Skia | https://github.com/JetBrains/skia/blob/6416302ae5e66d164eb51100efb06c9eee332b99/LICENSE |
| `icu.txt` | ICU | https://chromium.googlesource.com/chromium/deps/icu.git/+/d578f2e8b7bd5938e21cfb6bf15c079e0aa5b738/LICENSE |
| `harfbuzz.txt` | HarfBuzz | https://chromium.googlesource.com/external/github.com/harfbuzz/harfbuzz.git/+/9cb1fee51069b206effb4736e443b038d230789d/COPYING |
| `freetype.txt` | FreeType, the FreeType License its LICENSE.TXT points to | https://chromium.googlesource.com/chromium/src/third_party/freetype2.git/+/264b5fbf5b912b39f98d038bf75d39be0a73f21b/docs/FTL.TXT |
| `libpng.txt` | libpng | https://skia.googlesource.com/third_party/libpng.git/+/d5515b5b8be3901aac04e5bd8bd5c89f287bcd33/LICENSE |
| `zlib.txt` | zlib | https://chromium.googlesource.com/chromium/src/third_party/zlib/+/646b7f569718921d7d4b5b8e22572ff6c76f2596/LICENSE |
| `libjpeg-turbo.txt` | libjpeg-turbo | https://chromium.googlesource.com/chromium/deps/libjpeg_turbo.git/+/e14cbfaa85529d47f9f55b0f104a579c1061f9ad/LICENSE.md |
| `libwebp.txt` | libwebp | https://chromium.googlesource.com/webm/libwebp.git/+/845d5476a866141ba35ac133f856fa62f0b7445f/COPYING |
| `expat.txt` | Expat | https://chromium.googlesource.com/external/github.com/libexpat/libexpat.git/+/6154446fccefbf3ca644894f598969113b0c7bcd/expat/COPYING |
| `apache-2.0.txt` | Wuffs and Piex (the same text), and the Java libraries; `THIRD_PARTY_NOTICES.md` prints it once for Kokoro-82M and the Java libraries | https://skia.googlesource.com/external/github.com/google/wuffs-mirror-release-c.git/+/e3f919ccfe3ef542cfc983a82146070258fb57f8/LICENSE |
| `dng-sdk.txt` | the DNG SDK | https://android.googlesource.com/platform/external/dng_sdk.git/+/dbe0a676450d9b8c71bf00688bb306409b779e90/LICENSE |
| `java-keyring.txt` | java-keyring 1.0.4 (the repository tags no 1.0.4, so its LICENSE as it stands; its copyright runs to 2023, the year 1.0.4 came out) | https://github.com/javakeyring/java-keyring/blob/master/LICENSE |
| `jkeychain.txt` | jkeychain 1.1.0 | its jar's `META-INF/LICENSE.txt` |
| `dbus-java.txt` | dbus-java 4.2.1 | https://github.com/hypfvieh/dbus-java/blob/dbus-java-parent-4.2.1/LICENSE |
| `secret-service.txt` | secret-service 1.8.1-jdk17 | https://github.com/swiesend/secret-service/blob/v1.8.1-jdk17/LICENSE |
| `slf4j.txt` | SLF4J API 2.0.7 | its jar's `META-INF/LICENSE.txt` |
| `spider-symbol.txt` | Spider Symbol | https://openfontlicense.org/documents/OFL.txt, its template's copyright lines replaced by the font's own, `Copyright (c) 2015, Google.` |

`skiko-version.txt` names the skiko these were reviewed for. `./gradlew :reroll-app:desktop:notices` and
`checkNotices` fail when the game carries another, until someone reviews what the new one bundles, updates the native
list in `kotlin/reroll-app/desktop/build.gradle.kts`, these texts and About, and writes its version there.
