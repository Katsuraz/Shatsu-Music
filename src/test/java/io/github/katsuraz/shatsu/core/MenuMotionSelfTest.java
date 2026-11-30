package io.github.katsuraz.shatsu.core;
public final class MenuMotionSelfTest {
    private static void check(boolean ok){if(!ok)throw new AssertionError("menu motion");}
    private static double centroid(java.util.List<TransportGeometry.Span> spans,boolean xAxis){
        double mass=0,sum=0;for(var s:spans)for(int x=s.left();x<s.right();x++){mass+=s.alpha();sum+=s.alpha()*(xAxis?x+.5:s.y()+.5);}return sum/mass;
    }
    public static void main(String[] args){
        for(int r:new int[]{10,11,14,16}){var mask=TransportGeometry.circle(r);check(Math.abs(centroid(mask,true))<.001&&Math.abs(centroid(mask,false))<.001);check(mask.stream().anyMatch(s->s.alpha()>0&&s.alpha()<255));check(mask==TransportGeometry.circle(r));}
        for(int i=0;i<=64;i++){var mask=TransportGeometry.glyph("play",i/64.0);check(Math.abs(centroid(mask,true))<.12&&Math.abs(centroid(mask,false))<.001);}
        var previous=TransportGeometry.glyph("previous",0);var next=TransportGeometry.glyph("next",0);check(Math.abs(centroid(previous,true)+centroid(next,true))<.001&&Math.abs(centroid(previous,false))<.001&&Math.abs(centroid(next,false))<.001);
        for(var c:new PlayerLayout.Controls[]{PlayerLayout.transport(160,40),PlayerLayout.compactTransport(320,40),PlayerLayout.ambientTransport(320,40)}){check(TransportGeometry.centerY(c.previous())==TransportGeometry.centerY(c.play())&&TransportGeometry.centerY(c.next())==TransportGeometry.centerY(c.play()));}

        if(VisualMotion.sweep(100,30,40,.5)!=50||VisualMotion.sweep(10,8,10,1)!=10||VisualMotion.sweep(100,20,40,Double.NaN)!=20)throw new AssertionError("sweep bounds");var reactive=new VisualMotion();if(reactive.update(new float[]{1,1,1,1},.016,true)<=0||reactive.update(null,.016,true)!=0||reactive.update(new float[]{1},.016,false)!=0)throw new AssertionError("reactive measured only");
        check(MarqueeMotion.offset(80,100,3)==0&&MarqueeMotion.offset(160,100,.9)==0&&MarqueeMotion.offset(160,100,Double.NaN)==0);
        check(MarqueeMotion.fitScale(104,100)<1&&MarqueeMotion.fitScale(110,100)==1&&MarqueeMotion.fitScale(20,17)==1);
        for(int distance:new int[]{1,5,12,60,250}){double travel=MarqueeMotion.travelSeconds(distance),cycle=MarqueeMotion.cycleSeconds(distance),last=0;for(int i=0;i<=100;i++){double value=MarqueeMotion.offsetPixels(100+distance,100,1.6+travel*i/100);check(value>=last-1e-7&&value<=distance+1e-7);last=value;}check(Math.abs(last-distance)<1e-6);check(MarqueeMotion.offsetPixels(100+distance,100,1.6+travel+.7)==distance);double before=MarqueeMotion.offsetPixels(100+distance,100,cycle-.001);check(before<.01&&MarqueeMotion.offset(100+distance,100,cycle)==0);check(MarqueeMotion.offsetPixels(100+distance,100,1.61)<.03);}
        var open=QuickOpenMotion.frame(0,true,180,130);check(open.scale()<1&&open.ty()>0);float lastScale=open.scale();for(int i=1;i<=36;i++){var frame=QuickOpenMotion.frame(i*10_000_000L,true,180,130);check(frame.scale()>=lastScale&&frame.scale()<=1);check(Math.abs(frame.x(120*frame.scale()+frame.tx())-120)<.001);check(Math.abs(frame.y(90*frame.scale()+frame.ty())-90)<.001);lastScale=frame.scale();}check(QuickOpenMotion.frame(QuickOpenMotion.DURATION,true,180,130).equals(QuickOpenMotion.IDENTITY)&&QuickOpenMotion.frame(0,false,180,130).equals(QuickOpenMotion.IDENTITY));
        check(VisualMotion.ease(0)==0&&VisualMotion.ease(1)==1&&VisualMotion.ease(.5)==.5);check(VisualMotion.discAngle(1,.1,false,true)==1&&VisualMotion.discAngle(1,.1,true,false)==1&&VisualMotion.discAngle(1,.1,true,true)>1);
        var scroll=new ScrollList();scroll.wheel(-.2,40,5);scroll.animate(40,5,.016);check(scroll.visual()>0&&scroll.visual()<.3);double prev=scroll.visual();
        for(int i=0;i<90;i++){scroll.animate(40,5,.016);check(scroll.visual()>=prev-1e-8);prev=scroll.visual();}
        check(Math.abs(scroll.visual()-.3)<.002&&scroll.visualFirst()==0&&scroll.pixelOffset(30)==9);
        scroll.wheel(-1,40,5);scroll.animate(40,5,.016);check(scroll.visual()>.3&&scroll.visual()<1.8);scroll.snap();check(Math.abs(scroll.visual()-1.8)<.001&&scroll.rowAt(12,0,30)==2);
        scroll.seek(.5,40,5);check(scroll.visual()==17.5);scroll.wheel(100,2,5);scroll.animate(2,5,.016);check(scroll.visual()==0);scroll.reset();check(scroll.visual()==0);
        for(int w:new int[]{220,320,420,746,900}){var c=PlayerLayout.ambientTransport(w,120);check(c.play().x()+c.play().right()==2*(w/2));check(c.previous().width()==c.next().width());check(c.play().x()-c.previous().right()==c.next().x()-c.play().right());var d=PlayerLayout.compactTransport(w,120);check(d.previous().width()==d.next().width()&&d.play().x()-d.previous().right()==d.next().x()-d.play().right());var studio=SettingsStudio.appearance(0,w,0,300);for(int n:new int[]{2,3}){var first=studio.subtab(0,n);var last=studio.subtab(n-1,n);check(first.x()>=studio.left()&&last.right()<=studio.right());for(int i=1;i<n;i++)check(studio.subtab(i,n).x()-studio.subtab(i-1,n).right()==3);}}
        for(int w:new int[]{230,341,480,651,900})for(int n:new int[]{2,3,4,5}){int minWidth=Integer.MAX_VALUE,maxWidth=0;var firstCol=PlayerLayout.column(8,w-8,12,30,n,0,3);var lastCol=PlayerLayout.column(8,w-8,12,30,n,n-1,3);check(firstCol.x()==8&&lastCol.right()==w-8);for(int k=0;k<n;k++){var col=PlayerLayout.column(8,w-8,12,30,n,k,3);minWidth=Math.min(minWidth,col.width());maxWidth=Math.max(maxWidth,col.width());if(k>0)check(col.x()-PlayerLayout.column(8,w-8,12,30,n,k-1,3).right()==3);}check(maxWidth-minWidth<=1);}
        for(int[] screen:new int[][]{{1280,800},{1920,1080},{320,180},{360,640}})for(int size=0;size<3;size++){var base=MenuViewport.fit(screen[0],screen[1]);var panel=MenuViewport.panel(screen[0],screen[1],size);check(panel.scale()<=base.scale()&&panel.scale()>0);check(panel.width()>=335&&panel.height()>=275);check(Math.abs((panel.width()-16)*panel.scale()-PlayerLayout.menuWidth(base.width(),size)*base.scale())<=panel.scale()+.01);check(Math.abs((panel.height()-16)*panel.scale()-PlayerLayout.menuHeight(base.height(),size)*base.scale())<=panel.scale()+.01);}
        check(MenuViewport.panel(1280,800,0).scale()==MenuViewport.fit(1280,800).scale());
        check(PlayerLayout.centered(10,100,20)==45&&PlayerLayout.centered(10,12,30)==10);
        var m=new MenuMotion();
        m.frame(0,.016,true);check(m.indicator()==0);check(m.opening()<1&&m.opening()>0);
        m.frame(3,.016,true);check(m.indicator()>0&&m.indicator()<3&&m.reveal()>0&&m.slide()>0);
        float h=m.hover("button",true);check(h>0&&h<1);
        m.frame(3,.016,true);check(m.hover("button",false)<h);
        for(int i=0;i<400;i++)m.hover("row"+i,true);
        check(m.cached()<=256);
        for(int i=0;i<100;i++)m.frame(3,.016,true);
        check(m.indicator()==3&&m.reveal()==0&&m.slide()==0);
        m.frame(5,.016,false);check(m.indicator()==5&&m.reveal()==0&&m.hover("button",true)==1&&m.seek(true)==1);
        m.frame(1,Double.NaN,true);check(Float.isFinite(m.indicator()));
        m.frame(1,.016,true);m.section("playing");check(m.reveal()==1);
        float first=m.cover("a",false);check(first>0&&first<1);
        m.frame(1,.016,true);check(m.cover("a",false)<first);
        m.frame(1,.016,true);check(m.cover("a",true)==first);
        m.frame(1,.016,false);m.section("lyrics");check(m.reveal()==0&&m.cover("b",true)==0);
        for(int w:new int[]{180,230,320,540}){var c=PlayerLayout.controls(0,w,100);check(c.previous().right()<=c.play().x()&&c.play().right()<=c.next().x());check(c.shuffle().right()<=c.previous().x()&&c.next().right()<=c.repeat().x());}
        check(PlayerLayout.bodyBottom(300,0,true)==254&&PlayerLayout.bodyBottom(200,0,true)==200);
        check(PlayerLayout.rowShift(1,3,2)==-30&&PlayerLayout.rowShift(3,1,2)==30&&PlayerLayout.rowShift(1,3,4)==0);
        check(m.progress("a",.5,true)==.5f&&m.progress("b",.2,false)==.2f);
        var t=new PageTransition();t.start(100,1,1000,true);check(t.frame(100,320,true).incoming()==320);var middle=t.frame(600,320,true);check(middle.outgoing()==-160&&middle.incoming()==160&&middle.active());check(!t.frame(1100,320,true).active());t.start(1200,-1,1000,true);check(t.frame(1700,320,true).outgoing()==160);check(!t.frame(1800,320,false).active());
        t.reset();check(!t.navigate(0,"home",0,300_000_000,true,true));
        check(!t.navigate(0,"artists",100_000_000,300_000_000,true,true)&&!t.active());
        check(t.frame(100_000_000,320,true).incoming()==0&&t.submenuReveal(100_000_000,true)>0);
        check(t.submenuReveal(260_000_000,true)==0);
        check(t.navigate(3,"history",300_000_000,300_000_000,true,true));
        check(t.frame(450_000_000,320,true).incoming()==160);
        check(!t.frame(600_000_000,320,true).active());
        check(!t.navigate(3,"playlists",610_000_000,300_000_000,true,true)&&!t.active());
        check(!t.navigate(4,"style",620_000_000,300_000_000,false,true)&&!t.active());
        for(int w:new int[]{340,480,650,900}){var cols=HomeLayout.columns(0,w,56,240);check(cols.library().right()<cols.feed().x());check(cols.feed().width()>100);if(cols.playing()!=null)check(cols.feed().right()<cols.playing().x());}m.frame(0,.016,true);float before=m.hover("nav:Home",true);m.section("artists");check(m.hover("nav:Home",true)>before);
        for(int width:new int[]{230,340,400,540,900}){var s=SettingsLayout.create(0,width,0,280);check(s.area().x()>=0&&s.area().right()<=width);check(s.preset().x()==s.route().x()&&s.preset().right()==s.route().right());check(s.preset().bottom()<s.route().y());check(Math.abs(s.area().x()+s.area().right()-width)<=1);}
        for(int w:new int[]{400,480,540,900}){var d=PlayerLayout.dock(0,w,0);check(d.title().right()<d.controls().shuffle().x());check(d.controls().shuffle().right()<d.controls().previous().x());check(d.controls().previous().right()<d.controls().play().x());check(d.controls().play().right()<d.controls().next().x());check(d.controls().next().right()<d.controls().repeat().x());check(d.controls().repeat().right()<d.queue().x());check(d.seek().right()<d.volume().x());}for(int w:new int[]{324,464,480,650,900})for(boolean left:new boolean[]{false,true})for(boolean right:new boolean[]{false,true}){var c=HomeLayout.columns(0,w,32,240,left,right);check(c.library().right()<c.feed().x()&&c.feed().width()>100);if(left)check(c.library().width()==34);if(c.playing()!=null){check(c.feed().right()<c.playing().x());if(right)check(c.playing().width()==34);}}for(int width:new int[]{230,340,480,650,900})for(int height:new int[]{178,220,300,490}){var s=SettingsStudio.appearance(0,width,0,height);check(s.tab(8).bottom()<=s.contentTop());check(s.theme(0,0).right()<=s.right());check(s.control(0).x()>s.left()&&s.slider(0).right()>s.slider(0).x());if(s.preview())check(s.previewLeft()>s.right());var audio=SettingsStudio.audio(0,width,0,height);check(audio.preset(0).right()<audio.preset(1).x());check(audio.preset(4).right()<=audio.right());check(audio.route(0).right()<audio.route(1).x());check(audio.environment().y()>audio.route(0).bottom());}check(SettingsStudio.channel(-1,0,100)==0&&SettingsStudio.channel(50,0,100)==128&&SettingsStudio.channel(101,0,100)==255);var settings=new SettingsMotion();settings.section("style",1);if(settings.page(1,true)!=0||settings.page(120_000_001L,true)<=0||settings.page(240_000_001L,true)!=1||settings.page(1,false)!=1)throw new AssertionError("settings reveal");settings.openModal(1);if(settings.modal(1,true)!=0||settings.modal(210_000_001L,true)!=1)throw new AssertionError("modal reveal");settings.toggle(92,false,.016,true);float toggle=settings.toggle(92,true,.016,true);if(toggle<=0||toggle>=1||settings.toggle(92,true,.016,false)!=1)throw new AssertionError("switch motion");
        for(int[] dims:new int[][]{{1920,1080},{960,540},{640,360},{480,270},{320,180}}){
            var v=MenuViewport.fit(dims[0],dims[1]);check(v.height()==420);check(Math.abs(v.width()-746)<=1);
            check(PlayerLayout.menuWidth(v.width(),0)>=480&&PlayerLayout.menuHeight(v.height(),0)>=220);
            check(Math.abs(v.logical(123*v.scale())-123)<.001);
            check(v.pixel(50.5*v.scale())==50);
        }
        var narrow=MenuViewport.fit(360,640);check(narrow.width()<340&&PlayerLayout.menuWidth(narrow.width(),0)<340);
        System.out.println("MenuMotionSelfTest passed");
    }
}
