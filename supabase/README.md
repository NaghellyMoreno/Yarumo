# supabase/

Backend en la nube: Supabase gratuito (Postgres + RLS, Auth y Storage).
Las migraciones del modelo de la sección 7.1 se crean en la tarea **T-30**, y
las políticas RLS con sus pruebas en **T-31**. Por ahora esta carpeta solo
tiene este archivo.

## Estructura prevista (sección 10)

```
supabase/
├── migrations/   # SQL versionado
├── tests/        # Pruebas automáticas de RLS
└── seed.sql      # Solo datos sintéticos
```

## Reglas clave

- Todo cambio de esquema es una migración nueva. Nunca se editan migraciones ya aplicadas.
- Toda política RLS lleva pruebas de lo permitido y lo prohibido para cada rol.
- `seed.sql` contiene solo datos sintéticos.
- Ninguna clave de Supabase se guarda en el repositorio.
