package io.github.katsuraz.shatsu.core;

/** Shared draw/hit geometry in GUI pixels. The dock reserves space only on roomy secondary pages. */
public final class PlayerLayout {
    private PlayerLayout(){}
    public static int menuWidth(int width,int size){return Math.max(1,Math.min(900,Math.min(width-12,Math.max(230,(int)(width*menuFraction(size))))));}
    public static int menuHeight(int height,int size){return Math.max(1,Math.min(540,Math.min(height-10,Math.max(188,(int)(height*menuFraction(size))))));}
    private static double menuFraction(int size){return size==1?.68:size==2?.90:.79;}
    public record Rect(int x,int y,int right,int bottom){
        public int width(){return right-x;}
        public boolean contains(double px,double py){return px>=x&&px<right&&py>=y&&py<bottom;}
    }
    public static int centered(int start,int end,int size){return start+Math.max(0,end-start-size)/2;}
    public static Rect inset(Rect r,int horizontal,int vertical){int x=Math.min(Math.max(0,horizontal),Math.max(0,r.width()/2)),y=Math.min(Math.max(0,vertical),Math.max(0,(r.bottom()-r.y())/2));return new Rect(r.x()+x,r.y()+y,r.right()-x,r.bottom()-y);}
    /** Equal outer gutters and gaps even when the available width does not divide evenly. */
    public static Rect column(int left,int right,int top,int bottom,int count,int index,int gap){count=Math.max(1,count);index=Math.max(0,Math.min(count-1,index));gap=Math.max(0,Math.min(gap,Math.max(0,(right-left)/count)));int space=Math.max(0,right-left-gap*(count-1));return new Rect(left+index*gap+index*space/count,top,left+index*gap+(index+1)*space/count,bottom);}
    /** Shared header cells for painting and input. All bounds are half-open. */
    public static Rect headerTab(int l,int r,int top,int count,int index){
        return column(l,Math.max(l,r),top,top+19,count,index,3);
    }
    /** Responsive Now Playing geometry shared by drawing and input. */
    public record PlayerSplit(Rect track,Rect details,Rect artwork,int titleY,Rect action) {
        public Rect tab(int i){return headerTab(details.x()+5,details.right()-5,details.y()+3,3,i);}
        public Rect lyrics(int mode){
            if(mode==2)return null;
            int y=details.y()+26,b=details.bottom()-5;
            return new Rect(details.x()+7,y,details.right()-7,mode==0?Math.min(b,y+48):b);
        }
        public Rect queue(int mode){
            if(mode==1)return null;
            int y=mode==0?details.y()+76:details.y()+26;
            return new Rect(details.x()+7,Math.min(y,details.bottom()-5),details.right()-7,details.bottom()-5);
        }
    }
    public static PlayerSplit playerSplit(int l,int r,int y,int b){
        int w=r-l,h=b-y;if(w<440||h<115)return null;
        int mid=l+Math.min(210,Math.max(150,w*38/100));
        Rect track=new Rect(l,y,mid,b),details=new Rect(mid+8,y,r,b);
        int size=Math.min(100,Math.min(track.width()-16,h-65));
        int ax=centered(l,mid,size);Rect art=new Rect(ax,y+5,ax+size,y+5+size);
        return new PlayerSplit(track,details,art,art.bottom()+4,new Rect(l+7,b-19,Math.min(mid-7,l+81),b-3));
    }
    public static int previewRows(Rect q){return Math.max(0,(q.bottom()-q.y()-16)/25);}
    public static Rect previewRow(Rect q,int index){int y=q.y()+16+index*25;return new Rect(q.x(),y,q.right(),y+23);}
    public record Controls(Rect previous,Rect play,Rect next,Rect shuffle,Rect repeat){}
    /** Shared geometry for the F6 compact Now Playing overlay and its pointer hit targets. */
    public record QuickPlayer(Rect artwork,Rect details,Rect queue,Rect lyrics,Controls controls,Rect seek,int statusY){}
    public static QuickPlayer quickPlayer(int left,int right,int top,int bottom){
        int width=right-left,height=bottom-top;
        if(width<140||height<145)return null;
        int size=Math.max(34,Math.min(64,Math.min((width-18)/4,height*38/100)));
        if(size>width-24)return null;
        Rect art=new Rect(left+10,top+5,left+10+size,top+5+size);
        Rect details=new Rect(art.right()+10,top+5,right-10,top+size+5);
        int actionY=art.bottom()+7,buttonWidth=Math.min(54,(details.width()-6)/2);
        if(buttonWidth<34)return null;
        Rect queue=new Rect(details.x(),actionY,details.x()+buttonWidth,actionY+19);
        Rect lyrics=new Rect(queue.right()+6,actionY,queue.right()+6+buttonWidth,actionY+19);
        Controls controls=controls(left+10,right-10,actionY+25);
        int seekY=controls.play().bottom()+7;
        Rect seek=new Rect(left+16,seekY,right-16,seekY+3);
        int statusY=seek.bottom()+5;
        if(statusY+10>bottom)return null;
        return new QuickPlayer(art,details,queue,lyrics,controls,seek,statusY);
    }
    public static Controls controls(int left,int right,int y){
        int cx=(left+right)/2,half=Math.min(74,Math.max(24,(right-left-28)/3)),primary=Math.min(29,Math.max(13,half/2-3));
        return new Controls(new Rect(cx-half,y,cx-primary-4,y+21),new Rect(cx-primary,y,cx+primary,y+21),new Rect(cx+primary+4,y,cx+half,y+21),new Rect(left+12,y,cx-half-5,y+21),new Rect(cx+half+5,y,right-12,y+21));
    }
    public static Controls transport(int cx,int y){return new Controls(new Rect(cx-42,y+3,cx-18,y+27),new Rect(cx-15,y,cx+15,y+30),new Rect(cx+18,y+3,cx+42,y+27),new Rect(cx-71,y+3,cx-47,y+27),new Rect(cx+47,y+3,cx+71,y+27));}
    public static Controls compactTransport(int right,int y){int cx=right-54;return new Controls(new Rect(cx-41,y+2,cx-15,y+22),new Rect(cx-13,y,cx+13,y+24),new Rect(cx+15,y+2,cx+41,y+22),new Rect(0,0,0,0),new Rect(0,0,0,0));}
    public static Controls ambientTransport(int width,int y){return transport(width/2,y);}
    public record Dock(Rect title,Controls controls,Rect seek,Rect queue,Rect lyrics,Rect volume){}
    public static Dock dock(int l,int r,int y){int cx=(l+r)/2,half=Math.min(130,Math.max(45,(r-l)/2-152));return new Dock(new Rect(l+12,y+4,cx-76,y+36),transport(cx,y+1),new Rect(cx-half,y+35,cx+half,y+39),new Rect(r-112,y+5,r-63,y+23),new Rect(r-59,y+5,r-10,y+23),new Rect(r-83,y+33,r-18,y+37));}
    public static boolean secondaryDock(int panelHeight,boolean secondary){return secondary&&panelHeight>=242;}
    public static int bodyBottom(int panelBottom,int top,boolean secondary){return panelBottom-(secondaryDock(panelBottom-top,secondary)?46:0);}
    public static int dockTop(int panelBottom){return panelBottom-46;}
    public static int volumeStart(int left,int right){return left+Math.min(78,Math.max(51,(right-left)/4));}
    public static int volumeEnd(int right){return right-49;}
    public static int rowShift(int from,int to,int index){return from<to&&index>from&&index<=to?-30:to<from&&index>=to&&index<from?30:0;}
}
