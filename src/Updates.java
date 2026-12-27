package io.github.n0valid.simpl3vr;

import java.io.*;
import java.net.*;
import org.json.JSONObject;

final class Updates {
    static boolean newer(String tag){
        if(!tag.matches("v[0-9]{1,8}\\.[0-9]{1,8}\\.[0-9]{1,8}"))return false;
        String[] parts=tag.substring(1).split("\\.");
        int[] current={0,5,0};
        for(int i=0;i<3;i++){
            int n=Integer.parseInt(parts[i]);
            if(n!=current[i])return n>current[i];
        }
        return false;
    }
    static final String REPO="https://github.com/N0VALID/SIMPL3-VR/releases/download/";
    final String tag,name,url,digest;
    final long size;
    Updates(String tag,String name,String url,String digest,long size){
        this.tag=tag;this.name=name;this.url=url;this.digest=digest;this.size=size;
    }
    static Updates latest() throws Exception {
        HttpURLConnection conn=(HttpURLConnection)new URL("https://api.github.com/repos/N0VALID/SIMPL3-VR/releases/latest").openConnection();
        try{
            conn.setRequestProperty("User-Agent","SIMPL3-VR/0.5.0");
            conn.setUseCaches(false);
            conn.setConnectTimeout(8000);conn.setReadTimeout(10000);
            if(conn.getResponseCode()==404)return null;
            if(conn.getResponseCode()!=200)throw new IOException();
            try(BufferedReader in=new BufferedReader(new InputStreamReader(conn.getInputStream(),"UTF-8"))){
                StringBuilder json=new StringBuilder();
                String line;
                while((line=in.readLine())!=null)json.append(line);
                JSONObject release=new JSONObject(json.toString());
                String tag=release.getString("tag_name");
                if(!newer(tag))return null;
                String name="SIMPL3-VR-"+tag+".apk";
                org.json.JSONArray assets=release.getJSONArray("assets");
                for(int i=0;i<assets.length();i++){
                    JSONObject asset=assets.getJSONObject(i);
                    String url=asset.getString("browser_download_url");
                    String sum=asset.optString("digest","");
                    long bytes=asset.getLong("size");
                    if(name.equals(asset.getString("name")) && url.equals(REPO+tag+"/"+name)
                        &&sum.matches("sha256:[a-f0-9]{64}")&&bytes>0&&bytes<=256L*1024*1024)
                        return new Updates(tag,name,url,sum.substring(7),bytes);
                }
                throw new IOException("No matching APK");
            }
        }finally{conn.disconnect();}
    }
    void download(android.content.Context ctx,java.util.function.IntConsumer progress) throws Exception {
        File tmp=File.createTempFile("release-",".apk",ctx.getCacheDir());
        HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();
        try{
            conn.setConnectTimeout(12000);conn.setReadTimeout(20000);
            conn.setRequestProperty("User-Agent","SIMPL3-VR/0.5.0");
            conn.setRequestProperty("Accept-Encoding","identity");
            if(conn.getResponseCode()!=200||!"https".equals(conn.getURL().getProtocol()))throw new IOException();
            java.security.MessageDigest hash=java.security.MessageDigest.getInstance("SHA-256");
            long count=0;
            try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
                byte[] buf=new byte[65536];int n,last=-1;
                while((n=in.read(buf))!=-1){
                    count+=n;if(count>size)throw new IOException();
                    out.write(buf,0,n);hash.update(buf,0,n);
                    int percent=(int)(count*100/size);
                    if(last!=percent){last=percent;progress.accept(percent);}
                }
            }
            StringBuilder sum=new StringBuilder();
            for(byte b:hash.digest())sum.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            if(count!=size||!digest.equals(sum.toString()))throw new IOException("Checksum failed");
            android.content.pm.PackageManager pm=ctx.getPackageManager();
            int flags=android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES;
            android.content.pm.PackageInfo local=pm.getPackageInfo(ctx.getPackageName(),flags);
            android.content.pm.PackageInfo next=pm.getPackageArchiveInfo(tmp.getPath(),flags);
            if(next==null||!local.packageName.equals(next.packageName)||next.getLongVersionCode()<=local.getLongVersionCode()
                ||!tag.equals("v"+next.versionName)||next.signingInfo==null
                ||!java.util.Arrays.equals(local.signingInfo.getApkContentsSigners(),next.signingInfo.getApkContentsSigners()))
                throw new IOException("Package verification failed");
            new Downloads(ctx).publish(tmp,name);
        }finally{conn.disconnect();tmp.delete();}
    }
}
