# Instalar ComidApp Recetas en Android

[Descargar ComidApp.apk](https://github.com/aramos-l/COMIDAPP/raw/refs/heads/main/downloads/ComidApp.apk)

Abre el enlace desde Android 8 o posterior. Toca el archivo en Descargas y pulsa **Instalar**. Si Android lo pide, permite al navegador instalar aplicaciones de esta fuente. Puedes retirar el permiso después.

## Si tienes la primera ComidApp

La versión 0.2.0 se instala al lado de la 0.1.0 porque no disponemos de la firma anterior. Puedes distinguirlas por el icono. El nuevo es naranja y el antiguo, verde.

1. En la app verde, entra en **Copia de seguridad y ayuda → Exportar todas mis recetas**. Guarda el JSON en Descargas.
2. Instala y abre **ComidApp Recetas**, la de icono naranja.
3. Pulsa **+ → Importar recetas → Abrir archivo o copia**, elige el JSON, comprueba los títulos y pulsa **Guardar**.
4. Abre tu receta y revisa sus datos. Conserva la aplicación antigua hasta comprobar que se ha importado bien.

La nueva app guarda las recetas y fotos en el móvil. Para moverlas a otro dispositivo, usa **Ajustes → Exportar todas mis recetas**. La copia será un ZIP si incluye fotos o un JSON si solo hay texto. Abre el ZIP directamente desde la opción de importación sin descomprimirlo. Al restaurar se añaden las recetas que faltan y se omiten las que coinciden por nombre o identificador.

## Firma para futuras actualizaciones

Desde la versión 0.2.0 la aplicación usa el identificador `es.comidapp.recetario`. Para actualizar manteniendo los datos, usa la misma firma, el mismo identificador y un código de versión superior.

Guarda el archivo privado de firma de esta versión en un lugar seguro. Contiene la clave y la contraseña codificadas en base64. Quien tenga el archivo puede firmar la aplicación. Nunca lo añadas al repositorio.

1. En [el formulario de secretos de Actions](https://github.com/aramos-l/COMIDAPP/settings/secrets/actions/new) escribe `COMIDAPP_SIGNING` en **Name**.
2. Pega el contenido completo del archivo privado en **Secret** y pulsa **Add secret**. Solo se configura una vez.
3. Para publicar una versión futura, selecciona **Actions → Publicar APK instalable → Run workflow**, elige `main` y especifica una versión nueva como `0.2.1`.
4. Descarga **ComidApp.apk** en [Releases](https://github.com/aramos-l/COMIDAPP/releases). El workflow valida el certificado, compila y publica el APK y su huella SHA-256. El adjunto de pruebas del workflow de comprobación usa otra firma.

Guardar el secreto no lanza una publicación. La descarga directa de la primera sección corresponde al APK versionado en la rama principal.
