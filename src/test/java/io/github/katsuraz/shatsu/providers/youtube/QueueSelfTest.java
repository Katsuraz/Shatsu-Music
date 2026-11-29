package io.github.katsuraz.shatsu.providers.youtube;
import com.google.gson.*;
public final class QueueSelfTest {
    private static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("queue assertion "+(checks+1));checks++;}
    public static void main(String[] args){
        String a="aaaaaaaaaaa",b="bbbbbbbbbbb",c="ccccccccccc";
        JsonObject q=new JsonObject();JsonArray entries=new JsonArray();
        String[] ids={a,b,b,c};
        for(int i=0;i<ids.length;i++){JsonObject r=new JsonObject();r.addProperty("id",ids[i]);r.addProperty("index",i);r.addProperty("title","Track "+i);r.addProperty("artist","Artist");r.addProperty("duration",1000);entries.add(r);}
        q.add("entries",entries);q.addProperty("active",0);q.addProperty("signature",String.join(",",ids));
        var state=YoutubeQueue.decode(q,a);check(state.entries().size()==4);check(state.current().equals("0:"+a));
        check(state.selectable().size()==1&&state.selectable().contains("3:"+c));
        check(YoutubeQueue.selection(state,"3:"+c,a).contains(c));
        try{YoutubeQueue.selection(state,"1:"+b,a);throw new AssertionError("ambiguous");}catch(IllegalArgumentException expected){checks++;}
        check(YoutubeQueue.decode(q,b).entries().isEmpty());
        q.addProperty("signature","stale");check(YoutubeQueue.decode(q,a).entries().isEmpty());
        check(YoutubeQueue.decode(JsonNull.INSTANCE,a).entries().isEmpty());
        System.out.println("Shatsu queue self-test: "+checks+" assertions passed");
    }
}
