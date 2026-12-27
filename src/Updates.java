package io.github.n0valid.simpl3vr;

import java.io.*;
import java.net.*;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Updates {
    static final String VERSION="0.7.0";
    static final String RELEASES="https://github.com/N0VALID/SIMPL3-VR/releases/";
    static final String REPO=RELEASES+"download/";
    static final String API="https://api.github.com/repos/N0VALID/SIMPL3-VR/releases/latest";
    static final String RAW="https://raw.githubusercontent.com/N0VALID/SIMPL3-VR/";
    static final long MAX_SIZE=256L*1024*1024;
    private static final String NUMBER="(?:0|[1-9][0-9]{0,7})";
    final String tag,name,url,digest;
    final long size;

    Updates(String tag,String name,String url,String digest,long size){
        this.tag=tag;this.name=name;this.url=url;this.digest=digest;this.size=size;
    }

    private static boolean validTag(String tag){
        return tag!=null&&tag.matches("v"+NUMBER+"\\."+NUMBER+"\\."+NUMBER);
    }

    static boolean newer(String tag){
        if(!validTag(tag))return false;
        String[] candidate=tag.substring(1).split("\\.");
        String[] current=VERSION.split("\\.");
        for(int i=0;i<3;i++){
            int n=Integer.parseInt(candidate[i]),installed=Integer.parseInt(current[i]);
            if(n!=installed)return n>installed;
        }
        return false;
    }

    interface Source {
        String read(String url,boolean head,int limit) throws IOException;
    }

    static Updates latest() throws Exception {return latest(Updates::request);}

    static Updates latest(Source source) throws IOException {
        String json;
        try{
            json=source.read(API,false,1024*1024);
        }catch(IOException unavailable){
            return fallback(source);
        }
        try{
            JSONObject release=new JSONObject(json);
            if(release.optBoolean("draft")||release.optBoolean("prerelease"))return null;
            String tag=release.getString("tag_name");
            if(!validTag(tag))throw new IOException("Invalid release tag");
            if(!newer(tag))return null;
            String name="SIMPL3-VR-"+tag+".apk";
            String url=REPO+tag+"/"+name;
            JSONArray assets=release.getJSONArray("assets");
            for(int i=0;i<assets.length();i++){
                JSONObject asset=assets.getJSONObject(i);
                if(!name.equals(asset.getString("name")))continue;
                long size=asset.getLong("size");
                if(size<=0||size>MAX_SIZE||!url.equals(asset.getString("browser_download_url")))
                    throw new IOException("Unexpected release asset");
                if(asset.isNull("digest")||asset.optString("digest","").isEmpty())
                    return fromChecksum(source,tag,size);
                String sha=asset.getString("digest");
                if(!sha.matches("sha256:[a-f0-9]{64}"))throw new IOException("Invalid digest");
                return new Updates(tag,name,url,sha.substring(7),size);
            }
            throw new IOException("No matching APK");
        }catch(JSONException unreadable){
            return fallback(source);
        }
    }

    // An unauthenticated API may be rate-limited. Read the canonical redirect
    // without following it, then fetch a checksum pinned to that exact tag.
    private static Updates fallback(Source source) throws IOException {
        String location=source.read(RELEASES+"latest",true,0);
        String prefix=RELEASES+"tag/";
        if(location==null||!location.startsWith(prefix))throw new IOException("Unexpected latest URL");
        String tag=location.substring(prefix.length());
        if(!validTag(tag))throw new IOException("Invalid fallback tag");
        return newer(tag)?fromChecksum(source,tag,-1):null;
    }

    private static Updates fromChecksum(Source source,String tag,long size) throws IOException {
        String name="SIMPL3-VR-"+tag+".apk";
        String line=source.read(RAW+tag+"/dist/"+tag+".sha256",false,160);
        if(line.endsWith("\r\n"))line=line.substring(0,line.length()-2);
        else if(line.endsWith("\n"))line=line.substring(0,line.length()-1);
        if(line.length()<64||!line.substring(0,64).matches("[0-9a-f]{64}")
                ||!line.substring(64).equals("  dist/"+name))
            throw new IOException("Invalid release checksum file");
        return new Updates(tag,name,REPO+tag+"/"+name,line.substring(0,64),size);
    }

    private static HttpURLConnection connect(String url) throws IOException {
        HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setRequestProperty("User-Agent","SIMPL3-VR/"+VERSION);
        conn.setRequestProperty("Cache-Control","no-cache");
        conn.setRequestProperty("Accept-Encoding","identity");
        conn.setUseCaches(false);
        conn.setConnectTimeout(8000);conn.setReadTimeout(10000);
        return conn;
    }

    private static boolean redirect(int code){
        return code==301||code==302||code==303||code==307||code==308;
    }

    private static String request(String url,boolean head,int limit) throws IOException {
        HttpURLConnection conn=connect(url);
        try{
            if(head)conn.setRequestMethod("HEAD");
            int code=conn.getResponseCode();
            if(head&&redirect(code))return conn.getHeaderField("Location");
            if(head||code!=200)throw new IOException("Release lookup failed");
            try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buf=new byte[4096];
                int n;
                while((n=in.read(buf))!=-1){
                    if(out.size()+n>limit)throw new IOException("Oversized release metadata");
                    out.write(buf,0,n);
                }
                return out.toString("UTF-8");
            }
        }finally{conn.disconnect();}
    }

    // GitHub serves the asset from a short-lived URL. Its query is signed, but
    // the origin and asset path must still match this repository.
    static boolean assetHost(String value){return assetHost(value,false);}
    static boolean assetHost(String value,boolean rustDesk){
        if(value==null)return false;
        try{
            URI u=new URI(value);
            return "https".equals(u.getScheme())
                &&"release-assets.githubusercontent.com".equals(u.getRawAuthority())
                &&u.getRawFragment()==null
                &&u.getRawPath().matches("/github-production-release-asset/"+(rustDesk?"299354207":"1513323440")+"/[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}");
        }catch(URISyntaxException e){return false;}
    }

    // Pinned official Android ARM64 build. Update the checksum and size together
    // after checking the release and its signing certificate.
    static final Updates RUSTDESK=new Updates("1.5.5","rustdesk-1.5.5-aarch64-signed.apk",
        "https://github.com/rustdesk/rustdesk/releases/download/1.5.5/rustdesk-1.5.5-aarch64-signed.apk",
        "44070174170b24618cb8539355173fa2e5bb158835a408a751ac52c58baea67f",29335738L);
    private static final String RUSTDESK_SIGNER="e92d44ba9b65003c7340683b0a9234f617c1b23a1dd90e89f7d04170b72bfc86";
    private static String hex(byte[] bytes){
        StringBuilder text=new StringBuilder();
        for(byte b:bytes)text.append(String.format(Locale.ROOT,"%02x",b&255));
        return text.toString();
    }
    private void verify(android.content.Context ctx,File tmp) throws Exception {
        android.content.pm.PackageManager pm=ctx.getPackageManager();
        int flags=android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES;
        android.content.pm.PackageInfo next=pm.getPackageArchiveInfo(tmp.getPath(),flags);
        if(next==null||next.signingInfo==null)throw new IOException("Missing package metadata");
        if(this==RUSTDESK){
            android.content.pm.Signature[] signers=next.signingInfo.getApkContentsSigners();
            if(!RustDeskPanel.PACKAGE.equals(next.packageName)||!tag.equals(next.versionName)
                    ||signers==null||signers.length!=1||!RUSTDESK_SIGNER.equals(hex(
                        java.security.MessageDigest.getInstance("SHA-256").digest(signers[0].toByteArray()))))
                throw new IOException("RustDesk verification failed");
            return;
        }
        android.content.pm.PackageInfo local=pm.getPackageInfo(ctx.getPackageName(),flags);
        if(!local.packageName.equals(next.packageName)||next.getLongVersionCode()<=local.getLongVersionCode()
            ||!tag.equals("v"+next.versionName)||local.signingInfo==null
            ||!java.util.Arrays.equals(local.signingInfo.getApkContentsSigners(),next.signingInfo.getApkContentsSigners()))
            throw new IOException("Package verification failed");
    }

    void download(android.content.Context ctx,java.util.function.IntConsumer progress) throws Exception {
        if(this!=RUSTDESK&&(!newer(tag)||!("SIMPL3-VR-"+tag+".apk").equals(name)
                ||!(REPO+tag+"/"+name).equals(url)||digest==null||!digest.matches("[a-f0-9]{64}")
                ||(size!=-1&&(size<=0||size>MAX_SIZE))))throw new IOException("Invalid release metadata");
        File tmp=File.createTempFile("release-",".apk",ctx.getCacheDir());
        HttpURLConnection conn=null;
        try{
            conn=connect(url);
            conn.setReadTimeout(20000);
            if(redirect(conn.getResponseCode())){
                String nextUrl=conn.getHeaderField("Location");
                if(!assetHost(nextUrl,this==RUSTDESK))throw new IOException("Unexpected asset redirect");
                conn.disconnect();
                conn=connect(nextUrl);
                conn.setReadTimeout(20000);
            }
            if(conn.getResponseCode()!=200)throw new IOException("Asset unavailable");
            long length=conn.getContentLengthLong();
            if(length>MAX_SIZE||length==0||(size>0&&length>0&&size!=length))
                throw new IOException("Invalid asset length");
            long expected=size>0?size:length;
            java.security.MessageDigest hash=java.security.MessageDigest.getInstance("SHA-256");
            long count=0;
            try(InputStream in=conn.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
                byte[] buf=new byte[65536];int n,last=-1;
                while((n=in.read(buf))!=-1){
                    count+=n;
                    if(count>MAX_SIZE||(expected>0&&count>expected))throw new IOException("Oversized APK");
                    out.write(buf,0,n);hash.update(buf,0,n);
                    int percent=expected>0?(int)(count*100/expected):0;
                    if(last!=percent){last=percent;progress.accept(percent);}
                }
            }
            if(expected<0)progress.accept(100);
            if(count==0||(expected>0&&count!=expected)||!digest.equals(hex(hash.digest())))
                throw new IOException("Checksum failed");
            verify(ctx,tmp);
            new Downloads(ctx).publish(tmp,name);
        }finally{if(conn!=null)conn.disconnect();tmp.delete();}
    }
}
