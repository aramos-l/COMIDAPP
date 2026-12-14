# Una receta de ChatGPT a ComidApp

1. Abre ComidApp → **Importar → Copiar petición para ChatGPT**.
2. Vuelve al chat donde tienes la receta, pega la petición y envíala.
3. Copia el bloque JSON de la respuesta.
4. Vuelve a ComidApp y pégalo en el cuadro de importación.
5. Pulsa **Revisar importación**, comprueba cantidades y raciones y toca **Guardar**.

Si ChatGPT permite descargar un archivo, pídele `receta.comidapp.json`, descárgalo y usa **Abrir archivo de receta o copia**. También puedes compartir texto JSON desde otra aplicación hacia ComidApp si su menú de compartir lo permite. No hay conexión directa con ChatGPT: funciona con cualquier chat capaz de producir este formato.

## Formato

Ejemplo completo: [receta.comidapp.json](../examples/receta.comidapp.json).

```json
{
  "title": "Mi receta",
  "category": "Cena",
  "minutes": 20,
  "servings": 2,
  "ingredients": ["200 g de un ingrediente", "1 cucharada de otro"],
  "steps": ["Primer paso", "Segundo paso"],
  "nutrition": {
    "kcal": null,
    "protein_g": null,
    "carbs_g": null,
    "fat_g": null,
    "estimated": true
  },
  "notes": "Mi truco personal",
  "source": "Origen o enlace, si lo hay"
}
```

Los ingredientes corresponden a **toda la receta**, pero los nutrientes son **por ración**. Usa números, no textos como «300 kcal». `null` significa desconocido; 0 significa cero real. `estimated: true` indica una estimación; false indica valores introducidos como no estimados, no verificados por ComidApp. El importador admite un objeto, una lista de recetas o una copia `{ "schemaVersion": 1, "recipes": [...] }`, con o sin las vallas de código Markdown. `minutes` es un entero entre 0 y 10080 y `servings` entre 1 y 1000. Se necesitan nombre, al menos un ingrediente y un paso.

La importación valida el lote entero antes de guardar nada. Omite coincidencias por identificador o nombre, ignorando tildes y mayúsculas; no sobrescribe las recetas existentes. Para una variante, cambia el nombre. Para modificar una receta existente, usa **Editar receta**. Una copia exportada conserva favoritos e identificadores; se puede importar en una instalación nueva. Una colección vacía exportada no contiene recetas que importar.

No se importan automáticamente páginas web, fotos ni texto libre: pídele antes a ChatGPT que lo convierta al formato indicado. Revisa siempre ingredientes, pasos, raciones y estimaciones antes de guardar.
