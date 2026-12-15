package es.comidapp;

import android.content.Context;
import android.graphics.*;
import android.media.ExifInterface;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;

/** Private, resized pictures. No gallery permissions or persistent provider links. */
final class Photos {
    private final File dir;
    private static final int SIDE=960, IMAGE_LIMIT=2*1024*1024;
    Photos(Context context) {
        dir=new File(context.getFilesDir(),"photos");
        dir.mkdirs();
    }
    private File file(String key) {
        if(!key.matches("[0-9a-f-]{36}[.]jpg")) throw new IllegalArgumentException("Foto no válida");
        return new File(dir,key);
    }
    Bitmap bitmap(String key, int width) {
        if(key.isEmpty())return null;
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inSampleSize=Math.max(1,SIDE/width);
        return BitmapFactory.decodeFile(file(key).getPath(),opts);
    }
    static byte[] read(InputStream in,int max) throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buf=new byte[16384];
        int n;
        while((n=in.read(buf))!=-1) {
            if(out.size()+n>max)throw new IOException("El archivo supera el límite de "+max/1024/1024+" MB.");
            out.write(buf,0,n);
        }
        return out.toByteArray();
    }
    String add(InputStream stream) throws IOException {
        byte[] bytes=read(stream,24*1024*1024);
        BitmapFactory.Options opts=new BitmapFactory.Options();
        opts.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
        int edge=Math.max(opts.outHeight,opts.outWidth);
        if(edge<=0 || edge>50000)throw new IOException("Elige una imagen válida.");
        opts.inJustDecodeBounds=false;
        opts.inSampleSize=1;
        while(edge/opts.inSampleSize>2*SIDE) opts.inSampleSize*=2;
        Bitmap src=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opts);
        if(src==null)throw new IOException("No se pudo leer la foto.");
        Matrix m=new Matrix();
        float scale=Math.min(1f,(float)SIDE/Math.max(src.getWidth(),src.getHeight()));
        m.setScale(scale,scale);
        int orientation=1;
        try {
            orientation=new ExifInterface(new ByteArrayInputStream(bytes))
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION,1);
        } catch(IOException ignored) { /* Images without EXIF use their native orientation. */ }
        if(orientation==3 || orientation==4)m.postRotate(180);
        if(orientation==6 || orientation==7)m.postRotate(90);
        if(orientation==5 || orientation==8)m.postRotate(-90);
        if(orientation==2 || orientation==4 || orientation==5 || orientation==7)m.postScale(-1,1);
        Bitmap scaled=Bitmap.createBitmap(src,0,0,src.getWidth(),src.getHeight(),m,true);
        String key=UUID.randomUUID()+".jpg";
        try(FileOutputStream out=new FileOutputStream(file(key))) {
            if(!scaled.compress(Bitmap.CompressFormat.JPEG,86,out))throw new IOException("Error al guardar la foto.");
        } finally {
            if(scaled!=src)scaled.recycle();
            src.recycle();
        }
        return key;
    }
    void remove(String key) { if(!key.isEmpty())file(key).delete(); }

    static boolean hasPhotos(List<Recipe> list) {
        for(Recipe r:list)if(!r.photo.isEmpty())return true;
        return false;
    }
    void export(List<Recipe> list,OutputStream out) throws Exception {
        byte[] json=Recipe.export(list).getBytes(StandardCharsets.UTF_8);
        if(!hasPhotos(list)){out.write(json);return;}
        try(ZipOutputStream zip=new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("recipes.json"));
            zip.write(json);
            for(Recipe r:list)if(!r.photo.isEmpty()){
                zip.putNextEntry(new ZipEntry(r.photo));
                try(InputStream in=new FileInputStream(file(r.photo))) {
                    zip.write(read(in,IMAGE_LIMIT));
                }
            }
        }
    }
    // Never use an archive path as a destination. Require one matching entry per photo.
    List<Recipe> unpack(InputStream in) throws Exception {
        BufferedInputStream stream=new BufferedInputStream(in);
        stream.mark(2);
        boolean packed=stream.read()=='P' && stream.read()=='K';
        stream.reset();
        if(!packed)return parse(new String(read(stream,Recipe.MAX_BYTES),StandardCharsets.UTF_8));
        List<Recipe> staged=new ArrayList<>();
        try(ZipInputStream zip=new ZipInputStream(stream)) {
            ZipEntry first=zip.getNextEntry();
            if(first==null || !first.getName().equals("recipes.json"))throw new IOException("Usa una copia de ComidApp.");
            List<Recipe> list=Recipe.parseImport(new String(read(zip,Recipe.MAX_BYTES),StandardCharsets.UTF_8));
            for(Recipe r:list)if(!r.photo.isEmpty()){
                ZipEntry entry=zip.getNextEntry();
                if(entry==null || !entry.getName().equals(r.photo))throw new IOException("Falta una foto en la copia.");
                byte[] data=read(zip,IMAGE_LIMIT);
                r.photo=add(new ByteArrayInputStream(data));
                staged.add(r);
            }
            return list;
        }catch(Exception e){
            for(Recipe r:staged)remove(r.photo);
            throw e;
        }
    }
    static List<Recipe> parse(String json) throws Exception {
        List<Recipe> list=Recipe.parseImport(json);
        if(hasPhotos(list))throw new IOException("Abre el ZIP completo para incluir las fotos.");
        return list;
    }
}
