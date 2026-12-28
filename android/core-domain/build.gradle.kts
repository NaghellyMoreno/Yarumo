import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Dominio en Kotlin puro (sección 5.2): no depende de Android ni de otros módulos.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        // Evita usar API de un JDK más nuevo que el objetivo.
        freeCompilerArgs.add("-Xjdk-release=17")
    }
}

// Dobles del bloqueo que también usan las pruebas de los ViewModel en :app.
sourceSets.test {
    kotlin.srcDir("src/testCompartido/kotlin")
}

dependencies {
    // Única dependencia permitida: Flow forma parte de las interfaces de repositorio.
    api(libs.kotlinx.coroutines.core)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}
