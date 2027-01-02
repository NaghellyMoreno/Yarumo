# android/

App Android de Yarumo, en Kotlin con Jetpack Compose y Material 3.
Por ahora tiene la navegación (T-10), el dominio (T-11), la base local cifrada (T-12), el bloqueo con
PIN y huella (T-13), las personas, los pacientes y sus filiaciones (T-14), los documentos en PDF y
fotos (T-15), las especialidades con su detalle (T-16), la galería con filtros, búsqueda y visor (T-17),
y los pendientes con recordatorios (T-18). Las demás pantallas siguen vacías.

## Estructura

```
android/
├── app/           # Presentación: tema, navegación y pantallas en feature/<funcionalidad>
├── core-domain/   # Kotlin puro: entidades, reglas de acceso, casos de uso e interfaces de repositorio
└── core-data/     # Room + SQLCipher; Supabase y sincronización en la etapa 2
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
./gradlew :core-domain:test :core-data:testDebugUnitTest :app:testDebugUnitTest :app:testReleaseUnitTest assembleDebug
```

Hay un APK por arquitectura en `app/build/outputs/apk/debug/`: `arm64-v8a` para la mayoría de
celulares y `armeabi-v7a` para los de 32 bits. No hay APK para emuladores x86.

Las pruebas de la base se ejecutan en un celular conectado y desbloqueado. En Xiaomi, Redmi y POCO
hay que aceptar la instalación en la pantalla:

```bash
./gradlew :core-data:connectedDebugAndroidTest
```

Las pruebas de los formularios, del visor de PDF, del `FileProvider` y de los recordatorios también necesitan el celular. Estos comandos no desinstalan la app
ni borran sus datos, a diferencia de `:app:connectedDebugAndroidTest`:

```bash
./gradlew :app:installDebug :app:installDebugAndroidTest
```

```bash
~/Library/Android/sdk/platform-tools/adb shell am instrument -w com.naghellymoreno.yarumo.test/androidx.test.runner.AndroidJUnitRunner
```

Para generar el APK release, reducido con R8:

```bash
./gradlew :app:assembleRelease
```

Quedan en `app/build/outputs/apk/release/`, uno por arquitectura. Están **sin firmar**,
así que no se pueden instalar todavía.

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
- **Room 2.8.5**, no 3.0: Room 3 ya no usa `SupportSQLite`, la integración clásica de SQLCipher.
- **Compose BOM 2026.09.00**: los siguientes exigen compilar con el SDK 37.1.
- **Coil 3.6.3**, no 3.7.0: esa trae Compose 1.13, que también exige el SDK 37.1.

## Base local

- El esquema de cada versión se guarda en `core-data/schemas/` y va al repositorio. Todo cambio de
  esquema sube la versión de `YarumoDatabase` y agrega una migración con su prueba.
- La base está cifrada con SQLCipher. Su clave se genera en el celular y se guarda cifrada con una
  llave del Android Keystore. Si la clave se pierde, la app falla y no borra la base.
- Nunca se usa `fallbackToDestructiveMigration`. Si falta una migración o falla, la app se cierra con el
  error y los datos quedan como estaban; `MigracionesTest` lo comprueba.
- Los repositorios escriben con `EscrituraConOutbox`, que guarda la fila y su registro en `outbox`
  en la misma transacción.

## Bloqueo de la app

- `CapaBloqueo` cubre toda la app desde su propia ventana; el bloqueo no es una ruta de navegación.
  `ControlBloqueo` decide cuándo aparece, según el ciclo de vida de la app.
- Del PIN solo se guarda su hash (PBKDF2-HMAC-SHA256 con sal), cifrado con el Android Keystore.
  Las iteraciones se calibran en cada celular para tardar unos 300 ms. En depuración el mismo
  cálculo es varias veces más lento que en release.
- La espera por errores usa el tiempo desde el arranque: cambiar la hora no la acorta y reiniciar el
  celular la empieza de nuevo.
