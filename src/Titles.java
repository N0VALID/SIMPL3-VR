package io.github.n0valid.simpl3vr;

final class Titles {
    static String clean(String label,String app,String id){
        for(String text:new String[]{label,app}){
            if(text==null)continue;
            text=text.trim();
            if(!text.isEmpty()&&!text.equalsIgnoreCase(id)
                &&!text.matches("(?i)(com|org|net|io|dev|app|co|android)\\..*")
                &&!text.matches("[\\w$]+(?:\\.[\\w$]+){2,}"))return text;
        }
        String[] parts=id.split("\\.");
        int i=parts.length-1;
        while(i>1 && parts[i].matches("(?i)main|app|android|release|oculus|quest|vr|unityplayeractivity"))i--;
        String s=parts[i].replaceAll("([a-z0-9])([A-Z])","$1 $2").replaceAll("[_$-]+"," ").trim();
        if(s.isEmpty())return "Untitled";
        StringBuilder name=new StringBuilder();
        for(String word:s.split(" +")){
            if(name.length()>0)name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.toString();
    }
}
