plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

// Code partagé par DecodeMe et SpotTheTrap : IA en ligne (Gemini), photo, documents, pub,
// anonymisation. Chaque appli garde son métier (fiche ou pièges) et ses écrans.
android {
    namespace = "com.faciligo.commun"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
        // Règles R8 appliquées d'office aux applis qui utilisent ce module.
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// En `api` : les deux applis s'en servent directement, une seule version à suivre.
dependencies {

    api("androidx.core:core-ktx:1.15.0")
    // Écran de démarrage : la même API d'Android 8 à 15 (sinon double écran sur Android 12+).
    api("androidx.core:core-splashscreen:1.0.1")
    api("androidx.appcompat:appcompat:1.7.0")
    api("com.google.android.material:material:1.12.0")
    api("androidx.constraintlayout:constraintlayout:2.2.0")
    api("androidx.activity:activity-ktx:1.10.1")
    api("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    api("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Appel HTTP direct à Gemini (pas de SDK Google Gen AI) : plus léger, et org.json est
    // fourni par Android.
    api("com.squareup.okhttp3:okhttp:4.12.0")

    // Lecture du texte d'une photo, sur le téléphone (modèle intégré, pas de téléchargement).
    api("com.google.mlkit:text-recognition:16.0.1")

    // Publicité (gratuit, pas d'abonnement) et consentement RGPD avant toute pub.
    api("com.google.android.gms:play-services-ads:23.6.0")
    api("com.google.android.ump:user-messaging-platform:4.0.0")

    // Préférences chiffrées : un document collé ne doit pas traîner en clair.
    api("androidx.security:security-crypto:1.1.0-alpha06")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
}
