plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val relayEndpoint = providers.gradleProperty("relayEndpoint").orElse("").get()
require(relayEndpoint.isEmpty() || relayEndpoint.matches(Regex("(?:wss://)?[a-zA-Z0-9.-]+(?::[0-9]+)?"))) {
    "Use a host, host:port, or wss://host for relayEndpoint"
}

android {
    namespace = "com.example.potionsanddungeons"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.potionsanddungeons"
        minSdk = 24
        targetSdk = 37
        versionCode = 24
        versionName = "1.11.0"
        buildConfigField("String", "RELAY_ENDPOINT", "\"$relayEndpoint\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        create("preview") {
            initWith(getByName("debug"))
            matchingFallbacks += listOf("debug")
            applicationIdSuffix = ".preview"
            versionNameSuffix = "-mobile-preview.2"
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
}

dependencies {
    implementation("com.squareup.okhttp3:okhttp:5.3.2")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation("org.json:json:20250517")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
