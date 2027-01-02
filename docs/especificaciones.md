# Yarumo — Especificaciones del proyecto

> *"La salud de tu familia, desde la raíz."*

> Documento fuente de verdad para el desarrollo con asistentes de IA (vibe coding).
> Versión 1.1 · 27 de diciembre de 2026 · Autor: estudiante de Ingeniería en Sistemas y Computación, Universidad de Caldas.

| Dato | Valor |
|---|---|
| Nombre | Yarumo (árbol típico del Eje Cafetero; evoca raíces y árbol familiar) |
| Repositorio | `yarumo` |
| Paquete Android | `com.<tuusuario>.yarumo` |
| Procesador del Mac | paquete Python `yarumo_worker` |
| Proyecto Supabase | `yarumo` |

---

## 0. Cómo usar este documento

- Este archivo vive en `docs/especificaciones.md` dentro del repositorio.
- Toda tarea para un asistente de IA debe citar la sección y el ID de tarea (`T-xx`) que implementa.
- Si el asistente propone algo que contradice este documento, **gana el documento**. Para cambiarlo, se registra una decisión en `docs/adr/`.
- Las secciones marcadas con **[DECIDIR EN ETAPA 0]** se cierran con pruebas reales, no por opinión.

---

## 1. Visión

Aplicación Android, para uso de una familia, que centraliza la información médica de uno o más pacientes. Organiza los documentos por especialidad, funciona sin internet, sincroniza al recuperar conexión y usa IA local para extraer datos y generar resúmenes que un familiar confirma.

### 1.1 Alcance inicial
- 2 pacientes, sin parentesco entre sí.
- 3 a 4 familiares con acceso.
- Solo Android. Sin iPhone.
- Presupuesto mensual: **0**.
- Documentos: principalmente informes en PDF y fotos. Sin imágenes DICOM.

### 1.2 Fuera de alcance (por ahora)
- iPhone y versión web.
- Visor DICOM.
- Publicación en Google Play.
- Uso por personas ajenas a la familia.
- Diagnóstico, cálculo de riesgo, sugerencia de dosis o interpretación de imágenes por IA.

### 1.3 Preparado para crecer
- Más pacientes y familiares sin cambiar el modelo de datos.
- Cambiar Supabase gratuito por un plan pago, o la IA local por un servicio en la nube, **cambiando solo adaptadores**.
- Kotlin Multiplatform como camino futuro a iPhone.

---

## 2. Usuarios y roles

| Rol | Ver | Agregar y editar | Confirmar datos de IA | Invitar, cambiar roles, eliminar |
|---|---|---|---|---|
| Administrador | Sí | Sí | Sí | Sí |
| Colaborador | Sí | Sí | Sí | No |
| Lector | Sí | No | No | No |

- El acceso se concede **por paciente**, no por cuenta.
- Un documento o antecedente marcado como **privado** solo lo ven los administradores de ese paciente.
- Todo acceso puede revocarse.

---

## 3. Requisitos funcionales

### RF-01 Pacientes y personas
- La cuenta pertenece a un **grupo familiar** que contiene **personas**.
- Una persona puede ser paciente (`es_paciente = true`) o solo pariente.
- Selector de paciente en la pantalla inicial.

### RF-02 Especialidades
Catálogo inicial, igual para todos los grupos:
1. Medicina Interna
2. Medicina de Urgencias
3. Neurología
4. Cardiología
5. Endocrinología
6. Neumología
7. Oftalmología
8. Radiología e Imágenes Diagnósticas
9. General / Otras

Cada grupo adapta el catálogo sin cambiar código y sin afectar a los demás (ADR 010):
- Las especialidades iniciales son **globales** y de solo lectura. El administrador del grupo puede cambiarles el nombre visible y el orden, u ocultarlas; el cambio vale solo para su grupo.
- El administrador del grupo también puede crear especialidades **propias**, que solo ve su grupo.
- Las especialidades no se borran, se ocultan. Lo que ya tienen se conserva. "General / Otras" no se puede ocultar.

Cada especialidad muestra su resumen, sus documentos, sus pendientes y sus antecedentes familiares relacionados.

### RF-03 Documentos (PDF y fotos)
- Agregar desde: cámara, galería, selector de archivos y "Compartir con" desde otras apps.
- Máximo 3 toques para agregar un documento.
- Metadatos: paciente, especialidad, tipo, fecha del documento, título, privado sí/no.
- Tipos: radiografía, tomografía, resonancia, ecografía, laboratorio, consulta, fórmula médica, orden, procedimiento, epicrisis, otro.
- Fotos de documentos: recorte y compresión (JPEG ~85 %, lado mayor 2000 px).
- PDF: se guardan sin modificar. Límite por archivo: 50 MB (límite del plan gratuito de Supabase).
- Estado visible por archivo: `guardado_local` → `subiendo` → `en_cola_ia` → `procesando` → `por_confirmar` → `listo` | `error`.

