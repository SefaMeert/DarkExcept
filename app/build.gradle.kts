import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing is optional and never hardcoded. Values come from environment
// variables or a local, gitignored keystore.properties file. The keystore itself is
// created by the project owner, not by this build.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.isFile) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

fun signingValue(propertyName: String, environmentName: String): String? =
    System.getenv(environmentName)?.takeIf { it.isNotBlank() }
        ?: keystoreProperties.getProperty(propertyName)?.takeIf { it.isNotBlank() }

val releaseSigning = mapOf(
    "storeFile" to signingValue("storeFile", "DARKEXCEPT_KEYSTORE_FILE"),
    "storePassword" to signingValue("storePassword", "DARKEXCEPT_KEYSTORE_PASSWORD"),
    "keyAlias" to signingValue("keyAlias", "DARKEXCEPT_KEY_ALIAS"),
    "keyPassword" to signingValue("keyPassword", "DARKEXCEPT_KEY_PASSWORD"),
)
val releaseStoreFile = releaseSigning["storeFile"]?.let { rootProject.file(it) }
val releaseStoreType = signingValue("storeType", "DARKEXCEPT_KEYSTORE_TYPE")
    ?: when (releaseStoreFile?.extension?.lowercase()) {
        "p12", "pfx" -> "PKCS12"
        else -> "JKS"
    }
val hasReleaseSigning = releaseStoreFile?.isFile == true && releaseSigning.values.all { it != null }

android {
    namespace = "com.sefameert.darkexcept"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.sefameert.darkexcept"
        minSdk = 36
        targetSdk = 36
        versionCode = 17
        versionName = "1.1.0-dev"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storeType = releaseStoreType
                storePassword = releaseSigning.getValue("storePassword")
                keyAlias = releaseSigning.getValue("keyAlias")
                keyPassword = releaseSigning.getValue("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        aidl = true
        buildConfig = true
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

dependencies {
    val composeVersion = "1.7.6"

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")

    implementation("androidx.compose.ui:ui:$composeVersion")
    implementation("androidx.compose.ui:ui-tooling-preview:$composeVersion")
    implementation("androidx.compose.foundation:foundation:$composeVersion")
    implementation("androidx.compose.material3:material3:1.3.1")
    implementation("androidx.compose.material:material-icons-core:$composeVersion")

    debugImplementation("androidx.compose.ui:ui-tooling:$composeVersion")

    val shizukuVersion = "13.1.5"
    implementation("dev.rikka.shizuku:api:$shizukuVersion")
    implementation("dev.rikka.shizuku:provider:$shizukuVersion")

    testImplementation("junit:junit:4.13.2")
}
