# supabase/

Backend en la nube: Supabase gratuito (Postgres + RLS, Auth y Storage).
El esquema de la sección 7.1 se creó en la tarea **T-30**. Las políticas de acceso,
las invitaciones y la auditoría, en la tarea **T-31**.

## Estructura

```
supabase/
├── config.jsonc          # Configuración de la CLI
├── migrations/           # SQL versionado, en orden
├── tests/                # Pruebas pgTAP
│   └── soporte/          # Usuarios y datos ficticios que comparten las pruebas
├── ejecutar_pruebas.sh   # Corre las pruebas sin Docker
└── seed.sql              # Solo datos sintéticos
```

## Proyectos

| Proyecto | Uso | Ref |
|---|---|---|
| Yarumo-dev | Pruebas. Se puede borrar y recrear | `xigfsdrgzesdihvfukbc` |
| El real | Datos de la familia | No se escribe en ningún comando de esta guía |

Los comandos llevan siempre el ref de Yarumo-dev en `--remote=`. No uses `supabase link`:
con un proyecto enlazado, un `--remote` sin ref podría apuntar al equivocado.
Antes de confirmar, revisa que la CLI muestre ese ref.

Requisitos: CLI de Supabase 3.8 o posterior, `psql` y haber hecho `supabase login`.
Los comandos se corren desde la raíz del repositorio.

## Aplicar migraciones

Ver qué se aplicaría, sin cambiar nada:

```bash
supabase db push --remote=xigfsdrgzesdihvfukbc --dry-run
```

Aplicar las migraciones pendientes y los datos sintéticos:

```bash
supabase db push --remote=xigfsdrgzesdihvfukbc --include-seed
```

`--include-seed` es solo para Yarumo-dev. Los catálogos ya van en las migraciones.

## Correr las pruebas

El script pide el host y la contraseña de la base, y no los guarda. El host está en el panel
de Yarumo-dev, en **Connect → Session pooler**, y termina en `.pooler.supabase.com`.

```bash
./supabase/ejecutar_pruebas.sh
```

Cada archivo corre en una transacción que se revierte: no deja datos ni la extensión
`pgtap`. Las pruebas no dependen de `seed.sql`.

Con Docker existe también `supabase test db --remote=xigfsdrgzesdihvfukbc`, pero según su
documentación corre las pruebas en un contenedor. Por eso aquí se usa `psql`.

## Reiniciar la base de pruebas desde cero

**Borra todos los datos de Yarumo-dev y no se puede deshacer.** Vuelve a aplicar las
migraciones y la semilla:

```bash
supabase db reset --remote=xigfsdrgzesdihvfukbc
```

## Permisos

L = leer, I = insertar, U = actualizar. Ningún cliente tiene DELETE y el anónimo no
tiene nada. Las pruebas `08`, `09`, `13` y `14` recorren esta matriz con cada usuario.

| Tabla | Administrador | Colaborador | Lector |
|---|---|---|---|
| `grupos_familiares` | L U | L | L |
| `perfiles` | L; I U del propio | L; I U del propio | L; I U del propio |
| `personas` (paciente) | L I U | L U | L |
| `personas` (pariente), `filiaciones`, `parejas` | L I U | L I U | L |
| `antecedentes`, `documentos`, `grabaciones` | L I U | L I U | L |
| Los mismos con `privado = true` | L I U | – | – |
| `procedimientos`, `pendientes` | L I U | L I U | L |
| `extracciones` | L, U de la revisión | L, U de la revisión | L |
| `trabajos_ia` | L I | L I | L |
| `resumenes`, `tipos_documento`, `especialidades` globales | L | L | L |
| `especialidades` propias del grupo, `ajustes_especialidad` | L I U | L | L |
| `accesos` | L U | L propios | L propios |
| `invitaciones`, `auditoria` | L | – | – |
| Storage `documentos` | leer y subir | leer y subir no privados | leer no privados |

- A un paciente se llega solo con acceso a él. A un pariente, con acceso a cualquier
  paciente de su grupo; cuenta el rol más alto.
- Solo un administrador cambia `eliminado_en`, marca `privado` o crea pacientes.
- El catálogo lo cambia quien administra algún paciente del grupo (ADR 0010, por revisar en T-35).
  Nadie puede usar la especialidad de otro grupo.
- Lo que sale de un documento o grabación privada también es privado, aunque su tabla no
  tenga esa columna.
- El archivo va en `paciente/{paciente_id}/{id de la fila}`, sin extensión, y la fila debe
  existir antes de subirlo.
- `accesos` y `extracciones` se cambian con `update`: un `upsert` se rechaza.

Funciones que llama la app: `crear_grupo_familiar(nombre)`, `crear_invitacion(paciente_id, rol)`
y `aceptar_invitacion(codigo)`. Las del esquema `privado` son internas de las políticas.

## Reglas clave

- Todo cambio de esquema es una migración nueva. Nunca se editan migraciones ya aplicadas.
- Toda tabla nueva activa RLS en la misma migración; `02_rls_test.sql` lo comprueba.
- Una tabla sincronizable nueva lleva las cinco columnas de sincronización, los dos
  triggers y el índice de `seq_servidor`.
- Los nombres de tablas y columnas son idénticos a los de Room (`android/core-data`).
- Toda política RLS lleva pruebas de lo permitido y lo prohibido para cada rol.
- Una tabla nueva recibe privilegios por defecto: quítalos con `revoke` y da solo los necesarios.
- `seed.sql` contiene solo datos sintéticos.
- Ninguna clave ni contraseña se guarda en el repositorio.