### RF-04 Grabaciones de audio
- Grabar, pausar y reanudar. Funciona sin internet y con la pantalla apagada (servicio en primer plano).
- Formato: AAC mono 16 kHz, ~24 kbps (≈ 11 MB por hora).
- Antes de grabar, aviso: "Pide permiso al médico antes de grabar la consulta".
- La transcripción y la extracción ocurren en el procesador del Mac (RF-08).

### RF-05 Imágenes y archivos
- Galería de informes y fotos con filtros por tipo, especialidad, fecha y parte del cuerpo.
- Búsqueda por texto (título, tipo y texto extraído).
- Miniaturas locales. Los originales se descargan al abrirlos.

### RF-06 Pendientes
- Tipos: examen, consulta, cita, procedimiento, medicamento por reclamar.
- Campos: título, tipo, especialidad, fecha y hora (la hora es opcional, ADR 011), lugar, notas, estado (`pendiente`, `realizado`, `cancelado`), documento de origen.
- Recordatorios locales que funcionan sin internet.
- Pueden crearse a mano o proponerse desde una extracción de IA (requiere confirmación).

### RF-07 Resúmenes
- **Resumen general** del paciente: alergias, medicamentos actuales, diagnósticos activos, últimos procedimientos, próxima cita y antecedentes familiares destacados.
- **Resumen por especialidad.**
- Los "últimos procedimientos" y los "pendientes" se calculan con consultas a la base de datos, **no con IA**.
- La IA solo redacta texto a partir de **datos confirmados**.
- Cada afirmación del resumen enlaza al documento, página o minuto de audio de origen.
- Aviso fijo: "Este resumen orienta a la familia. Ante el médico vale el documento original".

### RF-08 Agente de IA (procesador en el Mac)
1. Toma trabajos de la cola (`trabajos_ia`).
2. PDF digital: extrae el texto. PDF escaneado o foto: OCR.
3. Audio: transcripción con marcas de tiempo.
4. Propone: especialidad, tipo, fecha, diagnósticos, medicamentos, resultados, procedimientos, pendientes y antecedentes familiares.
5. Guarda las propuestas como `extracciones` en estado `propuesto`.
6. Un familiar las confirma, corrige o rechaza en la app, viendo el original al lado.
7. Con datos confirmados, regenera los resúmenes afectados.

**Reglas obligatorias del agente**
- Nunca inventa datos. Lo dudoso se marca `por_verificar`; lo ilegible, `no_legible`.
- Toda extracción incluye su fuente (página y fragmento, o segundo del audio).
- No diagnostica, no recomienda tratamientos ni dosis, no calcula riesgos.
- En radiología, resume **el informe del radiólogo**; no interpreta imágenes.

### RF-09 Antecedentes familiares
- Se asocian a una **persona**, no a un paciente.
- Campos: condición, código CIE-10 (opcional), edad al diagnóstico, especialidad, si fue causa de muerte, fuente (`documento` | `relato_familiar`), privado sí/no, notas.
- Se muestran en la especialidad correspondiente y como franja en el resumen general (ej.: "Padre: infarto a los 52").
- La app **no** estima riesgos a partir de ellos.

### RF-10 Árbol genealógico
- Modelo de grafo: personas + filiaciones (progenitor → hijo) + parejas.
- Los parentescos (abuelo, tío, primo) **se calculan**, no se guardan.
- Pacientes sin relación aparecen como ramas separadas. Si se agrega una persona que las une, el árbol se conecta solo.
- Vista con notación simplificada de pedigrí: cuadrado (masculino), círculo (femenino), rombo (no especificado), tachado (fallecido), relleno (tiene la condición filtrada).
- Filtro por especialidad o condición.
- Por defecto: 3 generaciones hacia arriba y 1 hacia abajo del paciente elegido. Zoom y desplazamiento.
- Dibujado con `Canvas` de Compose, sin librerías externas, y funciona sin internet.

### RF-11 Familia y accesos
- Invitación por enlace o código de un solo uso, con vencimiento de 72 horas.
- Asignación de rol por paciente.
- Revocar accesos.
- Registro de auditoría: quién vio, creó, editó o eliminó qué, y cuándo.

