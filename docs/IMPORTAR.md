# Importar una o varias recetas

1. Pulsa **+ → Importar recetas → Copiar petición para ChatGPT**.
2. Pega la petición en el chat donde están las recetas. Puedes indicar cuáles quieres incluir.
3. Copia el bloque completo de la respuesta en la app o abre el archivo que hayas descargado.
4. Pulsa **Revisar importación** y comprueba la lista. **Guardar** añade todas las recetas nuevas a la vez.

También puedes usar **Compartir** desde otra aplicación para enviar texto JSON a ComidApp Recetas. No hace falta conectar las cuentas.

## Ejemplo con dos recetas

```json
[
  {
    "title": "Yogur con plátano",
    "categories": ["Desayuno", "Merienda"],
    "minutes": 5,
    "servings": 1,
    "ingredients": ["125 g de yogur natural", "1 plátano"],
    "steps": ["Pela y trocea el plátano.", "Mézclalo con el yogur."],
    "nutrition": {"kcal": 180, "protein_g": 6, "carbs_g": 33, "fat_g": 4, "estimated": true}
  },
  {
    "title": "Tomate aliñado",
    "categories": ["Almuerzo", "Comida", "Cena"],
    "minutes": 5,
    "servings": 2,
    "ingredients": ["2 tomates", "1 cucharada de aceite de oliva", "Sal al gusto"],
    "steps": ["Lava los tomates y córtalos.", "Aliña con el aceite y la sal."]
  }
]
```

Los ingredientes son para el total de raciones. Los nutrientes son por ración y pueden ser estimaciones. Si desconoces una cifra, usa `null`. Los minutos van de 0 a 10080 y las raciones de 1 a 1000. El título, los ingredientes y los pasos son obligatorios.

También se admite una receta suelta, un bloque Markdown de JSON o una copia con `schemaVersion` 1 y `recipes`. Las categorías antiguas en `category` se conservan. Se valida el lote completo y se omiten duplicados por nombre, ignorando tildes y mayúsculas, o identificador. Para actualizar una receta, edítala en la aplicación.

Para añadir una foto, abre la receta, toca el lápiz y elige **Añadir foto**. Las fotos viajan en la copia ZIP generada por ComidApp.
