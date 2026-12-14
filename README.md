# ComidApp

[Descargar el APK para Android](https://github.com/aramos-l/COMIDAPP/raw/refs/heads/main/downloads/ComidApp.apk) · [Instrucciones de instalación](docs/INSTALAR.md)

Tu recetario personal para Android 8.0 o posterior. Aplicación nativa, en español, sin cuenta, anuncios, servidor ni permisos de Internet.

- Busca por nombre, ingredientes, categoría o notas, sin preocuparte por las tildes.
- Crea y edita recetas con cantidades, pasos y nutrición por ración.
- Marca favoritas, filtra categorías y marca los ingredientes mientras cocinas.
- Mantén la pantalla encendida al seguir los pasos.
- Importa recetas desde ChatGPT pegando JSON o abriendo un archivo, con revisión y control de duplicados.
- Exporta una receta o toda tu colección mediante el selector de archivos de Android.

La colección empieza vacía; puedes añadir voluntariamente una receta de ejemplo. Los datos se guardan en un archivo privado con escritura atómica. No hay sincronización: exporta una copia antes de desinstalar, borrar datos o cambiar de móvil. Límite de esta primera versión: 500 recetas o 2 MB. La nutrición se introduce o importa; la aplicación no la calcula ni verifica automáticamente.

[Instalar y distribuir el APK](docs/INSTALAR.md) · [Validación y capturas](docs/VALIDACION.md) · [Añadir recetas desde ChatGPT](docs/IMPORTAR.md)

## Desarrollo

Java 21, Android SDK 35 / Build Tools 35.0.0, Android Gradle Plugin 8.9.2 y Gradle Wrapper 8.13. No hay dependencias externas en tiempo de ejecución. Las pruebas usan JUnit y Robolectric (Android 9 simulado en JVM).

En Android Studio, abre la carpeta del proyecto y selecciona un dispositivo Android 8.0 o posterior. En un equipo con el SDK y JDK configurados:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

En este entorno de Codex:

```sh
./scripts/setup-cloud.sh
source scripts/cloud-env.sh
./gradlew testDebugUnitTest lintDebug assembleDebug
python3 scripts/build-personal-apk.py
```

El último comando crea o reutiliza una clave personal **fuera de Git**, en `.signing/`, y produce `app/build/outputs/apk/release/app-release.apk`. Conserva una copia privada de `.signing/` para las futuras actualizaciones. No compartas esa carpeta ni la añadas a Git.

Las pruebas comprueban validación de importaciones, duplicados, búsqueda, persistencia, favoritos, edición tras recrear la actividad y protección ante almacenamiento corrupto. Robolectric no sustituye la comprobación visual en un teléfono; el APK se debe probar también en un Android real.

## Estructura

`Recipe.java` define el formato, validación y búsqueda; `RecipeStore.java` guarda la colección; `MainActivity.java` contiene la interfaz nativa. El ejemplo importable está en `examples/receta.comidapp.json`. GitHub Actions comprueba los cambios y permite generar Releases firmadas mediante ejecución manual.