### RF-12 Sin conexión y sincronización
- La app **siempre** lee y escribe en la base local.
- Cola de salida (outbox) para cambios y cola de subida para archivos.
- Sincroniza automáticamente al haber red. Opción "solo wifi" para archivos.
- Indicador global: "Todo sincronizado" / "N cambios pendientes" / "Sin conexión".

### RF-13 Seguridad local
- Bloqueo con PIN o huella al abrir la app y tras 5 minutos en segundo plano.
- Base local cifrada.
- Captura de pantalla bloqueada en pantallas con datos médicos (configurable).

### RF-14 Copias de seguridad
- El procesador del Mac exporta semanalmente la base y los archivos, cifrados, a una carpeta local.
- Instrucción documentada para copiar esa carpeta a un disco externo o USB.
- Procedimiento de restauración probado al menos una vez antes de usar la app con datos reales.

---

## 4. Requisitos no funcionales

| ID | Requisito | Meta |
|---|---|---|
| RNF-01 | Versión mínima | Android 8.0 (API 26) |
| RNF-02 | Memoria del dispositivo | Funciona fluido con 2 GB de RAM |
| RNF-03 | Tamaño del APK | < 40 MB (R8, recursos reducidos, APK por arquitectura) |
| RNF-04 | Arranque en frío | < 3 s en un equipo de 2 GB |
| RNF-05 | Almacenamiento local | Límite configurable para originales en caché (por defecto 200 MB) |
| RNF-06 | Integridad | Cero archivos perdidos tras cortes de red, cierre forzado o reinicio |
| RNF-07 | Regla de borrado | Nunca se borra un archivo local que no esté confirmado en el servidor |
| RNF-08 | Trazabilidad | Ningún dato de un resumen sin su fuente |
| RNF-09 | Accesibilidad | Textos escalables, contraste AA, botones ≥ 48 dp |
| RNF-10 | Idioma | Español (Colombia). Textos en `strings.xml` desde el inicio |
| RNF-11 | Batería | La sincronización usa WorkManager con restricciones de red y batería |

---

## 5. Arquitectura

### 5.1 Vista general

```
Celulares Android (Kotlin)          Supabase (plan gratuito)         MacBook (Python)
──────────────────────────          ────────────────────────         ────────────────
UI (Compose)                        Postgres + RLS                    Procesador IA
   ↓                                Auth                              - OCR
Casos de uso (dominio)              Storage (archivos)                - Transcripción
   ↓                                Tabla trabajos_ia (cola)          - Extracción
Repositorios                                                          - Resúmenes
   ↓            ←── sincronización ──→                ←── consulta la cola ──→
Room + SQLCipher                                                      Copias de seguridad
Outbox + cola de archivos
```

### 5.2 Arquitectura limpia

**Regla de dependencias:** `presentación → dominio ← datos`. El dominio no conoce Android, Room, Supabase ni modelos de IA.

| Capa | Contenido | Puede depender de |
|---|---|---|
| Dominio | Entidades, objetos de valor, casos de uso, interfaces de repositorio | Nada externo (Kotlin puro) |
| Datos | Room, Supabase, archivos, sincronización, implementaciones de repositorios | Dominio |
| Presentación | Pantallas Compose, ViewModels, navegación | Dominio |

En el procesador Python se aplica lo mismo: `dominio`, `aplicacion` (casos de uso), `infraestructura` (adaptadores).

### 5.3 Decisiones de arquitectura (ADR)

| ADR | Decisión | Motivo |
|---|---|---|
| 001 | Kotlin + Jetpack Compose | Solo Android; acceso directo a grabación, WorkManager y Keystore; APK liviano |
| 002 | Supabase gratuito como único proveedor en la nube | Postgres estándar, Auth, Storage y RLS sin servidor propio |
| 003 | Sincronización propia (outbox + cursor) en lugar de PowerSync | El plan gratuito de PowerSync se desactiva tras una semana sin uso; el volumen es pequeño |
| 004 | IA local en el Mac | Presupuesto 0 y privacidad; sin datos médicos en servicios gratuitos que puedan usarlos para entrenamiento |
| 005 | Grafo de personas para antecedentes y árbol | Evita duplicar parientes y permite unir ramas |
| 006 | Monolito modular | Microservicios serían un costo sin beneficio a esta escala |
| 007 | Cifrado de extremo a extremo: **aplazado** | Complica compartir entre familiares; se protege con TLS, RLS, cifrado del proveedor y cifrado local |
| 008 | Pocos módulos Gradle al inicio | El Mac de 8 GB compila más rápido; se separan módulos cuando duela |
| 009 | *Reservado: modelos de IA (T-07)* | |
| 010 | Especialidades por grupo: globales de solo lectura, propias y ajustes | Cada familia adapta su catálogo sin afectar a las demás |
| 011 | Pendientes de todo el día y recordatorios por celular | La hora es opcional; cada familiar elige sus avisos |

