package io.github.katsuraz.shatsu.browser;

import com.google.gson.JsonParser;
import static io.github.katsuraz.shatsu.browser.AdProtection.State.*;

public final class AdProtectionSelfTest {
    private static int n;
    private static void check(boolean b){if(!b)throw new AssertionError("filter test "+(n+1));n++;}
    public static void main(String[] args){
        AdProtection f=new AdProtection();
        long a=f.begin();check(f.requested(a));check(f.view().state()==INSTALLING);
        f.inspectorBlock(a,"{\"blockedReason\":\"inspector\"}");check(f.view().inspectorBlocks()==0);
        f.update(a,ACTIVE);f.inspectorBlock(a,"{\"blockedReason\":\"inspector\"}");
        f.inspectorBlock(a,"{\"blockedReason\":\"other\"}");f.inspectorBlock(a,"invalid");
        check(f.view().inspectorBlocks()==1);
        f.scriptRegistered(a,true);check(f.view().scriptRegistered());
        f.observeScript(a,JsonParser.parseString("{\"version\":1,\"removed\":3}"));
        check(f.view().scriptRunning()&&f.view().removedFields()==3);check(!f.canReuse());
        f.observeScript(a,JsonParser.parseString("{\"version\":1,\"removed\":-1}"));check(!f.view().scriptRunning());
        f.setEnabled(false);check(!f.view().enabled()&&f.view().sessionEnabled());
        long b=f.begin();check(!f.requested(b));check(f.view().state()==DISABLED);check(f.canReuse());
        f.update(a,ACTIVE);f.end(a);check(f.view().state()==DISABLED);
        check(f.view().inspectorBlocks()==0&&!f.view().scriptRegistered());
        var urls=JsonParser.parseString(AdProtection.parameters()).getAsJsonObject().getAsJsonArray("urls");
        check(urls.size()==6);
        for(var u:urls){String s=u.getAsString();check(!s.contains("googlevideo")&&!s.contains("youtube.com")&&!s.contains("ytimg")&&!s.contains("accounts.google"));}
        f.end(b);check(f.view().state()==IDLE);
        System.out.println("Shatsu filter self-test: "+n+" assertions passed");
    }
}
