package es.comidapp;

import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class RecipeStore {
    private final AtomicFile file;
    public RecipeStore(Context context) { file = new AtomicFile(new File(context.getFilesDir(),"recipes.json")); }
    public List<Recipe> load() throws Exception {
        if (!file.getBaseFile().exists() && !new File(file.getBaseFile()+".bak").exists()) return new ArrayList<>();
        String json = new String(file.readFully(), StandardCharsets.UTF_8);
        // An empty collection is valid storage, but not a meaningful import.
        if (new org.json.JSONObject(json).getJSONArray("recipes").length()==0) return new ArrayList<>();
        return Recipe.parseImport(json);
    }
    public void save(List<Recipe> recipes) throws Exception {
        byte[] bytes = Recipe.export(recipes).getBytes(StandardCharsets.UTF_8);
        if (bytes.length > Recipe.MAX_BYTES || recipes.size()>500) throw new IOException("Límite de la colección: 500 recetas o 2 MB. Exporta una copia antes de reducirla.");
        FileOutputStream out=null;
        try { out=file.startWrite(); out.write(bytes); file.finishWrite(out); }
        catch(Exception e) { if(out!=null) file.failWrite(out); throw e; }
    }
}
