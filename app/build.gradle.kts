import java.net.URI

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.appcimuc"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.appcimuc"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    val urlDebug = providers.gradleProperty("participacionBaseUrl").orElse("http://10.0.2.2:8082/").get()
    val uriDebug = URI(urlDebug)
    require(uriDebug.scheme in listOf("http", "https") && uriDebug.host in listOf("10.0.2.2", "127.0.0.1") &&
        uriDebug.userInfo == null && uriDebug.query == null && uriDebug.fragment == null && urlDebug.endsWith("/")) {
        "participacionBaseUrl debe ser una URL local del emulador, sin secretos y terminada en /."
    }
    buildTypes {
        getByName("debug") { buildConfigField("String", "PARTICIPACION_BASE_URL", "\"$urlDebug\"") }
        getByName("release") { buildConfigField("String", "PARTICIPACION_BASE_URL", "\"\"") }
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
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    // Preferences 1.1.1: Kotlin 1.8.22/coroutines 1.7.3, compatibles con la base.
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    testImplementation("com.squareup.okhttp3:mockwebserver:3.14.9")
}
