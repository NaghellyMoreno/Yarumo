# android/

App Android de Yarumo, en Kotlin con Jetpack Compose y Material 3.
Por ahora (T-10) tiene el tema, la navegación y pantallas vacías.

## Estructura

```
android/
├── app/           # Presentación: tema, navegación y pantallas en feature/<funcionalidad>
├── core-domain/   # Kotlin puro: entidades, reglas de acceso, casos de uso e interfaces de repositorio
└── core-data/     # Room + SQLCipher (T-12), Supabase y sincronización (etapa 2)
```

Regla de dependencias (sección 5.2): `presentación → dominio ← datos`.

- `:app` depende de `:core-domain` y `:core-data`; `:core-domain` no depende de nadie.
- `:app` conoce `:core-data` solo para que Hilt conecte las implementaciones. Las pantallas usan el dominio.

## Requisitos

- Android Studio, o JDK 17 o superior.
- En el SDK Manager: **Android SDK Platform 37.0** y **Build-Tools 36.0.0**.
- Gradle no se instala aparte: lo descarga `./gradlew`.

Si aparece `SDK location not found`, abre la carpeta `android/` en Android Studio o crea
`android/local.properties` con esta línea. Git ignora ese archivo:

```properties
sdk.dir=/Users/<tu_usuario>/Library/Android/sdk
```

## Compilar y probar

Desde la carpeta `android/`:

```bash
./gradlew :core-domain:test :app:testDebugUnitTest assembleDebug
```

El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

Para generar el APK release, reducido con R8:

```bash
./gradlew :app:assembleRelease
```

Queda en `app/build/outputs/apk/release/app-release-unsigned.apk`. Está **sin firmar**,
así que no se puede instalar todavía.

## Instalar en el celular

1. En el celular, abre **Ajustes → Acerca del teléfono** y toca 7 veces el número de compilación
   (en Xiaomi, Redmi y POCO, la **versión del sistema operativo**).
2. En **Opciones de desarrollador**, activa **Depuración por USB**. En Xiaomi, Redmi y POCO activa también
   **Instalar vía USB**.
3. Conecta el celular por USB y acepta el permiso que aparece en la pantalla.
4. Instala la app:

```bash
./gradlew :app:installDebug
```

Para ver si el Mac reconoce el celular:

```bash
~/Library/Android/sdk/platform-tools/adb devices
```

## Versiones

Todas están en `gradle/libs.versions.toml`. Conviene subirlas juntas y con cuidado:

- **Kotlin 2.4.21**, no 2.5.0: Hilt 2.61 y KSP 2.3.16 no declaran soporte para 2.5.
- **AGP 9.3.3 y Gradle 9.7.0**: siguen el rango documentado para Kotlin 2.4.21
  (AGP hasta 9.3.1, de la que 9.3.3 es un parche, y Gradle hasta 9.7.0).
- **Compose BOM 2026.09.00**: los siguientes exigen compilar con el SDK 37.1.

## Reglas clave

- `core-domain` no importa Android, Room, Supabase ni librerías de IA.
- Textos de interfaz en `strings.xml`, en español de Colombia.
- Metas: Android 8.0 (API 26) o superior, APK < 40 MB, fluido con 2 GB de RAM.
- Las claves de Supabase irán en `local.properties`, que está excluido por `.gitignore`.
