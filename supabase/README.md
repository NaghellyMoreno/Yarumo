# supabase/

Backend en la nube: Supabase gratuito (Postgres + RLS, Auth y Storage).
El esquema de la sección 7.1 se creó en la tarea **T-30**. RLS está activo en todas
las tablas y **sin políticas**: nadie entra hasta la tarea **T-31**.

## Estructura

```
supabase/
├── config.jsonc          # Configuración de la CLI
├── migrations/           # SQL versionado, en orden
├── tests/                # Pruebas pgTAP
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

## Reglas clave

- Todo cambio de esquema es una migración nueva. Nunca se editan migraciones ya aplicadas.
- Toda tabla nueva activa RLS en la misma migración; `02_rls_test.sql` lo comprueba.
- Una tabla sincronizable nueva lleva las cinco columnas de sincronización, los dos
  triggers y el índice de `seq_servidor`.
- Los nombres de tablas y columnas son idénticos a los de Room (`android/core-data`).
- Toda política RLS lleva pruebas de lo permitido y lo prohibido para cada rol.
- `seed.sql` contiene solo datos sintéticos.
- Ninguna clave ni contraseña se guarda en el repositorio.