---

## 6. Stack tecnológico

### 6.1 App Android
| Necesidad | Elección |
|---|---|
| Lenguaje | Kotlin 2.x |
| UI | Jetpack Compose + Material 3 |
| Navegación | Navigation Compose (rutas tipadas) |
| Inyección de dependencias | Hilt |
| Base local | Room + SQLCipher (`net.zetetic:sqlcipher-android`), clave en Android Keystore |
| Asincronía | Coroutines + Flow |
| Trabajo en segundo plano | WorkManager |
| Cliente de Supabase | `supabase-kt` (Auth, Postgrest, Storage) con motor OkHttp |
| Imágenes y miniaturas | Coil; `PdfRenderer` para la primera página de los PDF |
| Grabación | `MediaRecorder` en un servicio en primer plano |
| Biometría | `androidx.biometric` |
| Pruebas | JUnit 5, MockK, Turbine, pruebas de Room en memoria |
| Calidad | ktlint o detekt |

### 6.2 Procesador en el Mac
| Necesidad | Elección |
|---|---|
| Lenguaje | Python 3.12 con `uv` |
| Validación de esquemas | Pydantic v2 |
| Texto de PDF | `pypdf` o `pdfplumber` |
| OCR | `ocrmac` (Apple Vision) — **[DECIDIR EN ETAPA 0]** |
| Transcripción | `mlx-whisper` (modelo *small* o *turbo*) — **[DECIDIR EN ETAPA 0]** |
| Modelo de lenguaje | SDK de Python de Apple Foundation Models **o** `mlx-lm` con un modelo de ~4B a 4 bits — **[DECIDIR EN ETAPA 0]** |
| Adaptador opcional | Azure (créditos de estudiante) solo para comparar calidad en la etapa 0 |
| Cliente de Supabase | `supabase-py` |
| Programación de tareas | `launchd` (cada 15 minutos con el Mac encendido) |
| Secretos | Llavero de macOS (`keyring`) |
| Pruebas | `pytest` |

**Restricción de memoria (8 GB):** el procesador carga **un solo modelo a la vez** (primero Whisper, se libera, luego el modelo de lenguaje) y procesa los documentos largos por fragmentos.

### 6.3 Nube
- Supabase gratuito: 500 MB de base de datos, 1 GB de archivos, 50 MB por archivo, pausa tras 7 días de poca actividad y sin copias de seguridad automáticas.
- Mitigaciones: el procesador del Mac se conecta a diario; los audios se mueven al Mac tras transcribirse; las copias semanales (RF-14) son obligatorias.

### 6.4 Distribución
- APK firmado instalado directamente (sin Google Play).
- Registrar una cuenta gratuita de **distribución limitada** de Android Developer para cumplir la verificación de desarrolladores que se extiende globalmente en 2027.
- Compilación del APK con GitHub Actions (repositorio privado, GitHub Student Developer Pack).

---

## 7. Modelo de datos

Convenciones:
- Claves `uuid` generadas en el cliente (UUID v7).
- Todas las tablas sincronizables tienen `creado_en`, `actualizado_en`, `eliminado_en` (borrado lógico), `version` y `seq_servidor` (`bigserial`, asignado por un trigger en cada cambio).
- Nombres en español, `snake_case`.

### 7.1 Tablas

