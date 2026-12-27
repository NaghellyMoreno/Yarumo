# android/

App Android de Yarumo, en Kotlin con Jetpack Compose y Material 3.
El proyecto se crea en la tarea **T-10**. Por ahora esta carpeta solo tiene este archivo.

## Estructura prevista (sección 10)

```
android/
├── app/           # Pantallas por funcionalidad: feature/{pacientes,documentos,...}
├── core-domain/   # Kotlin puro: entidades, casos de uso, interfaces de repositorio
└── core-data/     # Room + SQLCipher, Supabase, sincronización
```

## Reglas clave

- Regla de dependencias: `presentación → dominio ← datos` (sección 5.2).
- `core-domain` no importa Android, Room, Supabase ni librerías de IA.
- Pocos módulos Gradle al inicio (ADR 0008).
- Textos de interfaz en `strings.xml`, en español de Colombia.
- Metas: Android 8.0 (API 26) o superior, APK < 40 MB, fluido con 2 GB de RAM.
- Las claves de Supabase van en `local.properties`, que está excluido por `.gitignore`.
