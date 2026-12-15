package es.comidapp;

import android.app.AlertDialog;
import android.content.*;
import android.widget.*;
import android.view.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=28, qualifiers="w393dp-h850dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AppFlowTest {
    private MainActivity activity;
    private ActivityController<MainActivity> controller;
    @Before public void setup() {
        RuntimeEnvironment.getApplication().deleteFile("recipes.json");
        controller=Robolectric.buildActivity(MainActivity.class).setup();activity=controller.get();
    }
    @After public void cleanup(){controller.pause().stop().destroy();}
    private View find(View v,String label) {
        if(label.equals(v.getContentDescription()))return v;
        if(v instanceof TextView && ((TextView)v).getText().toString().equals(label))return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View r=find(((ViewGroup)v).getChildAt(i),label);if(r!=null)return r;}
        return null;
    }
    private void click(String s){View v=find(activity.getWindow().getDecorView(),s);assertNotNull("Button "+s,v);v.performClick();}
    private void choose(String label) {
        click("Nueva receta");
        android.app.Dialog d=org.robolectric.shadows.ShadowDialog.getLatestDialog();
        View item=find(d.getWindow().getDecorView(),label);
        assertNotNull(item);
        while(!item.isClickable())item=(View)item.getParent();
        item.performClick();
    }
    private void layout(){
        View decor=activity.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(1179,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(2550,View.MeasureSpec.EXACTLY));
        decor.layout(0,0,1179,2550);
    }
    private void fill(View v,String label,String value) {
        if(v instanceof EditText && label.contentEquals(v.getContentDescription()))((EditText)v).setText(value);
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)fill(((ViewGroup)v).getChildAt(i),label,value);
    }
    private void fill(String label,String value){fill(activity.getWindow().getDecorView(),label,value);}
    private void capture(String name) throws Exception {
        View decor=activity.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(1179,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(2550,View.MeasureSpec.EXACTLY));
        decor.layout(0,0,1179,2550);
        android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(1179,2550,android.graphics.Bitmap.Config.ARGB_8888);
        decor.draw(new android.graphics.Canvas(bitmap));
        java.io.File dir=new java.io.File("build/screenshots");dir.mkdirs();
        try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(dir,name+".png"))){bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}
    }
    @Test public void createsPersistsSearchesAndEditsAcrossRotation() throws Exception {
        choose("Escribir a mano");click("Comida");click("Cena");fill("Nombre de la receta","Tortilla de patata");fill("Ingredientes · uno por línea, con cantidades","2 huevos\n200 g de patatas");fill("Preparación · un paso por línea","Cocinar las patatas\nCuajar con los huevos");click("Guardar receta");
        assertEquals(1,new RecipeStore(activity).load().size());
        assertNotNull(find(activity.getWindow().getDecorView(),"Tortilla de patata")); capture("recipe");
        click("Guardar en favoritas");assertTrue(new RecipeStore(activity).load().get(0).favorite);
        click("Editar receta");fill("Nombre de la receta","Tortilla casera");controller.recreate();activity=controller.get();click("Guardar receta");
        assertEquals("Tortilla casera",new RecipeStore(activity).load().get(0).title);
        assertEquals(Arrays.asList("Comida","Cena"),new ArrayList<>(new RecipeStore(activity).load().get(0).categories));
        activity.onBackPressed();fill("Buscar receta o ingrediente","PATATAS");layout();assertNotNull(find(activity.getWindow().getDecorView(),"Tortilla casera"));
        fill("Buscar receta o ingrediente","arroz");layout();assertNotNull(find(activity.getWindow().getDecorView(),"Sin resultados"));
    }
    @Test public void importingOnlyPersistsAfterConfirmation() throws Exception {
        choose("Importar recetas");fill("JSON de la receta","{\"title\":\"Sopa\",\"ingredients\":[\"Agua\"],\"steps\":[\"Calentar\"]}");click("Revisar importación");
        assertEquals(0,new RecipeStore(activity).load().size());
        AlertDialog dialog=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(dialog);dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("Sopa",new RecipeStore(activity).load().get(0).title);
    }
    @Test public void invalidImportCannotChangeCollection() throws Exception {
        choose("Importar recetas");fill("JSON de la receta","{\"title\":\"Incompleta\"}");click("Revisar importación");
        assertEquals(0,new RecipeStore(activity).load().size());assertEquals("Revisa este detalle",org.robolectric.Shadows.shadowOf(ShadowAlertDialog.getLatestAlertDialog()).getTitle());
    }
    @Test public void corruptStorageIsNeverOverwritten() throws Exception {
        try(java.io.FileOutputStream out=activity.openFileOutput("recipes.json",0)){out.write("corrupt".getBytes());}
        controller.pause().stop().destroy();controller=Robolectric.buildActivity(MainActivity.class).setup();activity=controller.get();
        choose("Escribir a mano");fill("Nombre de la receta","Prueba");fill("Ingredientes · uno por línea, con cantidades","Agua");fill("Preparación · un paso por línea","Calentar");click("Guardar receta");
        assertEquals("corrupt",new String(java.nio.file.Files.readAllBytes(new java.io.File(activity.getFilesDir(),"recipes.json").toPath())));
    }

    @Test public void legacyBackupBatchAndIndependentSearch() throws Exception {
        String legacy = "{\"schemaVersion\":1,\"recipes\":[{\"id\":\"antigua\",\"title\":\"Tortilla de patata\",\"category\":\"Cena\",\"favorite\":true,\"servings\":2,\"ingredients\":[\"2 huevos\"],\"steps\":[\"Cuajar\"],\"nutrition\":{\"kcal\":245,\"protein_g\":12.5}}]}";
        String batch = """
             [
              {"title":"Ensalada de tomate","categories":["Comida","Cena"],"minutes":10,"servings":2,"ingredients":["2 tomates"],"steps":["Aliñar"],"nutrition":{"kcal":130}},
              {"title":"Arroz con verduras","categories":["Comida"],"minutes":35,"servings":2,"ingredients":["Arroz"],"steps":["Cocer"]},
              {"title":"Bizcocho de limón","categories":["Desayuno","Merienda"],"minutes":45,"ingredients":["Harina"],"steps":["Hornear"],"nutrition":{"kcal":310}},
              {"title":"Tortilla de patata","ingredients":["Duplicada"],"steps":["Ignorar"]}
             ]
             """;
        for(String json:new String[]{legacy,batch}){
            choose("Importar recetas");
            fill("JSON de la receta",json);
            click("Revisar importación");
            ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        }
        List<Recipe> recipes=new RecipeStore(activity).load();
        assertEquals(4,recipes.size());
        Recipe first=recipes.get(0);
        assertEquals("antigua",first.id);
        assertTrue(first.favorite);
        assertEquals("Cena",first.tags());
        assertEquals(12.5,first.protein,0);
        assertEquals("Comida · Cena",recipes.get(1).tags());
        capture("collection");
        View root=activity.getWindow().getDecorView();
        click("Cena");layout();
        assertNotNull(find(root,"Ensalada de tomate"));
        assertNull(find(root,"Arroz con verduras"));
        fill("Buscar receta o ingrediente","tomate");
        click("Favoritas");layout();
        assertNotNull(find(root,"Tortilla de patata"));
        assertNull(find(root,"Ensalada de tomate"));
        fill("Buscar en favoritas","limón");layout();
        assertNotNull(find(root,"Sin resultados"));
        click("Recetas");layout();
        assertNotNull(find(root,"Ensalada de tomate"));
        assertNull(find(root,"Tortilla de patata"));
        click("Rápidas");layout();
        assertNull(find(root,"Arroz con verduras"));
        assertNotNull(find(root,"Ensalada de tomate"));
    }

    @Test public void photosSurviveBackupAndRestore() throws Exception {
        Photos photos=new Photos(activity);
        java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
        android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(1500,1000,android.graphics.Bitmap.Config.ARGB_8888);
        image.eraseColor(android.graphics.Color.RED);
        image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,bytes);
        Recipe recipe=Recipe.parseImport("{\"title\":\"Foto\",\"ingredients\":[\"Tomate\"],\"steps\":[\"Cortar\"]}").get(0);
        recipe.photo=photos.add(new java.io.ByteArrayInputStream(bytes.toByteArray()));
        bytes.reset();
        photos.export(Collections.singletonList(recipe),bytes);
        photos.remove(recipe.photo);
        Recipe restored=photos.unpack(new java.io.ByteArrayInputStream(bytes.toByteArray())).get(0);
        assertNotEquals(recipe.photo,restored.photo);
        android.graphics.Bitmap stored=photos.bitmap(restored.photo,960);
        assertEquals(960,stored.getWidth());
        assertEquals(640,stored.getHeight());
        assertTrue(android.graphics.Color.red(stored.getPixel(10,10))>245);
    }
}