```sql
-- Grupo y personas
grupos_familiares (id, nombre)
perfiles          (id = auth.users.id, nombre_visible, grupo_id)
personas          (id, grupo_id, nombres, apellidos, sexo [m|f|x],
                   fecha_nacimiento, fallecido bool, fecha_fallecimiento,
                   es_paciente bool, notas)
filiaciones       (id, hijo_id → personas, progenitor_id → personas,
                   tipo [biologica|adoptiva])
parejas           (id, persona_a_id, persona_b_id, desde, hasta)

-- Accesos
accesos           (id, paciente_id → personas, usuario_id → perfiles,
                   rol [administrador|colaborador|lector], estado [activo|revocado])
invitaciones      (id, paciente_id, rol, codigo_hash, vence_en, usada_por, usada_en)

-- Catálogos
especialidades    (id, grupo_id NULL = global, nombre, orden, activa)
ajustes_especialidad (id, grupo_id, especialidad_id, nombre_visible NULL,
                   orden NULL, activa)  -- solo para las globales
tipos_documento   (id, nombre, es_imagen_diagnostica bool)

-- Contenido clínico
documentos        (id, paciente_id, especialidad_id, tipo_id, titulo,
                   fecha_documento, parte_cuerpo, ruta_archivo, mime,
                   tamano_bytes, sha256, texto_extraido, privado bool,
                   estado_proceso, creado_por)
grabaciones       (id, paciente_id, especialidad_id, titulo, fecha,
                   duracion_s, ruta_archivo, sha256, transcripcion jsonb,
                   estado_proceso, privado bool, creado_por)
extracciones      (id, paciente_id, origen_tipo [documento|grabacion],
                   origen_id, categoria [diagnostico|medicamento|resultado|
                   procedimiento|pendiente|alergia|antecedente_familiar|otro],
                   datos jsonb, fuente jsonb {pagina, fragmento, segundo},
                   confianza [alta|media|por_verificar|no_legible],
                   estado [propuesto|confirmado|corregido|rechazado],
                   revisado_por, revisado_en)
procedimientos    (id, paciente_id, especialidad_id, nombre, fecha,
                   lugar, resultado, extraccion_id, documento_id)
pendientes        (id, paciente_id, especialidad_id, tipo, titulo,
                   fecha_hora, todo_el_dia bool, lugar, notas, estado,
                   extraccion_id, documento_origen_id → documentos)
antecedentes      (id, persona_id, condicion, cie10, edad_diagnostico,
                   especialidad_id, causa_muerte bool,
                   fuente [documento|relato_familiar], documento_id,
                   privado bool, notas)
resumenes         (id, paciente_id, especialidad_id NULL = general,
                   contenido jsonb, basado_en uuid[], modelo, generado_en)

-- Operación
trabajos_ia       (id, tipo [ocr|transcripcion|extraccion|resumen],
                   objetivo_id, estado [pendiente|tomado|hecho|error],
                   intentos, error, tomado_en, terminado_en)
auditoria         (id, usuario_id, accion, entidad, entidad_id, en)
```

### 7.2 Seguridad a nivel de fila (RLS)
- Función `rol_en_paciente(paciente_id) → rol | null` basada en `accesos` activos del usuario autenticado.
- Lectura: cualquier rol; los registros con `privado = true` solo para `administrador`.
- Escritura: `colaborador` o `administrador`.
- Gestión de accesos e invitaciones: solo `administrador`.
- Especialidades: las globales son de solo lectura; las propias y los ajustes los ve su grupo y los escribe quien administra algún paciente del grupo (por revisar en T-35).
- `personas`, `filiaciones` y `antecedentes` de parientes: visibles si el usuario tiene acceso a algún paciente del mismo grupo; los privados solo para administradores.
- Storage: rutas `paciente/{paciente_id}/{archivo_id}` con políticas basadas en la misma función.
- La clave `service_role` **solo** existe en el Llavero del Mac. Nunca en la app ni en el repositorio.
- **Toda política RLS tiene pruebas automáticas** (`supabase/tests/`) que verifican lo permitido y lo prohibido para cada rol.

### 7.3 Esquema de extracción de un informe (salida del modelo)

```json
{
  "tipo_documento": "ecografia",
  "especialidad_sugerida": "Radiología e Imágenes Diagnósticas",
  "fecha_documento": "2026-11-03",
  "institucion": "texto o null",
  "medico": "texto o null",
  "hallazgos": [{"texto": "...", "fuente": {"pagina": 1, "fragmento": "..."}}],
  "conclusion": {"texto": "...", "fuente": {"pagina": 2, "fragmento": "..."}},
  "diagnosticos": [{"nombre": "...", "cie10": null, "confianza": "media", "fuente": {}}],
  "medicamentos": [{"nombre": "...", "indicacion_textual": "...", "fuente": {}}],
  "procedimientos": [{"nombre": "...", "fecha": null, "fuente": {}}],
  "pendientes": [{"tipo": "examen", "titulo": "...", "fecha": null, "fuente": {}}],
  "antecedentes_familiares": [{"parentesco_textual": "padre", "condicion": "...", "fuente": {}}],
  "campos_no_legibles": ["..."]
}
```

Pydantic valida la salida; si no es válida, se reintenta una vez y luego el trabajo pasa a `error`.

---

## 8. Sincronización

### 8.1 Subida de cambios
1. Cada escritura local guarda la fila y un registro en `outbox` dentro de la **misma transacción**.
2. Un `Worker` envía la outbox en orden, en lotes, mediante `upsert`.
3. Si el servidor responde con éxito, se borra el registro de la outbox.

