# worker/

Procesador de IA que corre en el MacBook: paquete Python `yarumo_worker`
(Python 3.12 con `uv`). Toma trabajos de la cola `trabajos_ia` en Supabase y
hace OCR, transcripción, extracción y resúmenes con modelos locales (RF-08).
También exporta las copias de seguridad semanales (RF-14).

El proyecto Python se crea a partir de la tarea **T-03**. Por ahora esta carpeta
solo tiene este archivo.

## Estructura prevista (sección 10)

```
worker/
├── pyproject.toml
├── src/yarumo_worker/{dominio,aplicacion,infraestructura}/
└── tests/
```

## Reglas clave

- Nunca inventa datos: lo dudoso se marca `por_verificar` y lo ilegible, `no_legible`.
- Toda extracción cita su fuente (página y fragmento, o segundo del audio).
- No diagnostica, no recomienda tratamientos ni dosis y no calcula riesgos.
- En el Mac de 8 GB se carga **un solo modelo a la vez**.
- La clave `service_role` solo vive en el Llavero de macOS, nunca en el repositorio.
