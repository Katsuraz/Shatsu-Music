package io.github.katsuraz.shatsu.core;
public final class ReleaseManifestSelfTest {
    public static void main(String[] args){
        String json="{\"schema\":1,\"releases\":["+row("0.1.0-beta.1.10","26.3","beta",ReleaseManifest.PROJECT+"/files/123")+","+row("0.1.0-beta.1.9","26.3","beta",ReleaseManifest.PROJECT)+","+row("9.0.0","26.2","stable",ReleaseManifest.PROJECT)+","+row("0.0.9","26.3","stable",ReleaseManifest.PROJECT)+","+row("10.0.0","26.3","stable","https://evil.example/a")+"]}";
        var releases=ReleaseManifest.parse(json);
        if(releases.size()!=4)throw new AssertionError("unsafe link");
        var best=ReleaseManifest.latest(releases,"26.3","0.1.0-beta.1.4.3",true);if(best==null||!best.version().equals("0.1.0-beta.1.10"))throw new AssertionError("numeric beta ordering");
        if(ReleaseManifest.latest(releases,"26.3","0.1.0-beta.1.4.3",false)!=null)throw new AssertionError("stable channel");
        if(ReleaseManifest.latest(releases,"26.3","0.1.0-beta.1.10",true)!=null)throw new AssertionError("no downgrade");
        if(ReleaseManifest.safeLink(ReleaseManifest.PROJECT+"/../other")||ReleaseManifest.safeLink("https://www.curseforge.com@evil.example/minecraft/mc-mods/shatsu"))throw new AssertionError("URI validation");
        System.out.println("Shatsu release manifest self-test passed");
    }
    private static String row(String v,String mc,String channel,String url){return "{\"version\":\""+v+"\",\"minecraft\":\""+mc+"\",\"channel\":\""+channel+"\",\"loader\":\"fabric\",\"notes\":\"Test\",\"url\":\""+url+"\"}";}
}
