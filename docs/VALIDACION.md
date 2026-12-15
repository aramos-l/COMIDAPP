# Validación de ComidApp Recetas 0.2.0

Se completaron las tareas `testDebugUnitTest lintDebug lintRelease assembleDebug`. Pasaron las 13 pruebas sin omisiones, 7 del formato y 6 de interfaz y almacenamiento en Robolectric con Android 9. Lint no encontró errores y recomienda la biblioteca AndroidX para la lectura de EXIF.

La prueba de migración importa una copia en el formato de la primera versión y después un lote con tres recetas nuevas y una repetida. Comprueba la conservación del identificador, los nutrientes, el tipo de comida y la estrella, además de los filtros, el límite de 30 minutos y las búsquedas independientes.

La prueba de fotos reduce una imagen de 1500 × 1000 a 960 × 640, la exporta con la receta, borra la imagen local y comprueba las dimensiones y el color tras restaurar la copia ZIP.

Se reconstruyó la firma desde el paquete privado en un directorio temporal y se compiló el APK. El certificado verificado por `apksigner` coincide con `scripts/signing.sha256`. El paquete `es.comidapp.recetario` indica versión 0.2.0, código 2, mínimo API 26 y objetivo 35.

Las capturas de la [colección](screenshots/coleccion.png) y la [receta](screenshots/receta.png) proceden de Robolectric. No se ha probado la instalación en un teléfono físico ni el selector de archivos de un fabricante concreto. La prueba local de la firma no acredita que el secreto esté configurado en GitHub Actions.
