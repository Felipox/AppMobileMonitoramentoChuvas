plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.warningrs"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.warningrs"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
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
}

dependencies {
    dependencies {
        implementation(libs.activity.ktx)
        implementation(libs.appcompat)
        implementation(libs.constraintlayout)
        implementation(libs.material)
        testImplementation(libs.junit)
        androidTestImplementation(libs.espresso.core)
        androidTestImplementation(libs.ext.junit)
        implementation(libs.retrofit)
        implementation(libs.retrofit.gson)
        implementation(libs.recyclerview)
        implementation(libs.work.runtime) // verificação periódica dos alertas
        implementation(libs.osmdroid)     // mapa do OpenStreetMap
        implementation(libs.recyclerview)
        implementation(libs.work.runtime)
        implementation(libs.osmdroid)
    }
}