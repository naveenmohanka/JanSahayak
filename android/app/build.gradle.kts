
import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val debugApiTarget = providers.gradleProperty("janSahayakApiTarget")
    .orElse("render")
    .get()

val debugApiBaseUrl = when (debugApiTarget) {
    "emulator" -> "http://10.0.2.2:8000/"
    "device" -> "http://10.0.162.179:8000/"
    "render" -> "https://jansahayak-backend-bxv9.onrender.com/"
    else -> throw GradleException(
        "Unknown janSahayakApiTarget '$debugApiTarget'. Use 'emulator', 'device' or 'render'."
    )
}

// The existing hosted endpoint is the default; override it for a Stage 2 deployment.
val releaseApiBaseUrl = providers.gradleProperty("janSahayakReleaseApiUrl")
    .orElse("https://jansahayak-backend-bxv9.onrender.com/")
    .get()
val releaseApiUri = URI(releaseApiBaseUrl)
require(releaseApiUri.scheme == "https" && !releaseApiUri.host.isNullOrBlank() &&
        releaseApiUri.userInfo == null && releaseApiUri.query == null &&
        releaseApiUri.fragment == null && releaseApiBaseUrl.endsWith("/")) {
    "janSahayakReleaseApiUrl must be an HTTPS base URL ending in /."
}

android {
    namespace = "com.kiit.jansahayak"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.kiit.jansahayak"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "1.2.0"

        buildConfigField(
            "String",
            "API_BASE_URL",
            "\"$releaseApiBaseUrl\""
        )

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-test"
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
        }

        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets.getByName("androidTest").assets.directories.add(
        "$projectDir/schemas"
    )
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)

    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")

    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    // Bundled OCR keeps document recognition available without an initial model download.
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.mlkit:text-recognition-devanagari:16.0.1")

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