### 8.2 Bajada de cambios
1. Se guarda localmente el último `seq_servidor` recibido por tabla.
2. Se piden las filas con `seq_servidor > cursor`, en lotes de 500.
3. Se aplican en una transacción y se actualiza el cursor.

### 8.3 Conflictos
- Documentos y grabaciones: **inmutables**. Solo cambian sus metadatos.
- Metadatos y demás filas: gana la `version` más alta; en empate, el `actualizado_en` del servidor.
- Extracciones confirmadas: no se sobrescriben; una corrección crea una versión nueva.
- Los resúmenes solo los escribe el procesador.

### 8.4 Archivos
- Cola de subida con estados persistentes y reintentos con espera exponencial.
- Subida reanudable para archivos grandes.
- Verificación por `sha256` antes de marcar como subido.
- Descarga bajo demanda y caché LRU respetando el límite de RNF-05.

### 8.5 Activación
- Al abrir la app, al recuperar red y cada 6 horas mediante WorkManager.

---

## 9. Pantallas

1. **Bloqueo** — PIN o huella.
2. **Inicio de sesión e invitación.**
3. **Selector de paciente.**
4. **Inicio del paciente** — resumen general, alertas, próximos pendientes y antecedentes destacados.
5. **Especialidades** — lista y detalle de cada una (resumen, documentos, pendientes, antecedentes).
6. **Agregar** — botón flotante: foto, PDF o audio.
7. **Revisión de extracciones** — original a la izquierda o arriba, datos propuestos al lado, con confirmar, corregir o rechazar.
8. **Imágenes y archivos** — galería con filtros y buscador.
9. **Pendientes** — lista por fecha y calendario simple.
10. **Antecedentes familiares** — lista por pariente y por especialidad.
11. **Árbol genealógico.**
12. **Familia y accesos.**
13. **Ajustes** — solo wifi, límite de caché, bloqueo, estado de sincronización.

---

## 10. Estructura del repositorio

```
yarumo/
├── AGENTS.md                  # Reglas para los asistentes de IA (ver sección 13)
├── README.md
├── docs/
│   ├── especificaciones.md    # Este documento
│   ├── adr/                   # Decisiones de arquitectura
│   └── prompts/               # Prompts reutilizables
├── android/
│   ├── app/                   # Pantallas por funcionalidad en paquetes
│   │   └── src/main/java/.../feature/{pacientes,documentos,...}
│   ├── core-domain/           # Kotlin puro: entidades, casos de uso, interfaces
│   └── core-data/             # Room, SQLCipher, Supabase, sincronización
├── worker/
│   ├── pyproject.toml
│   ├── src/yarumo_worker/{dominio,aplicacion,infraestructura}/
│   └── tests/
├── supabase/
│   ├── migrations/            # SQL versionado
│   ├── tests/                 # Pruebas de RLS
│   └── seed.sql               # Solo datos sintéticos
└── datos-sinteticos/          # Informes y audios FICTICIOS para pruebas
```

---

## 11. Hoja de ruta

Ritmo estimado: ~10 horas semanales. Total: **21 a 30 semanas**.
Cada tarea debe caber en una sesión de trabajo con un asistente y terminar con pruebas y un commit.

### Etapa 0 — Validación (1–2 semanas)
- **T-01** Crear repositorio privado, estructura de carpetas, `AGENTS.md` y este documento.
- **T-02** Generar 10 informes PDF y 2 audios **sintéticos** representativos.
- **T-03** Script de OCR y extracción de texto; medir calidad.
- **T-04** Script de transcripción; comparar modelos *small* y *turbo* en tiempo y errores.
- **T-05** Script de extracción con el esquema 7.3; comparar Apple Foundation Models, `mlx-lm` y (opcional) Azure.
- **T-06** Probar en privado con 3 informes reales en el Mac, sin subirlos a ningún servicio.
- **T-07** Escribir el ADR con los modelos elegidos.
- **Criterio de salida:** ≥ 90 % de campos clave correctos (fecha, tipo, conclusión) y cero datos inventados en las pruebas.

### Etapa 1 — App local (6–8 semanas)
- **T-10** Proyecto Android, Hilt, Compose, tema y navegación.
- **T-11** Dominio: entidades y casos de uso de personas, documentos, pendientes y antecedentes, con pruebas.
- **T-12** Room + SQLCipher, migraciones y DAO, con pruebas.
- **T-13** Bloqueo con PIN y huella.
- **T-14** Personas, pacientes, filiaciones y selector.
- **T-15** Agregar documentos (cámara, galería, archivos, compartir).
- **T-16** Especialidades y detalle.
- **T-17** Galería de imágenes y archivos con filtros y búsqueda.
- **T-18** Pendientes y recordatorios locales.
- **T-19** Antecedentes familiares (registro manual).
- **T-20** Pruebas en un celular real de gama baja; medir RNF-02, 03 y 04.

