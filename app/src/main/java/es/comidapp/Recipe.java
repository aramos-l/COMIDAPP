package es.comidapp;

import org.json.*;
import java.text.Normalizer;
import java.util.*;

/** Portable recipe format shared by storage, file import and ChatGPT. */
public final class Recipe {
    public String id = UUID.randomUUID().toString();
    public String title, photo = "", notes = "", source = "";
    public static final List<String> MEALS = Collections.unmodifiableList(Arrays.asList(
            "Desayuno", "Almuerzo", "Comida", "Merienda", "Cena"));
    public final Set<String> categories = new LinkedHashSet<>();
    public String tags() { return String.join(" · ", categories); }
    public int minutes = 0, servings = 1;
    public boolean favorite;
    public List<String> ingredients = new ArrayList<>(), steps = new ArrayList<>();
    public Double kcal, protein, carbs, fat;
    public boolean estimated = true;
    public static final int MAX_BYTES = 2 * 1024 * 1024;

    public static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }
    public boolean matches(String query) {
        String haystack = normalize(title + " " + tags() + " " + String.join(" ", ingredients) + " " + notes);
        for (String word : normalize(query).split("\\s+")) if (!haystack.contains(word)) return false;
        return true;
    }
    private static String text(JSONObject o, String key, String fallback, int max) throws JSONException {
        Object value = o.opt(key);
        if (value == null || value == JSONObject.NULL) return fallback;
        if (!(value instanceof String)) throw new JSONException(key + ": debe ser texto.");
        String s = ((String) value).trim();
        if (s.length() > max) throw new JSONException(key + ": texto demasiado largo.");
        return s;
    }
    private static int integer(JSONObject o, String key, int fallback, int min, int max) throws JSONException {
        if (!o.has(key)) return fallback;
        Object v = o.get(key);
        if (!(v instanceof Number)) throw new JSONException(key + ": debe ser un número entero.");
        double d = ((Number) v).doubleValue();
        if (!Double.isFinite(d) || d != Math.floor(d) || d < min || d > max) throw new JSONException(key + ": valor fuera de rango.");
        return (int)d;
    }
    private static Double nutrient(JSONObject o, String key) throws JSONException {
        if (o == null || !o.has(key) || o.isNull(key)) return null;
        Object v = o.get(key);
        if (!(v instanceof Number)) throw new JSONException(key + ": debe ser un número o null.");
        double d = ((Number)v).doubleValue();
        if (!Double.isFinite(d) || d < 0 || d > 100000) throw new JSONException(key + ": valor fuera de rango.");
        return d;
    }
    private static List<String> lines(JSONObject o, String key) throws JSONException {
        JSONArray a = o.getJSONArray(key);
        if (a.length() < 1 || a.length() > 200) throw new JSONException(key + ": usa entre 1 y 200 elementos.");
        List<String> result = new ArrayList<>();
        for (int i=0;i<a.length();i++) {
            Object v = a.get(i);
            if (!(v instanceof String) || ((String)v).trim().isEmpty() || ((String)v).length()>4000)
                throw new JSONException(key + ": cada elemento debe ser texto no vacío (máximo 4000 caracteres).");
            result.add(((String)v).trim());
        }
        return result;
    }
    public static Recipe fromJson(JSONObject o) throws JSONException {
        Recipe r = new Recipe();
        r.id = text(o,"id",r.id,100);
        if (r.id.isEmpty()) r.id = UUID.randomUUID().toString();
        r.title = text(o,"title","",180);
        if (r.title.isEmpty()) throw new JSONException("Falta el nombre de la receta (title).");
        // Older backups have a single free-form category. Keep custom names editable.
        Object raw = o.has("categories") ? o.opt("categories") : o.opt("category");
        if (raw != null && raw != JSONObject.NULL) {
            JSONArray tags = raw instanceof JSONArray ? (JSONArray)raw : new JSONArray().put(raw);
            if (tags.length() > 10) throw new JSONException("Demasiadas etiquetas.");
            for (int i=0; i<tags.length(); i++) {
                Object item = tags.get(i);
                if (!(item instanceof String) || ((String)item).length()>60)
                    throw new JSONException("Revisa las etiquetas de comida.");
                String tag = ((String)item).trim();
                for (String meal : MEALS) if (meal.equalsIgnoreCase(tag)) tag = meal;
                if (!tag.isEmpty()) r.categories.add(tag);
            }
        }
        r.photo = text(o,"photo","",64);
        if (!r.photo.isEmpty() && !r.photo.matches("[0-9a-f-]{36}[.]jpg"))
            throw new JSONException("Referencia de foto incorrecta.");
        r.notes = text(o,"notes","",12000);
        r.source = text(o,"source","",2000);
        r.minutes = integer(o,"minutes",0,0,10080);
        r.servings = integer(o,"servings",1,1,1000);
        r.ingredients = lines(o,"ingredients"); r.steps = lines(o,"steps");
        r.favorite = o.optBoolean("favorite",false);
        JSONObject n = o.optJSONObject("nutrition");
        if (o.has("nutrition") && !o.isNull("nutrition") && n == null) throw new JSONException("nutrition debe ser un objeto.");
        r.kcal = nutrient(n,"kcal"); r.protein = nutrient(n,"protein_g");
        r.carbs = nutrient(n,"carbs_g"); r.fat = nutrient(n,"fat_g");
        r.estimated = n == null || n.optBoolean("estimated",true);
        return r;
    }
    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id",id).put("title",title).put("categories",new JSONArray(categories)).put("minutes",minutes)
            .put("servings",servings).put("favorite",favorite).put("ingredients",new JSONArray(ingredients))
            .put("steps",new JSONArray(steps)).put("notes",notes).put("source",source);
        if (!photo.isEmpty()) o.put("photo",photo);
        JSONObject n = new JSONObject().put("kcal",kcal==null?JSONObject.NULL:kcal)
            .put("protein_g",protein==null?JSONObject.NULL:protein).put("carbs_g",carbs==null?JSONObject.NULL:carbs)
            .put("fat_g",fat==null?JSONObject.NULL:fat).put("estimated",estimated);
        return o.put("nutrition",n);
    }
    public static List<Recipe> parseImport(String input) throws JSONException {
        if (input.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_BYTES) throw new JSONException("El archivo supera los 2 MB.");
        String s = input.trim();
        if (s.startsWith("\uFEFF")) s=s.substring(1).trim();
        if (s.startsWith("```")) {
            int newline=s.indexOf('\n');
            if (newline<0 || !s.endsWith("```")) throw new JSONException("El bloque JSON no está completo.");
            s=s.substring(newline+1,s.length()-3).trim();
        }
        JSONTokener tokener = new JSONTokener(s);
        Object root = tokener.nextValue();
        if (tokener.nextClean()!=0) throw new JSONException("Hay texto después del JSON.");
        JSONArray a;
        if (root instanceof JSONArray) a=(JSONArray)root;
        else if (root instanceof JSONObject) {
            JSONObject o=(JSONObject)root;
            if (o.has("recipes")) {
                if (o.has("schemaVersion") && integer(o,"schemaVersion",1,1,1)!=1) throw new JSONException("Versión de formato no compatible.");
                a=o.getJSONArray("recipes");
            } else a=new JSONArray().put(o);
        } else throw new JSONException("Pega una receta JSON o un objeto con recipes.");
        if (a.length()==0 || a.length()>500) throw new JSONException("Importa entre 1 y 500 recetas cada vez.");
        List<Recipe> out = new ArrayList<>();
        for(int i=0;i<a.length();i++) {
            try { out.add(fromJson(a.getJSONObject(i))); }
            catch(JSONException e) { throw new JSONException("Receta " + (i+1) + ": " + e.getMessage()); }
        }
        return out;
    }
    public static List<Recipe> merge(List<Recipe> existing, List<Recipe> incoming) {
        List<Recipe> result = new ArrayList<>(existing);
        Set<String> ids = new HashSet<>(), titles = new HashSet<>();
        for (Recipe r: existing) { ids.add(r.id); titles.add(normalize(r.title)); }
        for (Recipe r: incoming) {
            if(ids.contains(r.id) || titles.contains(normalize(r.title))) continue;
            result.add(r); ids.add(r.id); titles.add(normalize(r.title));
        }
        return result;
    }
    public static String export(List<Recipe> recipes) throws JSONException {
        JSONArray a = new JSONArray();
        for(Recipe r: recipes) a.put(r.toJson());
        return new JSONObject().put("schemaVersion",1).put("recipes",a).toString(2);
    }
}
