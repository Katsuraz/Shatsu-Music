package io.github.katsuraz.shatsu.browser;
import java.net.URI;
public final class YoutubeLinks {
    private YoutubeLinks(){}
    public static String videoId(String input){
        if(input==null||input.length()>2048)return "";
        try{
            URI u=URI.create(input.strip());
            if(!"https".equals(u.getScheme())||u.getUserInfo()!=null||u.getPort()!=-1&&u.getPort()!=443)return "";
            String host=u.getHost(),id="";
            if("youtu.be".equals(host))id=u.getPath().substring(1);
            else if(("music.youtube.com".equals(host)||"www.youtube.com".equals(host)||"youtube.com".equals(host))&&"/watch".equals(u.getPath())&&u.getRawQuery()!=null){
                for(String part:u.getRawQuery().split("&"))if(part.startsWith("v=")){if(!id.isEmpty())return "";id=part.substring(2);}
            }
            return id.matches("[A-Za-z0-9_-]{11}")?id:"";
        }catch(RuntimeException e){return "";}
    }
}
