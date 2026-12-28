plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.personal.watchman"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.personal.watchman"
        minSdk = 24
        targetSdk = 35
        versionCode = 9
        versionName = "1.8"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    buildToolsVersion = "36.0.0"
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Required for scheduled accountability SMS digests & Chrome Custom Tabs for Passkey support:
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.browser)
}

val appVersionName = android.defaultConfig.versionName ?: "1.8"

tasks.register("copyApkWithVersion") {
    group = "build"
    description = "Copies and archives version-stamped APK to project apks/ directory."
    val inputApk = layout.buildDirectory.file("outputs/apk/debug/app-debug.apk")
    val outputApk = layout.buildDirectory.file("outputs/apk/debug/Watchman_v$appVersionName.apk")
    val archiveApk = rootProject.layout.projectDirectory.file("apks/Watchman_v$appVersionName.apk")

    inputs.file(inputApk)
    outputs.file(outputApk)
    outputs.file(archiveApk)

    doLast {
        val src = inputApk.get().asFile
        if (src.exists()) {
            src.copyTo(outputApk.get().asFile, overwrite = true)
            src.copyTo(archiveApk.asFile, overwrite = true)
        }
    }
}

afterEvaluate {
    tasks.named("assembleDebug") {
        finalizedBy("copyApkWithVersion")
    }
}
