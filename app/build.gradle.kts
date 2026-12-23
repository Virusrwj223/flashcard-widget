import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val geminiProperties = Properties().apply {
    val config = rootProject.file("gemini.properties")
    if (config.exists()) config.inputStream().use { load(it) }
}
val geminiKey = geminiProperties.getProperty("GEMINI_API_KEY", "").trim()
require(geminiKey.all { it.isLetterOrDigit() || it in "_-." }) {
    "Invalid GEMINI_API_KEY format in gemini.properties"
}

android {
    namespace = "com.example.hanziwallpaper"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.hanziwallpaper"
        minSdk = 26
        targetSdk = 36
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiKey\"")
        versionCode = 2
        versionName = "1.1"
    }

    buildTypes {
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

  

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.06.00")

    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