- Si el archivo de seguridad se daña, la app sigue bloqueada. No hay forma de saltarse el PIN; la
  recuperación con la cuenta llega en T-32.
- Las capturas salen en negro, también las de `adb`, salvo que se permitan en Ajustes.

Para medir cuánto tarda el PIN en el celular conectado, sin las demás pruebas:

```bash
./gradlew :core-data:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.naghellymoreno.yarumo.data.seguridad.TiempoVerificacionPinTest
```

## Personas y pacientes

- En el primer uso la app pide el nombre del grupo familiar. `AlmacenSesion` guarda en DataStore los ids
  del usuario local, del grupo y del último paciente elegido, sin nombres. Hasta T-32, el usuario local es
  administrador; en debug se puede cambiar en Ajustes.
- Crear una persona y vincularla son dos pasos: si el vínculo falla, la persona queda guardada y la app
  lo avisa.
- Al editar una fecha de nacimiento se vuelve a comprobar que cada progenitor sea mayor que su hijo.

## Documentos

- Se agregan con la cámara, el selector de fotos, el selector de PDF o "Compartir con", de a un archivo.
  La app no pide permisos de cámara ni de almacenamiento.
- Las fotos se enderezan, se reducen a 2000 px por el lado mayor y se guardan en JPEG al 85 %. El JPEG se
  crea desde los píxeles, así que no conserva la ubicación ni otros metadatos. Los PDF no se modifican.
- En `files/`, cada archivo se llama como el id de su documento: `capturas/` es lo que escribe la cámara,
  `borradores/` lo que falta guardar y `documentos/` lo definitivo. `ruta_archivo` es relativa a `files/`.
- Si la app se cierra antes de guardar, el borrador se ofrece al volver a abrirla. Solo se borra si se
  confirma "Descartar", y nunca si ya tiene documento.
- Las miniaturas van en la caché y se vuelven a crear si faltan. Un PDF con contraseña muestra un ícono.
- Los archivos están en el almacenamiento privado de la app, sin un cifrado propio como el de la base.
- Android 8 no puede leer fotos HEIC; la app lo avisa.

Para ver el tamaño, el tiempo y la memoria al procesar una foto, corre las pruebas de `:core-data` en el
celular y luego:

```bash
~/Library/Android/sdk/platform-tools/adb logcat -d -s T-15
```

## Galería, búsqueda y visor

- La búsqueda usa `documentos_fts`, un índice FTS4 sobre el título y el texto extraído, dentro de la misma
  base cifrada. No distingue tildes ni mayúsculas y busca por el comienzo de cada palabra. El nombre del tipo
  se compara aparte. Room mantiene el índice al día con triggers. Si algún día se usa `VACUUM`, después hay que
  reconstruirlo, porque se une por `rowid`.
- `texto_extraido` lo escribirá el procesador (T-50). Hasta entonces solo lo tienen los documentos de ejemplo.
- Los privados se excluyen en la consulta, también de las sugerencias de parte del cuerpo.
- La parte del cuerpo es opcional, solo se pide en imágenes diagnósticas y se guarda recortada. "Tórax" y
  "torax" cuentan como la misma.
- No se usa Paging: se esperan pocos cientos de documentos, la consulta no trae el texto extraído y la
  cuadrícula solo carga las miniaturas visibles.
- Coil solo lee archivos de la app: no lleva módulo de red ni caché en disco.
- El visor dibuja una página de PDF a la vez, del tamaño de la pantalla, y la vuelve a dibujar nítida al acercar.

## Compartir un documento

- Siempre pide confirmación. La otra app recibe permiso para leer solo ese archivo, y Android lo retira
  cuando ella se cierra.
- `res/xml/rutas_archivos.xml` solo permite `capturas/` y `documentos/`. `ProveedorArchivosTest` comprueba que
  la base, su clave, los borradores y las miniaturas no se puedan pedir.
- Al confirmar se guarda en `auditoria_por_enviar` quién compartió qué documento y cuándo, sin su contenido. Si
  no se puede registrar, no se comparte. T-36 debe enviar esa tabla. No va en la outbox porque el servidor aún
  no acepta eventos de la app, y uno rechazado detendría los demás cambios.

