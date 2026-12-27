package io.github.n0valid.simpl3vr;

import java.net.*;
import java.util.Locale;

final class WebAddress {
    static boolean allowed(String url){
        try{
            URI u=new URI(url);
            return "https".equalsIgnoreCase(u.getScheme()) && u.getHost()!=null && u.getRawUserInfo()==null;
        }catch(Exception e){return false;}
    }
    static String resolve(String input){
        String s=input.trim();
        if(s.isEmpty())return null;
        if(allowed(s))return s;
        if(s.matches("(?is)^[a-z][a-z0-9+.-]*:.*"))return null;
        if(s.contains(".")&&!s.contains(" "))return allowed("https://"+s)?"https://"+s:null;
        try{return "https://duckduckgo.com/?q="+URLEncoder.encode(s,"UTF-8");}
        catch(Exception e){return null;}
    }
    static String desktop(String ua){
        return ua.replaceFirst("\\([^)]*\\)","(X11; Linux x86_64)").replace(" Mobile "," ");
    }
}
