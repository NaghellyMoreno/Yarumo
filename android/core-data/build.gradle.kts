// Capa de datos (sección 5.2). Supabase llega en la etapa 2.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
}

android {
    namespace = "com.naghellymoreno.yarumo.data"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        testInstrumentationRunner = "com.naghellymoreno.yarumo.data.soporte.EjecutorPruebasHilt"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Modelos ficticios que usan las pruebas JVM y las del celular.
    sourceSets {
        listOf("test", "androidTest").forEach {
            getByName(it).kotlin.directories.add("src/testCompartido/kotlin")
        }
    }

    testOptions {
        unitTests.all { it.useJUnitPlatform() }
    }
}

room {
    // Los esquemas se versionan: con ellos se prueban las migraciones.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(project(":core-domain"))

    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.sqlcipher.android)
    // Configuración del bloqueo (T-13).
    implementation(libs.androidx.datastore.preferences)
    // Para la carga de la outbox. supabase-kt también la usará en la etapa 2.
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)

    // El ejecutor de pruebas de Android usa JUnit 4. Nada de esto llega al APK.
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)
}
