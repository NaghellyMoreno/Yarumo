// Capa de datos (sección 5.2). Room llega en T-12 y Supabase en la etapa 2.
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.naghellymoreno.yarumo.data"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core-domain"))
}
