import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val isOfflineOnly = project.findProperty("offlineOnly")?.toString()?.toBoolean() == true

android {
    namespace = "ru.florichdev.habits"
    compileSdk = 36

    defaultConfig {
        applicationId = "ru.florichdev.habits"
        minSdk = 26
        targetSdk = 36
        versionCode = 8
        versionName = "1.4.0"

        buildConfigField("String", "GITHUB_REPO", "\"florichdev/habittrack\"")
        buildConfigField("boolean", "ENABLE_UPDATER", (!isOfflineOnly).toString())

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    if (isOfflineOnly) {
        sourceSets {
            getByName("main") {
                manifest.srcFile("src/offline/AndroidManifest.xml")
            }
        }
    }

    val keystorePropsFile = rootProject.file("../../_keys/keystore.properties")
    val keystoreProps = Properties().apply {
        if (keystorePropsFile.exists()) {
            keystorePropsFile.inputStream().use { load(it) }
        }
    }
    val envStorePath = System.getenv("KEYSTORE_PATH")
    val envStorePassword = System.getenv("KEYSTORE_PASSWORD")
    val envKeyAlias = System.getenv("KEY_ALIAS")
    val envKeyPassword = System.getenv("KEY_PASSWORD")
    val hasEnvSigning = !envStorePath.isNullOrBlank() &&
        !envStorePassword.isNullOrBlank() &&
        !envKeyPassword.isNullOrBlank() &&
        file(envStorePath).exists()

    val hasReleaseSigning = hasEnvSigning || (
        keystorePropsFile.exists() &&
            !keystoreProps.getProperty("storePassword").isNullOrBlank() &&
            !keystoreProps.getProperty("keyPassword").isNullOrBlank()
        )

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                if (hasEnvSigning) {
                    storeFile = file(envStorePath!!)
                    storePassword = envStorePassword
                    keyAlias = envKeyAlias ?: "florichdev"
                    keyPassword = envKeyPassword
                } else {
                    val sf = keystoreProps.getProperty("storeFile", "florichdev_apps_release.jks")
                    storeFile = rootProject.file("../../_keys/$sf")
                    storePassword = keystoreProps.getProperty("storePassword")
                    keyAlias = keystoreProps.getProperty("keyAlias", "florichdev")
                    keyPassword = keystoreProps.getProperty("keyPassword")
                }
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ksp {
    arg("room.generateKotlin", "true")
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.06.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    // Room (SQLite) + KSP
    val roomVersion = "2.7.2"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore Preferences
    implementation("androidx.datastore:datastore-preferences:1.1.4")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")

    // Unit Tests
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
