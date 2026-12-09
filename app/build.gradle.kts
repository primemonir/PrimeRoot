plugins {
    id("com.android.application")
}

// v5.0: auto-incrementing versionCode — BASE_VERSION_CODE (8) +
// GITHUB_RUN_NUMBER when CI sets it, else the base code (local builds).
// Persistent release-signing inputs, resolved ONCE here at the top level:
// vals declared inside the android {} lambda are NOT visible to the
// nested defaultConfig / signingConfigs lambdas (script compilation
// error — proven by CI run 48232234324), so everything the android
// block needs lives here.
val baseVersionCode = 8
val ciRunNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0
val autoVersionCode = baseVersionCode + ciRunNumber
val primerootKeystorePath = System.getenv("PRIMEROOT_KEYSTORE_PATH").orEmpty()
val primerootKeystorePassword = System.getenv("PRIMEROOT_KEYSTORE_PASSWORD")
val primerootKeyAlias = System.getenv("PRIMEROOT_KEY_ALIAS")
val primerootKeyPassword = System.getenv("PRIMEROOT_KEY_PASSWORD")
// keystore.properties as a plain map. NOTE: java.util.Properties is NOT
// usable here — the Kotlin DSL script scope shadows `java`, so
// `java.util.Properties` fails script compilation (CI run 48232991012:
// "Unresolved reference 'util'"). A 6-line key=value parse does the job.
val releaseKeystoreProps: Map<String, String> =
    file("keystore.properties").takeIf { it.exists() }
        ?.readLines()
        ?.mapNotNull { line ->
            val i = line.indexOf('=')
            if (i <= 0) null else line.substring(0, i).trim() to line.substring(i + 1).trim()
        }?.toMap() ?: emptyMap()

android {
    namespace = "com.primemonir.primerroot"
    // 36, not upstream's 37: the API 37 platform is not published in the
    // public SDK repository yet (verified 2026-12-08 — platform-37_r01.zip
    // 404s and repository2-1.xml caps at android-36), so neither a local
    // build nor the GitHub Actions build can fetch it. 36 is the latest
    // available platform; nothing in the app calls an API above 31, so this
    // costs nothing. Bump both lines to 37 when Google publishes the platform.
    compileSdk = 36

    defaultConfig {
        applicationId = "com.primemonir.primerroot"
        // 31, not upstream's 32. The 32 came from upstream's initial commit and nothing here needs
        // it: nothing in the app calls an API above 31 (IpSecManager/UdpEncapsulationSocket are 28,
        // the device-protected storage context is 24, the two splash-screen theme attributes are 31,
        // and the log normaliser uses the Matcher overloads carried since the first API level - the
        // API 34 ones threw NoSuchMethodError below Android 14). So 12L-only was pure loss: it kept
        // every Android 12 phone out at install time for no reason.
        // This widens who can INSTALL, not who can root - the module table still bottoms out at
        // dfroot-android12-5.10.ko. See the 1.18 section of CHANGELOG.md.
        minSdk = 31
        targetSdk = 36
        // 5.0.0 — APEX (Prime's order, 2026-12-09): flagship Run button
        // with Run -> Live Logs -> auto-launch manager, scroll-aware
        // liquid dock, sticky-header bottom sheets, slim luxury header,
        // Logs & Tools overhaul, persistent release signing.
        // 6.0.0 — SOVEREIGN (Prime's order, 2026-12-09): System theme by
        // default, living hero, pro Logs terminal, executive Settings,
        // Hardware Passport About. Backend / exploit / signing untouched.
        // versionCode auto-increments: BASE 8 + GITHUB_RUN_NUMBER, so
        // every CI build installs as an update over the previous one.
        // The Build workflow scrapes release notes by matching the tag
        // against the CHANGELOG heading, so this version and `## 6.0.0`
        // have to agree. The version pill, the log header ExploitRunner
        // writes and everything else read these two lines through
        // BuildConfig, so this is the only place the identity lives.
        versionCode = autoVersionCode
        versionName = "6.0.0"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    signingConfigs {
        create("keystore") {
            storeFile = file("keystore.jks")
            storePassword = "primerroot"
            keyAlias = "primerroot"
            keyPassword = "primerroot"
        }
        // v5.0 persistent release signing. Priority: (1) PRIMEROOT_*
        // environment variables (CI decodes PRIMEROOT_KEYSTORE_BASE64
        // into app/primerroot-release.jks and exports the 4 vars);
        // (2) a local keystore.properties (storeFile/storePassword/
        // keyAlias/keyPassword) — gitignored, never committed;
        // (3) the legacy throwaway app/keystore.jks so CI stays green
        // when no release key exists yet. NEVER commit a private .jks
        // or a plaintext password to this repo.
        create("release") {
            if (primerootKeystorePath.isNotEmpty() && file(primerootKeystorePath).exists()) {
                storeFile = file(primerootKeystorePath)
                storePassword = primerootKeystorePassword
                keyAlias = primerootKeyAlias
                keyPassword = primerootKeyPassword
            } else if (releaseKeystoreProps.containsKey("storeFile")) {
                storeFile = file(releaseKeystoreProps.getValue("storeFile"))
                storePassword = releaseKeystoreProps["storePassword"]
                keyAlias = releaseKeystoreProps["keyAlias"]
                keyPassword = releaseKeystoreProps["keyPassword"]
            } else {
                storeFile = file("keystore.jks")
                storePassword = "primerroot"
                keyAlias = "primerroot"
                keyPassword = "primerroot"
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("keystore")
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

// AGP 9 removed the old applicationVariants API; this is the replacement.
androidComponents {
    onVariants { variant ->
        variant.outputs.forEach { output ->
            output.outputFileName.set("primerroot.apk")
        }
    }
}
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    lint {
        checkReleaseBuilds = false
    }

    buildFeatures {
        // No viewbinding: df.root.ActivityMainBinding is written by hand, which keeps
        // every binding.<id> call site and drops androidx.databinding:viewbinding.
        viewBinding = false
        // The toolbar version pill reads BuildConfig.VERSION_NAME, so the pill
        // can never fall behind versionName again.
        buildConfig = true
    }

    externalNativeBuild {
        cmake {
            path("src/main/jni/CMakeLists.txt")
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    // Deliberately empty. The whole UI is framework widgets plus the custom views in
    // com.primemonir.primerroot (PillButton, TwoStepProgressView, WallpaperView).
    // appcompat, material, constraintlayout and viewbinding used to sit here and
    // pulled 40 androidx/material artifacts into the APK; the replacements are
    // documented under "1.17" in the upstream CHANGELOG.md.
}
