# Instalar ComidApp en tu móvil

## Descarga directa de esta primera versión

Cuando estos archivos estén subidos a GitHub, puedes descargar el APK personal directamente:

[Descargar ComidApp.apk](https://github.com/aramos-l/COMIDAPP/raw/refs/heads/main/downloads/ComidApp.apk)

Ábrelo desde Descargas y sigue las instrucciones de instalación de Android. Este APK usa la clave personal retenida en la nube y puede actualizarse con futuras versiones que usen esa misma clave. El código de la aplicación y su APK están juntos en el repositorio para facilitar esta primera entrega. La suma SHA-256 está en `downloads/ComidApp.apk.sha256`.

## Desde GitHub Releases (publicaciones posteriores)

1. Abre `https://github.com/aramos-l/COMIDAPP/releases` en el navegador de tu Android.
2. En la versión más reciente, despliega **Assets** y toca **ComidApp.apk**. No descargues «Source code».
3. Abre el archivo descargado. Si Android lo pide, permite a ese navegador instalar aplicaciones de esta fuente.
4. Pulsa **Instalar**. Después puedes retirar ese permiso al navegador.

No hace falta Google Play ni conectar el móvil al ordenador. Si el repositorio es privado, inicia sesión en GitHub con una cuenta que tenga acceso.

Para actualizar, descarga el APK nuevo y ábrelo. Android conserva los datos si el identificador de aplicación y la clave de firma son los mismos. Haz una copia desde **Copia de seguridad y ayuda → Exportar todas mis recetas** antes de actualizar. Si Android dice que hay un conflicto de firma, **no desinstales** sin exportar antes: necesitas una versión firmada con la clave anterior.

## Preparar la primera publicación

El código y los workflows deben estar primero en la rama `main` de GitHub. Este documento no significa que ya exista una Release.

1. Genera el APK personal con `source scripts/cloud-env.sh` y `python3 scripts/build-personal-apk.py` en la nube. La carpeta ignorada `.signing/` guarda la clave y sus credenciales. Conserva una copia privada en un lugar seguro: perderla impide actualizar las instalaciones anteriores con la misma firma.
2. En GitHub → repositorio → **Settings → Secrets and variables → Actions**, configura:
   - `COMIDAPP_KEYSTORE_BASE64`: contenido del archivo `.signing/comidapp.jks` codificado en base64, sin saltos de línea.
   - `COMIDAPP_STORE_PASSWORD`, `COMIDAPP_KEY_PASSWORD` y `COMIDAPP_KEY_ALIAS`: valores del archivo privado `.signing/credentials.json`.
3. Introduce esos valores solo en los campos seguros de GitHub; no los pegues en chats, issues, commits ni registros. No uses la clave de depuración para las publicaciones.
4. En **Actions → Publicar APK instalable → Run workflow**, selecciona `main` e indica una versión nueva, como `0.1.0`.
5. Al terminar, aparecerá una Release con `ComidApp.apk` y su suma SHA-256. Las siguientes ejecuciones usan la misma clave y un código de versión creciente. No reutilices etiquetas de versión.

El APK personal construido en la nube tiene código de versión 1. Las Releases de GitHub comienzan por encima de 100 y pueden actualizarlo si se usan sus mismas credenciales de firma.

El workflow **Comprobar Android** también adjunta un APK de prueba a sus resultados. Es un ZIP de artefactos, requiere sesión de GitHub y usa firma de depuración que puede cambiar entre ejecuciones. Para uso habitual y actualizaciones, usa el APK firmado de Releases.
