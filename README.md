# ComidApp Recetas

[Descargar ComidApp 0.2.0 para Android](https://github.com/aramos-l/COMIDAPP/raw/refs/heads/main/downloads/ComidApp.apk) · [Instalación](docs/INSTALAR.md) · [Importar desde ChatGPT](docs/IMPORTAR.md)

Si usas la primera versión, conserva la app de icono verde mientras instalas la nueva de icono naranja. Exporta tus recetas desde **Copia de seguridad y ayuda** e importa el archivo en la nueva desde **+ → Importar recetas**. [Guía para trasladar tu recetario](docs/INSTALAR.md).

<p>
  <img src="docs/screenshots/coleccion.png" width="300" alt="Mis recetas con etiquetas, filtros y menú inferior">
  <img src="docs/screenshots/receta.png" width="300" alt="Receta con ingredientes y estrella de favoritas">
</p>

Guarda tus recetas en el móvil y búscalas por título, ingrediente, tipo de comida o notas. Cada lista tiene buscador propio. En **Rápidas** verás los platos de hasta 30 minutos. Pulsa **+** para escribir una receta o importar varias en un solo lote.

El editor permite elegir una foto y varias etiquetas por receta. Los nutrientes se introducen o importan por ración. En **Ajustes** puedes exportar el recetario con las fotos y restaurar copias. Funciona sin cuenta ni acceso a Internet. El límite es de 500 recetas o 2 MB de texto. Las fotos se guardan aparte, con el lado mayor de hasta 960 píxeles.

## Desarrollo

Se necesita Java 21, Android SDK 35 y Build Tools 35.0.0. El proyecto incluye Gradle Wrapper 8.13 y usa Android Gradle Plugin 8.9.2. Admite Android 8 o posterior.

En la nube de Codex, ejecuta desde el repositorio

```sh
./scripts/setup-cloud.sh
source scripts/cloud-env.sh
./gradlew testDebugUnitTest lintDebug lintRelease assembleDebug
```

En Android Studio o con el JDK y el SDK ya configurados, basta con el comando de Gradle. [Pruebas y validación](docs/VALIDACION.md).

La compilación de distribución verifica la identidad de firma con `scripts/signing.sha256`. Usa `python3 scripts/build-personal-apk.py` si tienes la firma privada local o el workflow de Releases con el secreto de Actions indicado en la [guía](docs/INSTALAR.md). La clave se mantiene fuera de Git.
