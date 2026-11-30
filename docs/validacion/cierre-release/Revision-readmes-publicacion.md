# Revisión documental para publicación — 2026-11-30

## Realizado

- Leídos AGENTS, estado/diff de Git, README principal/backend, configuración Gradle,
  Compose/.example, código de contratos/conexión y últimos informes.
- Conservados los cambios pendientes de retiro y verificación. Las doce eliminaciones de
  código/pruebas pertenecen al retiro autorizado anterior, no a esta corrección documental.
- README vigentes sin relatos de etapas ni descripción activa de las funciones retiradas.
  Copias íntegras anteriores en `../readme-historicos-20261130/`, con contexto de ubicación.
- Integrantes confirmados: **Sebastián Valderrama**, desarrollo de aplicación/backend;
  **Vicente Rodríguez**, diseño visual. Sin contribuciones más específicas ni cambios de autoría.
- Corregidos “sin integración Android”, “46 pruebas”, bloqueo histórico de PostgreSQL,
  puertos de ejemplo incompatibles con Compose, cambios ambiguos de directorio y error de
  contrato que puede incluir `campos`. `localFlowTest` queda señalado como pendiente de
  adaptación a ese contrato; no se cambió lógica para corregir documentación.
- Claros catálogo Android local/sintético, solicitudes reales en backend académico/PostgreSQL,
  contacto/aporte simulados, SAF sin subida, variables desde .example, dos servicios y
  conexión en emulador/release firmada mediante `10.0.2.2`.

## Comprobado sin repetir ejecuciones acreditadas

Se leyeron los XML actuales en `build/test-results/` y `build/reports/jacoco/`, comparándolos
con las copias de evidencia de `Postretiro-verificacion.md`:

| Módulo | Pruebas | Fallos / errores / omitidas | Líneas |
|---|---|---|---|
| Android | 69 | 0 / 0 / 0 | 802/857 = 93,58% |
| Catálogo | 13 | 0 / 0 / 0 | 27/31 = 87,10% |
| Participación | 56 | 0 / 0 / 0 | 133/135 = 98,52% |
| Total | 138 | 0 / 0 / 0 | 962/1023 = 94,04% |

Los tres XML JaCoCo y los 17 XML JUnit actuales son **idénticos byte a byte** a sus copias
acreditadas. Sin discrepancias; las cifras publicadas sí están respaldadas. El 80% se supera
en líneas del alcance lógico con exclusiones documentadas, no en cobertura visual o ramas.
Los logs existentes acreditan los tres umbrales pasados; no se volvieron a ejecutar.
Hash APK existente: `f0f0c1d000147fb9debe376b29a143a35c0e528d85cdc2ad65ac33a31ac9996e`,
coincidente con el informe. Sin pruebas nuevas, arranque de servicios o reconstrucción.

## Publicación y exclusiones

Agrupación por propósito, sin reescribir commits existentes:

1. Retiro de la funcionalidad Android y sus pruebas específicas/configuración de cobertura.
2. Evidencias de cierre, retiro, verificación y estado de cobertura.
3. README vigentes, archivo histórico y esta revisión documental.

Antes de cada commit se revisa el diff preparado y las rutas excluidas. Permanecen fuera
AGENTS.md, DevLog.md, `.env`, credenciales, llaves, keystore.properties, builds, cachés y
archivos personales. Las plantillas .example versionadas conservan solo marcadores.
Se utiliza la identidad Git ya configurada, sin `--author`, amend, rebase ni force push.
Revisión de enlaces locales: todos los destinos de los README y documentos nuevos existen.
Escaneo de firmas de llaves/tokens/autorización en evidencias nuevas: sin hallazgos.
Diff de texto Markdown/PowerShell preparado sin problemas de whitespace. En la evidencia
cruda `restauracion.txt` Git señala una línea vacía al final; se conserva sin alterar el registro.
El resultado y hashes efectivos se informan al finalizar; este archivo no atribuye un push
todavía no comprobado.

## Pendiente

**No hay API externa implementada. El requisito de API externa mediante Retrofit sigue
pendiente; el backend propio no lo sustituye. No se declara cumplimiento completo de EP4.**
Siguen los límites funcionales y de verificación del informe vigente, y la adaptación
del verificador `localFlowTest`. No se añadió otra API ni se modificó funcionalidad.