## Especialidades

- El catálogo combina las especialidades globales, los ajustes del grupo y las propias (ADR 0010). Solo un
  administrador ve "Gestionar especialidades".
- Los conteos y las listas son del paciente elegido. Los antecedentes son de toda la familia.

## Pendientes y recordatorios

- Los recordatorios son de cada celular: van en la tabla local `recordatorios` y no se sincronizan. También los
  puede activar un lector.
- Hay una sola alarma, la del próximo aviso. `ActualizarRecordatorios` muestra lo que ya tocaba y programa el
  siguiente, siempre a partir de la base. Se llama al sonar la alarma, al reiniciar, al cambiar la hora, al
  abrir la app y tras cada cambio en un pendiente.
- La notificación solo dice "Tienes un pendiente de salud". Sus botones abren la app, que pide el PIN y
  confirma antes de cambiar algo.
- Antes del primer desbloqueo tras reiniciar no se puede leer la base. Para avisar de todas formas se guarda la
  hora del próximo aviso, y nada más, en el almacenamiento protegido del dispositivo. En ese momento solo se
  conoce ese aviso: los siguientes se programan al desbloquear.
- Las alarmas son inexactas y el celular puede retrasarlas, a veces cerca de una hora si está en reposo.
  "Recordatorios puntuales", en Ajustes, agrega una exacta si se concede el permiso. Si se niega o se revoca,
  queda la inexacta.
- Si se fuerza la detención de la app, Android borra sus alarmas hasta que se vuelva a abrir.
- T-33 debe llamar a `RecordarPendientesRecibidos` con los pendientes de otros que lleguen por primera vez.

### Xiaomi, Redmi, POCO y otros fabricantes

HyperOS y MIUI suelen impedir que las apps arranquen solas, y entonces no hay avisos tras reiniciar hasta abrir
Yarumo. La app muestra una guía al activar un recordatorio. Los pasos son:

1. En **Seguridad → Inicio automático**, activa Yarumo.
2. En **Ajustes → Apps → Yarumo → Ahorro de batería**, elige **Sin restricciones**.

Los nombres cambian según la versión. En Huawei, Honor, Oppo, realme, OnePlus, vivo y Samsung hay opciones
parecidas en la batería de la app.

## Herramientas de prueba

Están en `app/src/debug`, con sus textos, y aparecen al final de Ajustes. En `app/src/release` su lugar está
vacío, y `:app:testReleaseUnitTest` comprueba que no existan y que el rol siempre sea administrador.

- **Ver la app como:** cambia el rol del usuario local.
- **Cargar datos de ejemplo:** crea un paciente FICTICIO con sus parientes, documentos, pendientes y
  antecedentes, y lo deja elegido. Repetirlo no duplica nada. Para quitarlo hay que borrar los datos de la app.
- **Cargar 50 documentos:** agrega a ese paciente 50 documentos FICTICIO, para probar la galería.

## Identidad visual

- La paleta está en `ui/theme/Color.kt`, para los temas claro y oscuro. `ContrasteTest` falla si un
  texto baja del contraste AA.
- El logo es vectorial: `logo_yarumo.xml` en `drawable/` y en `drawable-night/`. El ícono de la app lo
  reutiliza, y `logo_yarumo_monocromo.xml` sirve para los íconos temáticos.

## Reglas clave

- `core-domain` no importa Android, Room, Supabase ni librerías de IA.
- Textos de interfaz en `strings.xml`, en español de Colombia.
- Metas: Android 8.0 (API 26) o superior, APK < 40 MB, fluido con 2 GB de RAM.
- Las claves de Supabase irán en `local.properties`, que está excluido por `.gitignore`.
- Debug se conecta siempre a Yarumo-dev, nunca a Yarumo. Hoy la app no se conecta a ningún proyecto; la tarea
  que agregue la conexión debe incluir una prueba que lo compruebe.
