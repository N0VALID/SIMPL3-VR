package io.github.n0valid.simpl3vr;

import java.io.*;
import java.net.*;
import org.json.JSONObject;

final class Updates {
    static boolean newer(String tag){
        if(!tag.matches("v[0-9]{1,8}\\.[0-9]{1,8}\\.[0-9]{1,8}"))return false;
        String[] parts=tag.substring(1).split("\\.");
        int[] current={0,1,0};
        for(int i=0;i<3;i++){
            int n=Integer.parseInt(parts[i]);
            if(n!=current[i])return n>current[i];
        }
        return false;
    }
    static String latest(){
        HttpURLConnection conn=null;
        try{
            conn=(HttpURLConnection)new URL("https://api.github.com/repos/N0VALID/SIMPL3-VR/releases/latest").openConnection();
            conn.setRequestProperty("User-Agent","SIMPL3-VR/0.1.0");
            conn.setConnectTimeout(6000);conn.setReadTimeout(6000);
            if(conn.getResponseCode()==404)return "";
            if(conn.getResponseCode()!=200)return null;
            try(BufferedReader in=new BufferedReader(new InputStreamReader(conn.getInputStream(),"UTF-8"))){
                StringBuilder json=new StringBuilder();
                String line;
                while((line=in.readLine())!=null)json.append(line);
                String tag=new JSONObject(json.toString()).getString("tag_name");
                return newer(tag)?tag:"";
            }
        }catch(Exception ex){return null;}
        finally{if(conn!=null)conn.disconnect();}
    }
}
