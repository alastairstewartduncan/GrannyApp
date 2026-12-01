import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// The free Bus Open Data Service key can be baked in at build time from
// local.properties (BODS_API_KEY=...) or the BODS_API_KEY environment variable.
// It can also be typed into Family settings inside the app.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val bodsKey: String = (localProps.getProperty("BODS_API_KEY") ?: System.getenv("BODS_API_KEY") ?: "").trim()

// CI sets VERSION_CODE so every published build is newer than the last; the phone
// compares it with the latest GitHub Release to decide whether to update.
val buildVersionCode: Int = System.getenv("VERSION_CODE")?.toIntOrNull() ?: 1
val updateRepo: String = System.getenv("GITHUB_REPOSITORY") ?: "alastairstewartduncan/GrannyApp"

android {
    namespace = "com.grannyapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.grannyapp"
        minSdk = 26
        targetSdk = 35
        versionCode = buildVersionCode
        versionName = "1.$buildVersionCode"
        buildConfigField("String", "BODS_API_KEY", "\"$bodsKey\"")
        buildConfigField("String", "UPDATE_REPO", "\"$updateRepo\"")
    }

    // One fixed key for every build, so a new version can install over the old one.
    // Android only accepts updates signed with the same key. The repo is private and
    // the phone only installs from this repo's own Releases.
    signingConfigs {
        create("granny") {
            storeFile = file("granny-signing.jks")
            storePassword = "grannyapp"
            keyAlias = "granny"
            keyPassword = "grannyapp"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("granny")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("granny")
        }
    }
    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}", "META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*",
                "META-INF/INDEX.LIST", "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
            )
        }
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // "What's this?" photo identifier.
    implementation("com.anthropic:anthropic-java:3.3.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303") // real JSON parser for JVM tests
}
