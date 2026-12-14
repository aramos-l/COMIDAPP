package es.comidapp;

import org.junit.Test;
import org.json.*;
import java.util.*;
import static org.junit.Assert.*;

public class RecipeTest {
    private String recipe() { return "{\"title\":\"Salmón con limón\",\"servings\":2,\"ingredients\":[\"200 g de salmón\"],\"steps\":[\"Cocinar hasta que esté hecho\"]}"; }
    @Test public void searchIgnoresAccentsAndFindsIngredients() throws Exception {
        Recipe r=Recipe.parseImport(recipe()).get(0);
        assertTrue(r.matches("salmon limon")); assertTrue(r.matches("200 SALMON")); assertFalse(r.matches("pollo"));
    }
    @Test public void missingNutritionRemainsUnknown() throws Exception {
        Recipe r=Recipe.parseImport(recipe()).get(0); assertNull(r.kcal); assertNull(r.protein);assertTrue(r.estimated);
    }
    @Test public void acceptsChatGptFencesAndBackupRoundTrip() throws Exception {
        Recipe r=Recipe.parseImport("```json\n"+recipe()+"\n```").get(0); r.favorite=true;r.kcal=250.5;
        Recipe restored=Recipe.parseImport(Recipe.export(Collections.singletonList(r))).get(0);
        assertEquals(r.id,restored.id);assertEquals(r.ingredients,restored.ingredients);assertTrue(restored.favorite);assertEquals(r.kcal,restored.kcal);
    }
    @Test public void duplicatesWithinFileAndExistingAreSkipped() throws Exception {
        List<Recipe> incoming=Recipe.parseImport("["+recipe()+","+recipe()+"]");
        assertEquals(1,Recipe.merge(Collections.emptyList(),incoming).size());
        incoming.get(1).title="SALMON CON LIMON";
        assertEquals(1,Recipe.merge(Collections.singletonList(incoming.get(0)),incoming).size());
    }
    @Test public void rejectsInvalidInputAtomically() throws Exception {
        String[] invalid={"{}",recipe().replace("\"servings\":2","\"servings\":0"),recipe().replace("\"servings\":2","\"servings\":2.5"),recipe().replace("[\"200 g de salmón\"]","[]"),recipe()+" basura","["+recipe()+",{}]",recipe().replace("\"servings\":2","\"nutrition\":{\"kcal\":-1}"),"{\"schemaVersion\":2,\"recipes\":["+recipe()+"]}",recipe().replace("\"servings\":2","\"nutrition\":{\"kcal\":\"300\"}")};
        for(String s:invalid) { try{Recipe.parseImport(s);fail("Should reject: "+s);}catch(JSONException expected){} }
    }
    @Test public void rejectsOversizeFiles() throws Exception {
        char[] chars=new char[Recipe.MAX_BYTES+1];Arrays.fill(chars,'x');
        try{Recipe.parseImport(new String(chars));fail();}catch(JSONException expected){assertTrue(expected.getMessage().contains("2 MB"));}
    }
    @Test public void promptExampleIsActuallyImportable() throws Exception {
        String prompt=MainActivity.PROMPT;
        String json=prompt.substring(prompt.indexOf('{'),prompt.indexOf("}. Ingredientes")+1);
        assertEquals(1,Recipe.parseImport(json).size());
    }
}
