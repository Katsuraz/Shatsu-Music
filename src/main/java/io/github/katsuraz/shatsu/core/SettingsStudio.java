package io.github.katsuraz.shatsu.core;

/** Shared settings geometry: responsive, bounded, and identical for rendering and pointer input. */
public final class SettingsStudio {
    private SettingsStudio(){}
    public record Appearance(int left,int right,int previewLeft,int previewRight,int tabsTop,int columns,int contentTop,int contentBottom,int rowStep,int themeStep){
        public boolean preview(){return previewRight>previewLeft;}
        public PlayerLayout.Rect tab(int n){boolean nested=n>=columns;int inset=nested?8:0,l=left+inset,w=right-left-inset*2;int y=tabsTop+(n/columns)*18+(nested?1:0);return PlayerLayout.column(l,l+w,y,y+(nested?15:16),columns,n%columns,3);}
        public PlayerLayout.Rect subtab(int n,int count){return PlayerLayout.column(left+4,right-4,tabsTop+19,tabsTop+34,count,n,3);}
        public int themeCols(){return right-left>=380?4:right-left>=240?3:2;}
        public PlayerLayout.Rect theme(int column,int row){int count=themeCols();return PlayerLayout.column(left,right,contentTop+row*themeStep,contentTop+(row+1)*themeStep-4,count,column,4);}
        public PlayerLayout.Rect row(int row){return new PlayerLayout.Rect(left,contentTop+row*rowStep,right,contentTop+(row+1)*rowStep-3);}
        public PlayerLayout.Rect control(int row){var p=row(row);int w=Math.min(150,Math.max(54,p.width()*44/100));w=Math.min(w,Math.max(28,p.width()-48));return new PlayerLayout.Rect(p.right()-w-5,p.y()+3,p.right()-5,p.bottom()-3);}
        public PlayerLayout.Rect slider(int row){var c=control(row);return new PlayerLayout.Rect(c.x()+2,c.y(),Math.max(c.x()+3,c.right()-25),c.bottom());}
    }
    public static Appearance appearance(int l,int r,int t,int b){return appearance(l,r,t,b,true);}
    public static Appearance appearance(int l,int r,int t,int b,boolean nested){int w=r-l,outer=Math.min(720,w-28),x=(l+r-outer)/2,end=x+outer;
        boolean preview=outer>=450&&b-t>=230;int pr=preview?end:0,pl=preview?end-Math.min(180,outer/3):0,content=preview?pl-8:end;
        int cols=5,tab=t+48,start=tab+(nested?36:18)+4,stop=b-25;
        int space=stop-start,step=rowStep(space),theme=space>=128?66:space>=58?54:42;
        return new Appearance(x,content,pl,pr,tab,cols,start,stop,step,theme);}
    public record Audio(int left,int right,int top,int bottom,boolean wide){
        public PlayerLayout.Rect diagnostics(){return new PlayerLayout.Rect(right-70,top,right,top+17);}
        public PlayerLayout.Rect preset(int i){int x=left+i*(right-left)/5,r=left+(i+1)*(right-left)/5-3;return new PlayerLayout.Rect(x,top+36,r,top+62);}
        public PlayerLayout.Rect route(int i){int mid=(left+right)/2;return new PlayerLayout.Rect(i==0?left:mid+2,top+82,i==0?mid-2:right,top+104);}
        public PlayerLayout.Rect environment(){return new PlayerLayout.Rect(left,top+112,right,bottom);}
    }
    public static Audio audio(int l,int r,int t,int b){int w=Math.min(560,r-l-28),x=(l+r-w)/2;return new Audio(x,x+w,t+34,b-8,w>=380);}
    /** Denser rows on short panels without shrinking text or hit targets below usable bounds. */
    public static int rowStep(int availableSpace){return availableSpace<90?20:availableSpace<120?23:26;}
    /** Keep one scrollable row when a positive content strip is shorter than a full row. */
    public static int visibleRows(int contentHeight,int rowStep){return contentHeight<=0||rowStep<=0?0:Math.max(1,contentHeight/rowStep);}
    /** Settings rows rendered with the shared animated on/off switch. */
    public static boolean toggleSetting(int id){
        return id>=231&&id<=236||id==220||id>=224&&id<=226||id>=213&&id<=216
            ||id==2||id==3||id==4||id==33||id==34||id==36||id==38||id>=42&&id<=44
            ||id==54||id==56||id==58||id>=72&&id<=76||id>=83&&id<=85||id==89||id==92||id==97||id==99;
    }
    /** Complete searchable settings IDs for every Album Sync source and surface. */
    public static int[] albumSyncSearchRows(){return new int[]{220,221,222,223,224,225,226,227,228,229,230,231,232,233,234,235,236};}
    public static String categoryLabel(int category,boolean compact){String[] full={"Looks","Lyrics","Playback","Effects","Advanced"};String[] shortNames={"Look","Lyric","Play","FX","More"};return category<0||category>=full.length?"":compact?shortNames[category]:full[category];}
    public static String subtabLabel(int tab,boolean compact){if(!compact)return switch(tab){case 0->"Themes";case 1->"Style";case 2->"Colors";case 3->"HUD";case 4->"Lyrics";case 5->"Advanced";case 6->"Effects";case 7->"Fonts";case 8->"Playback";case 9->"Profiles";case 10->"Minecraft UI";default->"";};return switch(tab){case 9->"Profile";case 10->"MC UI";default->subtabLabel(tab,false);};}
    public static int channel(double x,int l,int r){return (int)Math.round(255*Math.max(0,Math.min(1,(x-l)/Math.max(1.0,r-l))));}
}
