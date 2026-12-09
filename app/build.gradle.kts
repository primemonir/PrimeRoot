plugins {
    id("com.android.application")
}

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
        // 2.2.2 / 7, the flat-hierarchy rebuild + self-diagnosis.
        // The v2.2.1 live test DISPROVED the weight-chain hypothesis
        // (weight-free RelativeLayout shell, identical blank), so this
        // build drops the shell entirely and puts the numbers on the
        // screen when the dashboard is still blank.
        // The Build workflow scrapes release notes by matching the tag
        // against the CHANGELOG heading, so this version and `## 2.2.2`
        // have to agree. The version pill, the log header ExploitRunner
        // writes and everything else read these two lines through
        // BuildConfig, so this is the only place the identity lives.
        versionCode = 7
        versionName = "2.2.2"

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
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("keystore")
        }
        release {
            signingConfig = signingConfigs.getByName("keystore")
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
