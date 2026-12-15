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
    private static final int CREAM=0xFFFAF9F6, INK=0xFF172F2A, GREEN=0xFF16483F,
            MUTED=0xFF63736C, LINE=0xFFE7E6DF, CORAL=0xFFE8552E, GOLD=0xFFD98A00;
    private static final String[] TABS={"Mis recetas","Favoritas","","Rápidas","Ajustes"};
    private LinearLayout root, body, bar, photoBox;
    private List<Recipe> recipes=new ArrayList<>();
    private RecipeStore store;
    private Photos photos;
    private String screen="home", draftPhoto="", exportId;
    private int tab;
    private String[] queries={"","","",""}, filters={"Todas","Todas","","Todas"};
    private boolean dirty, loadingFailed;
    private EditText importInput;
    private Recipe editing, current;
    private final Map<String,EditText> fields=new LinkedHashMap<>();
    private final Set<String> selected=new LinkedHashSet<>();
    private CheckBox estimated;
    private ListView list;
    private TextView counter;
    private final List<Recipe> visible=new ArrayList<>();
    private final BaseAdapter adapter=new BaseAdapter() {
        public int getCount(){return visible.size();}
        public Recipe getItem(int i){return visible.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int i,View old,ViewGroup parent){return card(getItem(i));}
    };
    public static final String PROMPT = "Convierte todas las recetas distintas de esta conversación en una única lista JSON de ComidApp. Devuelve solo un bloque de código JSON con un objeto por receta, incluso si hay una sola. Ejemplo: [{\"title\":\"Nombre\",\"categories\":[\"Comida\",\"Cena\"],\"minutes\":30,\"servings\":2,\"ingredients\":[\"cantidad + ingrediente\"],\"steps\":[\"Un paso por elemento\"],\"nutrition\":{\"kcal\":null,\"protein_g\":null,\"carbs_g\":null,\"fat_g\":null,\"estimated\":true},\"notes\":\"\",\"source\":\"\"}]. Usa nombres distintos. Elige las etiquetas que correspondan entre Desayuno, Almuerzo, Comida, Merienda y Cena. Incluye cantidades totales y todos los pasos. Nutrientes estimados POR RACIÓN en kcal y gramos, usa null si no puedes estimarlos. Minutos enteros (0 si se desconoce) y raciones enteras positivas. Omite id y photo.";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        store=new RecipeStore(this);
        photos=new Photos(this);
        try { recipes=store.load(); }
        catch(Exception e) { loadingFailed=true; error("No se pudo leer tu colección. No la sobrescribiremos. Cierra y vuelve a abrir la aplicación."); }
        if(state==null){home();receive(getIntent());return;}
        tab=state.getInt("tab");
        queries=state.getStringArray("queries");
        filters=state.getStringArray("filters");
        exportId=state.getString("exportId");
        Recipe previous=find(state.getString("current"));
        switch(state.getString("screen","home")){
            case "import":
                showImport();
                importInput.setText(state.getString("draft",""));
                break;
            case "editor":
                editor(previous);
                for(String k:fields.keySet())fields.get(k).setText(state.getString("field_"+k));
                estimated.setChecked(state.getBoolean("estimated"));
                draftPhoto=state.getString("photo","");
                selected.clear();selected.addAll(state.getStringArrayList("tags"));
                renderEditorOptions();
                dirty=state.getBoolean("dirty");
                break;
            case "detail": if(previous!=null){detail(previous);break;}
            default: home();
        }
    }
    private Recipe find(String id){
        for(Recipe r:recipes)if(r.id.equals(id))return r;
        return null;
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("screen",screen);out.putInt("tab",tab);
        out.putStringArray("queries",queries);out.putStringArray("filters",filters);
        out.putString("exportId",exportId);
        if(screen.equals("import") && importInput.length()<100000)
            out.putString("draft",importInput.getText().toString());
        if(screen.equals("detail"))out.putString("current",current.id);
        if(screen.equals("editor")) {
            out.putString("current",editing==null?null:editing.id);
            out.putString("photo",draftPhoto);
            out.putStringArrayList("tags",new ArrayList<>(selected));
            for(String key:fields.keySet())out.putString("field_"+key,fields.get(key).getText().toString());
            out.putBoolean("estimated",estimated.isChecked());
            out.putBoolean("dirty",dirty);
        }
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
        b.setTextColor(primary?Color.WHITE:GREEN); b.setBackground(shape(primary?GREEN:0xFFE5EEE9,14));
        b.setPadding(dp(16),dp(10),dp(16),dp(10)); b.setMinHeight(dp(48));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.setMargins(0,dp(5),0,dp(5)); b.setLayoutParams(p);
        b.setOnClickListener(v->click.run()); return b;
    }
    private LinearLayout box() { LinearLayout b=new LinearLayout(this); b.setOrientation(LinearLayout.VERTICAL); return b; }

    private LinearLayout row(){
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }
    private LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,-2,1);}
    private TextView heading(String label,int size){
        TextView t=text(label,size,INK,true);
        t.setTypeface(Typeface.SERIF,Typeface.BOLD);
        t.setLetterSpacing(-0.035f);
        return t;
    }
    private ImageView icon(int res,int color,int size){
        ImageView i=new ImageView(this);
        i.setImageResource(res);i.setColorFilter(color);
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));
        return i;
    }
    private ImageView action(int res,String label,Runnable run){
        ImageView v=icon(res,INK,48);
        v.setPadding(dp(12),dp(12),dp(12),dp(12));
        v.setContentDescription(label);v.setFocusable(true);
        v.setOnClickListener(x->run.run());
        return v;
    }
    private void base(String label, boolean back) {
        hideKeyboard();
        root=box();root.setBackgroundColor(CREAM);
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                    i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
        });
        bar=row();bar.setPadding(dp(back?6:20),dp(back?3:12),dp(12),dp(4));
        if(back)bar.addView(action(R.drawable.ic_back,"Volver",this::onBackPressed));
        bar.addView(back?text(label,17,INK,true):heading(label,32),weight());
        root.addView(bar);
        body=box();body.setPadding(dp(18),0,dp(18),dp(20));
        if(back || tab==4){
            ScrollView scroll=new ScrollView(this);
            scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        } else {
            body.setPadding(dp(18),dp(4),dp(18),0);
            root.addView(body);
        }
        setContentView(root);root.requestApplyInsets();
    }
    private boolean persist(List<Recipe> next) {
        if(loadingFailed) { error("La colección no pudo leerse. Reinicia la aplicación antes de guardar."); return false; }
        try { store.save(next); recipes=next; return true; }
        catch(Exception e) { error("No se pudo guardar. Tus datos anteriores se conservan. "+e.getMessage()); return false; }
    }
    private void error(String msg) { new AlertDialog.Builder(this).setTitle("Revisa este detalle").setMessage(msg).setPositiveButton("Entendido",null).show(); }
    private void toast(String msg) { Toast.makeText(this,msg,Toast.LENGTH_SHORT).show(); }
    private void hideKeyboard() { if(getCurrentFocus()!=null)((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(getCurrentFocus().getWindowToken(),0); }

    private void navigation(){
        LinearLayout nav=row();
        nav.setBackgroundColor(Color.WHITE);
        nav.setElevation(dp(6));
        nav.setPadding(dp(4),dp(10),dp(4),dp(9));
        int[] icons={R.drawable.ic_book,R.drawable.ic_star,R.drawable.ic_plus,R.drawable.ic_clock,R.drawable.ic_gear};
        String[] names={"Recetas","Favoritas","Nueva receta","Rápidas","Ajustes"};
        for(int i=0;i<icons.length;i++){
            int index=i;
            int color=tab==i?GREEN:MUTED;
            LinearLayout item=box();item.setGravity(Gravity.CENTER);
            ImageView image=icon(icons[i],i==2?Color.WHITE:color,i==2?52:24);
            if(i==2){
                image.setBackground(shape(CORAL,15));
                image.setPadding(dp(10),dp(10),dp(10),dp(10));
            }
            item.addView(image);
            if(i!=2){
                TextView caption=text(names[i],11,color,tab==i);
                caption.setGravity(Gravity.CENTER);caption.setPadding(0,dp(3),0,0);
                item.addView(caption);
            }
            item.setSelected(tab==i);
            item.setContentDescription(names[i]);item.setFocusable(true);
            item.setOnClickListener(v->{if(index==2)chooseNew();else{tab=index;home();}});
            item.setMinimumHeight(dp(52));nav.addView(item,weight());
        }
        root.addView(nav);
    }
    private void chooseNew(){
        hideKeyboard();
        Dialog dialog=new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout sheet=box();sheet.setBackground(shape(CREAM,24));
        sheet.setPadding(dp(22),dp(16),dp(22),dp(32));
        sheet.addView(heading("Nueva receta",28));
        String[] names={"Escribir a mano","Importar recetas"};
        for(int j=0;j<2;j++){
            boolean manual=j==0;
            LinearLayout option=row();
            option.setPadding(dp(16),dp(14),dp(14),dp(14));
            option.setBackground(shape(Color.WHITE,18));
            option.addView(icon(manual?R.drawable.ic_pen:R.drawable.ic_download,CORAL,24));
            LinearLayout labels=box();labels.setPadding(dp(14),0,0,0);
            labels.addView(text(names[j],17,INK,true));
            TextView subtitle=text(manual?"Añade ingredientes, pasos y foto":"Desde ChatGPT, un archivo o una copia",13,MUTED,false);
            subtitle.setPadding(0,0,0,0);labels.addView(subtitle);
            option.addView(labels,weight());
            option.setOnClickListener(v->{dialog.dismiss();if(manual)editor(null);else showImport();});
            option.setFocusable(true);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(10);
            sheet.addView(option,lp);
        }
        dialog.setContentView(sheet);
        Window window=dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setGravity(Gravity.BOTTOM);
        window.setLayout(-1,-2);
        dialog.show();
    }
    private TextView chip(String label, boolean active) {
        TextView t=text(label,14,active?Color.WHITE:GREEN,true);
        t.setGravity(Gravity.CENTER);t.setSelected(active);
        t.setPadding(dp(15),dp(9),dp(15),dp(9));
        t.setBackground(shape(active?GREEN:0xffe9eee9,20));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(0,dp(6),dp(7),dp(6));
        t.setLayoutParams(lp);t.setFocusable(true);
        return t;
    }
    private void home(){
        screen="home";dirty=false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if(tab==4){settings();navigation();return;}
        base(TABS[tab],false);
        counter=text("",14,GREEN,true);counter.setPadding(dp(12),dp(6),dp(12),dp(6));
        counter.setBackground(shape(0xffe5eee7,18));bar.addView(counter);
        if(tab==3)addText(body,"Listas en 30 minutos o menos",15,MUTED,false);
        LinearLayout searchBox=row();
        GradientDrawable border=shape(Color.WHITE,17);border.setStroke(dp(1),LINE);
        searchBox.setBackground(border);searchBox.setPadding(dp(15),0,dp(4),0);
        searchBox.addView(icon(R.drawable.ic_search,MUTED,21));
        EditText search=new EditText(this);
        search.setSingleLine(true);search.setTextSize(16);search.setBackground(null);
        search.setTextColor(INK);search.setHintTextColor(MUTED);
        search.setPadding(dp(10),0,0,0);
        search.setHint(tab==1?"Buscar en favoritas":"Buscar receta o ingrediente");
        search.setContentDescription(search.getHint());
        search.setText(queries[tab]);searchBox.addView(search,weight());
        body.addView(searchBox,new LinearLayout.LayoutParams(-1,dp(51)));
        HorizontalScrollView strip=new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout chips=row();chips.setPadding(0,dp(8),0,dp(8));
        Set<String> meals=new LinkedHashSet<>();meals.add("Todas");meals.addAll(Recipe.MEALS);
        for(Recipe r:recipes)meals.addAll(r.categories);
        if(!meals.contains(filters[tab]))filters[tab]="Todas";
        for(String meal:meals){
            TextView t=chip(meal,meal.equals(filters[tab]));
            t.setOnClickListener(v->{
                filters[tab]=meal;
                for(int j=0;j<chips.getChildCount();j++){
                    TextView child=(TextView)chips.getChildAt(j);
                    child.setSelected(child==v);
                    child.setBackground(shape(child==v?GREEN:0xffe9eee9,20));
                    child.setTextColor(child==v?Color.WHITE:GREEN);
                }
                renderResults();
            });
            chips.addView(t);
            if(t.isSelected())strip.post(()->strip.scrollTo(Math.max(0,t.getLeft()-dp(20)),0));
        }
        strip.addView(chips);body.addView(strip);
        list=new ListView(this);list.setDivider(null);list.setDividerHeight(dp(12));
        list.setPadding(dp(16),0,dp(16),dp(20));list.setClipToPadding(false);
        list.setAdapter(adapter);
        list.setOnItemClickListener((p,v,i,id)->detail(visible.get(i)));
        root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        navigation();
        search.addTextChangedListener(watch(()->{queries[tab]=search.getText().toString();renderResults();}));
        renderResults();
    }

    private void renderResults(){
        visible.clear();
        for(Recipe r:recipes){
            if(tab==1 && !r.favorite)continue;
            if(tab==3 && (r.minutes==0 || r.minutes>30))continue;
            if(!filters[tab].equals("Todas") && !r.categories.contains(filters[tab]))continue;
            if(r.matches(queries[tab]))visible.add(r);
        }
        visible.sort((a,b)->a.title.compareToIgnoreCase(b.title));
        counter.setText(String.valueOf(visible.size()));
        if(list.getEmptyView()!=null)root.removeView(list.getEmptyView());
        LinearLayout empty=box();empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(24),0,dp(24),dp(10));
        FoodArt art=new FoodArt(this,"tomate");round(art,50);empty.addView(art,dp(94),dp(94));
        boolean filtering=!queries[tab].isEmpty() || !filters[tab].equals("Todas");
        String title=filtering?"Sin resultados":tab==1?"Aún no hay favoritas":tab==3?"Sin recetas rápidas":"Tu primera receta";
        String info=filtering?"Prueba con otro ingrediente o cambia el filtro.":tab==1?
            "Toca la estrella de una receta para verla aquí.":tab==3?"Aquí verás las recetas de hasta 30 minutos.":
            "Pulsa + para escribirla o importar varias a la vez.";
        TextView headline=heading(title,24);headline.setGravity(Gravity.CENTER);empty.addView(headline);
        TextView hint=text(info,16,MUTED,false);hint.setGravity(Gravity.CENTER);empty.addView(hint);
        if(recipes.isEmpty() && tab==0 && !filtering)empty.addView(button("Ver receta de ejemplo",this::sample,false));
        root.addView(empty,root.getChildCount()-1,new LinearLayout.LayoutParams(-1,0,1));
        list.setEmptyView(empty);
        adapter.notifyDataSetChanged();list.setSelection(0);
    }
    private void round(View v,int radius) {
        v.setBackground(shape(0xffF7EBDD,radius));
        v.setClipToOutline(true);
    }
    private View cover(Recipe r, int width){
        android.graphics.Bitmap data=photos.bitmap(r.photo,width);
        if(data==null)return new FoodArt(this,r.title);
        ImageView view=new ImageView(this);view.setScaleType(ImageView.ScaleType.CENTER_CROP);
        view.setImageBitmap(data);return view;
    }
    private String number(Double n){
        if(n==null)return "—";
        return String.format(Locale.getDefault(),n==Math.floor(n)?"%.0f":"%.1f",n);
    }
    private String portions(Recipe r){return r.servings+(r.servings==1?" ración":" raciones");}
    private View card(Recipe r){
        LinearLayout card=row();card.setPadding(dp(16),dp(12),dp(12),dp(12));
        GradientDrawable bg=shape(Color.WHITE,22);bg.setStroke(dp(1),LINE);card.setBackground(bg);
        LinearLayout content=box();content.setPadding(0,0,dp(10),0);
        TextView title=text(r.title,19,INK,true);title.setMaxLines(3);
        title.setEllipsize(TextUtils.TruncateAt.END);title.setLetterSpacing(-0.02f);
        title.setPadding(0,0,0,dp(5));content.addView(title);
        if(!r.categories.isEmpty()){
            TextView tags=text(r.tags(),13,0xffAF4223,true);
            tags.setPadding(0,0,0,dp(6));content.addView(tags);
        }
        LinearLayout meta=row();
        if(r.favorite)meta.addView(icon(R.drawable.ic_saved,GOLD,16));
        if(r.minutes>0)meta.addView(icon(R.drawable.ic_clock,MUTED,15));
        String info=(r.minutes>0?r.minutes+" min  ·  ":"")+(r.kcal==null?portions(r):(r.estimated?"≈":"")+number(r.kcal)+" kcal");
        TextView summary=text(info,13,MUTED,false);summary.setPadding(r.minutes>0||r.favorite?dp(4):0,0,0,0);
        meta.addView(summary);content.addView(meta);card.addView(content,weight());
        View art=cover(r,dp(96));round(art,15);
        card.addView(art,dp(96),dp(96));
        return card;
    }
    private void star(ImageView v,Recipe r){
        v.setImageResource(r.favorite?R.drawable.ic_saved:R.drawable.ic_star);
        v.setColorFilter(r.favorite?GOLD:INK);
        v.setContentDescription(r.favorite?"Quitar de favoritas":"Guardar en favoritas");
    }
    private void detail(Recipe r){
        current=r;screen="detail";base("",true);
        bar.addView(action(R.drawable.ic_pen,"Editar receta",()->editor(r)));
        ImageView favorite=action(R.drawable.ic_star,"Favorita",()->{});
        star(favorite,r);
        favorite.setOnClickListener(v->{
            r.favorite=!r.favorite;
            if(!persist(recipes))r.favorite=!r.favorite;
            star(favorite,r);
        });
        bar.addView(favorite);
        if(!r.photo.isEmpty()){
            View photo=cover(r,960);round(photo,22);
            body.addView(photo,-1,dp(224));
        }
        body.addView(heading(r.title,30));
        if(!r.categories.isEmpty())addText(body,r.tags(),15,0xffAE4326,true);
        addText(body,(r.minutes>0?r.minutes+" min  ·  ":"")+portions(r),15,MUTED,false);
        if(r.kcal!=null||r.protein!=null||r.carbs!=null||r.fat!=null){
            LinearLayout nutrients=box();nutrients.setPadding(dp(14),dp(8),dp(14),dp(10));
            nutrients.setBackground(shape(0xffE6F0EB,18));
            addText(nutrients,r.estimated?"Estimación por ración":"Por ración",13,GREEN,true);
            LinearLayout values=row();
            Double[] amounts={r.kcal,r.protein,r.carbs,r.fat};
            String[] labels={"kcal","Proteínas","Hidratos","Grasas"};
            for(int i=0;i<4;i++){
                LinearLayout col=box();col.setGravity(Gravity.CENTER);
                col.addView(text(number(amounts[i])+(i>0&&amounts[i]!=null?" g":""),16,INK,true),-2,-2);
                col.addView(text(labels[i],12,MUTED,false),-2,-2);values.addView(col,weight());
            }
            nutrients.addView(values);body.addView(nutrients);
        }
        body.addView(heading("Ingredientes",24));
        for(String i:r.ingredients) { CheckBox c=new CheckBox(this); c.setText(i); c.setTextSize(17); c.setTextColor(INK); c.setMinHeight(dp(48)); body.addView(c); }
        body.addView(heading("Preparación",24));
        Switch awake=new Switch(this); awake.setText(R.string.awake); awake.setMinHeight(dp(48));
        awake.setOnCheckedChangeListener((v,checked)->{ if(checked)getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); }); body.addView(awake);
        for(int i=0;i<r.steps.size();i++) {
            addText(body,String.format(Locale.ROOT,"%02d",i+1),14,GREEN,true); addText(body,r.steps.get(i),18,INK,false);
        }
        if(!r.notes.isEmpty()) { addText(body,"Tu toque",24,INK,true); addText(body,r.notes,17,INK,false); }
        if(!r.source.isEmpty()) { addText(body,"Origen",18,INK,true); TextView s=text(r.source,14,MUTED,false); s.setTextIsSelectable(true); body.addView(s); }

        body.addView(button("Exportar esta receta",()->export(Collections.singletonList(r)),false));
        body.addView(button("Eliminar receta",()->new AlertDialog.Builder(this).setTitle("¿Eliminar esta receta?").setMessage(r.title+" se borrará del móvil. Las copias exportadas se conservan.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{List<Recipe> next=new ArrayList<>(recipes);next.remove(r);if(persist(next)){photos.remove(r.photo);home();}}).show(),false));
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

        screen="editor";editing=r;fields.clear();base(r==null?"Nueva receta":"Editar receta",true);
        TextView save=text("Guardar",16,GREEN,true);save.setPadding(dp(10),dp(12),dp(10),dp(12));
        save.setOnClickListener(v->saveEditor());bar.addView(save);
        selected.clear();if(r!=null)selected.addAll(r.categories);
        draftPhoto=r==null?"":r.photo;
        int txt=android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
        int multi=txt|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE;
        int num=android.text.InputType.TYPE_CLASS_NUMBER;
        field("title","Nombre de la receta",r==null?"":r.title,false,txt);

        photoBox=box();body.addView(photoBox);renderEditorOptions();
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
        estimated=new CheckBox(this); estimated.setText(R.string.estimated); estimated.setChecked(r==null||r.estimated); estimated.setMinHeight(dp(48));estimated.setOnCheckedChangeListener((v,c)->dirty=true);body.addView(estimated);
        field("notes","Notas y trucos",r==null?"":r.notes,true,multi);
        field("source","Origen o enlace (opcional)",r==null?"":r.source,false,android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        body.addView(button("Guardar receta",this::saveEditor,true)); dirty=false;
    }
    private String value(String k) { return fields.get(k).getText().toString().trim(); }
    private JSONArray lineArray(String s) { JSONArray a=new JSONArray(); for(String line:s.split("\n"))if(!line.trim().isEmpty())a.put(line.trim());return a; }
    private void saveEditor() {
        try {
            JSONObject o=new JSONObject().put("title",value("title")).put("categories",new JSONArray(selected)).put("photo",draftPhoto)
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
            if(persist(next)){
                if(editing!=null && !editing.photo.equals(r.photo))photos.remove(editing.photo);
                dirty=false;hideKeyboard();detail(r);toast("Receta guardada");
            }
        } catch(NumberFormatException e) { error("Revisa minutos, raciones y nutrientes. Usa solo números y no dejes vacíos minutos o raciones."); }
        catch(Exception e){error(e.getMessage());}
    }

    private void discardDraftPhoto(){
        if(editing==null || !draftPhoto.equals(editing.photo))photos.remove(draftPhoto);
    }
    private void renderEditorOptions(){
        photoBox.removeAllViews();
        addText(photoBox,"Tipo de comida · elige uno o varios",14,INK,true);
        Set<String> choices=new LinkedHashSet<>(Recipe.MEALS);
        if(editing!=null)choices.addAll(editing.categories);
        LinearLayout pair=null;
        int n=0;
        for(String tag:choices){
            if(n++%2==0){pair=row();photoBox.addView(pair);}
            boolean on=selected.contains(tag);
            TextView choice=chip((on?"✓  ":"")+tag,on);
            choice.setContentDescription(tag);
            choice.setOnClickListener(v->{
                if(!selected.remove(tag))selected.add(tag);
                dirty=true;renderEditorOptions();
            });
            LinearLayout.LayoutParams lp=weight();lp.setMargins(0,dp(3),dp(6),dp(3));
            pair.addView(choice,lp);
        }
        if(n%2==1)pair.addView(new Space(this),weight());
        if(!draftPhoto.isEmpty()){
            ImageView image=new ImageView(this);
            image.setImageBitmap(photos.bitmap(draftPhoto,960));image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            round(image,16);photoBox.addView(image,-1,dp(160));
        }
        Button pick=button(draftPhoto.isEmpty()?"Añadir foto":"Cambiar foto",()->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
            try{startActivityForResult(i,12);}catch(ActivityNotFoundException e){error("No hay selector de imágenes disponible.");}
        },false);
        pick.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_photo,0,0,0);photoBox.addView(pick);
        if(!draftPhoto.isEmpty())photoBox.addView(button("Quitar foto",()->{
            discardDraftPhoto();draftPhoto="";dirty=true;renderEditorOptions();
        },false));
    }
    private void showImport(){
        screen="import";base("Importar recetas",true);
        body.addView(heading("Una o varias a la vez",26));
        addText(body,"Abre una copia de ComidApp o pega una lista de recetas. Podrás revisarlas antes de guardarlas.",16,MUTED,false);
        body.addView(button("Abrir archivo o copia",()->{
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            try{startActivityForResult(i,10);}catch(ActivityNotFoundException e){error("No hay selector de archivos. Pega el JSON debajo.");}
        },true));
        addText(body,"Desde ChatGPT",19,INK,true);
        addText(body,"Copia la petición en el chat donde tienes las recetas y pega su respuesta aquí.",15,MUTED,false);
        body.addView(button("Copiar petición para ChatGPT",()->{ ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Petición ComidApp",PROMPT));toast("Petición copiada. Pégala en tu chat.");},false));
        importInput=new EditText(this); importInput.setHint("Pega aquí el JSON de ChatGPT…"); importInput.setContentDescription("JSON de la receta"); importInput.setGravity(Gravity.TOP); importInput.setMinLines(7);
        importInput.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        importInput.setBackground(shape(Color.WHITE,14));importInput.setPadding(dp(14),dp(14),dp(14),dp(14));importInput.setTextSize(14);
        body.addView(importInput,new LinearLayout.LayoutParams(-1,-2));
        body.addView(button("Revisar importación",()->parseText(importInput.getText().toString()),true));
        addText(body,"Todo se procesa en tu móvil. No se conecta a ChatGPT ni sube tus recetas a ningún servicio.",13,MUTED,false);
    }

    private void parseText(String json){
        try{preview(Photos.parse(json));}
        catch(Exception e){error("Revisa el JSON. "+e.getMessage());}
    }
    private void preview(List<Recipe> incoming){
        List<Recipe> next=Recipe.merge(recipes,incoming);
        int added=next.size()-recipes.size();
        StringBuilder message=new StringBuilder();
        for(Recipe r:incoming){
            message.append(next.contains(r)?"＋  ":"Duplicada · ").append(r.title).append("\n");
            if(!r.categories.isEmpty())message.append(r.tags()).append(" · ");
            message.append(portions(r)).append("\n\n");
        }
        if(incoming.size()==1){
            Recipe r=incoming.get(0);
            message.append(String.join("\n",r.ingredients)).append("\n\n").append(String.join("\n",r.steps));
            if(r.kcal!=null)message.append("\n\n").append(number(r.kcal)).append(" kcal por ración").append(r.estimated?" (estimación)":"");
        }
        ScrollView scroll=new ScrollView(this);
        TextView t=text(message.toString(),16,INK,false);t.setPadding(dp(24),dp(12),dp(24),dp(12));scroll.addView(t);
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(added==0?"Ya están guardadas":"Revisar importación")
            .setView(scroll).setNegativeButton("Cerrar",null);
        if(added>0)builder.setPositiveButton("Guardar "+added,(d,w)->{
            if(persist(next)){
                tab=0;queries[0]="";filters[0]="Todas";home();
                toast(added==1?"Receta añadida":added+" recetas añadidas");
            }
        });
        AlertDialog dialog=builder.create();
        dialog.setOnDismissListener(d->{for(Recipe r:incoming)if(!recipes.contains(r))photos.remove(r.photo);});
        dialog.show();
    }

    private void receive(Intent i){
        if(i==null||!Intent.ACTION_SEND.equals(i.getAction()))return;
        showImport();
        Uri uri=i.getParcelableExtra(Intent.EXTRA_STREAM);
        if(uri!=null){processFile(10,uri);return;}
        CharSequence text=i.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if(text!=null)importInput.setText(text);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result==RESULT_OK && data!=null && data.getData()!=null)processFile(request,data.getData());
    }
    private void processFile(int request,Uri uri){
        if(!"content".equals(uri.getScheme())){error("Abre el archivo con el selector de Android.");return;}
        List<Recipe> saved=new ArrayList<>(recipes);
        if(request==11 && exportId!=null){
            Recipe r=find(exportId);
            if(r==null){error("No se encontró la receta.");return;}
            saved=Collections.singletonList(r);
        }
        List<Recipe> output=saved;
        AlertDialog progress=new AlertDialog.Builder(this).setMessage(request==11?"Guardando copia…":"Leyendo archivo…")
                .setCancelable(false).show();
        new Thread(()->{
            try{
                if(request==11){
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("No se pudo escribir la copia.");
                        photos.export(output,out);
                    }
                    runOnUiThread(()->{if(!isDestroyed()){progress.dismiss();toast("Copia guardada");}});
                    return;
                }
                try(InputStream in=getContentResolver().openInputStream(uri)){
                    if(in==null)throw new IOException("No se pudo abrir el archivo.");
                    if(request==12){
                        String photo=photos.add(in);
                        runOnUiThread(()->{
                            if(isDestroyed()){photos.remove(photo);return;}
                            progress.dismiss();discardDraftPhoto();draftPhoto=photo;dirty=true;renderEditorOptions();
                        });
                    }else{
                        List<Recipe> input=photos.unpack(in);
                        runOnUiThread(()->{
                            if(isDestroyed()){for(Recipe r:input)photos.remove(r.photo);return;}
                            progress.dismiss();preview(input);
                        });
                    }
                }
            }catch(Exception e){
                runOnUiThread(()->{if(!isDestroyed()){progress.dismiss();error("No se pudo completar la operación. "+e.getMessage());}});
            }
        }).start();
    }
    private void export(List<Recipe> items){
        boolean zip=Photos.hasPhotos(items);
        exportId=items==recipes?null:items.get(0).id;
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(zip?"application/zip":"application/json");
        i.putExtra(Intent.EXTRA_TITLE,"comidapp-"+new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT)
                .format(new Date())+(zip?".zip":".json"));
        try{startActivityForResult(i,11);}catch(ActivityNotFoundException e){error("No hay selector de archivos.");}
    }
    private void settings(){
        screen="settings";base("Ajustes",false);
        body.addView(heading("Copia de seguridad",22));
        addText(body,"Tus recetas se guardan en este móvil. Exporta una copia antes de cambiar de teléfono o desinstalar. Si tienes fotos, recibirás un ZIP con ellas. Si no, un archivo JSON.",16,MUTED,false);
        Button backup=button("Exportar todas mis recetas ("+recipes.size()+")",()->export(recipes),true);
        backup.setEnabled(!recipes.isEmpty());body.addView(backup);
        body.addView(button("Restaurar una copia",this::showImport,false));
        body.addView(heading("Ayuda",22));
        addText(body,"Para traer recetas de ChatGPT, pulsa +, elige Importar recetas y copia la petición. Al importar se omiten los duplicados por nombre o identificador.",16,MUTED,false);
        addText(body,"Las calorías y los nutrientes son por ración. Los introduces tú o los importas con la receta. Revisa las estimaciones antes de guardarlas.",16,MUTED,false);
        addText(body,"ComidApp Recetas · 0.2.0",14,GREEN,true);
    }
    private void sample() {
        try(InputStream in=getAssets().open("sample.json")) {
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);
            parseText(out.toString("UTF-8"));
        } catch(Exception e){error(e.getMessage());}
    }
    @Override public void onBackPressed() {
        if(screen.equals("editor")&&dirty){new AlertDialog.Builder(this).setTitle("¿Salir sin guardar?").setMessage("Los cambios de esta receta se perderán.").setNegativeButton("Seguir editando",null).setPositiveButton("Salir",(d,w)->{discardDraftPhoto();if(editing==null)home();else detail(editing);}).show();return;}
        if(screen.equals("import")&&importInput!=null&&!importInput.getText().toString().trim().isEmpty()){
            new AlertDialog.Builder(this).setTitle("¿Salir de la importación?").setMessage("El texto pegado no se guardará.").setNegativeButton("Seguir aquí",null).setPositiveButton("Salir",(d,w)->home()).show();return;
        }
        if(screen.equals("editor") && editing!=null){detail(editing);return;}
        if(screen.equals("settings") || (screen.equals("home") && tab!=0)){tab=0;home();return;}
        if(!screen.equals("home")){home();return;}super.onBackPressed();
    }
}
