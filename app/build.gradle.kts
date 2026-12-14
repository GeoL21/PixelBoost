plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "co.geol.pixelboost"
    compileSdk = 36

    defaultConfig {
        applicationId = "co.geol.pixelboost"
        minSdk = 30 // El emparejamiento por depuración inalámbrica existe desde Android 11
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    // Si el repositorio tiene los secretos de firma, se usa esa clave fija (las versiones
    // nuevas se instalan encima). Si no, se firma con la clave de depuración del compilador.
    val firma = System.getenv("FIRMA_ARCHIVO")
    signingConfigs {
        if (firma != null) create("fija") {
            storeFile = file(firma)
            storePassword = System.getenv("FIRMA_CLAVE")
            keyAlias = System.getenv("FIRMA_ALIAS")
            keyPassword = System.getenv("FIRMA_CLAVE")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("fija") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    packaging {
        resources.excludes += setOf("META-INF/versions/9/OSGI-INF/MANIFEST.MF", "META-INF/DEPENDENCIES")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // ADB inalámbrico desde el propio teléfono (emparejar + conectar + shell)
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1")
    implementation("org.conscrypt:conscrypt-android:2.5.3")
    // Certificado X.509 del cliente ADB (misma variante de BouncyCastle que usa libadb)
    implementation("org.bouncycastle:bcpkix-jdk15to18:1.81")
}
