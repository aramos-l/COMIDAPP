# Validación de la versión 0.1.0

Validación ejecutada en el entorno de nube el 14 de diciembre de 2026:

- `./gradlew testDebugUnitTest lintDebug lintRelease assembleDebug`: correcto.
- 11 pruebas ejecutadas, 0 fallos, 0 omitidas. Siete comprueban el modelo y cuatro ejercitan pantallas y archivos privados con Robolectric / Android 9.
- Pruebas de creación, persistencia, favoritos, edición tras recrear la actividad, búsqueda, confirmación de importación y bloqueo de escrituras si los datos anteriores están corruptos.
- Importaciones inválidas, tamaños máximos, nutrientes desconocidos, duplicados y exportación/importación del formato comprobados.
- `python3 scripts/build-personal-apk.py`: APK release firmado con clave personal privada, reutilizada en la segunda compilación.
- `apksigner verify`: firma APK v2 válida, compatible con Android 8.0 o posterior.
- `aapt dump badging`: aplicación `es.comidapp`, versión 0.1.0 (código 1), mínimo API 26, objetivo API 35. Sin permiso de Internet.
- SHA-256 del archivo distribuido en `downloads/ComidApp.apk.sha256`.

La revisión estática conserva avisos por textos solo en español. No hay errores de lint. Las capturas proceden de las vistas de la aplicación renderizadas con Robolectric, no de un teléfono físico:

[Ver colección](screenshots/coleccion.png) · [Ver receta](screenshots/receta.png)

No se ha probado la instalación en un teléfono físico ni se ha ejecutado desde aquí el workflow de Releases con secretos de GitHub. Esa publicación es opcional: el APK personal también se distribuye directamente en el repositorio.
