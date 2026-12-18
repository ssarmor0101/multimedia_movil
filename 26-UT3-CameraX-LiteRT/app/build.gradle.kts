// Fichero de compilación del módulo "app" (la aplicación en sí).
plugins {
    // Plugin de Android para aplicaciones. Desde AGP 9 incluye el soporte de Kotlin.
    alias(libs.plugins.android.application)
    // Plugin del compilador de Jetpack Compose (transforma las funciones @Composable)
    alias(libs.plugins.kotlin.compose)
}

android {
    // Espacio de nombres: paquete en el que se genera la clase R (R.raw.xxx, R.string.xxx...)
    namespace = "com.alanturing.camerax_tflite"

    // compileSdk: versión de la API de Android con la que se COMPILA el código.
    // Conviene que sea la más reciente para disponer de todas las APIs y avisos.
    // Desde Android 16 existen versiones "menores" de la API (36.1, 37.1...): las bibliotecas
    // de Compose actuales exigen compilar contra la 37.1, que se indica así:
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        // Identificador único de la app en el dispositivo y en Google Play
        applicationId = "com.alanturing.camerax_tflite"
        // minSdk: versión mínima de Android en la que se puede instalar la app.
        // Android 8.0 (API 26) cubre prácticamente todos los móviles en uso.
        minSdk = 26
        // targetSdk: versión de Android para la que se ha probado la app. El sistema activa
        // los cambios de comportamiento de cada versión solo si targetSdk es igual o superior.
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // Si fuese true, R8 reduciría y ofuscaría el código de la versión de publicación
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        // Versión de Java del bytecode generado. Con AGP 9 Kotlin toma este mismo valor
        // (ya no existe el bloque `kotlinOptions { jvmTarget = ... }`).
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        // Activa Jetpack Compose en este módulo
        compose = true
    }
    packaging {
        jniLibs {
            // LiteRT incluye bibliotecas nativas (.so, código C++ compilado). Con el empaquetado
            // "legacy" se guardan comprimidas en el APK (ocupa menos) y se extraen al instalar.
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    // platform(...) importa el BOM: las bibliotecas de Compose siguientes no necesitan versión
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // CameraX
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.compose)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.camera2)
    // Permisos en tiempo de ejecución desde Compose
    implementation(libs.accompanist.permissions)

    // LiteRT (TensorFlow Lite): ejecución del modelo de clasificación de imágenes
    implementation(libs.litert)

    // testImplementation: pruebas unitarias que se ejecutan en el ordenador (JVM)
    testImplementation(libs.junit)
    // androidTestImplementation: pruebas instrumentadas que se ejecutan en un dispositivo/emulador
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    // debugImplementation: solo se incluyen en la versión de depuración (vista previa de Compose...)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
