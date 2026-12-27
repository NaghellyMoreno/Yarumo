# Yarumo

> *"La salud de tu familia, desde la raíz."*

Yarumo es una aplicación Android, para uso de una familia, que centraliza la
información médica de uno o más pacientes. Organiza los documentos por
especialidad, funciona sin internet, sincroniza al recuperar conexión y usa IA
local (en un MacBook) para extraer datos y generar resúmenes que un familiar
confirma.

La IA de Yarumo **no diagnostica, no recomienda tratamientos ni dosis y no
calcula riesgos**. Todo dato propuesto por la IA requiere confirmación humana y
cita su fuente.

La especificación completa, fuente de verdad del proyecto, está en
[`docs/especificaciones.md`](docs/especificaciones.md).

## Componentes

| Componente | Tecnología | Carpeta |
|---|---|---|
| App Android | Kotlin + Jetpack Compose, Room + SQLCipher | [`android/`](android/) |
| Procesador IA en el Mac | Python 3.12 con `uv` (`yarumo_worker`) | [`worker/`](worker/) |
| Nube | Supabase gratuito (Postgres + RLS, Auth, Storage) | [`supabase/`](supabase/) |

## Estructura del repositorio

```
yarumo/
├── AGENTS.md            # Reglas para los asistentes de IA
├── CLAUDE.md            # Importa AGENTS.md para Claude Code
├── README.md
├── docs/
│   ├── especificaciones.md   # Fuente de verdad
│   ├── adr/                  # Decisiones de arquitectura
│   └── prompts/              # Prompts reutilizables
├── android/             # App Android (se crea en T-10)
├── worker/              # Procesador IA del Mac (se crea en T-03)
├── supabase/            # Migraciones, pruebas RLS y seed sintético (T-30)
└── datos-sinteticos/    # Informes y audios FICTICIOS para pruebas
```

## Cómo se trabaja

El desarrollo avanza por **tareas numeradas (`T-xx`)** definidas en la hoja de
ruta (sección 11 de las especificaciones).

1. Cada tarea cita su ID y las secciones de la especificación que implementa.
2. Se usa la plantilla [`docs/prompts/plantilla-tarea.md`](docs/prompts/plantilla-tarea.md)
   para pedir la tarea a un asistente de IA.
3. El asistente sigue [`AGENTS.md`](AGENTS.md), propone un plan y espera
   confirmación antes de escribir código.
4. Una tarea, una rama, un commit o PR. Cada tarea termina con pruebas.
5. Si algo contradice la especificación, gana la especificación. Para cambiarla
   se registra una decisión en [`docs/adr/`](docs/adr/).

## Privacidad

- Nunca se suben al repositorio ni a asistentes de IA datos médicos reales.
  Solo se usa [`datos-sinteticos/`](datos-sinteticos/).
- Las claves van en `local.properties` (Android) y en el Llavero de macOS,
  nunca en el repositorio. `.gitignore` las excluye.
