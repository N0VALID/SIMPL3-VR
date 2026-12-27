package io.github.n0valid.simpl3vr;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import java.io.*;
import java.util.*;
import static android.provider.MediaStore.MediaColumns.*;

final class Downloads {
    static final String ROOT=Environment.DIRECTORY_DOWNLOADS+"/";
    static final String DIR=ROOT+"SIMPL3 VR/";
    static final Uri BASE=MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
    final ContentResolver resolver;
    Downloads(Context context){resolver=context.getContentResolver();}
    static class Item {
        Uri uri;
        String name;
        long bytes;
    }
    List<Item> list(){
        ArrayList<Item> items=new ArrayList<>();
        try(Cursor c=resolver.query(BASE,new String[]{_ID,DISPLAY_NAME,SIZE},
                RELATIVE_PATH+"=? AND "+IS_PENDING+"=0",new String[]{DIR},DATE_ADDED+" DESC")){
            if(c==null)throw new IllegalStateException();
            while(c.moveToNext()){
                Item item=new Item();
                item.uri=ContentUris.withAppendedId(BASE,c.getLong(0));
                item.name=c.getString(1); item.bytes=c.getLong(2);
                items.add(item);
            }
        }
        return items;
    }
    String filename(Uri source){
        try(Cursor c=resolver.query(source,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null && c.moveToFirst() && !c.isNull(0)){
                String name=c.getString(0).replace('/','_').replace('\\','_').trim();
                if(!name.isEmpty()&&!name.startsWith("."))return name;
            }
        }
        return "Saved file";
    }
    void copy(Uri source,boolean restore) throws IOException {
        if(!"content".equals(source.getScheme()))throw new IOException();
        write(source,null,filename(source),resolver.getType(source),restore);
    }
    void publish(File file,String name) throws IOException {
        write(null,file,name,"application/vnd.android.package-archive",true);
    }
    private void write(Uri source,File file,String name,String type,boolean restore) throws IOException {
        ContentValues values=new ContentValues();
        values.put(DISPLAY_NAME,name);
        values.put(MIME_TYPE,type==null?"application/octet-stream":type);
        values.put(RELATIVE_PATH,restore?ROOT:DIR);
        values.put(IS_PENDING,1);
        Uri target=resolver.insert(BASE,values);
        if(target==null)throw new IOException();
        boolean done=false;
        try{
            try(InputStream in=file==null?resolver.openInputStream(source):new FileInputStream(file);
                OutputStream out=resolver.openOutputStream(target,"w")){
                if(in==null || out==null)throw new IOException();
                byte[] buffer=new byte[65536];
                int n;
                while((n=in.read(buffer))!=-1)out.write(buffer,0,n);
            }
            values.clear();values.put(IS_PENDING,0);
            if(resolver.update(target,values,null,null)!=1)throw new IOException();
            done=true;
        }finally{
            if(!done)resolver.delete(target,null,null);
        }
    }
}
