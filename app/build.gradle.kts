import java.time.Instant
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val buildTimestamp: String = Instant.now().toString()
val gitSha: String = System.getenv("GITHUB_SHA")?.takeIf { it.isNotBlank() }?.take(7)
    ?: runCatching {
        ProcessBuilder("git", "rev-parse", "--short", "HEAD")
            .directory(rootProject.projectDir)
            .redirectErrorStream(true)
            .start()
            .inputStream.bufferedReader()
            .readText()
            .trim()
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "unknown"

android {
    namespace = "com.proremote.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.proremote.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        buildConfigField("String", "BUILD_TIMESTAMP", "\"$buildTimestamp\"")
        buildConfigField("String", "GIT_SHA", "\"$gitSha\"")

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    val localSigning = Properties().apply {
        val propertiesFile = rootProject.file("keystore.properties")
        if (propertiesFile.exists()) propertiesFile.inputStream().use { load(it) }
    }

    signingConfigs {
        getByName("debug") {
            val localKeystore = file("debug.keystore")
            val storePasswordValue: String? = System.getenv("DEBUG_KEYSTORE_PASSWORD")
                ?: localSigning.getProperty("storePassword")
            val aliasValue: String? = System.getenv("DEBUG_KEY_ALIAS")
                ?: localSigning.getProperty("keyAlias")
            val keyPasswordValue: String? = System.getenv("DEBUG_KEY_PASSWORD")
                ?: localSigning.getProperty("keyPassword")
            if (localKeystore.exists() && storePasswordValue != null &&
                aliasValue != null && keyPasswordValue != null
            ) {
                storeFile = localKeystore
                storePassword = storePasswordValue
                keyAlias = aliasValue
                keyPassword = keyPasswordValue
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