### Etapa 2 — Nube y familia (4–6 semanas)
- **T-30** Proyecto Supabase, migraciones del modelo 7.1.
- **T-31** Políticas RLS y sus pruebas automáticas.
- **T-32** Autenticación e invitaciones.
- **T-33** Outbox y bajada por cursor.
- **T-34** Cola de subida y descarga de archivos.
- **T-35** Pantalla de familia y accesos.
- **T-36** Auditoría.
- **T-37** Copias de seguridad desde el Mac y prueba de restauración.
- **T-38** Pruebas de caos: modo avión, cierre forzado y reinicio durante la subida.

### Etapa 3 — Audio (3–4 semanas)
- **T-40** Grabación en servicio en primer plano.
- **T-41** Subida de grabaciones.
- **T-42** Procesador: cola `trabajos_ia`, transcripción y retiro del audio de Supabase.
- **T-43** Visor de transcripción con salto al minuto.

### Etapa 4 — IA y resúmenes (4–6 semanas)
- **T-50** Procesador: OCR y extracción de documentos.
- **T-51** Pantalla de revisión de extracciones.
- **T-52** Creación de procedimientos, pendientes y antecedentes desde extracciones confirmadas.
- **T-53** Resúmenes por especialidad y general, con enlaces a la fuente.
- **T-54** `launchd` y monitoreo básico del procesador.

### Etapa 5 — Árbol genealógico (2–3 semanas)
- **T-60** Cálculo de parentescos sobre el grafo, con pruebas.
- **T-61** Algoritmo de distribución por generaciones.
- **T-62** Dibujo en `Canvas`, zoom y desplazamiento.
- **T-63** Filtros por especialidad o condición.

### Etapa 6 — Uso familiar (2–3 semanas)
- **T-70** Revisión de seguridad (checklist sección 14).
- **T-71** Registro como desarrollador de distribución limitada, APK firmado y GitHub Actions.
- **T-72** Instalación en los celulares de la familia y prueba guiada.
- **T-73** Carga de los documentos reales.

---

## 12. Criterios de aceptación globales

- Instalación < 40 MB y arranque < 3 s en un celular de 2 GB.
- Todas las funciones de consulta y registro funcionan en modo avión.
- Cero archivos perdidos en las pruebas de T-38.
- Ningún dato aparece en un resumen sin estar confirmado y sin fuente.
- Las pruebas de RLS demuestran que un lector no puede escribir y que nadie ve pacientes sin acceso.
- La restauración desde copia de seguridad funciona.

---

## 13. Guía de vibe coding

### 13.1 Herramientas disponibles

| Herramienta | Disponible hasta | Mejor uso |
|---|---|---|
| Claude Pro | 3 de enero de 2027 | **Aprovechar esta semana:** esqueleto del proyecto, migraciones SQL, políticas RLS y sus pruebas, motor de sincronización, esqueleto del procesador |
| Copilot Student | Mientras seas estudiante | Desarrollo diario dentro del editor: completar código, pruebas, refactorizaciones pequeñas |
| Gemini Pro | ~diciembre de 2027 | Revisar el repositorio completo contra este documento, explicar errores, segunda opinión en diseño |

**Prioridades para la semana de Claude Pro (hasta el 3 de enero):**
1. T-01, T-02 y los scripts de la etapa 0.
2. T-30 y T-31 completas (esquema, RLS y pruebas).
3. Diseño y código base de T-33 y T-34 (sincronización).
4. Esqueleto del proyecto Android con la arquitectura de capas (T-10, T-11, T-12).

Son las partes más difíciles de corregir después; el resto puede hacerse con Copilot y Gemini.

### 13.2 Privacidad con asistentes de IA
- **Nunca** pegues ni subas informes, audios, nombres o datos reales de tu familia a ningún asistente. Usa solo `datos-sinteticos/`.
- Revisa la configuración de actividad y uso de datos de cada herramienta y desactiva el uso de tus conversaciones para mejorar modelos donde exista esa opción.
- No guardes datos médicos en cuentas institucionales de la universidad.
- Las claves de Supabase van en `local.properties` (Android) y en el Llavero (Mac), ambos fuera del repositorio. `.gitignore` las excluye desde el primer commit.

