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
        if(v instanceof TextView && ((TextView)v).getText().toString().equals(label))return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View r=find(((ViewGroup)v).getChildAt(i),label);if(r!=null)return r;}
        return null;
    }
    private void click(String s){View v=find(activity.getWindow().getDecorView(),s);assertNotNull("Button "+s,v);v.performClick();}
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
        click("+ Nueva receta");fill("Nombre de la receta","Tortilla de patata");fill("Ingredientes · uno por línea, con cantidades","2 huevos\n200 g de patatas");fill("Preparación · un paso por línea","Cocinar las patatas\nCuajar con los huevos");click("Guardar receta");
        assertEquals(1,new RecipeStore(activity).load().size());
        assertNotNull(find(activity.getWindow().getDecorView(),"Tortilla de patata")); capture("recipe");
        click("☆  Guardar en favoritas");assertTrue(new RecipeStore(activity).load().get(0).favorite);
        click("Editar receta");fill("Nombre de la receta","Tortilla casera");controller.recreate();activity=controller.get();click("Guardar receta");
        assertEquals("Tortilla casera",new RecipeStore(activity).load().get(0).title);
        activity.onBackPressed();fill("Buscar receta o ingrediente","PATATAS");assertNotNull(find(activity.getWindow().getDecorView(),"Tortilla casera"));
        fill("Buscar receta o ingrediente","arroz");assertNotNull(find(activity.getWindow().getDecorView(),"No encontramos esa receta."));
    }
    @Test public void importingOnlyPersistsAfterConfirmation() throws Exception {
        click("Importar");fill("JSON de la receta","{\"title\":\"Sopa\",\"ingredients\":[\"Agua\"],\"steps\":[\"Calentar\"]}");click("Revisar importación");
        assertEquals(0,new RecipeStore(activity).load().size());
        AlertDialog dialog=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(dialog);dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals("Sopa",new RecipeStore(activity).load().get(0).title); capture("collection");
    }
    @Test public void invalidImportCannotChangeCollection() throws Exception {
        click("Importar");fill("JSON de la receta","{\"title\":\"Incompleta\"}");click("Revisar importación");
        assertEquals(0,new RecipeStore(activity).load().size());assertEquals("Revisa este detalle",org.robolectric.Shadows.shadowOf(ShadowAlertDialog.getLatestAlertDialog()).getTitle());
    }
    @Test public void corruptStorageIsNeverOverwritten() throws Exception {
        try(java.io.FileOutputStream out=activity.openFileOutput("recipes.json",0)){out.write("corrupt".getBytes());}
        controller.pause().stop().destroy();controller=Robolectric.buildActivity(MainActivity.class).setup();activity=controller.get();
        click("+ Nueva receta");fill("Nombre de la receta","Prueba");fill("Ingredientes · uno por línea, con cantidades","Agua");fill("Preparación · un paso por línea","Calentar");click("Guardar receta");
        assertEquals("corrupt",new String(java.nio.file.Files.readAllBytes(new java.io.File(activity.getFilesDir(),"recipes.json").toPath())));
    }
}
