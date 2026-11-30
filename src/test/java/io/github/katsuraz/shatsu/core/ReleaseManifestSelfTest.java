package io.github.katsuraz.shatsu.core;
public final class ReleaseManifestSelfTest {
    public static void main(String[] args)throws Exception{
        String json="{\"schema\":1,\"releases\":["+row("0.1.0-beta.1.10","26.3","beta",ReleaseManifest.PROJECT+"/files/123")+","+row("0.1.0-beta.1.9","26.3","beta",ReleaseManifest.PROJECT)+","+row("9.0.0","26.2","stable",ReleaseManifest.PROJECT)+","+row("0.0.9","26.3","stable",ReleaseManifest.PROJECT)+","+row("10.0.0","26.3","stable","https://evil.example/a")+"]}";
        var releases=ReleaseManifest.parse(json);
        if(releases.size()!=4)throw new AssertionError("unsafe link");
        var best=ReleaseManifest.latest(releases,"26.3","0.1.0-beta.1.4.3",true);if(best==null||!best.version().equals("0.1.0-beta.1.10"))throw new AssertionError("numeric beta ordering");
        if(ReleaseManifest.latest(releases,"26.3","0.1.0-beta.1.4.3",false)!=null)throw new AssertionError("stable channel");
        if(ReleaseManifest.latest(releases,"26.3","0.1.0-beta.1.10",true)!=null)throw new AssertionError("no downgrade");
        if(ReleaseManifest.safeLink(ReleaseManifest.PROJECT+"/../other")||ReleaseManifest.safeLink("https://www.curseforge.com@evil.example/minecraft/mc-mods/shatsu"))throw new AssertionError("URI validation");
        testListening();
        System.out.println("Shatsu release manifest and listening self-tests passed");
    }
    private static void testListening()throws Exception{
        var dir=java.nio.file.Files.createTempDirectory("shatsu-listening");var file=dir.resolve("listening.json");
        var online=new PlaybackModel.Track("youtube_music","abcdefghijk","Online","Artist",60000);
        var local=new PlaybackModel.Track("local_audio","12345678-1234-1234-1234-123456789abc","Offline","Local file",60000);
        try{
            java.nio.file.Files.writeString(file,"{\"playedMillis\":4000,\"plays\":1,\"artists\":{\"Artist\":4000}}");
            try(var stats=new ListeningStats(file)){
                for(int i=0;i<200&&!stats.ready();i++)Thread.sleep(10);
                if(!stats.ready()||stats.view().playedMillis()!=4000||!stats.view().days().isEmpty())throw new AssertionError("Legacy stats migration");
                stats.observe(snap(1,1,online,2000,PlaybackModel.Status.PLAYING),1_000_000_000L);
                stats.observe(snap(1,2,online,3000,PlaybackModel.Status.PLAYING),2_000_000_000L);
                stats.observe(snap(2,1,local,2000,PlaybackModel.Status.PLAYING),3_000_000_000L);
                stats.observe(snap(2,2,local,3000,PlaybackModel.Status.PLAYING),4_000_000_000L);
                stats.observe(snap(2,3,local,40000,PlaybackModel.Status.PLAYING),5_000_000_000L);
                if(stats.view().playedMillis()!=6000||stats.recentDays(7)!=2000||stats.view().providers().get("local_audio")!=1000||stats.view().providers().get("youtube_music")!=1000||stats.view().resume().position()!=3000||stats.view().localResume().position()!=40000||stats.view().artists().containsKey("Local file"))throw new AssertionError("Local stats, daily totals and seek exclusion");
            }
            try(var stats=new ListeningStats(file)){
                for(int i=0;i<200&&!stats.ready();i++)Thread.sleep(10);
                if(!stats.ready()||stats.view().localResume()==null||stats.view().resume()==null||stats.recentDays(7)!=2000)throw new AssertionError("Separate resume persistence");
                stats.observe(snap(3,1,local,60000,PlaybackModel.Status.ENDED),6_000_000_000L);
                if(stats.view().localResume()!=null||stats.view().resume()==null)throw new AssertionError("Clear only completed local resume");
                if(!stats.resetTotals()||stats.view().playedMillis()!=0||stats.view().plays()!=0||!stats.view().days().isEmpty()||stats.view().resume()==null)throw new AssertionError("Reset retains resume");
            }
        }finally{java.nio.file.Files.deleteIfExists(file);java.nio.file.Files.deleteIfExists(dir);}
    }
    private static PlaybackModel.Snapshot snap(long gen,long seq,PlaybackModel.Track track,long pos,PlaybackModel.Status status){return new PlaybackModel.Snapshot(gen,seq,track,"one",status,pos,70,0,java.util.List.of(),"",java.util.Set.of(),0);}
    private static String row(String v,String mc,String channel,String url){return "{\"version\":\""+v+"\",\"minecraft\":\""+mc+"\",\"channel\":\""+channel+"\",\"loader\":\"fabric\",\"notes\":\"Test\",\"url\":\""+url+"\"}";}
}
