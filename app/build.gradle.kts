plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.estia.kiosk"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.estia.kiosk"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    // Firma fija de ESTIA Lock: con la misma llave, cada versión nueva se instala ENCIMA de la anterior
    // sin borrar PIN ni configuración. La llave NO está en el repositorio: llega por variables de entorno
    // (secretos de GitHub). Si no existen (compilación local), se usa la firma de depuración normal.
    val ksPath = System.getenv("ESTIA_KEYSTORE_PATH")
    val ksPass = System.getenv("ESTIA_KEYSTORE_PASS")
    if (!ksPath.isNullOrBlank() && !ksPass.isNullOrBlank() && file(ksPath).exists()) {
        signingConfigs {
            create("estia") {
                storeFile = file(ksPath)
                storePassword = ksPass
                keyAlias = "estialock"
                keyPassword = ksPass
            }
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("estia")?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = false
            signingConfigs.findByName("estia")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// Sin dependencias externas: solo APIs del framework de Android.
