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