### 13.3 Reglas para el asistente (contenido de `AGENTS.md`)

```markdown
# Reglas del proyecto Yarumo

1. Lee docs/especificaciones.md antes de cualquier cambio. Es la fuente de verdad.
2. Implementa solo la tarea T-xx indicada. No agregues funciones no pedidas.
3. Respeta la arquitectura limpia: el módulo core-domain no importa Android,
   Room, Supabase ni librerías de IA.
4. Todo cambio de esquema se hace con una migración nueva. Nunca edites
   migraciones ya aplicadas.
5. Toda política RLS nueva lleva pruebas de lo permitido y lo prohibido.
6. Escribe pruebas para cada caso de uso y cada DAO.
7. Textos de interfaz en strings.xml, en español de Colombia.
8. No agregues dependencias sin justificar su tamaño y su necesidad.
   Objetivo: APK < 40 MB y fluido con 2 GB de RAM.
9. Nunca borres un archivo local que no esté confirmado en el servidor.
10. Nunca uses datos reales. Solo datos-sinteticos/.
11. El agente de IA nunca inventa datos, nunca diagnostica y siempre cita la fuente.
12. Al terminar: resume los cambios, cómo probarlos y qué quedó pendiente.
```

### 13.4 Plantilla de prompt por tarea

```text
Contexto: proyecto Yarumo. Lee AGENTS.md y docs/especificaciones.md.
Tarea: T-xx — <nombre>.
Secciones relevantes: <RF-xx, 7.x, 8.x>.
Entregables: <archivos esperados>.
Criterios de aceptación: <lista>.
Restricciones: no modifiques archivos fuera de <carpetas>.
Primero propón un plan breve; espera mi confirmación antes de escribir código.
```

### 13.5 Disciplina de trabajo
- Una tarea, una rama, un commit o PR. Revisa el diff antes de aceptarlo.
- Ejecuta las pruebas después de cada cambio del asistente.
- Revisa a mano, siempre: políticas RLS, manejo de claves, borrado de archivos y migraciones.
- Si el asistente da vueltas sin resolver un error, detente, reduce el problema y empieza una conversación nueva con el contexto mínimo.
- Al cerrar cada etapa, pide a Gemini una revisión completa del repositorio contra este documento.

---

## 14. Checklist de seguridad (T-70)

- [ ] Ninguna clave en el repositorio ni en el APK (`service_role` solo en el Mac).
- [ ] RLS activo en todas las tablas y pruebas en verde.
- [ ] Base local cifrada y clave en Android Keystore.
- [ ] Bloqueo con PIN o huella activo.
- [ ] Documentos privados invisibles para colaboradores y lectores.
- [ ] Auditoría registrando accesos y cambios.
- [ ] Copias de seguridad cifradas y restauración probada.
- [ ] Ningún dato médico en registros de depuración (`Log`, `print`).
- [ ] Consentimiento de cada paciente adulto para registrar su información.

---

## 15. Riesgos

| Riesgo | Impacto | Mitigación |
|---|---|---|
| El modelo local se equivoca | Datos erróneos en resúmenes | Confirmación humana obligatoria y fuente en cada dato |
| Mac apagado o dañado | No hay análisis ni respaldo | La app funciona sin IA; copia extra en disco externo |
| Pausa del proyecto Supabase | Sin sincronización | Conexión diaria del procesador; la app sigue en local; reactivación manual |
| Se llena 1 GB de archivos | No se pueden subir más | Audios al Mac tras transcribir; compresión de fotos; plan pago si crece |
| Fin de Claude Pro | Menos ayuda en tareas complejas | Hacer las partes difíciles antes del 3 de enero |
| Fin del estado de estudiante | Pérdida de Copilot y créditos | Ninguna pieza de la app depende de ellas |
| Uso fuera del ámbito familiar | Obligaciones de la Ley 1581 de 2012 | Revisión legal antes de abrir la app a terceros |

---

## 16. Glosario

- **Outbox:** tabla local con los cambios pendientes de enviar al servidor.
- **Cursor de sincronización:** último número de secuencia recibido del servidor.
- **RLS:** seguridad a nivel de fila de Postgres; decide qué filas ve y modifica cada usuario.
- **Extracción:** dato propuesto por la IA a partir de un documento o audio, pendiente de confirmar.
- **Pedigrí:** diagrama clínico de un árbol familiar que marca quién tiene cada condición.
- **Datos sintéticos:** documentos y audios inventados, con formato realista, para desarrollar y probar sin exponer datos reales.
