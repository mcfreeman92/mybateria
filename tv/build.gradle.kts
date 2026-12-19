import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// The Bluetooth LE reader (BmsClient / BleBmsClient) and the duration/energy formatters live in :app, which
// cannot be a dependency (it is an application). Instead of copying them, they are mirrored from there at build
// time, so the TV build always uses the very same code the phone uses and :app is left untouched.
// DemoBmsClient is deliberately not included: the TV app never shows simulated data.
val syncSharedSources = tasks.register<Sync>("syncSharedSources") {
    from(rootProject.file("app/src/main/kotlin/com/mibateria/app")) {
        include("ble/BmsClient.kt", "ble/BleBmsClient.kt", "ui/Format.kt")
    }
    into(layout.buildDirectory.dir("generated/shared/com/mibateria/app"))
}

android {
    namespace = "com.mibateria.tv"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mibateria.tv"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    sourceSets.getByName("main").java.srcDir(layout.buildDirectory.dir("generated/shared"))

    buildTypes {
        release {
            // Debug key: enough for `adb install` on the Raspberry Pi.
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

tasks.configureEach {
    if (name.startsWith("compile") && name.endsWith("Kotlin")) dependsOn(syncSharedSources)
}

dependencies {
    implementation(project(":protocol"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
}
