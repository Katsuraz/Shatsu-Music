package io.github.katsuraz.shatsu.core;
import com.google.gson.*;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.SemanticVersion;
import java.net.URI;
import java.util.*;
/** Only release metadata, never executable downloads. Exact game version and Fabric only. */
public final class ReleaseManifest {
    public static final String PROJECT="https://www.curseforge.com/minecraft/mc-mods/shatsu";
    public static final String FEED="https://raw.githubusercontent.com/Katsuraz/Shatsu-Releases/main/updates.json";
    public record Release(String version,String minecraft,String channel,String notes,String url){}
    private ReleaseManifest(){}
    public static List<Release> parse(String json){
        JsonObject root=JsonParser.parseString(json).getAsJsonObject();
        if(root.get("schema").getAsInt()!=1)throw new IllegalArgumentException("schema");
        JsonArray arr=root.getAsJsonArray("releases");if(arr.size()>128)throw new IllegalArgumentException("too many releases");
        var out=new ArrayList<Release>();
        for(var element:arr){try{
            var row=element.getAsJsonObject();
            String v=row.get("version").getAsString(),mc=row.get("minecraft").getAsString(),loader=row.get("loader").getAsString(),channel=row.get("channel").getAsString(),notes=row.get("notes").getAsString(),url=row.get("url").getAsString();
            if(!loader.equals("fabric")||v.length()>100||mc.length()>32||notes.length()>4000||!Set.of("stable","beta").contains(channel)||!safeLink(url))continue;
            if(!(Version.parse(v) instanceof SemanticVersion sem)||channel.equals("stable")&&sem.getPrereleaseKey().isPresent())continue;
            out.add(new Release(v,mc,channel,notes,url));
        }catch(Exception ignored){}}
        return List.copyOf(out);
    }
    public static boolean safeLink(String value){try{URI u=URI.create(value);if(!"https".equals(u.getScheme())||u.getUserInfo()!=null||u.getPort()!=-1||u.getQuery()!=null||u.getFragment()!=null)return false;
        String p=u.getRawPath();return ("www.curseforge.com".equals(u.getHost())&&p.matches("/minecraft/mc-mods/shatsu(?:/files(?:/[0-9]+)?)?"))||("github.com".equals(u.getHost())&&p.matches("/Katsuraz/Shatsu-Releases/releases(?:/tag/[A-Za-z0-9._+-]+)?"));
    }catch(Exception e){return false;}}
    public static Release latest(List<Release> releases,String game,String installed,boolean beta){try{
        Version current=Version.parse(installed),bestVersion=current;Release best=null;
        for(var r:releases){if(!game.equals(r.minecraft())||!beta&&!r.channel().equals("stable"))continue;Version v=Version.parse(r.version());if(v.compareTo(bestVersion)>0){bestVersion=v;best=r;}}
        return best;
    }catch(Exception e){return null;}}
}
