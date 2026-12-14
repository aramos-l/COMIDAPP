package es.comidapp;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class MainActivity extends Activity {
    private static final int CREAM=0xFFF8F6F0, INK=0xFF203C32, GREEN=0xFF226650, MUTED=0xFF6D776F, LINE=0xFFE2E5DC;
    private LinearLayout root, body, results;
    private List<Recipe> recipes=new ArrayList<>();
    private RecipeStore store;
    private String query="", category="Todas", screen="home", exportText;
    private boolean favorites, dirty, loadingFailed;
    private EditText importInput;
    private Recipe editing, current;
    private final Map<String,EditText> fields=new LinkedHashMap<>();
    private CheckBox estimated;
    public static final String PROMPT = "Convierte la receta de esta conversación al formato de ComidApp. Devuelve únicamente un bloque JSON válido, sin comentarios, con esta estructura: {\"title\":\"Nombre\",\"category\":\"Comida\",\"minutes\":30,\"servings\":2,\"ingredients\":[\"cantidad + ingrediente\"],\"steps\":[\"Un paso por elemento\"],\"nutrition\":{\"kcal\":null,\"protein_g\":null,\"carbs_g\":null,\"fat_g\":null,\"estimated\":true},\"notes\":\"\",\"source\":\"\"}. Ingredientes para el total de raciones; nutrientes POR RACIÓN (kcal y gramos). Si puedes estimarlos a partir de cantidades conocidas, hazlo y marca estimated true. Si no puedes, usa null, nunca inventes ceros. minutes es un entero (0 si se desconoce); servings es un entero positivo. Incluye todos los pasos y cantidades. No incluyas id. Si puedes crear un archivo, llámalo receta.comidapp.json. Yo copiaré el JSON o importaré ese archivo en ComidApp.";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        store=new RecipeStore(this);
        try { recipes=store.load(); }
        catch(Exception e) { loadingFailed=true; error("No se pudo leer tu colección. No la sobrescribiremos. Cierra y vuelve a abrir la aplicación."); }
        home();
        if(state!=null) {
            String draft=state.getString("draft");
            String edit=state.getString("editing");
            if(draft!=null) { showImport(); importInput.setText(draft); }
            else if(edit!=null) {
                try { editor(Recipe.fromJson(new JSONObject(edit))); restoreFields(state); }
                catch(Exception ignored) { editor(null); restoreFields(state); }
            } else if(state.getBoolean("newEditor")) { editor(null); restoreFields(state); }
            exportText=state.getString("exportText");
        } else receive(getIntent());
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if(screen.equals("import") && importInput!=null) out.putString("draft",importInput.getText().toString());
        if(screen.equals("editor")) {
            out.putBoolean("newEditor",editing==null);
            if(editing!=null) try { out.putString("editing",editing.toJson().toString()); } catch(Exception ignored) {}
            for(String key:fields.keySet()) out.putString("field_"+key,fields.get(key).getText().toString());
            out.putBoolean("estimated",estimated.isChecked());
        }
        out.putString("exportText",exportText);
    }
    private void restoreFields(Bundle b) {
        for(String k:fields.keySet()) if(b.containsKey("field_"+k)) fields.get(k).setText(b.getString("field_"+k));
        estimated.setChecked(b.getBoolean("estimated",true)); dirty=true;
    }
    private int dp(float n) { return (int)(n*getResources().getDisplayMetrics().density+.5f); }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView text(String value, int size, int color, boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setPadding(0,dp(6),0,dp(6)); return t;
    }
    private void addText(LinearLayout box,String s,int size,int color,boolean bold) { box.addView(text(s,size,color,bold)); }
    private Button button(String label,Runnable click,boolean primary) {
        Button b=new Button(this); b.setText(label); b.setTextSize(15); b.setAllCaps(false);
        b.setTextColor(primary?Color.WHITE:GREEN); b.setBackground(shape(primary?GREEN:0xFFEAF0E6,14));
        b.setPadding(dp(16),dp(10),dp(16),dp(10)); b.setMinHeight(dp(48));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(5),0,dp(5)); b.setLayoutParams(p);
        b.setOnClickListener(v->click.run()); return b;
    }
    private LinearLayout box() { LinearLayout b=new LinearLayout(this); b.setOrientation(LinearLayout.VERTICAL); return b; }
    private void base(String label, boolean back) {
        root=box(); root.setBackgroundColor(CREAM);
        root.setPadding(dp(22),dp(12),dp(22),0);
        root.setOnApplyWindowInsetsListener((v,insets)-> {
            v.setPadding(dp(22),dp(12)+insets.getSystemWindowInsetTop(),dp(22),insets.getSystemWindowInsetBottom()); return insets;
        });
        if(back) root.addView(button("‹  Volver",this::onBackPressed,false));
        addText(root,label,12,GREEN,true);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        body=box(); body.setPadding(0,0,0,dp(24)); scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1)); setContentView(root);
        root.requestApplyInsets();
    }
    private boolean persist(List<Recipe> next) {
        if(loadingFailed) { error("La colección no pudo leerse. Reinicia la aplicación antes de guardar."); return false; }
        try { store.save(next); recipes=next; return true; }
        catch(Exception e) { error("No se pudo guardar. Tus datos anteriores se conservan. "+e.getMessage()); return false; }
    }
    private void error(String msg) { new AlertDialog.Builder(this).setTitle("Revisa este detalle").setMessage(msg).setPositiveButton("Entendido",null).show(); }
    private void toast(String msg) { Toast.makeText(this,msg,Toast.LENGTH_SHORT).show(); }
    private void hideKeyboard() { if(getCurrentFocus()!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(getCurrentFocus().getWindowToken(),0); }
    private void home() {
        screen="home"; dirty=false; getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        base("COMIDAPP  /  TU RECETARIO PERSONAL",false);
        addText(body,"Para volver\na cocinarlo.",36,INK,true);
        addText(body,"Esas recetas que merecen quedarse.",16,MUTED,false);
        EditText search=new EditText(this); search.setSingleLine(true); search.setTextSize(16);
        search.setHint("Buscar receta o ingrediente…"); search.setContentDescription("Buscar receta o ingrediente");
        search.setText(query); search.setPadding(dp(14),dp(12),dp(14),dp(12)); search.setBackground(shape(Color.WHITE,14));
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,dp(54)); sp.setMargins(0,dp(18),0,dp(10)); body.addView(search,sp);
        LinearLayout actions=new LinearLayout(this);
        Button create=button("+ Nueva receta",()->editor(null),true), imp=button("Importar",this::showImport,false);
        LinearLayout.LayoutParams half=new LinearLayout.LayoutParams(0,-2,1); half.setMargins(0,0,dp(6),0); actions.addView(create,half);
        actions.addView(imp,new LinearLayout.LayoutParams(0,-2,1)); body.addView(actions);
        HorizontalScrollView filterScroll=new HorizontalScrollView(this); filterScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout filters=new LinearLayout(this);
        Set<String> cats=new LinkedHashSet<>(); cats.add("Todas"); for(Recipe r:recipes)cats.add(r.category);
        if(!cats.contains(category))category="Todas";
        for(String c:cats) {
            Button b=button(c,()->{ category=c; home(); },category.equals(c));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,-2); p.setMargins(0,dp(10),dp(8),dp(8)); filters.addView(b,p);
        }
        filterScroll.addView(filters); body.addView(filterScroll);
        Switch fav=new Switch(this); fav.setText("Solo mis favoritas"); fav.setTextColor(INK); fav.setMinHeight(dp(48)); fav.setChecked(favorites);
        fav.setOnCheckedChangeListener((v,checked)->{ favorites=checked; renderResults(); }); body.addView(fav);
        results=box(); body.addView(results); renderResults();
        search.addTextChangedListener(watch(()->{ query=search.getText().toString(); renderResults(); }));
        body.addView(button("Copia de seguridad y ayuda",this::settings,false));
    }
    private void renderResults() {
        results.removeAllViews();
        List<Recipe> visible=new ArrayList<>();
        for(Recipe r:recipes) if(r.matches(query) && (!favorites||r.favorite) && (category.equals("Todas")||category.equals(r.category)))visible.add(r);
        visible.sort((a,b)->a.title.compareToIgnoreCase(b.title));
        addText(results,visible.size()+(visible.size()==1?" RECETA":" RECETAS")+(favorites?" FAVORITAS":""),12,MUTED,true);
        if(visible.isEmpty()) {
            LinearLayout empty=box(); empty.setPadding(dp(20),dp(20),dp(20),dp(20)); empty.setBackground(shape(0xFFEAF0E6,20));
            addText(empty,recipes.isEmpty()?"Tu próxima favorita\nempieza aquí.":"No encontramos esa receta.",25,INK,true);
            addText(empty,recipes.isEmpty()?"Añade una receta a mano o tráetela de ChatGPT. Siempre la tendrás cerca, incluso sin conexión.":"Prueba otro ingrediente o cambia los filtros.",16,MUTED,false);
            if(recipes.isEmpty())empty.addView(button("Probar con una receta de ejemplo",this::sample,true));
            results.addView(empty); return;
        }
        for(Recipe r:visible) {
            LinearLayout card=box(); card.setPadding(dp(18),dp(14),dp(18),dp(14)); card.setBackground(shape(Color.WHITE,18));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.setMargins(0,dp(5),0,dp(9)); card.setLayoutParams(cp);
            addText(card,r.category.toUpperCase(Locale.ROOT)+(r.favorite?"   ★":""),12,GREEN,true);
            addText(card,r.title,23,INK,true);
            addText(card,(r.minutes==0?"Tiempo sin indicar":r.minutes+" min")+"  ·  "+r.servings+(r.servings==1?" ración":" raciones"),14,MUTED,false);
            addText(card,r.kcal==null?"Nutrición sin completar":number(r.kcal)+" kcal / ración"+(r.estimated?" · estimadas":""),14,GREEN,false);
            card.setOnClickListener(v->detail(r)); card.setFocusable(true); card.setContentDescription("Abrir receta: "+r.title);
            results.addView(card);
        }
    }
    private String number(Double n) { return n==null?"—":String.format(Locale.getDefault(),"%.0f",n); }
    private void detail(Recipe r) {
        current=r; screen="detail"; base("TU RECETA GUARDADA",true);
        addText(body,r.category,14,GREEN,true); addText(body,r.title,32,INK,true);
        addText(body,(r.minutes==0?"Tiempo sin indicar":r.minutes+" minutos")+"  ·  "+r.servings+(r.servings==1?" ración":" raciones"),16,MUTED,false);
        body.addView(button(r.favorite?"★  En tus favoritas":"☆  Guardar en favoritas",()->{
            r.favorite=!r.favorite;
            if(persist(new ArrayList<>(recipes)))detail(r); else r.favorite=!r.favorite;
        },false));
        LinearLayout nutrition=box(); nutrition.setBackground(shape(0xFFEAF0E6,18)); nutrition.setPadding(dp(16),dp(12),dp(16),dp(12));
        addText(nutrition,"POR RACIÓN"+(r.estimated?" · ESTIMACIÓN":" · VALORES INTRODUCIDOS"),12,GREEN,true);
        addText(nutrition,number(r.kcal)+" kcal",30,INK,true);
        addText(nutrition,"Proteínas  "+number(r.protein)+" g\nHidratos     "+number(r.carbs)+" g\nGrasas        "+number(r.fat)+" g",16,INK,false);
        addText(nutrition,"— = sin datos. Los valores se introducen o importan; no se calculan automáticamente.",12,MUTED,false); body.addView(nutrition);
        addText(body,"Ingredientes",24,INK,true);
        addText(body,"Cantidades para "+r.servings+" raciones. Marca lo que ya tienes listo.",14,MUTED,false);
        for(String i:r.ingredients) { CheckBox c=new CheckBox(this); c.setText(i); c.setTextSize(17); c.setTextColor(INK); c.setMinHeight(dp(48)); body.addView(c); }
        addText(body,"A cocinar",24,INK,true);
        Switch awake=new Switch(this); awake.setText("Mantener la pantalla encendida"); awake.setMinHeight(dp(48));
        awake.setOnCheckedChangeListener((v,checked)->{ if(checked)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }); body.addView(awake);
        for(int i=0;i<r.steps.size();i++) {
            addText(body,String.format(Locale.ROOT,"%02d",i+1),14,GREEN,true); addText(body,r.steps.get(i),18,INK,false);
        }
        if(!r.notes.isEmpty()) { addText(body,"Tu toque",24,INK,true); addText(body,r.notes,17,INK,false); }
        if(!r.source.isEmpty()) { addText(body,"Origen",18,INK,true); TextView s=text(r.source,14,MUTED,false); s.setTextIsSelectable(true); body.addView(s); }
        body.addView(button("Editar receta",()->editor(r),true));
        body.addView(button("Exportar esta receta",()->export(Collections.singletonList(r)),false));
        body.addView(button("Eliminar receta",()->new AlertDialog.Builder(this).setTitle("¿Eliminar esta receta?").setMessage(r.title+" se borrará del móvil. Las copias exportadas se conservan.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{List<Recipe> next=new ArrayList<>(recipes);next.remove(r);if(persist(next))home();}).show(),false));
    }
    private TextWatcher watch(Runnable run) { return new TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){} public void onTextChanged(CharSequence s,int start,int before,int count){run.run();} public void afterTextChanged(Editable e){}}; }
    private EditText field(String key,String label,String value,boolean multiline,int inputType) {
        addText(body,label,14,INK,true);
        EditText e=new EditText(this); e.setTextSize(16); e.setText(value); e.setInputType(inputType); e.setSingleLine(!multiline);
        if(multiline){ e.setMinLines(3); e.setGravity(Gravity.TOP); }
        e.setPadding(dp(12),dp(10),dp(12),dp(10)); e.setBackground(shape(Color.WHITE,12)); e.setContentDescription(label);
        body.addView(e,new LinearLayout.LayoutParams(-1,-2)); fields.put(key,e); e.addTextChangedListener(watch(()->dirty=true));return e;
    }
    private void editor(Recipe r) {
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        screen="editor";editing=r; fields.clear(); base(r==null?"UNA NUEVA FAVORITA":"AJUSTA A TU GUSTO",true);
        addText(body,r==null?"Guarda algo rico.":"Tu receta, a tu manera.",30,INK,true);
        int txt=android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
        int multi=txt|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        int num=android.text.InputType.TYPE_CLASS_NUMBER;
        field("title","Nombre de la receta",r==null?"":r.title,false,txt);
        field("category","Categoría (por ejemplo, Cena)",r==null?"Comida":r.category,false,txt);
        field("minutes","Tiempo total en minutos (0 si no lo sabes)",r==null?"0":""+r.minutes,false,num);
        field("servings","Número de raciones",r==null?"2":""+r.servings,false,num);
        field("ingredients","Ingredientes · uno por línea, con cantidades",r==null?"":String.join("\n",r.ingredients),true,multi);
        field("steps","Preparación · un paso por línea",r==null?"":String.join("\n",r.steps),true,multi);
        addText(body,"Nutrición por ración",23,INK,true);
        addText(body,"Opcional. Deja en blanco lo que no sepas.",14,MUTED,false);
        int dec=num|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL;
        field("kcal","Energía (kcal)",r==null||r.kcal==null?"":r.kcal.toString(),false,dec);
        field("protein_g","Proteínas (g)",r==null||r.protein==null?"":r.protein.toString(),false,dec);
        field("carbs_g","Hidratos (g)",r==null||r.carbs==null?"":r.carbs.toString(),false,dec);
        field("fat_g","Grasas (g)",r==null||r.fat==null?"":r.fat.toString(),false,dec);
        estimated=new CheckBox(this); estimated.setText("Los valores nutricionales son estimados"); estimated.setChecked(r==null||r.estimated); estimated.setMinHeight(dp(48));estimated.setOnCheckedChangeListener((v,c)->dirty=true);body.addView(estimated);
        field("notes","Notas y trucos",r==null?"":r.notes,true,multi);
        field("source","Origen o enlace (opcional)",r==null?"":r.source,false,android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        body.addView(button("Guardar receta",this::saveEditor,true)); dirty=false;
    }
    private String value(String k) { return fields.get(k).getText().toString().trim(); }
    private JSONArray lineArray(String s) { JSONArray a=new JSONArray(); for(String line:s.split("\n"))if(!line.trim().isEmpty())a.put(line.trim());return a; }
    private void saveEditor() {
        try {
            JSONObject o=new JSONObject().put("title",value("title")).put("category",value("category"))
                .put("minutes",Integer.parseInt(value("minutes"))).put("servings",Integer.parseInt(value("servings")))
                .put("ingredients",lineArray(value("ingredients"))).put("steps",lineArray(value("steps")))
                .put("notes",value("notes")).put("source",value("source"));
            JSONObject n=new JSONObject().put("estimated",estimated.isChecked());
            for(String k:new String[]{"kcal","protein_g","carbs_g","fat_g"})n.put(k,value(k).isEmpty()?JSONObject.NULL:Double.parseDouble(value(k).replace(',','.')));
            o.put("nutrition",n);
            if(editing!=null)o.put("id",editing.id).put("favorite",editing.favorite);
            Recipe r=Recipe.fromJson(o);
            for(Recipe old:recipes)if(!old.id.equals(r.id)&&Recipe.normalize(old.title).equals(Recipe.normalize(r.title)))throw new JSONException("Ya hay una receta con ese nombre. Cámbialo para distinguirlas.");
            List<Recipe> next=new ArrayList<>(recipes); if(editing==null)next.add(r); else { int index=-1; for(int i=0;i<next.size();i++)if(next.get(i).id.equals(editing.id)){index=i;break;} if(index<0)throw new JSONException("La receta ya no existe. Vuelve al recetario."); next.set(index,r); }
            if(persist(next)){dirty=false;hideKeyboard();detail(r);toast("Receta guardada");}
        } catch(NumberFormatException e) { error("Revisa minutos, raciones y nutrientes. Usa solo números y no dejes vacíos minutos o raciones."); }
        catch(Exception e){error(e.getMessage());}
    }
    private void showImport() {
        screen="import"; base("DE TU CHAT A TU COCINA",true);
        addText(body,"Tráete una receta.",32,INK,true);
        addText(body,"1. Copia la petición y envíala al chat donde tienes la receta.\n2. Copia su respuesta JSON y pégala aquí, o abre el archivo que te genere.\n3. Revisa y guarda.",17,MUTED,false);
        body.addView(button("Copiar petición para ChatGPT",()->{ ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Petición ComidApp",PROMPT));toast("Petición copiada. Pégala en tu chat.");},false));
        body.addView(button("Abrir archivo de receta o copia",()->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            try{startActivityForResult(i,10);}catch(ActivityNotFoundException e){error("No hay un selector de archivos instalado. Pega el JSON debajo.");}
        },false));
        importInput=new EditText(this); importInput.setHint("Pega aquí el JSON de ChatGPT…"); importInput.setContentDescription("JSON de la receta"); importInput.setGravity(Gravity.TOP); importInput.setMinLines(7);
        importInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        importInput.setBackground(shape(Color.WHITE,14));importInput.setPadding(dp(14),dp(14),dp(14),dp(14));importInput.setTextSize(14);
        body.addView(importInput,new LinearLayout.LayoutParams(-1,-2));
        body.addView(button("Revisar importación",()->preview(importInput.getText().toString()),true));
        addText(body,"Todo se procesa en tu móvil. No se conecta a ChatGPT ni sube tus recetas a ningún servicio.",13,MUTED,false);
    }
    private void preview(String json) {
        try {
            List<Recipe> incoming=Recipe.parseImport(json);
            List<Recipe> next=Recipe.merge(recipes,incoming);
            int added=next.size()-recipes.size();
            StringBuilder desc=new StringBuilder();
            for(Recipe r:incoming)desc.append("• ").append(r.title).append(" · ").append(r.servings).append(" raciones\n");
            desc.append("\nSe añadirán ").append(added).append(" recetas. Se omitirán ").append(incoming.size()-added).append(" duplicados por nombre o identificador. No se reemplaza ninguna receta existente.");
            if(incoming.size()==1){Recipe r=incoming.get(0);desc.append("\n\nIngredientes\n").append(String.join("\n",r.ingredients)).append("\n\nPreparación\n").append(String.join("\n",r.steps)).append("\n\nNutrición por ración: ").append(number(r.kcal)).append(" kcal").append(r.estimated?" (estimadas)":"");}
            ScrollView scroll=new ScrollView(this);TextView contents=text(desc.toString(),16,INK,false);contents.setPadding(dp(24),dp(12),dp(24),dp(12));scroll.addView(contents);
            new AlertDialog.Builder(this).setTitle("Revisa antes de guardar").setView(scroll).setNegativeButton("Cancelar",null)
                .setPositiveButton("Guardar "+added,(d,w)->{if(persist(next)){hideKeyboard();home();toast(added+" recetas añadidas");}}).show();
        }catch(Exception e){error("No se pudo importar. "+e.getMessage()+"\n\nUsa la petición para ChatGPT para obtener el formato compatible. No se ha guardado nada.");}
    }
    private String read(Uri uri) throws Exception {
        try(InputStream in=getContentResolver().openInputStream(uri);ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            if(in==null)throw new IOException("No se puede abrir el archivo.");
            byte[] buf=new byte[8192];int count;
            while((count=in.read(buf))!=-1){if(out.size()+count>Recipe.MAX_BYTES)throw new IOException("El archivo supera los 2 MB.");out.write(buf,0,count);}
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }
    private void receive(Intent i) {
        if(i==null||!Intent.ACTION_SEND.equals(i.getAction()))return;
        showImport();
        CharSequence text=i.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if(text!=null){importInput.setText(text);return;}
        Uri uri=i.getParcelableExtra(Intent.EXTRA_STREAM);
        if(uri!=null)try{importInput.setText(read(uri));preview(importInput.getText().toString());}catch(Exception e){error(e.getMessage());}
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null)return;
        try {
            if(request==10){String json=read(data.getData());if(!screen.equals("import"))showImport();importInput.setText(json);preview(json);}
            if(request==11 && exportText!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){if(out==null)throw new IOException("No se puede escribir el archivo.");out.write(exportText.getBytes(StandardCharsets.UTF_8));}exportText=null;toast("Copia guardada");}
        }catch(Exception e){error("No se pudo completar la operación. "+e.getMessage());}
    }
    private void export(List<Recipe> selected) {
        try {
            exportText=Recipe.export(selected);
            Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
            i.putExtra(Intent.EXTRA_TITLE,"comidapp-"+new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date())+".json");startActivityForResult(i,11);
        }catch(Exception e){error("No se pudo exportar. "+e.getMessage());}
    }
    private void settings() {
        screen="settings";base("CUIDA TU RECETARIO",true);addText(body,"Tus recetas, contigo.",30,INK,true);
        addText(body,"Guardadas solo en este móvil",21,INK,true);
        addText(body,"ComidApp funciona sin conexión, sin cuenta y sin permisos de Internet. Desinstalarla o borrar sus datos elimina las recetas. Exporta una copia para conservarlas o llevarlas a otro móvil.",17,MUTED,false);
        body.addView(button("Exportar todas mis recetas ("+recipes.size()+")",()->export(recipes),true));
        body.addView(button("Importar recetas o una copia",this::showImport,false));
        addText(body,"Añadir desde cualquier chat",21,INK,true);
        addText(body,"En Importar encontrarás una petición para copiar en ChatGPT. Su respuesta JSON se puede pegar aquí o guardar como archivo. La importación añade recetas nuevas y omite duplicados; no reemplaza cambios existentes.",17,MUTED,false);
        addText(body,"Sobre la nutrición",21,INK,true);
        addText(body,"Los nutrientes se muestran por ración. Puedes introducirlos tú o pedir una estimación a ChatGPT. La aplicación no verifica ni calcula esos valores. Revisa las cantidades y las raciones al importar.",17,MUTED,false);
        addText(body,"ComidApp 0.1 · Hecha para volver a cocinarlo",13,GREEN,true);
    }
    private void sample() {
        try(InputStream in=getAssets().open("sample.json")) {
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            preview(out.toString("UTF-8"));
        } catch(Exception e){error(e.getMessage());}
    }
    @Override public void onBackPressed() {
        if(screen.equals("editor")&&dirty){new AlertDialog.Builder(this).setTitle("¿Salir sin guardar?").setMessage("Los cambios de esta receta se perderán.").setNegativeButton("Seguir editando",null).setPositiveButton("Salir",(d,w)->home()).show();return;}
        if(screen.equals("import")&&importInput!=null&&!importInput.getText().toString().trim().isEmpty()){
            new AlertDialog.Builder(this).setTitle("¿Salir de la importación?").setMessage("El texto pegado no se guardará.").setNegativeButton("Seguir aquí",null).setPositiveButton("Salir",(d,w)->home()).show();return;
        }
        if(!screen.equals("home")){home();return;}super.onBackPressed();
    }
}
