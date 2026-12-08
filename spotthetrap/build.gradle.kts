import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Clé Gemini de l'appli : jamais dans le code ni dans le dépôt (voir local.properties).
val localProperties = Properties().apply {
    val f = file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val geminiApiKey: String = localProperties.getProperty("GEMINI_API_KEY", "")

// Clé d'envoi au Play Store : dans keystore.properties, exclu du dépôt (comme ExplainMe).
// Sans ce fichier, seul le build de debug marche.
val signature = Properties().apply {
    val f = file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.faciligo.spotthetrap"
    compileSdk = 36

    defaultConfig {
        // Compte Faciligo : même nom pour le code (namespace) et pour le Play Store.
        applicationId = "com.faciligo.spotthetrap"
        minSdk = 26
        targetSdk = 36
        versionCode = 8
        versionName = "0.8"

        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
    }

    // Clé fixe : le conteneur de compilation est éphémère, donc le debug.keystore
    // généré par Gradle changeait à chaque build et Android refusait la mise à jour
    // sur place (voir Explique-moi, même problème).
    signingConfigs {
        getByName("debug") {
            storeFile = file("keystore/spotthetrap.jks")
            storePassword = "spotthetrap"
            keyAlias = "spotthetrap"
            keyPassword = "spotthetrap"
        }
        if (signature.isNotEmpty()) {
            create("release") {
                storeFile = file(signature.getProperty("storeFile"))
                storePassword = signature.getProperty("storePassword")
                keyAlias = signature.getProperty("keyAlias")
                keyPassword = signature.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Jamais la clé de debug pour le Play Store : sans keystore.properties, pas de release signée.
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/DEPENDENCIES",
                "META-INF/INDEX.LIST",
                "META-INF/versions/9/module-info.class",
                "META-INF/*.kotlin_module",
            )
        }
    }
}

// Kotlin 2.4 : kotlinOptions.jvmTarget est remplacé par la DSL compilerOptions.
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // Toutes les bibliothèques (IA en ligne, photo, pub…) viennent du module commun.
    implementation(project(":commun"))

    // Tests
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
