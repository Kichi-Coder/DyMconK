plugins {
    alias(libs.plugins.android.application)
    // Plugin de Google Services para Firebase
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.dymconk"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.dymconk"
        minSdk = 31
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Multidex para apps grandes
        multiDexEnabled = true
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // Dependencias básicas de Android
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // ===== FIREBASE DEPENDENCIES =====

    // Firebase BoM (Bill of Materials) - Gestiona las versiones automáticamente
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))

    // Firebase Authentication - Para login y registro
    implementation("com.google.firebase:firebase-auth")

    // Firebase Firestore - Base de datos en la nube
    implementation("com.google.firebase:firebase-firestore")

    // Firebase Analytics (Opcional pero recomendado)
    implementation("com.google.firebase:firebase-analytics")

    // ===== GOOGLE SIGN-IN (ESTA ES LA QUE TE FALTABA) =====
    implementation("com.google.android.gms:play-services-auth:21.2.0")

    // Multidex support para apps grandes
    implementation("androidx.multidex:multidex:2.0.1")

    implementation("androidx.core:core-splashscreen:1.0.1")
// O la versión más reciente
}