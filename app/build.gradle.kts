plugins {
    alias(libs.plugins.android.application)
}

// HM-07: o Firebase (serviço de disparo) só é ligado se o arquivo de configuração
// existir. Assim o projeto continua compilando para quem ainda não configurou.
// Como configurar: ver a seção "Notificações push" do README.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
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
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.recyclerview)
    implementation(libs.work.runtime) // verificação periódica dos alertas
    implementation(libs.osmdroid)     // mapa do OpenStreetMap
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging) // push vindo do serviço de disparo
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
