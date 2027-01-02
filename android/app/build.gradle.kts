import com.android.build.api.variant.HostTestBuilder

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.naghellymoreno.yarumo"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.naghellymoreno.yarumo"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        // La app solo está en español: descarta las traducciones de las librerías.
        localeFilters += "es"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    // Un APK por arquitectura (RNF-03): SQLCipher trae una librería nativa para cada una.
    // armeabi-v7a es para los celulares de 32 bits. Gradle lo aplica también a debug.
    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a")
            isUniversalApk = false
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Repositorios, almacenes y reloj falsos que comparte con las pruebas del dominio.
    sourceSets {
        listOf("test", "androidTest").forEach {
            getByName(it).kotlin.directories.add("../core-domain/src/testCompartido/kotlin")
        }
    }

    testOptions {
        unitTests.all { it.useJUnitPlatform() }
    }
}

// Android Gradle solo prueba debug. Las de release comprueban que no lleve herramientas de prueba.
androidComponents {
    beforeVariants(selector().withBuildType("release")) { variante ->
        variante.hostTests.getValue(HostTestBuilder.UNIT_TEST_TYPE).enable = true
    }
}

dependencies {
    implementation(project(":core-domain"))
    // Solo para que Hilt conecte las implementaciones; las pantallas usan el dominio.
    implementation(project(":core-data"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.androidx.hilt.viewmodel.compose)
    // Bloqueo (T-13): huella y detección del segundo plano.
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.lifecycle.process)

    // Miniaturas y visor de fotos (T-17). Sin módulo de red: solo lee archivos de la app.
    implementation(libs.coil.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testRuntimeOnly(libs.junit.platform.launcher)

    // Pruebas de Compose en el celular (T-14). El manifiesto agrega una actividad vacía solo a debug.
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
