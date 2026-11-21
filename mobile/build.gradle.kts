import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        load(file.inputStream())
    }
}

// Treat local configuration as data, including quotes and Windows path separators.
fun configString(value: String): String = "\"" + value
    .replace("\\", "\\\\").replace("\"", "\\\"")
    .replace("\n", "\\n").replace("\r", "\\r") + "\""

android {
    namespace = "com.example.activitypet.phone"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.pawhero.rog"
        minSdk = 26
        targetSdk = 35
        versionCode = 151
        versionName = "0.15.1-whisperwood"
        testInstrumentationRunner = "com.example.activitypet.phone.ExpeditionArenaInstrumentation"
        
        // Kept empty for source compatibility. Provider credentials belong on the server.
        buildConfigField("String", "GEMINI_API_KEY", "\"\"")
        buildConfigField("String", "AI_GATEWAY_BASE_URL", configString(localProperties.getProperty("AI_GATEWAY_BASE_URL") ?: ""))
        buildConfigField("String", "AI_GATEWAY_DEV_TOKEN", configString(localProperties.getProperty("AI_GATEWAY_DEV_TOKEN") ?: ""))
        
        val mapsApiKey = localProperties.getProperty("MAPS_API_KEY") ?: ""
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey

        val pawAvatarApiBaseUrl = localProperties.getProperty("PAWAVATAR_API_BASE_URL") ?: ""
        buildConfigField("String", "PAWAVATAR_API_BASE_URL", configString(pawAvatarApiBaseUrl))
    }

    buildTypes {
        getByName("release") {
            // Personal development keys must never ship in a release APK.
            buildConfigField("String", "GEMINI_API_KEY", "\"\"")
            buildConfigField("String", "AI_GATEWAY_DEV_TOKEN", "\"\"")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        noCompress += "tflite"
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.15"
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
    testImplementation("junit:junit:4.13.2")
    implementation(project(":shared"))

    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("androidx.health.connect:connect-client:1.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    // CameraX + pose detection foundation for Motion Training
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.guava:guava:33.2.1-android")
    implementation("com.google.mlkit:pose-detection:18.0.0-beta5")

    // On-device MoveNet Thunder runtime for Yoga Mode. The model is bundled in
    // mobile/src/main/assets, so yoga inference requires no API key or network.
    implementation("com.google.ai.edge.litert:litert:1.4.2")
    
    // Google Maps for Conquest Game
    implementation("com.google.maps.android:maps-compose:4.4.1")
    implementation("com.google.android.gms:play-services-maps:19.0.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
