package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.browser.McefTransport;
import io.github.katsuraz.shatsu.browser.AdProtection;
import io.github.katsuraz.shatsu.core.PlaybackCoordinator;
import io.github.katsuraz.shatsu.library.MusicLibrary;
import io.github.katsuraz.shatsu.core.ProviderSession;
import io.github.katsuraz.shatsu.core.TrackNavigation;
import io.github.katsuraz.shatsu.core.PlayerLayout;
import io.github.katsuraz.shatsu.core.MenuNavigation;
import io.github.katsuraz.shatsu.core.MenuStyle;
import io.github.katsuraz.shatsu.core.ScrollList;
import static io.github.katsuraz.shatsu.core.MenuNavigation.Route.*;
import io.github.katsuraz.shatsu.core.TransportGeometry;
import io.github.katsuraz.shatsu.core.QueueProjection;
import io.github.katsuraz.shatsu.core.QuickOpenMotion;
import io.github.katsuraz.shatsu.core.QuickPanelLayout;
import io.github.katsuraz.shatsu.core.QuickPanelInputPolicy;
import io.github.katsuraz.shatsu.core.MarqueeMotion;
import io.github.katsuraz.shatsu.core.PlaybackModel.*;
import io.github.katsuraz.shatsu.providers.youtube.YoutubeMusicProvider;
import io.github.katsuraz.shatsu.search.MusicSearch;
import io.github.katsuraz.shatsu.search.MusicSearch.Hit;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Native Minecraft widgets and render primitives; no website texture is displayed here. */
public final class SearchScreen extends Screen {
    private final Screen parent;
    private final MusicSearch search;
    private final ProviderSession playback;
    private final io.github.katsuraz.shatsu.core.PlaylistSequence sequence;
    private final io.github.katsuraz.shatsu.core.SleepTimer sleep;
    private final io.github.katsuraz.shatsu.core.ListeningStats stats;
    private final io.github.katsuraz.shatsu.core.QueueMemory queueMemory;
    private boolean clearQueueArmed;
    private boolean statsPage;
    private int queueDrag=-1,queueDrop=-1,queueDragIndex=-1;
    private double queuePointer,queueGrab;
    private float queueLift;
    private final java.util.Map<String,Float> queueOffsets=new java.util.HashMap<>();
    private int pageSlide;
    private final io.github.katsuraz.shatsu.core.PageTransition transition=new io.github.katsuraz.shatsu.core.PageTransition();
    private List<java.util.function.Consumer<GuiGraphicsExtractor>> lastPage=List.of(),outgoing=List.of();
    private java.util.ArrayList<java.util.function.Consumer<GuiGraphicsExtractor>> capture;
    private int submenuRevealTop(int page){return switch(page){case 0->homeMode()?homeRowsY():top+72;case 3->libraryTools?top+54:playlistsTab?top+55:top+63;case 4->lyricAppearance?styleTop():top+64;case 5->top+54;default->top+29;};}
    private void remember(java.util.function.Consumer<GuiGraphicsExtractor> cmd){if(capture!=null&&capture.size()<1800)capture.add(cmd);}
    private void fill(GuiGraphicsExtractor g,int x,int y,int r,int b,int c){g.fill(x,y,r,b,c);remember(o->o.fill(x,y,r,b,c));}
    private void gradient(GuiGraphicsExtractor g,int x,int y,int r,int b,int a,int c){g.fillGradient(x,y,r,b,a,c);remember(o->o.fillGradient(x,y,r,b,a,c));}
    private void clip(GuiGraphicsExtractor g,int x,int y,int r,int b){g.enableScissor(x,y,r,b);remember(o->o.enableScissor(x,y,r,b));}
    private void unclip(GuiGraphicsExtractor g){g.disableScissor();remember(GuiGraphicsExtractor::disableScissor);}
    private final SpectrumView playingMeter=new SpectrumView();
    private boolean cover(GuiGraphicsExtractor g,String url,int x,int y,int size){boolean drawn=artwork.draw(g,url,x,y,size);if(drawn)remember(o->artwork.draw(o,url,x,y,size));return drawn;}
    private boolean coverTransition(GuiGraphicsExtractor g,String url,int x,int y,int size){if(!menuAnimations()||!displayedArt.equals(url))return cover(g,url,x,y,size);if(!previousArt.isBlank()&&artBlend<1){String old=previousArt,newArt=displayedArt;int alpha=(int)(255*artBlend);boolean ok=artwork.draw(g,old,x,y,size);boolean fresh=artwork.draw(g,newArt,x,y,size,ok?alpha:255);if(ok||fresh)remember(o->{artwork.draw(o,old,x,y,size);artwork.draw(o,newArt,x,y,size,alpha);});return ok||fresh;}return cover(g,displayedArt,x,y,size);}
    private Component styled(String s){return MenuTypography.component(s,lyricDisplay.effectiveFont());}
    private final java.util.LinkedHashMap<String,Integer> widthCache=new java.util.LinkedHashMap<>(128,.75f,true);private int measuredFont=-1;
    private int textWidth(String s){int current=lyricDisplay.effectiveFont();if(current!=measuredFont){widthCache.clear();measuredFont=current;}Integer cached=widthCache.get(s);if(cached!=null)return cached;int width=font.width(styled(s));if(widthCache.size()>=512)widthCache.remove(widthCache.keySet().iterator().next());widthCache.put(s,width);return width;}
    private record Overflow(String full,int width){}
    private final java.util.IdentityHashMap<String,Overflow> overflow=new java.util.IdentityHashMap<>();private final MarqueeText marquee=new MarqueeText();
    private void text(GuiGraphicsExtractor g,net.minecraft.client.gui.Font f,String s,int x,int y,int color,boolean shadow){
        label(g,f,s,x,y,lyricDisplay.menuLook().text(lyricDisplay,color),shadow);
    }
    private void label(GuiGraphicsExtractor g,net.minecraft.client.gui.Font f,String s,int x,int y,int ink,boolean shadow){
        var item=overflow.get(s);boolean scrolling=item!=null&&menuAnimations()&&item.width()>0;
        int window=scrolling?item.width():0;String shown=scrolling?item.full():s;var value=styled(shown);var p=lyricDisplay.atmosphere();boolean sh=shadow||p.shadow()>0;
        float fit=scrolling?MarqueeMotion.fitScale(textWidth(shown),window):1f;
        float shift=scrolling&&fit==1?(float)marquee.offsetPixels(shown,textWidth(shown),window,true):0;
        int shade=p.shadow()==2?0x99000000:0x60000000|(accent&0xffffff);boolean outline=p.shadow()>=2;
        if(scrolling)clip(g,x,y-2,x+window,y+12);
        try{
            if(scrolling){drawLabel(g,f,value,x-shift,y,fit,ink,sh,outline,shade);remember(o->drawLabel(o,f,value,x-shift,y,fit,ink,sh,outline,shade));}
            else{if(outline){g.text(f,value,x-1,y+1,shade,false);g.text(f,value,x+1,y+1,shade,false);remember(o->{o.text(f,value,x-1,y+1,shade,false);o.text(f,value,x+1,y+1,shade,false);});}g.text(f,value,x,y,ink,sh);remember(o->o.text(f,value,x,y,ink,sh));}
        }finally{if(scrolling)unclip(g);}
    }
    private static void drawLabel(GuiGraphicsExtractor g,net.minecraft.client.gui.Font f,Component value,float x,int y,float fit,int ink,boolean shadow,boolean outline,int shade){
        var pose=g.pose();pose.pushMatrix();pose.translate(x,0);pose.scale(fit,1);
        try{if(outline){g.text(f,value,-1,y+1,shade,false);g.text(f,value,1,y+1,shade,false);}g.text(f,value,0,y,ink,shadow);}finally{pose.popMatrix();}
    }
    private void karaoke(GuiGraphicsExtractor g,net.minecraft.client.gui.Font f,String line,int x,int y,int base,int hi,boolean glow,List<io.github.katsuraz.shatsu.lyrics.LrcLyrics.Line> lines,int index,long position){KaraokeText.draw(g,f,line,x,y,base,hi,glow,lines,index,position);remember(o->KaraokeText.draw(o,f,line,x,y,base,hi,glow,lines,index,position));}
    private void snapshotWidgets(){if(query!=null&&query.visible&&!cleanChrome()){int x=left+16,y=top+37;String s=query.getValue();var c=styled(trim(s.isBlank()?"Search songs or artists…":s,Math.max(8,right-left-108)));remember(o->o.text(font,c,x,y,0xffded3ea,false));}if(playlistName!=null&&playlistName.visible){int x=left+16,y=top+62;String s=playlistName.getValue();var c=styled(trim(s.isBlank()?"New playlist name…":s,Math.max(8,right-left-108)));remember(o->o.text(font,c,x,y,0xffded3ea,false));}}
    int chromeMenuSize(){return lyricDisplay.atmosphere().menuSize();}
    boolean menuAnimations(){return lyricDisplay.animate()&&!lyricDisplay.extras().budget().reduced();}
    double chromeDelta(double seconds){return lyricDisplay.animationDelta(seconds);}
    long chromeDuration(){return lyricDisplay.pageTransitionNanos();}
    int chromeAccent(){return lyricDisplay.menuLook().accent();}int chromeBackground(){return lyricDisplay.menuLook().background();}Component chromeText(String s){return styled(s);}
    private MenuStyle shellStyle;
    private int styleBg,styleAccent,styleInk;
    MenuStyle chromeStyle(){
        int bg=chromeBackground(),ac=chromeAccent(),ink=lyricDisplay.menuLook().text(lyricDisplay,0xfff6effb);
        if(shellStyle==null||bg!=styleBg||ac!=styleAccent||ink!=styleInk){
            shellStyle=MenuStyle.of(bg,ac,ink);styleBg=bg;styleAccent=ac;styleInk=ink;
        }
        return shellStyle;
    }
    private void resetTransition(){capture=null;lastPage=outgoing=List.of();transition.reset();pageSlide=0;}
    private boolean trackMove(boolean next){boolean moved=TrackNavigation.perform(playback,sequence,next?TrackNavigation.Action.NEXT:TrackNavigation.Action.PREVIOUS);if(!moved)notice=next?"No next track available":"No previous track available";return moved;}
    private boolean trackAvailable(boolean next){return TrackNavigation.available(playback,sequence,next?TrackNavigation.Action.NEXT:TrackNavigation.Action.PREVIOUS);}
    private List<Track> queueDragOrder=List.of();
    private boolean seeking;
    private long seekGeneration,seekDuration,seekPreview;
    private String seekId="";
    private int renderedLocalIndex=-1;
    private List<Track> renderedLocalOrder=List.of();
    private final AdProtection protection;
    private final MusicLibrary library;
    private final io.github.katsuraz.shatsu.search.DiscoveryService discovery;
    private String submittedQuery="";
    private io.github.katsuraz.shatsu.search.DiscoveryService.Shelf shelf=io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.FOR_YOU;
    private static final String[] SHELF_LABELS={"For you","Artists","Playlists","Hits","Trending","Albums"},ACCOUNT_LABELS={"Home","History","Liked","Lists","Artists","Albums","Songs","Subs"};
    private boolean accountPage,refreshAfterBrowser,quickMode,quickNowPlaying;
    private long quickOpenedAt;private QuickOpenMotion.Frame quickFrame=QuickOpenMotion.IDENTITY;private QuickPanelLayout.Layout quickLayout;
    public SearchScreen quickMode(){quickMode=true;quickNowPlaying=false;quickOpenedAt=0;return this;}
    public SearchScreen quickNowPlayingMode(){quickMode=true;quickNowPlaying=true;quickOpenedAt=0;return this;}
    public SearchScreen quickQueueMode(){quickMode=true;quickNowPlaying=false;quickOpenedAt=0;goQueue();return this;}
    public void showQuickNowPlaying(){quickMode=true;quickNowPlaying=true;quickOpenedAt=0;quickFrame=QuickOpenMotion.IDENTITY;resetTransition();resizeMenu();}
    public void showQuickQueue(){quickMode=true;quickNowPlaying=false;quickOpenedAt=0;quickFrame=QuickOpenMotion.IDENTITY;resetTransition();if(query!=null){query.visible=false;query.setFocused(false);}setFocused(null);goQueue();resizeMenu();}
    private int quickStart(){return quickLayout==null?top+76:quickLayout.list().y();}private int quickEnd(){return quickLayout==null?panelBottom-50:quickLayout.list().bottom();}private int quickListTop(){return quickStart()+(browseId.isEmpty()?0:16);}private int quickSlots(){return Math.max(0,(quickEnd()-quickListTop())/34);}
    private void moodSearch(int index){setTab(false);accountPage=false;shelf=io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.FOR_YOU;query.setValue(io.github.katsuraz.shatsu.search.DiscoveryService.Mood.values()[index].query());submit();}
    private void expandQuick(){quickNowPlaying=false;quickMode=false;quickFrame=QuickOpenMotion.IDENTITY;resetTransition();resizeMenu();}
    private long seenLibrarySession=-1;
    private void guardAccountSession(){long now=io.github.katsuraz.shatsu.browser.AccountProfile.librarySession();if(seenLibrarySession==-1){seenLibrarySession=now;return;}if(seenLibrarySession==now)return;seenLibrarySession=now;contextTrack=null;if(accountPage){searchRequest++;searching=false;browseBack.clear();browseId="";browseTitle="";results=List.of();searchScroll.reset();renderedHits=List.of();renderedSearchStart=-1;resetTransition();}}
    private String[] activeShelves(){return accountPage?ACCOUNT_LABELS:SHELF_LABELS;}
    private int selectedShelf(){return accountPage?shelf.ordinal()-5:shelf.ordinal();}
    private void openProfile(){accountPage=true;setShelf(1);}
    private void openAccountLibrary(){setTab(false);query.setValue("");queryChanged("");openProfile();}
    private int accountHeaderHeight(){return panelBottom-top>=280?42:16;}
    private int shelfRows(){return accountPage&&right-left<380?2:1;}
    private int shelfColumns(){return accountPage?(shelfRows()==2?4:8):6;}
    private int shelfY(int k){return top+75+(k/shelfColumns())*17;}
    private int accountHeaderY(){return top+95+(shelfRows()-1)*17;}
    private void refreshAccount(){io.github.katsuraz.shatsu.browser.AccountProfile.refreshRequested();discovery.accountRefresh();if(search instanceof io.github.katsuraz.shatsu.search.YoutubeMusicSearch ys)ys.invalidate();homeRankedAt=0;searchScroll.reset();renderedSearchStart=-1;}
    private record HomeAction(int x,int y,int r,int b,Runnable run){}
    private String tipCandidate="",tipKey="";private long tipSince;
    private void tip(String value,int x,int y,int r,int b,int mx,int my){if(inside(mx,my,x,y,r,b)&&value!=null&&!value.isBlank())tipCandidate=value;}
    private void drawTip(GuiGraphicsExtractor g,int mx,int my,long now){if(transition.active()||contextTrack!=null||colorDrag>=0||seeking||volumeSlider.dragging()||queueDrag>=0)tipCandidate="";if(!tipCandidate.equals(tipKey)){tipKey=tipCandidate;tipSince=now;}if(tipKey.isBlank()||now-tipSince<450_000_000L)return;String label=trim(tipKey,Math.max(20,right-left-24));int w=textWidth(label)+12,x=Math.max(left+4,Math.min(right-w-4,mx+10)),y=my+13;if(y+18>panelBottom)y=my-22;rounded(g,x,y,x+w,y+18,4,0xff08090d);text(g,font,label,x+6,y+5,0xfff4eff8,false);}
    private void layoutChanged(){previewQueue=List.of();homeActions.clear();trackAreas.clear();feedScroll.reset();sideScroll.reset();contextTrack=null;tipKey="";}
    public boolean typingMusicText(){return pickerOpen||settingsQuery!=null&&settingsQuery.visible&&settingsQuery.isFocused()||query!=null&&query.visible&&query.isFocused()||playlistName!=null&&playlistName.visible&&playlistName.isFocused();}
    private record TrackArea(int x,int y,int r,int b,Track track){}
    private final java.util.ArrayList<TrackArea> trackAreas=new java.util.ArrayList<>();
    private Track contextTrack;private int contextX,contextY;private String renameId="";
    private void trackArea(int x,int y,int r,int b,Track t){if(t!=null&&t.id().matches("[A-Za-z0-9_-]{11}")&&r>x&&b>y)trackAreas.add(new TrackArea(x,y,r,b,t));}
    private Track asTrack(Hit h){return catalog(h)?null:new Track(h.provider(),h.id(),h.title(),h.artist(),h.durationMs(),h.artworkUrl());}
    private void popup(GuiGraphicsExtractor g,int mx,int my){if(contextTrack==null)return;int x=contextX,y=contextY,r=x+156;rounded(g,x,y,r,y+123,5,0xff25232c);text(g,font,trim(contextTrack.title(),144),x+6,y+5,0xffe9e6f1,true);String[] items={"Play now","Play next","Add to queue",library.isFavorite(contextTrack)?"Remove from favorites":"Save to favorites","Add to playlist","Start radio"};for(int i=0;i<items.length;i++){int yy=y+18+i*17;boolean hover=inside(mx,my,x+3,yy,r-3,yy+16);if(hover)rounded(g,x+3,yy,r-3,yy+16,3,mixColor(0xff25232c,accent,.22f));text(g,font,items[i],x+8,yy+4,0xffeeeaf6,false);}}
    private boolean clickPopup(double x,double y){if(contextTrack==null)return false;Track t=contextTrack;contextTrack=null;int i=(int)Math.floor((y-contextY-18)/17);if(x<contextX||x>=contextX+156||y<contextY+18||i<0||i>=6)return true;switch(i){case 0->playTrack(t.id(),t.title());case 1,2->notice=sequence.enqueue(t,i==1)?"Added to queue":"Already queued or queue full";case 3->library.toggleFavorite(t);case 4->{navigate(LIBRARY);libraryTools=false;playlistsTab=true;playlistId="";playlistPending=t;resetPlaylistRows();}case 5->startRadio(t);}return true;}
    private boolean rightClick(double x,double y){if(transition.active())return true;if(lyricsTab()&&!lyricAppearance&&!versionPicker&&renderedLyricView!=null&&inside(x,y,left+12,top+64,right-12,bottom-32)){var snap=playback.view().snapshot();int slot=(int)Math.floor((y-top-64+renderedLyricPixel)/renderedLyricStep);if(slot>=0&&slot<renderedLyricCount&&snap!=null&&snap.track()!=null&&snap.generation()==renderedLyricGeneration&&lyrics.displayView(lyricDisplay.lyricsBox().variant())==renderedLyricView&&renderedLyricView.trackKey().equals(io.github.katsuraz.shatsu.lyrics.LyricsService.key(snap.track()))){var line=renderedLyricView.lines().get(renderedLyricFirst+slot);if(!line.text().isBlank())bookmarks.toggle(snap.track(),Math.max(0,line.atMs()-lyrics.offset(lyricDisplay.offset())));}return true;}contextTrack=null;for(var a:List.copyOf(trackAreas))if(inside(x,y,a.x(),a.y(),a.r(),a.b())){contextTrack=a.track();contextX=Math.max(left+5,Math.min(right-161,(int)x));contextY=Math.max(top+30,Math.min(panelBottom-128,(int)y));return true;}if(playlistOverview()&&y>=top+83&&y<bottom-26){for(int i=0;i<renderedPlaylists.size();i++){int row=top+83+i*30-playlistPixel;if(inside(x,y,left+12,row,right-12,row+28)){var p=renderedPlaylists.get(i);renameId=p.id();playlistName.setValue(p.name());playlistName.setFocused(true);setFocused(playlistName);playlistNotice="Rename playlist";return true;}}}return false;}
    private final java.util.ArrayList<HomeAction> homeActions=new java.util.ArrayList<>();
    private final io.github.katsuraz.shatsu.core.ScrollList sideScroll=new io.github.katsuraz.shatsu.core.ScrollList(),feedScroll=new io.github.katsuraz.shatsu.core.ScrollList();
    private int sideFilter,sideCount,sideSlots,feedCount,feedSlots;
    private boolean desktopHome(){return !quickMode&&!secondaryPage()&&!nowPlaying()&&homeMode()&&!accountPage&&right-left>=340&&panelBottom-top>=220;}
    private io.github.katsuraz.shatsu.core.HomeLayout.Columns homeColumns(){return io.github.katsuraz.shatsu.core.HomeLayout.columns(left+8,right-8,cleanChrome()?top+32:top+56,panelBottom-51-festiveReserve(),lyricDisplay.libraryCollapsed(),lyricDisplay.playingCollapsed());}
    private void action(int x,int y,int r,int b,Runnable run){if(r>x&&b>y){homeActions.add(new HomeAction(x,y,r,b,run));soundArea(x,y,r,b);}}
    private void homeButton(GuiGraphicsExtractor g,int x,int y,int r,int b,String label,int mx,int my,Runnable run){button(g,x,y,r,b,label,mx,my,true);action(x,y,r,b,run);}
    private void musicGlyph(GuiGraphicsExtractor g,int cx,int cy,int size,int color){MenuChrome.musicNote(g,cx,cy,size,color);if(capture!=null)remember(o->MenuChrome.musicNote(o,cx,cy,size,color));}
    private void musicNotesGlyph(GuiGraphicsExtractor g,int cx,int cy,int size,int color){MenuChrome.musicNotes(g,cx,cy,size,color);if(capture!=null)remember(o->MenuChrome.musicNotes(o,cx,cy,size,color));}
    private void iconGlyph(GuiGraphicsExtractor g,String glyph,int cx,int cy,int color){
        MenuChrome.transport((l,t,r,b,c)->fill(g,l,t,r,b,c),glyph,cx,cy,color,0);
    }
    private void iconButton(GuiGraphicsExtractor g,int x,int y,int r,int b,String glyph,int mx,int my,
                            boolean enabled,boolean selected,boolean primary){
        if(r<=x||b<=y)return;
        if(enabled)soundArea(x,y,r,b);
        boolean hover=enabled&&inside(mx,my,x,y,r,b);
        float amount=motion.hover("icon:"+glyph+":"+x+":"+y,hover);
        var style=chromeStyle();
        int cx=(x+r)/2,cy=(y+b)/2,color;
        if(primary){
            int radius=Math.max(1,Math.min(r-x,b-y)/2-1);
            MenuChrome.primaryCircle((l,t,rr,bb,c)->fill(g,l,t,rr,bb,c),cx,cy,radius,
                enabled?(hover?0xffffffff:0xffe9e7ee):0xff8c8793);
            color=enabled?0xff17171c:0xff55515c;
        }else{
            int surface=style.button(selected,enabled,amount);
            rounded(g,x,y,r,b,MenuStyle.RADIUS,surface);
            color=selected?style.accentText():style.buttonText(surface,enabled);
        }
        iconGlyph(g,glyph,cx,cy,color);
    }
    private void homeMusicButton(GuiGraphicsExtractor g,int x,int y,int r,int b,int mx,int my,Runnable run){homeButton(g,x,y,r,b,"",mx,my,run);musicGlyph(g,(x+r)/2,(y+b)/2,12,accent);}
    private String hitCover(Hit hit){if(hit.kind()==MusicSearch.Kind.ARTIST){String image=discovery.artistCover(hit.id(),hit.artworkUrl(),false);if(artwork.unavailable(image)){String recovery=discovery.artistCover(hit.id(),image,true);return recovery.isBlank()?image:recovery;}return image;}String image=io.github.katsuraz.shatsu.artwork.Artwork.allowed(hit.artworkUrl());if(!image.isBlank())return image;return catalog(hit)?"":"https://i.ytimg.com/vi/"+hit.id()+"/hqdefault.jpg";}
    private void hitPlaceholder(GuiGraphicsExtractor g,Hit hit,int x,int y,int size){if(hit.kind()==MusicSearch.Kind.ARTIST){int bg=mixColor(menuBackground(),accent,.2f),ink=mixColor(accent,0xfff6effb,.2f);MenuChrome.artistPlaceholder(g,x,y,size,bg,ink);remember(o->MenuChrome.artistPlaceholder(o,x,y,size,bg,ink));}else musicGlyph(g,x+size/2,y+size/2,Math.min(16,size-4),accent);}
    private void homeCard(GuiGraphicsExtractor g,Hit hit,int x,int y,int r,int b,int mx,int my,int clipTop,int clipBottom){
        trackArea(x,Math.max(y,clipTop),r,Math.min(b,clipBottom),asTrack(hit));boolean hovered=my>=clipTop&&my<clipBottom&&inside(mx,my,x,y,r,b);float hover=motion.hover("home:"+hit.id()+":"+x,hovered);rowSurface(g,x,y,r,b,hover);
        int size=Math.min(b-y-10,32),ay=y+(b-y-size)/2;String image=hitCover(hit);artwork.requestCover(image);if(!cover(g,image,x+5,ay,size))hitPlaceholder(g,hit,x+5,ay,size);
        tip(hit.title()+" • "+hit.artist(),x,y,r,b,mx,my);int tx=x+size+11,ty=y+(b-y-21)/2; text(g,font,trim(hit.title(),r-tx-7),tx,ty,0xfff4eff8,true);
        text(g,font,trim(catalog(hit)?(hit.artist().equals("Local history")?"History":hit.artist().equals("Local favorites")?"Favorites":hit.artist().equals("Local playlist")?"Local playlist":hit.kind().name()):hit.artist(),r-tx-5),tx,ty+12,0xffb9adc8,false);
    }
    private record FeedRow(String heading,List<Hit> hits){}
    private void drawHomeSections(GuiGraphicsExtractor g,int fx,int fr,int start,int end,int mx,int my,List<Hit> ranked){
        int available=Math.max(0,end-start),columns=fr-fx>=190?2:1;
        int rowHeight=50;
        var rows=new java.util.ArrayList<FeedRow>();var sections=discovery.homeSections(ranked,library.view());
        // Give recommendations the first two compact rows before rotating through other sections.
        for(int offset=0;offset<12;offset+=columns)for(int sectionIndex=0;sectionIndex<sections.size();sectionIndex++){
            var section=sections.get(sectionIndex);var hits=section.items();
            if(sectionIndex==0&&offset==0&&section.label().equals("Recommended for you")){
                for(int k=0;k<Math.min(hits.size(),2*columns);k+=columns)rows.add(new FeedRow(k==0?section.label():"",hits.subList(k,Math.min(hits.size(),k+columns))));
            }else if(!(sectionIndex==0&&offset==columns&&section.label().equals("Recommended for you"))&&offset<hits.size()){
                rows.add(new FeedRow(offset==0?section.label():section.label()+" • more",hits.subList(offset,Math.min(hits.size(),offset+columns))));
            }
        }
        feedCount=rows.size();feedSlots=available/rowHeight;
        if(feedSlots==0&&available>=37){rowHeight=available;feedSlots=1;}
        feedScroll.animate(feedCount,feedSlots,scrollDt);if(!menuAnimations())feedScroll.snap();int first=feedScroll.visualFirst(),cw=(fr-fx)/columns;
        if(rows.isEmpty()){text(g,font,trim(discovery.publicLoading(shelf)?"Loading your music…":"Play a song or explore music",fr-fx),fx,start+4,0xffc4b7d1,false);return;}
        int offset=feedScroll.pixelOffset(rowHeight);clip(g,fx,start,fr,end);try{for(int row=0;row<=feedSlots&&row+first<rows.size();row++){
            var line=rows.get(row+first);int y=start+row*rowHeight-offset;if(y>=end||y+rowHeight<=start)continue;
            int labelHeight=rowHeight>=48?12:0;
            if(labelHeight>0&&!line.heading().isEmpty())text(g,font,trim(line.heading(),fr-fx),fx,y+1,0xfff7f1fb,true);
            for(int i=0;i<line.hits().size();i++){
                Hit h=line.hits().get(i);int x=fx+i*cw,r=x+cw-3,t=y+labelHeight,b=t+Math.min(37,rowHeight-labelHeight-1);
                if(b-t<30)continue;
                homeCard(g,h,x,t,r,b,mx,my,start,end);action(x,Math.max(t,start),r,Math.min(b,end),()->play(h));
            }
        }}finally{unclip(g);}
    }
    private void openLocalPlaylist(String id){navigate(LIBRARY);libraryTools=false;playlistsTab=true;playlistId=id;resetPlaylistRows();}
    private void openLocalFavorites(){navigate(LIBRARY);libraryTools=false;playlistsTab=false;favoritesTab=true;libraryScroll.reset();}
    private void homeShelf(int n){setShelf(n);feedScroll.reset();discovery.selectPublic(shelf);}
    private void drawDesktopHome(GuiGraphicsExtractor g,int mx,int my,PlaybackCoordinator.View view,String art){
        homeActions.clear();var cols=homeColumns();var side=cols.library();var feed=cols.feed();var detail=cols.playing();
        if(usable()){discovery.checkAccount();discovery.prefetchPublic(shelf);if(io.github.katsuraz.shatsu.browser.AccountProfile.source(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG).state()==io.github.katsuraz.shatsu.browser.AccountProfile.State.SIGNED_IN)discovery.prefetchPersonal(io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.MY_PLAYLISTS);}
        int bg=mixColor(menuBackground(),0xff101015,.48f);
        panel(g,side.x(),side.y(),side.right(),side.bottom(),bg,bg);
        panel(g,feed.x(),feed.y(),feed.right(),feed.bottom(),mixColor(bg,accent,.17f),bg);drawAtmosphere(g,feed.x()+3,feed.y()+3,feed.right()-3,feed.bottom()-3,false);
        if(lyricDisplay.libraryCollapsed()){
            int x=side.x()+4,r=side.right()-4,y=side.y()+5;
            homeButton(g,x,y,r,y+21,"",mx,my,()->{lyricDisplay.toggleLibraryPanel();layoutChanged();});iconGlyph(g,"chevron-right",(x+r)/2,y+10,accent);tip("Expand library",x,y,r,y+21,mx,my);
            homeButton(g,x,y+26,r,y+47,"",mx,my,()->openLocalPlaylist(""));iconGlyph(g,"plus",(x+r)/2,y+36,accent);tip("Create playlist",x,y+26,r,y+47,mx,my);
            homeButton(g,x,y+52,r,y+73,"",mx,my,this::openLocalFavorites);iconGlyph(g,"favorite-filled",(x+r)/2,y+62,accent);tip("Liked songs",x,y+52,r,y+73,mx,my);
            homeButton(g,x,y+78,r,y+99,"",mx,my,this::goLibrary);iconGlyph(g,"music-notes",(x+r)/2,y+88,accent);tip("Open library",x,y+78,r,y+99,mx,my);if(y+125<=side.bottom()){homeMusicButton(g,x,y+104,r,y+125,mx,my,this::openOfflineMusic);tip("Offline music",x,y+104,r,y+125,mx,my);}
            sideCount=sideSlots=0;
        }else{
        text(g,font,trim("Library",side.width()-56),side.x()+7,side.y()+8,0xfff7f3fa,true);
        homeButton(g,side.right()-45,side.y()+4,side.right()-26,side.y()+20,"",mx,my,()->openLocalPlaylist(""));iconGlyph(g,"plus",side.right()-35,side.y()+12,accent);tip("Create playlist",side.right()-45,side.y()+4,side.right()-26,side.y()+20,mx,my);
        homeButton(g,side.right()-24,side.y()+4,side.right()-5,side.y()+20,"",mx,my,()->{lyricDisplay.toggleLibraryPanel();layoutChanged();});iconGlyph(g,"chevron-left",side.right()-15,side.y()+12,accent);tip("Collapse library",side.right()-24,side.y()+4,side.right()-5,side.y()+20,mx,my);
        action(side.x()+4,side.y()+4,side.right()-47,side.y()+20,this::goLibrary);
        String[] filters={"All","Lists","Artists","Albums"};int fw=(side.width()-10)/2;
        for(int i=0;i<4;i++){final int n=i;int x=side.x()+5+(i%2)*fw,y=side.y()+24+(i/2)*19;homeButton(g,x,y,x+fw-2,y+17,filters[i],mx,my,()->{sideFilter=n;sideScroll.reset();});if(sideFilter==i)fill(g,x+2,y+15,x+fw-4,y+16,accent);}
        var lib=library.view();var rows=new java.util.ArrayList<Hit>();var actions=new java.util.ArrayList<Runnable>();
        if(sideFilter<=1){rows.add(new Hit("youtube_music","liked",MusicSearch.Kind.PLAYLIST,"Liked songs","Local favorites",-1,""));actions.add(this::openLocalFavorites);if(sideFilter==0){rows.add(new Hit("youtube_music","history",MusicSearch.Kind.PLAYLIST,"Recently played","Local history",-1,""));actions.add(this::goLibrary);}
            for(var p:lib.playlists()){String img=p.tracks().isEmpty()?"":p.tracks().getFirst().artworkUrl();if(img.isBlank()&&!p.tracks().isEmpty())img="https://i.ytimg.com/vi/"+p.tracks().getFirst().id()+"/hqdefault.jpg";rows.add(new Hit("youtube_music",p.id(),MusicSearch.Kind.PLAYLIST,p.name(),"Local playlist",-1,img));actions.add(()->openLocalPlaylist(p.id()));}}
        for(var k:new io.github.katsuraz.shatsu.search.DiscoveryService.Shelf[]{io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.MY_PLAYLISTS,io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.MY_ARTISTS,io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.MY_ALBUMS}){int f=k==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.MY_PLAYLISTS?1:k==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.MY_ARTISTS?2:3;if(sideFilter!=0&&sideFilter!=f)continue;for(Hit h:discovery.items(k,List.of())){rows.add(h);actions.add(()->openBrowse(h));}}
        int sy=side.y()+65,se=side.bottom()-28;sideCount=rows.size();sideSlots=Math.max(0,(se-sy)/37);sideScroll.animate(sideCount,sideSlots,scrollDt);if(!menuAnimations())sideScroll.snap();int first=sideScroll.visualFirst(),offset=sideScroll.pixelOffset(37);
        if(se>sy){clip(g,side.x()+4,sy,side.right()-4,se);try{for(int i=0;i<=sideSlots&&i+first<rows.size();i++){int y=sy+i*37-offset;if(y>=se||y+37<=sy)continue;Hit h=rows.get(first+i);homeCard(g,h,side.x()+4,y,side.right()-4,y+37,mx,my,sy,se);action(side.x()+4,Math.max(y,sy),side.right()-4,Math.min(y+37,se),actions.get(first+i));}}finally{unclip(g);}}
        homeButton(g,side.x()+5,side.bottom()-24,side.right()-5,side.bottom()-5,"Offline music",mx,my,this::openOfflineMusic);
        if(rows.isEmpty())text(g,font,trim(discovery.personalBusy()?"Loading library…":"No saved items",side.width()-12),side.x()+6,sy+8,0xffc4b7d1,false);
        }
        int fx=feed.x()+8,fr=feed.right()-8;int chipCols=fr-fx>=335?6:3,cw=(fr-fx)/chipCols;
        for(int i=0;i<6;i++){final int n=i;int x=fx+(i%chipCols)*cw,y=feed.y()+5+(i/chipCols)*19;homeButton(g,x,y,x+cw-2,y+18,SHELF_LABELS[i],mx,my,()->homeShelf(n));if(selectedShelf()==i)fill(g,x+2,y+16,x+cw-4,y+17,accent);}
        int fy=feed.y()+30+(chipCols==3?19:0);if(shelf==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.FOR_YOU&&feed.bottom()-fy>=110){var moods=io.github.katsuraz.shatsu.search.DiscoveryService.Mood.values();for(int i=0;i<moods.length;i++){final int n=i;var r=PlayerLayout.column(fx,fr,fy,fy+17,moods.length,i,3);homeButton(g,r.x(),r.y(),r.right(),r.bottom(),moods[i].label(),mx,my,()->moodSearch(n));}fy+=21;}if(shelf==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.FOR_YOU){drawHomeSections(g,fx,fr,fy,feed.bottom()-4,mx,my,displayedHits());}else{text(g,font,trim(shelf==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.FOR_YOU?"Recommended for you":SHELF_LABELS[shelf.ordinal()]+(shelf==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.HITS&&discovery.chartFallback()||shelf==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.TRENDING&&discovery.trendFallback()?" • Search":""),fr-fx),fx,fy,0xfff3edf9,true);
        var hits=displayedHits();int grid=fr-fx>=190?2:1;int rowHeight=40;int cardW=(fr-fx)/grid;int start=fy+15;
        feedCount=(hits.size()+grid-1)/grid;feedSlots=Math.max(0,(feed.bottom()-start-4)/rowHeight);feedScroll.animate(feedCount,feedSlots,scrollDt);if(!menuAnimations())feedScroll.snap();int ff=feedScroll.visualFirst(),offset=feedScroll.pixelOffset(rowHeight),end=feed.bottom()-4;
        if(end>start){clip(g,fx,start,fr,end);try{for(int row=0;row<=feedSlots;row++)for(int col=0;col<grid;col++){int i=(ff+row)*grid+col;if(i>=hits.size())break;Hit h=hits.get(i);int x=fx+col*cardW,y=start+row*rowHeight-offset;if(y>=end||y+37<=start)continue;homeCard(g,h,x,y,x+cardW-3,y+37,mx,my,start,end);action(x,Math.max(y,start),x+cardW-3,Math.min(y+37,end),()->play(h));}}finally{unclip(g);}}
        if(hits.isEmpty()){boolean loading=discovery.publicLoading(shelf);text(g,font,trim(loading?"Loading music…":"No items yet • try another category",fr-fx),fx,start+5,0xffc4b7d1,false);if(loading)LoadingChrome.rows(g,fx,start+18,fr,feed.bottom()-5,feedSlots,bg,accent,atmosphereTime,lyricDisplay.animate()&&!lyricDisplay.extras().budget().reduced());}
        }
        if(detail!=null){panel(g,detail.x(),detail.y(),detail.right(),detail.bottom(),bg,bg);int dx=detail.x()+7,dr=detail.right()-7,dy=detail.y()+8;
            if(lyricDisplay.playingCollapsed()){
                int x=detail.x()+4,r=detail.right()-4,y=detail.y()+5;
                homeButton(g,x,y,r,y+21,"",mx,my,()->{lyricDisplay.togglePlayingPanel();layoutChanged();});iconGlyph(g,"chevron-left",(x+r)/2,y+10,accent);tip("Expand Now Playing",x,y,r,y+21,mx,my);
                homeMusicButton(g,x,y+26,r,y+47,mx,my,()->setTab(true));tip("Full player",x,y+26,r,y+47,mx,my);
                homeButton(g,x,y+52,r,y+73,"",mx,my,this::goQueue);iconGlyph(g,"grip",(x+r)/2,y+62,accent);tip("Queue",x,y+52,r,y+73,mx,my);
                homeButton(g,x,y+78,r,y+99,"L",mx,my,this::goLyrics);tip("Lyrics",x,y+78,r,y+99,mx,my);
            }else{
            text(g,font,trim("Now playing",dr-dx-24),dx,dy,0xfff7f3fa,true);
            homeButton(g,dr-17,dy-4,dr,dy+12,"",mx,my,()->{lyricDisplay.togglePlayingPanel();layoutChanged();});iconGlyph(g,"chevron-right",dr-8,dy+4,accent);tip("Collapse Now Playing",dr-17,dy-4,dr,dy+12,mx,my);
            action(dx,dy-3,dr-19,dy+12,()->setTab(true));var snap=view.snapshot();int size=Math.min(dr-dx,Math.max(28,detail.bottom()-dy-116));if(snap!=null&&snap.track()!=null){int ax=dx+(dr-dx-size)/2;coverTransition(g,art,ax,dy+17,size);int titleY=dy+size+23;text(g,font,trim(snap.track().title(),dr-dx),dx,titleY,0xfff6f1fa,true);text(g,font,trim(snap.track().artist(),dr-dx),dx,titleY+13,0xffbdb1c7,false);
            int ly=titleY+33;if(ly+16<detail.bottom()){text(g,font,"Lyrics preview",dx,ly,accent,true);var l=lyrics.displayView(lyricDisplay.lyricsBox().variant());if(l.trackKey().equals(io.github.katsuraz.shatsu.lyrics.LyricsService.key(snap.track()))&&l.state()==io.github.katsuraz.shatsu.lyrics.LyricsService.State.SYNCED){int index=io.github.katsuraz.shatsu.lyrics.LrcLyrics.active(l.lines(),Math.max(0,view.estimatedPositionMs()+lyrics.offset(lyricDisplay.offset())));int lineY=ly+14;for(int n=0;n<3&&index+n>=0&&index+n<l.lines().size();n++){for(String part:wrapText(l.lines().get(index+n).text(),dr-dx)){if(lineY+10>=detail.bottom()-5)break;text(g,font,part,dx,lineY,n==0?0xfff5eefb:0xffa89ab7,false);lineY+=12;}}}else text(g,font,trim("No synced lyrics yet",dr-dx),dx,ly+14,0xffbdb1c7,false);}
            action(detail.x(),dy+15,detail.right(),detail.bottom(),()->setTab(true));}else text(g,font,trim("Choose a song",dr-dx),dx,dy+24,0xffbdb1c7,false);}}
    }
    private int homeRowsY(){return rowsY+(homeMode()?(accountPage?19+accountHeaderHeight()+(shelfRows()-1)*17:19):0);}
    private int searchStride(){return lyricDisplay.searchRowHeight();}
    private int homeSlots(){return Math.max(0,(bottom-67-homeRowsY())/searchStride());}
    private final io.github.katsuraz.shatsu.core.SettingsMotion settingsMotion=new io.github.katsuraz.shatsu.core.SettingsMotion();
    private int styleTab,hintedStyleTab=-1;
    private static final String[] STYLE_TABS={"Themes","Style","Colors","HUD","Lyrics","Advanced","Effects","Fonts","Playback","Profiles","Minecraft UI"};
    private static final String[] SETTINGS_CATEGORIES={"Looks","Lyrics","Playback","Effects","Advanced"};
    private static final int[][] SETTINGS_PAGES={{0,1,10,9},{4,3},{8},{6},{5}};
    private int settingsCategory(){for(int i=0;i<SETTINGS_PAGES.length;i++)for(int tab:SETTINGS_PAGES[i])if(tab==styleTab)return i;return 0;}
    private int choiceItem=-1;private final io.github.katsuraz.shatsu.core.ScrollList choiceScroll=new io.github.katsuraz.shatsu.core.ScrollList();private String[] choiceValues=new String[0];
    private boolean lyricAdvanced;private final io.github.katsuraz.shatsu.settings.DesignProfiles profiles=new io.github.katsuraz.shatsu.settings.DesignProfiles(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/profiles"));private String profileMessage="";
    private static final int[][] STYLE_GROUPS={{},{88,92,26,35,78,10,27,93,11,77,80},{},{77,76,4,218,9,7,8,12,13},{45,46,50,78,90,79},{6,89,96,23,24,25,36,39,33,34,22,41,30,31,32,68,69,70,71,72,73,75},{29,97,98,86,87,99},{},{42,43,44,83,84,85,91},{81,94,95},{220,221,222,223,224,225,226,227,228,229,230,231,232,233,234}};
    private int colorDrag=-1,colorDragLeft,colorDragRight;private boolean lyricPicker,hudPicker;private int renderedLyricStep=17,renderedLyricLeft;private java.time.LocalDate festivalDate;private long nextFestivalCheck;
    private io.github.katsuraz.shatsu.lyrics.LyricStudio ls(){return lyricDisplay.lyricStudio();}
    private int festival(){long now=System.nanoTime();if(festivalDate==null||now>=nextFestivalCheck){festivalDate=java.time.LocalDate.now();nextFestivalCheck=now+60_000_000_000L;}return ls().resolvedFestival(festivalDate);}
    private boolean lyricStage(){return lyricsTab()&&!lyricAppearance&&!versionPicker;}
    private int festiveReserve(){return !lyricStage()&&festival()>=2&&ls().objects()&&ls().decorOpacity()>0&&panelBottom-top>=230?Math.min(33,18+ls().decorSize()/7):0;}
    private io.github.katsuraz.shatsu.core.SettingsStudio.Appearance studio(){return io.github.katsuraz.shatsu.core.SettingsStudio.appearance(left,right,top,bottom,SETTINGS_PAGES[settingsCategory()].length>1&&!searchingSettings());}
    private int presetCols(){return studio().themeCols();}
    private int[] hudRows(){return lyricDisplay.lyricsBox().appearance().colorMode()==2?new int[]{76,219,200,201,4,9,218,203,204,205,206,207,208,209,202,210,211,212,213,214,215,216,217,7,8,12,13,46,47,11,56,74,50}:new int[]{76,219,200,201,4,9,218,202,210,211,212,213,214,215,216,217,7,8,12,13,46,47,11,56,74,50};}
    private static final int[] ALBUM_BASIC={220,221,222,223,224,225,231,232,233,234,235,236,227},ALBUM_AUTO={220,221,222,223,224,225,231,232,233,234,235,236,226,227},ALBUM_CUSTOM={220,221,222,223,224,225,231,232,233,234,235,236,228,229,230,227};
    private int[] albumRows(){return switch(lyricDisplay.albumSync().source()){case 0->ALBUM_AUTO;case 2->ALBUM_CUSTOM;default->ALBUM_BASIC;};}
    private int styleTotal(){return searchingSettings()?matches.length:styleTab==10?albumRows().length:styleTab==3?hudRows().length:styleTab==4&&lyricAdvanced?LYRIC_ADVANCED.length:styleTab==1&&rgbAdvanced?RGB_ADVANCED.length:styleTab==0?(presetMatches.length+presetCols()-1)/presetCols():STYLE_GROUPS[styleTab].length;}
    private int styleStep(){return styleTab==0&&!searchingSettings()?studio().themeStep():studio().rowStep();}
    private int styleTop(){return studio().contentTop();}
    private boolean rgbAdvanced;private int styleSlots(){return io.github.katsuraz.shatsu.core.SettingsStudio.visibleRows(studio().contentBottom()-styleTop(),styleStep());}
    private void colorAt(double x){if(colorDrag==222||colorDrag==223||colorDrag>=228&&colorDrag<=230){int v=io.github.katsuraz.shatsu.core.SettingsStudio.channel(x,colorDragLeft,colorDragRight);var a=lyricDisplay.albumSync();if(colorDrag==222)a.intensity(Math.round(v*100/255f));else if(colorDrag==223)a.opacity(Math.round(v*100/255f));else a.channel(colorDrag-228,v);return;}if(colorDrag>=210&&colorDrag<=212){int n=io.github.katsuraz.shatsu.core.SettingsStudio.channel(x,colorDragLeft,colorDragRight);var hud=lyricDisplay.lyricsBox();if(colorDrag==210)hud.width(100+Math.round(n*320/255f));else if(colorDrag==211)hud.rows(1+Math.round(n*8/255f));else hud.scale(65+Math.round(n*95/255f));return;}if(colorDrag==201||colorDrag==9){int transparency=Math.round(io.github.katsuraz.shatsu.core.SettingsStudio.channel(x,colorDragLeft,colorDragRight)*100/255f);if(colorDrag==9)lyricDisplay.miniTransparency(transparency);else lyricDisplay.lyricsBox().backgroundTransparency(transparency);return;}if(colorDrag>=27){int value=io.github.katsuraz.shatsu.core.SettingsStudio.channel(x,colorDragLeft,colorDragRight);var p=lyricDisplay.atmosphere();switch(colorDrag){case 27->p.transparency(Math.round(value*100/255f));case 28->p.gloss(Math.round(value*100/255f));case 31->p.density(Math.round(value*100/255f));case 32->p.speed(Math.round(value*100/255f));case 37->p.angle(Math.round(value*360/255f));case 49->ls().spacing(13+Math.round(value*17/255f));case 50->ls().overlayOpacity(Math.round(value*100/255f));case 51->ls().fragmentOpacity(Math.round(value*100/255f));case 52->ls().fragmentSize(Math.round(value*100/255f));case 53->ls().fragmentCount(Math.round(value*6/255f));case 69->ls().decorOpacity(Math.round(value*100/255f));case 70->ls().decorSize(Math.round(value*100/255f));case 71->ls().decorSpeed(Math.round(value*100/255f));}return;}if(colorDrag<16||colorDrag>21)return;boolean bg=colorDrag>=19;lyricDisplay.setColorChannel(bg,colorDrag-(bg?19:16),io.github.katsuraz.shatsu.core.SettingsStudio.channel(x,colorDragLeft,colorDragRight));}
    private int shelfLeft(int n){return left+12+(n%shelfColumns())*(right-left-24)/shelfColumns();}
    private int shelfRight(int n){return left+12+(n%shelfColumns()+1)*(right-left-24)/shelfColumns()-2;}
    private void setShelf(int n){if(accountPage&&n==0){accountPage=false;n=0;}shelf=io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.values()[accountPage?n+5:n];searchScroll.reset();renderedHits=List.of();renderedSearchStart=-1;discovery.refreshShelf(shelf);feedScroll.reset();}
    private String accountLabel(){var p=io.github.katsuraz.shatsu.browser.AccountProfile.view();return switch(p.state()){case SIGNED_IN->p.name().isBlank()?"Signed in":p.name();case GUEST->"Sign in";case UNKNOWN->discovery.accountChecking()?"Checking…":"Account";};}
    private List<String> localPredictions=List.of(),renderedPredictions=List.of();
    private List<Hit> renderedHits=List.of();
    private final io.github.katsuraz.shatsu.lyrics.LyricsService lyrics;
    private final io.github.katsuraz.shatsu.lyrics.LyricDisplay lyricDisplay;
    private boolean lyricAppearance,versionPicker,diagnostics,libraryTools;
    private final io.github.katsuraz.shatsu.lyrics.LyricMotion lyricMotion=new io.github.katsuraz.shatsu.lyrics.LyricMotion();
    private io.github.katsuraz.shatsu.lyrics.LyricsService.View renderedLyricView;
    private int renderedLyricFirst,renderedLyricPixel,renderedLyricCount;
    private long renderedLyricGeneration;
    private final java.util.LinkedHashMap<String,String> trimCache=new java.util.LinkedHashMap<>(128,.75f,true);
    private String browseTitle="",browseId="";
    private record BrowsePage(String id,String title,List<Hit> hits){}
    private final java.util.ArrayDeque<BrowsePage> browseBack=new java.util.ArrayDeque<>();
    private void backBrowse(){searchRequest++;searching=false;if(browseBack.isEmpty()){browseId="";browseTitle="";query.setValue("");queryChanged("");return;}var p=browseBack.pop();browseId=p.id();browseTitle=p.title();results=p.hits();searchScroll.reset();renderedSearchStart=-1;renderedHits=List.of();}
    private boolean albumPage(){return browseId.startsWith("MPREb_");}
    private void addAlbum(){if(searching||!albumPage())return;var songs=results.stream().filter(h->!catalog(h)).map(h->new Track(h.provider(),h.id(),h.title(),h.artist(),h.durationMs(),h.artworkUrl())).toList();if(songs.isEmpty()){notice="No album tracks loaded";return;}String name=browseTitle;navigate(LIBRARY);libraryTools=false;playlistsTab=true;playlistId="";albumPending=List.copyOf(songs);albumPendingName=name;playlistNotice="Choose playlist for "+name;resetPlaylistRows();}
    private void playCatalog(){var tracks=io.github.katsuraz.shatsu.search.DiscoveryService.mixTracks(results,"",40);if(tracks.isEmpty()){notice="No playable tracks";return;}stats.cancelResume();sequence.start(browseTitle,tracks,0);setTab(true);}
    private void openAccountBrowser(){if(!usable())return;refreshAfterBrowser=true;queueMemory.capture(sequence,playback.view().snapshot());stats.cancelResume();sequence.cancel();playback.disconnect();minecraft.gui.setScreen(new BrowserWindow(this,id->playTrack(id,"YouTube Music"),protection,acoustics));}
    void openLyricColors(){if(settingsQuery!=null)settingsQuery.setValue("");filterSettings("");navigate(LYRICS);lyricAppearance=true;versionPicker=false;styleTab=4;lyricAdvanced=false;styleScroll.reset();lyricPicker=true;pickerTarget=3;openPicker();}
    private boolean updateNotice(){var u=io.github.katsuraz.shatsu.core.UpdateService.get();return u!=null&&u.view().notice();}
    private void openUpdates(){var u=io.github.katsuraz.shatsu.core.UpdateService.get();if(u!=null)minecraft.gui.setScreen(new UpdateScreen(this,u));}
    void openSharedLooks(){openDisplay();}
    void openHudLooks(){openDisplay();styleTab=3;styleScroll.reset();}
    private void openDisplay(){if(settingsQuery!=null)settingsQuery.setValue("");filterSettings("");settingsMotion.reset();navigate(LYRICS);lyricAppearance=true;versionPicker=false;styleTab=0;lyricAdvanced=rgbAdvanced=false;styleScroll.reset();}
    private final io.github.katsuraz.shatsu.core.ScrollList versionScroll=new io.github.katsuraz.shatsu.core.ScrollList();
    private List<io.github.katsuraz.shatsu.lyrics.LyricsService.Version> shownVersions=List.of();
    private String shownVersionKey="";private int shownVersionPixel;
    private long lastDiagnostics;
    private String diagnosticSummary="";
    private final QueueProjection queueProjection=new QueueProjection();private List<QueueEntry> homeRankedQueue=List.of();
    private long homeRankedAt;private List<Hit> homeRanked=List.of();private String homeRankedId="";
    private final io.github.katsuraz.shatsu.core.ScrollList styleScroll=new io.github.katsuraz.shatsu.core.ScrollList();
    private final io.github.katsuraz.shatsu.audio.AcousticProfile acoustics;
    private double scrollDt;
    private int searchPixel,libraryPixel,queuePixel;
    private int renderedSearchSlots;
    private final io.github.katsuraz.shatsu.core.ScrollList plainScroll=new io.github.katsuraz.shatsu.core.ScrollList();
    private final io.github.katsuraz.shatsu.core.ScrollList searchScroll=new io.github.katsuraz.shatsu.core.ScrollList(),queueScroll=new io.github.katsuraz.shatsu.core.ScrollList(),libraryScroll=new io.github.katsuraz.shatsu.core.ScrollList();
    private boolean draggingScroll;
    private int unmuteVolume=70;
    private final io.github.katsuraz.shatsu.core.VolumeSlider volumeSlider=new io.github.katsuraz.shatsu.core.VolumeSlider();
    private long volumeFrame=System.nanoTime();
    private int renderedSearchStart;
    private boolean favoritesTab;
    
    private List<Track> renderedLibrary=List.of();
    
    private long renderedQueueGeneration=-1,renderedQueueRevision=-1;
    private List<QueueEntry> renderedQueue=List.of();
    private EditBox query,playlistName,hexColor,settingsQuery;
    private String settingsTerm="";private int[] matches=new int[0];private record UndoState(io.github.katsuraz.shatsu.lyrics.LyricDisplay.Preferences display,io.github.katsuraz.shatsu.lyrics.AlbumSync.Preferences sync){}
    private final java.util.ArrayDeque<UndoState> undoSettings=new java.util.ArrayDeque<>();
    private void rememberSettings(){var now=new UndoState(lyricDisplay.preferences(),lyricDisplay.albumSync().preferences());if(!undoSettings.isEmpty()&&undoSettings.peekLast().equals(now))return;undoSettings.addLast(now);while(undoSettings.size()>24)undoSettings.removeFirst();}
    private void undoSetting(){if(undoSettings.isEmpty())return;int oldSize=lyricDisplay.atmosphere().menuSize();var state=undoSettings.removeLast();lyricDisplay.restore(state.display());lyricDisplay.albumSync().restore(state.sync());if(oldSize!=lyricDisplay.atmosphere().menuSize())resizeMenu();trimCache.clear();lyricMotion.reset();if(pickerOpen)pickerRead();}
    private boolean searchingSettings(){return styleTab!=0&&!settingsTerm.isBlank();}
    private int[] presetMatches=io.github.katsuraz.shatsu.lyrics.LyricDisplay.matchingPresets("");
    private int presetId(int position){return position>=0&&position<presetMatches.length?presetMatches[position]:-1;}
    private static boolean matchesTerms(String text,String query){String hay=text.toLowerCase(java.util.Locale.ROOT);for(String token:query.split("\\s+"))if(!hay.contains(token))return false;return true;}
    private void filterSettings(String value){settingsTerm=value.strip().toLowerCase(java.util.Locale.ROOT);presetMatches=io.github.katsuraz.shatsu.lyrics.LyricDisplay.matchingPresets(settingsTerm);var list=new java.util.ArrayList<Integer>();var seen=new java.util.HashSet<Integer>();for(int[] group:STYLE_GROUPS)for(int id:group)if(seen.add(id)&&id!=79&&id!=80&&matchesTerms(itemLabel(id)+" "+itemHelp(id),settingsTerm))list.add(id);for(int id:hudRows())if(seen.add(id)&&matchesTerms(itemLabel(id)+" "+itemHelp(id),settingsTerm))list.add(id);for(int id:LYRIC_ADVANCED)if(seen.add(id)&&id!=79&&matchesTerms(itemLabel(id)+" "+itemHelp(id),settingsTerm))list.add(id);for(int id:RGB_ADVANCED)if(seen.add(id)&&id!=80&&matchesTerms(itemLabel(id)+" "+itemHelp(id),settingsTerm))list.add(id);for(int id:io.github.katsuraz.shatsu.core.SettingsStudio.albumSyncSearchRows())if(seen.add(id)&&matchesTerms(itemLabel(id)+" "+itemHelp(id),settingsTerm))list.add(id);matches=list.stream().mapToInt(Integer::intValue).toArray();styleScroll.reset();}
    private boolean pickerOpen;private int pickerTarget,pickerDrag;private float pickerHue,pickerSaturation,pickerValue;
    private int pickerX(){return center()-Math.min(110,(right-left-20)/2);}private int pickerR(){return center()+Math.min(110,(right-left-20)/2);}private int pickerY(){return (top+panelBottom-164)/2;}
    private int pickerTop(){return pickerY()+51;}private int pickerBottom(){return pickerY()+119;}
    private String[] pickerNames(){return hudPicker?new String[]{"Active","Other","Highlight","Karaoke","Gradient","Background"}:lyricPicker?new String[]{"Active","Next","Past","Highlight","Fragments","Shadow","Glow","Gradient"}:new String[]{"Accent","Background","Text","Gradient"};}
    private int targetColor(int i){int old=pickerTarget;pickerTarget=i;int color=pickerColor();pickerTarget=old;return color;}
    private int pickerColor(){if(hudPicker)return lyricDisplay.lyricsBox().appearance().swatch(lyricDisplay,pickerTarget);if(lyricPicker)return ls().color(pickerTarget,0xff000000|lyricDisplay.color());var p=lyricDisplay.atmosphere();return switch(pickerTarget){case 1->lyricDisplay.themeBackground();case 2->p.textColor()==0?0xfff5f0fa:p.textColor();case 3->p.gradientEnd();default->lyricDisplay.themeAccent(accent);};}
    private void pickerRead(){float[] hsv=io.github.katsuraz.shatsu.lyrics.Atmosphere.hsv(pickerColor());pickerHue=hsv[0];pickerSaturation=hsv[1];pickerValue=hsv[2];hexColor.setValue(String.format(java.util.Locale.ROOT,"#%06X",pickerColor()&0xffffff));}
    private void pickerWrite(int c){if(hudPicker){lyricDisplay.lyricsBox().appearance().color(pickerTarget,c);return;}if(lyricPicker){ls().color(pickerTarget,c,0xff000000|lyricDisplay.color());return;}var p=lyricDisplay.atmosphere();if(pickerTarget<=1)lyricDisplay.setPaletteColor(pickerTarget==1,c);else if(pickerTarget==2)p.textColor(c);else p.gradientEnd(c);}
    private void openPicker(){settingsMotion.openModal(System.nanoTime());pickerOpen=true;pickerDrag=0;hexColor.setValue("");pickerRead();}
    private void closePicker(){hudPicker=false;pickerOpen=false;pickerDrag=0;hexColor.visible=false;hexColor.setFocused(false);setFocused(null);}
    private void applyHex(){String s=hexColor.getValue().strip();if(s.matches("#?[0-9a-fA-F]{6}")){pickerWrite(0xff000000|Integer.parseInt(s.replace("#",""),16));pickerRead();}}
    private void pickAt(double x,double y){int l=pickerX()+9,r=pickerR()-31,t=pickerTop(),b=pickerBottom();if(pickerDrag==1){pickerSaturation=(float)Math.max(0,Math.min(1,(x-l)/Math.max(1,r-l)));pickerValue=(float)(1-Math.max(0,Math.min(1,(y-t)/Math.max(1,b-t))));}else if(pickerDrag==2)pickerHue=(float)Math.max(0,Math.min(.99999,(y-t)/Math.max(1,b-t)));else return;pickerWrite(io.github.katsuraz.shatsu.lyrics.Atmosphere.hsv(pickerHue,pickerSaturation,pickerValue));hexColor.setValue(String.format(java.util.Locale.ROOT,"#%06X",pickerColor()&0xffffff));}
    private void drawColorPicker(GuiGraphicsExtractor g,int mx,int my,float partial){
        int x=pickerX(),r=pickerR(),y=pickerY(),b=y+164,l=x+9,sr=r-31,t=pickerTop(),bt=pickerBottom();rounded(g,x-2,y-2,r+2,b+2,7,0xd0000000);rounded(g,x,y,r,b,6,0xff202029);text(g,font,hudPicker?"HUD colors":lyricPicker?"Lyric colors":"Menu colors",x+8,y+6,0xfff6effa,true);button(g,r-30,y+3,r-5,y+17,"Done",mx,my,true);
        String[] names=pickerNames();int cols=4;
        for(int i=0;i<names.length;i++){int xx=x+7+i%cols*(r-x-14)/cols,rr=x+7+(i%cols+1)*(r-x-14)/cols-2,yy=y+18+i/cols*15;rounded(g,xx,yy,rr,yy+13,3,i==pickerTarget?0xff665278:0xff36313f);rounded(g,xx+3,yy+3,xx+10,yy+10,2,targetColor(i));String name=trim(names[i],rr-xx-15);text(g,font,name,xx+12,yy+3,0xfff4edf9,false);}
        if(!lyricPicker&&!hudPicker)text(g,font,"Choose a swatch, then a color",x+9,y+34,0xffc5b9d5,false);
        for(int i=0;i<32;i++){int xx=l+i*(sr-l)/32,rr=l+(i+1)*(sr-l)/32;gradient(g,xx,t,rr,bt,io.github.katsuraz.shatsu.lyrics.Atmosphere.hsv(pickerHue,i/31f,1),0xff000000);}
        for(int i=0;i<36;i++){int yy=t+i*(bt-t)/36,bb=t+(i+1)*(bt-t)/36;fill(g,r-23,yy,r-9,bb,io.github.katsuraz.shatsu.lyrics.Atmosphere.hsv(i/36f,1,1));}
        int cx=l+Math.round((sr-l)*pickerSaturation),cy=t+Math.round((bt-t)*(1-pickerValue)),hy=t+Math.round((bt-t)*pickerHue);rounded(g,cx-4,cy-4,cx+5,cy+5,4,0xffeeeeee);rounded(g,cx-2,cy-2,cx+3,cy+3,2,pickerColor());fill(g,r-25,hy-1,r-7,hy+2,0xffffffff);
        for(int i=0;i<6;i++){int xx=x+9+i*(r-x-18)/6,rr=x+9+(i+1)*(r-x-18)/6-3;int c=io.github.katsuraz.shatsu.lyrics.LyricStudio.paletteAccent(i);rounded(g,xx,y+122,rr,y+134,3,c);tip(lyricPicker?io.github.katsuraz.shatsu.lyrics.LyricStudio.PALETTE_NAMES[i]+" palette":"Quick color",xx,y+122,rr,y+134,mx,my);}
        rounded(g,x+9,y+138,x+87,y+158,4,0xff38343f);hexColor.visible=true;hexColor.extractRenderState(g,mx,my,partial);rounded(g,x+92,y+139,x+110,y+157,4,pickerColor());button(g,r-69,y+138,r-9,y+158,"Apply HEX",mx,my,true);hexColor.visible=hexColor.isFocused();
    }
    private boolean clickPicker(MouseButtonEvent e,boolean doubled){double x=e.x(),y=e.y();int l=pickerX(),r=pickerR(),t=pickerY();if(inside(x,y,r-30,t+3,r-5,t+17)||!inside(x,y,l,t,r,t+164)){closePicker();return true;}
        for(int i=0;i<pickerNames().length;i++){int xx=l+7+i%4*(r-l-14)/4,rr=l+7+(i%4+1)*(r-l-14)/4-2,yy=t+18+i/4*15;if(inside(x,y,xx,yy,rr,yy+13)){pickerTarget=i;pickerRead();return true;}}
        if(inside(x,y,l+9,pickerTop(),r-31,pickerBottom()+1)){rememberSettings();pickerDrag=1;pickAt(x,y);return true;}if(inside(x,y,r-23,pickerTop(),r-9,pickerBottom()+1)){rememberSettings();pickerDrag=2;pickAt(x,y);return true;}
        if(inside(x,y,l+9,t+122,r-9,t+134)){int i=Math.min(5,(int)((x-l-9)*6/(r-l-18)));rememberSettings();if(lyricPicker&&!hudPicker)ls().palette(i);else pickerWrite(io.github.katsuraz.shatsu.lyrics.LyricStudio.paletteAccent(i));pickerRead();return true;}
        if(inside(x,y,r-69,t+138,r-9,t+158)){rememberSettings();applyHex();return true;}if(inside(x,y,l+9,t+138,l+87,t+158)){hexColor.visible=true;boolean handled=super.mouseClicked(e,doubled);hexColor.visible=true;return handled;}return true;}
    private boolean playlistsTab;
    private String playlistId="",playlistNotice="",deleteArmed="";
    private int playlistDrag=-1,playlistDrop=-1;private double playlistPointer;private String dragPlaylist="";private List<Track> playlistDragOrder=List.of();private final java.util.Map<String,Float> playlistOffsets=new java.util.HashMap<>();private boolean playlistTransfer;
    private Track playlistPending;
    private List<Track> albumPending=List.of();private String albumPendingName="";private MusicSearch.Kind browseKind;
    private List<MusicLibrary.Playlist> renderedPlaylists=List.of();
    private int playlistPixel;
    private final io.github.katsuraz.shatsu.core.ScrollList playlistScroll=new io.github.katsuraz.shatsu.core.ScrollList();
    private ArtworkTextures artwork;
    private int accent=0xffb89be6;private final io.github.katsuraz.shatsu.core.VisualMotion reactive=new io.github.katsuraz.shatsu.core.VisualMotion();
    private io.github.katsuraz.shatsu.artwork.AlbumPalette albumPalette;
    private int albumBackground=0xff201c2b,albumEnd=0xff201c2b;
    private int menuBackground(){return lyricDisplay.menuLook().background();}
    private double atmosphereTime;private int atmosphereMouseX,atmosphereMouseY;private String displayedArt="",previousArt="";private double artBlend=1;private double playMorph;private boolean playMorphInit;
    private long lastFrame=System.nanoTime();
    private final io.github.katsuraz.shatsu.core.MenuMotion motion=new io.github.katsuraz.shatsu.core.MenuMotion();
    private List<Hit> results=List.of();private int resultFilter;private static final String[] RESULT_FILTERS={"All","Songs","Artists","Albums","Playlists"};
    private String notice="Search for a song, artist name, or music video.";
    private String selected="";
    private long selectionSerial;
    private long selectedAt;
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("Shatsu");
    private boolean searching,removed;
    private long searchRequest;
    private Object homeIdentity,libraryIdentity;
    private final boolean mcefPresent=McefTransport.available();
    private int left, right, top, bottom, panelBottom, rowsY, pageSize;
    private io.github.katsuraz.shatsu.core.MenuViewport viewport=io.github.katsuraz.shatsu.core.MenuViewport.fit(640,360);
    private final java.util.ArrayList<io.github.katsuraz.shatsu.core.PlayerLayout.Rect> clickSounds=new java.util.ArrayList<>(128);
    private void soundArea(int x,int y,int r,int b){if(r>x&&b>y)clickSounds.add(new io.github.katsuraz.shatsu.core.PlayerLayout.Rect(x,y,r,b));}
    private void menuClick(){MenuChrome.click(minecraft);}
    private double inputX(double x){return quickFrame.x(viewport.logical(x));}private double inputY(double y){return quickFrame.y(viewport.logical(y));}
    private MouseButtonEvent logicalEvent(MouseButtonEvent e){return new MouseButtonEvent(inputX(e.x()),inputY(e.y()),e.buttonInfo());}
    private boolean secondaryPage(){return queueTab()||libraryTab()||lyricsTab()||audioTab();}
    private boolean dockVisible(){return !nowPlaying()&&(!secondaryPage()||io.github.katsuraz.shatsu.core.PlayerLayout.secondaryDock(panelBottom-top,true)&&(!audioTab()||panelBottom-top>=270));}
    private void updateBody(){bottom=io.github.katsuraz.shatsu.core.PlayerLayout.bodyBottom(panelBottom,top,secondaryPage()&&(!audioTab()||panelBottom-top>=270));}
    private io.github.katsuraz.shatsu.core.PlayerLayout.Controls controls(){return io.github.katsuraz.shatsu.core.PlayerLayout.transport(center(),playerControlsY()-5);}
    private void playPause(){TrackNavigation.perform(playback,sequence,TrackNavigation.Action.PLAY_PAUSE);}
    private void control(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.PlayerLayout.Rect r,String text,int mx,int my,boolean enabled){if(r.width()>=19)button(g,r.x(),r.y(),r.right(),r.bottom(),text,mx,my,enabled);}
    private final io.github.katsuraz.shatsu.lyrics.LyricBookmarks bookmarks;private final io.github.katsuraz.shatsu.core.ContextPlaylists contextRules;private final MusicContext musicContext;
    public SearchScreen(Screen parent,MusicSearch search,ProviderSession playback,AdProtection protection,MusicLibrary library,io.github.katsuraz.shatsu.lyrics.LyricsService lyrics,io.github.katsuraz.shatsu.search.DiscoveryService discovery,io.github.katsuraz.shatsu.lyrics.LyricDisplay lyricDisplay,io.github.katsuraz.shatsu.audio.AcousticProfile acoustics,io.github.katsuraz.shatsu.core.PlaylistSequence sequence,io.github.katsuraz.shatsu.core.SleepTimer sleep,io.github.katsuraz.shatsu.core.ListeningStats stats,io.github.katsuraz.shatsu.core.QueueMemory queueMemory,io.github.katsuraz.shatsu.lyrics.LyricBookmarks bookmarks,io.github.katsuraz.shatsu.core.ContextPlaylists contextRules,MusicContext musicContext){
        super(Component.literal("Shatsu • Music search"));this.parent=parent;this.search=search;this.playback=playback;this.protection=protection;this.library=library;this.lyrics=lyrics;this.discovery=discovery;this.lyricDisplay=lyricDisplay;this.acoustics=acoustics;this.sequence=sequence;this.sleep=sleep;this.stats=stats;this.queueMemory=queueMemory;this.volumeSlider.onVolumeRequested(queueMemory::rememberVolume);this.bookmarks=bookmarks;this.contextRules=contextRules;this.musicContext=musicContext;
    }
    private void resizeMenu(){clearWidgets();layoutChanged();init();}
    @Override protected void init(){
        lastFrame=System.nanoTime();resetTransition();widthCache.clear();trimCache.clear();if(artwork==null)artwork=new ArtworkTextures(minecraft);
        removed=false;if(usable()){if(!quickMode)discovery.checkAccount();if(refreshAfterBrowser){refreshAfterBrowser=false;refreshAccount();}else discovery.refreshHome();}
        String old=query==null?"":query.getValue(),oldPlaylist=playlistName==null?"":playlistName.getValue();boolean playlistFocused=playlistName!=null&&playlistName.isFocused(),settingsFocused=settingsQuery!=null&&settingsQuery.isFocused();
        viewport=io.github.katsuraz.shatsu.core.MenuViewport.fit(width,height);clickSounds.clear();
        int panelWidth=io.github.katsuraz.shatsu.core.PlayerLayout.menuWidth(viewport.width(),lyricDisplay.atmosphere().menuSize());
        int panelHeight=io.github.katsuraz.shatsu.core.PlayerLayout.menuHeight(viewport.height(),lyricDisplay.atmosphere().menuSize());
        quickLayout=quickMode?QuickPanelLayout.fit(viewport.width(),viewport.height()):null;
        if(quickMode){var panel=quickLayout.panel();panelWidth=panel.width();panelHeight=panel.bottom()-panel.y();left=panel.x();top=panel.y();right=panel.right();panelBottom=panel.bottom();}
        else{left=(viewport.width()-panelWidth)/2;right=left+panelWidth;top=(viewport.height()-panelHeight)/2;panelBottom=top+panelHeight;}
        updateBody();if(quickOpenedAt==0)quickOpenedAt=System.nanoTime();quickFrame=QuickOpenMotion.frame(System.nanoTime()-quickOpenedAt,menuAnimations(),(left+right)/2f,(top+panelBottom)/2f);
        rowsY=top+79;pageSize=Math.max(0,(bottom-67-rowsY)/32);
        if(bottom-67-rowsY>=29)pageSize=Math.max(1,pageSize);
        searchScroll.clamp(results.size(),pageSize);
        query=new EditBox(font,quickMode?quickLayout.searchInput().x():cleanChrome()?headerSearchX()+7:left+16,quickMode?quickLayout.searchInput().y():cleanChrome()?top+11:top+37,Math.max(1,quickMode?quickLayout.searchInput().width():Math.max(35,cleanChrome()?headerSearchR()-headerSearchX()-14:panelWidth-103)),18,Component.literal("Music search"));
        query.setMaxLength(120);query.setValue(old);query.setBordered(false);query.setHint(Component.literal("Search songs or artists…"));addRenderableWidget(query);
        query.setResponder(this::queryChanged);
        playlistName=new EditBox(font,left+16,top+57,Math.max(20,panelWidth-104),18,Component.literal("Playlist name"));
        playlistName.setBordered(false);playlistName.setMaxLength(48);playlistName.setValue(oldPlaylist);playlistName.setHint(Component.literal("New playlist name…"));addRenderableWidget(playlistName);playlistName.visible=playlistOverview();
        hexColor=new EditBox(font,pickerX()+13,pickerY()+140,70,16,Component.literal("HEX color"));hexColor.setMaxLength(7);hexColor.setBordered(false);addRenderableWidget(hexColor);hexColor.visible=false;if(pickerOpen)pickerRead();
        settingsQuery=new EditBox(font,left+14,top+33,Math.max(35,right-left-130),14,Component.literal("Search settings"));settingsQuery.setHint(Component.literal(styleTab==0?"Search themes…":"Search settings…"));settingsQuery.setMaxLength(60);settingsQuery.setBordered(false);settingsQuery.setValue(settingsTerm);settingsQuery.setResponder(this::filterSettings);addRenderableWidget(settingsQuery);settingsQuery.visible=false;
        query.visible=!quickNowPlaying&&!nowPlaying()&&!queueTab()&&!libraryTab()&&!lyricsTab()&&!audioTab();
        if(playlistFocused&&playlistName.visible)setInitialFocus(playlistName);else if(settingsFocused&&lyricsTab()&&lyricAppearance&&!pickerOpen){settingsQuery.visible=true;setInitialFocus(settingsQuery);}else if(!quickNowPlaying&&!nowPlaying()&&!queueTab()&&!libraryTab()&&!lyricsTab()&&!audioTab())setInitialFocus(query);
    }
    private boolean usable(){return mcefPresent;}
    private boolean homeMode(){return browseId.isEmpty()&&(query==null||query.getValue().isBlank());}
    private boolean predictionMode(){return browseId.isEmpty()&&!homeMode()&&!query.getValue().strip().equals(submittedQuery);}
    private void queryChanged(String value){if(quickMode)homeActions.clear();resultFilter=0;searchRequest++;searching=false;
        browseBack.clear();browseId="";browseTitle="";
        searchScroll.reset();renderedSearchStart=-1;renderedHits=List.of();renderedPredictions=List.of();
        localPredictions=discovery.local(value,library.view(),results);
        if(value.isBlank()){submittedQuery="";discovery.cancelPredictions();if(usable())discovery.refreshHome();}
        else if(usable()&&predictionMode())discovery.predict(value);
    }
    private List<String> suggestions(){
        if(!predictionMode())return List.of();
        var p=discovery.predictions();var out=new java.util.LinkedHashMap<String,String>();
        for(String s:localPredictions)out.putIfAbsent(s.toLowerCase(java.util.Locale.ROOT),s);
        if(p.query().equals(query.getValue().strip()))for(String s:p.values())out.putIfAbsent(s.toLowerCase(java.util.Locale.ROOT),s);
        return out.values().stream().limit(12).toList();
    }
    private List<Hit> displayedHits(){
        if(!homeMode())return predictionMode()?List.of():browseId.isEmpty()?io.github.katsuraz.shatsu.search.DiscoveryService.filterResults(results,resultFilter):results;
        var s=playback.view().snapshot();String current=s==null||s.track()==null?"":s.track().id();
        long now=System.nanoTime();var home=discovery.home();var lib=library.view();var next=upcoming(s);if(homeIdentity!=home||libraryIdentity!=lib||homeRankedQueue!=next||!current.equals(homeRankedId)||homeRankedAt==0||now-homeRankedAt>lyricDisplay.rankingIntervalMs()*1_000_000L){homeIdentity=home;libraryIdentity=lib;homeRanked=io.github.katsuraz.shatsu.search.DiscoveryService.recommendations(next,home.tracks(),lib,current);homeRankedQueue=next;homeRankedAt=now;homeRankedId=current;}return discovery.items(shelf,homeRanked);
    }
    private int searchTotal(){return predictionMode()?suggestions().size():displayedHits().size();}
    private void submit(){
        browseId="";browseTitle="";
        if(searching&&query.getValue().strip().equals(submittedQuery))return;
        if(!usable()){notice="Install MCEF Modern for Fabric 26.3 to search.";return;}
        String q=query.getValue().strip();
        String direct=io.github.katsuraz.shatsu.browser.YoutubeLinks.videoId(q);if(!direct.isEmpty()){playTrack(direct,"YouTube link");return;}
        if(q.isEmpty()){notice="Type a song or artist first.";return;}
        submittedQuery=q;discovery.recordQuery(q);discovery.cancelPredictions();
        long request=++searchRequest;searching=true;notice="Searching YouTube Music…";searchScroll.reset();renderedSearchStart=-1;renderedHits=List.of();renderedPredictions=List.of();results=List.of();
        search.search(q).whenComplete((hits,error)->minecraft.execute(()->{
            if(removed||request!=searchRequest)return;
            searching=false;
            if(!q.equals(query.getValue().strip())||!q.equals(submittedQuery))return;
            if(error!=null){notice="Search unavailable. Retry when the provider is ready.";return;}
            results=hits;notice=hits.isEmpty()?"No tracks found. Try a different query.":hits.size()+" playable results";
        }));
    }
    private static boolean catalog(Hit h){return h.kind()==MusicSearch.Kind.ARTIST||h.kind()==MusicSearch.Kind.ALBUM||h.kind()==MusicSearch.Kind.PLAYLIST;}
    private void play(Hit hit){if(catalog(hit)){openBrowse(hit);return;}playTrack(hit.id(),hit.title(),false);}
    private void startRadio(Track seed){if(!usable()||seed==null||!seed.providerId().equals("youtube_music"))return;var s=playback.view().snapshot();var related=s!=null&&s.track()!=null&&s.track().id().equals(seed.id())?upcoming(s):List.<QueueEntry>of();var candidates=io.github.katsuraz.shatsu.search.DiscoveryService.radio(seed,related,discovery.home().tracks(),library.view());if(candidates.isEmpty()){notice="No radio candidates loaded yet";return;}queueMemory.capture(sequence,playback.view().snapshot());stats.cancelResume();if(sequence.startRadio(seed,candidates)){selectionSerial++;selected=seed.id();notice="Radio started";goQueue();}else notice="Radio unavailable";}
    private void queueMix(){var s=playback.view().snapshot();if(s==null||s.track()==null||!s.track().providerId().equals("youtube_music")){notice="Play a song first";return;}var ranked=io.github.katsuraz.shatsu.search.DiscoveryService.recommendations(upcoming(s),discovery.home().tracks(),library.view(),s.track().id());var tracks=io.github.katsuraz.shatsu.search.DiscoveryService.mixTracks(ranked,s.track().id(),20);if(!sequence.adopt(s)){notice="Queue unavailable";return;}int added=0;for(var t:tracks)if(sequence.enqueue(t,false))added++;notice=added==0?"No new recommended tracks":added+" recommended tracks queued";}
    private void openBrowse(Hit hit){
        if(!usable())return;
        if(!searching){browseBack.push(new BrowsePage(browseId,browseTitle,List.copyOf(results)));while(browseBack.size()>12)browseBack.removeLast();}
        long request=++searchRequest;browseId=hit.id();browseTitle=hit.title();browseKind=hit.kind();String id=browseId;
        searching=true;results=List.of();searchScroll.reset();renderedSearchStart=-1;renderedHits=List.of();
        search.browse(id).whenComplete((hits,error)->minecraft.execute(()->{
            if(removed||request!=searchRequest)return;searching=false;if(!id.equals(browseId))return;
            results=error==null?hits:List.of();notice=error==null?"Browse results":"Page unavailable";
        }));
    }
    private void enqueue(Hit h,boolean next){
        if(!usable()||catalog(h))return;
        var t=new Track(h.provider(),h.id(),h.title(),h.artist(),h.durationMs(),h.artworkUrl());
        notice=sequence.enqueue(t,next)?(next?"Added to play next":"Added to local queue"):"Already queued or queue full";
    }
    private void playTrack(String id,String title){playTrack(id,title,true);}
    private void playTrack(String id,String title,boolean openPlayer){
        if(!usable()||!id.matches("[A-Za-z0-9_-]{11}"))return;
        queueMemory.capture(sequence,playback.view().snapshot());stats.cancelResume();sequence.cancel();selected=id;selectedAt=System.nanoTime();long request=++selectionSerial;notice="Opening "+title+"…";
        LOG.info("Selected YouTube Music track {}",id);
        if(openPlayer&&!quickMode)setTab(true);
        sequence.armAdoption(id);playback.selectTrack("youtube_music",id,()->new YoutubeMusicProvider(new McefTransport(minecraft::execute,protection),id,acoustics))
            .whenComplete((v,e)->minecraft.execute(()->{
                if(removed||request!=selectionSerial)return;
                if(e!=null)notice="Browser could not open the selected track.";
                else notice="Browser opened; awaiting confirmed playback.";
            }));
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float partial){}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){
        clickSounds.clear();var pose=g.pose();pose.pushMatrix();pose.scale(viewport.scale(),viewport.scale());
        quickFrame=QuickOpenMotion.frame(System.nanoTime()-quickOpenedAt,menuAnimations(),(left+right)/2f,(top+panelBottom)/2f);
        pose.translate(quickFrame.tx(),quickFrame.ty());pose.scale(quickFrame.scale(),quickFrame.scale());
        try{extractScaled(g,(int)Math.floor(inputX(mx)),(int)Math.floor(inputY(my)),partial);}finally{pose.popMatrix();}
    }
    private void extractScaled(GuiGraphicsExtractor g,int mx,int my,float partial){
        overflow.clear();
        guardAccountSession();updateBody();trackAreas.clear();tipCandidate="";if(hexColor!=null)hexColor.visible=false;if(settingsQuery!=null){settingsQuery.visible=lyricsTab()&&lyricAppearance&&!pickerOpen&&choiceItem<0;if(hintedStyleTab!=styleTab){hintedStyleTab=styleTab;settingsQuery.setHint(Component.literal(styleTab==0?"Search themes…":"Search settings…"));}}
        var view=playback.view();var snap=view.snapshot();
        String art=snap!=null&&snap.track()!=null?snap.track().artworkUrl():"";
        if(art.isEmpty()&&snap!=null&&snap.track()!=null){
            String id=snap.track().id();
            if("youtube_music".equals(snap.track().providerId())&&id.matches("[A-Za-z0-9_-]{11}"))art="https://i.ytimg.com/vi/"+id+"/hqdefault.jpg";
        }
        long now=System.nanoTime();
        lyricDisplay.extras().budget().sample((now-lastFrame)/1e9,lyricDisplay.extras().autoQuality());scrollDt=lyricDisplay.animationDelta(Math.min(.12,Math.max(0,(now-lastFrame)/1e9)));
        float blend=lyricDisplay.animate()?(float)(1-Math.exp(-scrollDt*7)):1f;
        lastFrame=now;atmosphereTime+=lyricDisplay.animate()?Math.min(.08,scrollDt):0;atmosphereMouseX=mx;atmosphereMouseY=my;
        artwork.requestCover(art);
        if(!art.isBlank()&&artwork.ready(art)&&!displayedArt.equals(art)){previousArt=displayedArt;displayedArt=art;artBlend=previousArt.isBlank()?1:0;}if(art.isBlank()){displayedArt=previousArt="";artBlend=1;}artBlend=menuAnimations()?Math.min(1,artBlend+scrollDt*2.8):1;boolean playing=snap!=null&&snap.status()==Status.PLAYING;if(!playMorphInit){playMorph=playing?1:0;playMorphInit=true;}else playMorph=io.github.katsuraz.shatsu.core.MenuMotion.approach((float)playMorph,playing?1:0,scrollDt,15,menuAnimations());
        var look=lyricDisplay.menuLook();albumPalette=look.palette();albumBackground=look.background();albumEnd=look.end();accent=look.accent();
        if(quickMode){drawQuick(g,mx,my,partial,view,art);return;}
        // No full-screen tint or blur. Only the floating glass panel is drawn.
        if(!lyricDisplay.modern())panel(g,left-2,top-1,right+2,panelBottom+3,0x33302a44,0x44080710);
        panel(g,left,top,right,panelBottom,tint(menuBackground(),.13f),mixColor(menuBackground(),0xff101016,.55f));
        drawAtmosphere(g);if(!lyricStage())FestiveArt.border(g,left+12,right-12,top+28,festival(),ls(),atmosphereTime,lyricDisplay.animate());
        boolean reactiveEnabled=lyricDisplay.extras().reactiveAccents()&&lyricDisplay.animate()&&!lyricDisplay.extras().budget().reduced()&&playing&&snap.track()!=null;var measured=reactiveEnabled?acoustics.spectrum(snap.track().id(),now):null;float energy=reactive.update(measured==null?null:measured.bands(),scrollDt,reactiveEnabled);fill(g,left+12,top+27,right-12,top+28,((64+Math.round(90*energy))<<24)|(accent&0xffffff));if(energy>.02f)g.fillGradient(left+12,top+28,right-12,top+32,(Math.round(32*energy)<<24)|(accent&0xffffff),0);
        if(!selected.isEmpty()&&snap!=null&&snap.track()!=null&&selected.equals(snap.track().id())){
            if(snap.status()==Status.PLAYING)notice="Playing";
            else if(snap.status()==Status.PAUSED)notice="Paused • press Play to resume";
            else if(snap.status()==Status.BUFFERING)notice="Buffering…";
            else if(snap.status()==Status.ERROR)notice="Playback unavailable • retry the song";
        }else if(selectedAt!=0&&System.nanoTime()-selectedAt>45_000_000_000L&&notice.contains("awaiting"))notice="Playback not detected • select a track to retry";
        if(!cleanChrome()&&right-left>=425){text(g,font,"SHATSU",left+13,top+11,0xfff6eaff,true);fill(g,left+13,top+22,left+48,top+23,accent);}
        int page=navigation.route().ordinal();
        motion.frame(page,scrollDt,menuAnimations());
        float opening=motion.opening();if(opening>0)fill(g,left+5,top+3,right-5,top+27,((int)(45*opening)<<24)|(accent&0xffffff));
        motion.section(switch(page){case 0->browseId.isEmpty()?"home:"+shelf.name():"browse:"+browseId;case 3->libraryTools?(statsPage?"stats":"tools"):playlistsTab?"playlist:"+playlistId:favoritesTab?"favorites":"history";case 4->lyricAppearance?"style:"+styleTab:versionPicker?"versions":"lyrics";case 5->diagnostics?"diagnostics":"audio";default->"page:"+page;});
        if(cleanChrome()){drawCleanHeader(g,mx,my);if(searchPage()&&query!=null&&query.visible)query.extractRenderState(g,mx,my,partial);}
        else{
            for(int i=0;i<COMPACT_NAV.length;i++)navButton(g,compactNavRect(i),COMPACT_NAV[i],mx,my,compactNavActive(i));
            iconButton(g,right-27,top+5,right-8,top+24,"close",mx,my,true,false,false);
        }
        String key=switch(page){case 0->browseId.isEmpty()?(query.getValue().isBlank()?"home:"+shelf.name():"search"):"browse:"+browseId;case 3->libraryTools?(statsPage?"stats":"tools"):playlistsTab?"playlist:"+playlistId:favoritesTab?"favorites":"history";case 4->lyricAppearance?"style:"+styleTab:versionPicker?"versions":"lyrics";case 5->diagnostics?"diagnostics":"audio";default->"playing";};
        // Only top-level navigation slides the entire page. Nested content stays in place.
        boolean capturePages=lyricDisplay.animate()&&!lyricDisplay.extras().budget().reduced();
        if(transition.navigate(page,key,now,lyricDisplay.pageTransitionNanos(),capturePages,!lastPage.isEmpty()&&lastPage.size()<1800))outgoing=lastPage;
        int span=Math.max(1,right-left-6);var shift=transition.frame(now,span,capturePages);pageSlide=shift.incoming();
        g.enableScissor(left+3,top+29,right-3,bottom-3);var pagePose=g.pose();
        if(shift.active()){pagePose.pushMatrix();pagePose.translate(shift.outgoing(),0);try{for(var command:outgoing)command.accept(g);}finally{pagePose.popMatrix();}}
        else outgoing=List.of();
        pagePose.pushMatrix();pagePose.translate(pageSlide,0);capture=capturePages?new java.util.ArrayList<>(256):null;mx-=pageSlide;
        try{
        if(audioTab()){drawAudio(g,mx,my);super.extractRenderState(g,mx,my,partial);return;}
        if(lyricsTab()){drawLyrics(g,mx,my,view);super.extractRenderState(g,mx,my,partial);return;}
        if(libraryTab()){drawLibrary(g,mx,my);super.extractRenderState(g,mx,my,partial);return;}
        if(queueTab()){drawQueue(g,mx,my,view);super.extractRenderState(g,mx,my,partial);return;}
        if(nowPlaying()){drawPlaying(g,mx,my,view,art);super.extractRenderState(g,mx,my,partial);return;}
        if(!cleanChrome()){panel(g,left+12,top+30,right-77,top+53,0xff3b334e,0xff211e31);
        button(g,right-70,top+30,right-12,top+53,searching?"Wait…":"Search",mx,my,!searching);}
        if(desktopHome()){drawDesktopHome(g,mx,my,view,art);if(!cleanChrome())super.extractRenderState(g,mx,my,partial);return;}
        boolean predicting=predictionMode();
        var suggestions=predicting?suggestions():List.<String>of();var hits=predicting?List.<Hit>of():displayedHits();
        String heading=homeMode()?(shelf==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.TRENDING?(discovery.trendFallback()?"TRENDING SEARCH":"TRENDING • YT MUSIC"):shelf==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.HITS?(discovery.chartFallback()?"HITS SEARCH":"HITS • YT CHARTS"):accountPage?trim(accountLabel()+" • "+activeShelves()[selectedShelf()],Math.max(30,right-left-180)):SHELF_LABELS[shelf.ordinal()].toUpperCase(java.util.Locale.ROOT)):predicting?"SUGGESTED SEARCHES":!browseId.isEmpty()?trim(browseTitle,Math.max(8,right-left-(albumPage()?195:145))):"TRACKS / ALBUMS / ARTISTS";
        text(g,font,heading,left+15,top+59,0xffc9aaff,false);
        if(predicting)button(g,right-82,top+55,right-12,top+69,discovery.online()?"Online ON":"Online OFF",mx,my,true);
        else if(!homeMode()){if(browseId.isEmpty()&&!predictionMode())button(g,left+12,top+55,left+100,top+69,RESULT_FILTERS[resultFilter],mx,my,true);button(g,right-58,top+55,right-12,top+69,browseId.isEmpty()?"Home":"Back",mx,my,true);if(!browseId.isEmpty()&&right-left>=270)button(g,right-118,top+55,right-62,top+69,"Play all",mx,my,!searching&&!results.isEmpty());if(albumPage())button(g,right-178,top+55,right-122,top+69,"+ Album",mx,my,!searching&&!results.isEmpty());}
        else {var p=io.github.katsuraz.shatsu.browser.AccountProfile.view();int aw=right-left>=330?106:73;button(g,right-aw,top+55,right-12,top+69,trim(accountPage?"Manage":accountLabel(),aw-30),mx,my,usable());if(p.state()==io.github.katsuraz.shatsu.browser.AccountProfile.State.SIGNED_IN){fill(g,right-aw+4,top+58,right-aw+7,top+66,0xff35dc85);if(!p.avatar().isBlank())cover(g,p.avatar(),right-25,top+57,10);}if(right-left>=330)button(g,right-166,top+55,right-110,top+69,accountPage?"Refresh":"Display",mx,my,true);
            for(int k=0;k<activeShelves().length;k++){int a=shelfLeft(k),b=shelfRight(k),y=shelfY(k);boolean selected=selectedShelf()==k;button(g,a,y,b,y+16,activeShelves()[k],mx,my,true);if(selected)fill(g,a+3,y+14,b-3,y+15,accent);}
            if(usable()){discovery.checkAccount();if(accountPage)discovery.prefetchPersonal(shelf);else discovery.prefetchPublic(shelf);}
            if(accountPage){int y=accountHeaderY();if(accountHeaderHeight()==16){text(g,font,trim(accountLabel()+" • Library: "+io.github.katsuraz.shatsu.browser.AccountProfile.label(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG),right-left-28),left+15,y,0xffd2c5e6,false);}else{panel(g,left+12,y,right-12,y+38,mixColor(menuBackground(),accent,.15f),menuBackground());if(!p.avatar().isBlank())cover(g,p.avatar(),left+16,y+4,28);else musicGlyph(g,left+28,y+19,12,accent);String name=p.name().isBlank()?accountLabel():p.name();text(g,font,trim(name,right-left-62),left+50,y+4,0xfff4efff,true);text(g,font,trim("Library: "+io.github.katsuraz.shatsu.browser.AccountProfile.label(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG)+" • Player: "+io.github.katsuraz.shatsu.browser.AccountProfile.label(io.github.katsuraz.shatsu.browser.AccountProfile.Source.PLAYBACK),right-left-62),left+50,y+16,0xffd2c5e6,false);text(g,font,trim("Browser: "+io.github.katsuraz.shatsu.browser.AccountProfile.label(io.github.katsuraz.shatsu.browser.AccountProfile.Source.BROWSER)+(discovery.accountChecking()?" • Checking…":""),right-left-62),left+50,y+27,0xffd2c5e6,false);}}
        }
        int total=predicting?suggestions.size():hits.size();int startY=homeRowsY(),slots=Math.max(0,(bottom-67-startY)/searchStride());
        searchScroll.animate(total,slots,scrollDt);if(!menuAnimations())searchScroll.snap();
        renderedSearchStart=searchScroll.visualFirst();searchPixel=searchScroll.pixelOffset(searchStride());
        renderedSearchSlots=slots+(searchPixel>0?1:0);
        renderedHits=hits;renderedPredictions=predicting?suggestions:List.of();
        if(total==0){
            String empty=homeMode()?((accountPage?discovery.section(shelf).loading()||discovery.personalBusy():discovery.home().loading()||discovery.charts().loading()||discovery.explore().loading()||discovery.section(shelf).loading())?"Loading music…":accountPage?(io.github.katsuraz.shatsu.browser.AccountProfile.source(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG).state()!=io.github.katsuraz.shatsu.browser.AccountProfile.State.SIGNED_IN?"Connect via Manage • then Refresh":discovery.section(shelf).unavailable()?"Account page unavailable • Refresh":"No account items returned • Refresh"):shelf==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.HITS?"Charts unavailable • try later":shelf==io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.TRENDING?"No verified trending shelf • try later":"No items in this category • search for more"):predicting?"Keep typing, or press Enter":searching?"Searching…":resultFilter!=0&&browseId.isEmpty()?"No results in this filter":"No results";
            text(g,font,trim(empty,right-left-28),left+15,startY+4,0xffc7b8db,false);if(searching||empty.startsWith("Loading"))LoadingChrome.rows(g,left+15,startY+18,right-15,bottom-67,slots,menuBackground(),accent,atmosphereTime,lyricDisplay.animate()&&!lyricDisplay.extras().budget().reduced());
        }
        if(slots>0){
            clip(g,left+10,startY,right-10,bottom-67);
            for(int slot=0;slot<renderedSearchSlots;slot++){
                int idx=renderedSearchStart+slot;if(idx>=total)break;
                int y=startY+slot*searchStride()-searchPixel;
                if(y>=bottom-67)break;
                if(predicting){
                    boolean hover=my>=startY&&my<bottom-67&&inside(mx,my,left+12,y,right-12,y+29);
                    panel(g,left+12,y,right-12,y+29,mixColor(0xff342c45,accent,.30f*motion.hover("suggest:"+idx,hover)),0xff201c2d);
                    text(g,font,"⌕",left+19,y+11,accent,false);
                    text(g,font,trim(suggestions.get(idx),right-left-67),left+35,y+10,0xfffaf5ff,false);
                    continue;
                }
                Hit h=hits.get(idx);trackArea(left+12,Math.max(y,homeRowsY()),right-12,Math.min(y+29,bottom-67),asTrack(h));
                boolean hover=inside(mx,my,left+12,y,right-12,y+29);
                float rowHover=motion.hover("hit:"+h.id(),hover);rowSurface(g,left+12,y,right-12,y+29,rowHover);
                panel(g,left+16,y+3,left+39,y+26,tint(0xffae91e0,.35f),tint(0xff634a91,.35f));
                String thumb=hitCover(h);artwork.requestCover(thumb);
                if(!lyricDisplay.rowArtwork()||!cover(g,thumb,left+17,y+4,21))hitPlaceholder(g,h,left+17,y+4,21);
                int available=Math.max(12,right-left-158);
                text(g,font,trim(h.title(),available),left+45,y+4,0xfffaf5ff,false);
                text(g,font,trim(h.artist().isBlank()?"Unknown artist":h.artist(),available),left+45,y+16,0xffbfb1d0,false);
                if(catalog(h))button(g,right-88,y+4,right-13,y+25,switch(h.kind()){case ARTIST->"Artist";case PLAYLIST->"Playlist";default->"Album";},mx,my,true);
                else{button(g,right-88,y+4,right-49,y+25,"Next",mx,my,true);
                button(g,right-45,y+4,right-13,y+25,"+ Q",mx,my,true);}
            }
            unclip(g);
        }
        int pager=bottom-64;
        scrollBar(g,searchScroll,total,slots,startY,bottom-67);
        if(total>0&&slots>0){
            String range=(renderedSearchStart+1)+"–"+Math.min(total,renderedSearchStart+slots)+" of "+total+" • Scroll";
            text(g,font,trim(range,right-left-28),left+14,pager+5,0xffafa2c2,false);
        }
        if(snap!=null&&snap.track()!=null&&!predicting&&!homeMode())text(g,font,trim(notice,Math.max(12,right-left-32)),left+15,top+69,0xffb7a2d1,false);
        if(!cleanChrome())super.extractRenderState(g,mx,my,partial);
        }finally{if(capture!=null){snapshotWidgets();lastPage=List.copyOf(capture);}else lastPage=List.of();capture=null;pagePose.popMatrix();g.disableScissor();
            // Submenu reveal is a light, local tint that fades out; no translated content or input lock.
            float reveal=transition.submenuReveal(now,menuAnimations());if(reveal>.01f){int start=lyricAppearance?studio().contentTop():top+32;int end=Math.min(bottom-5,start+14);if(end>start)g.fillGradient(left+8,start,right-8,end,((int)(55*reveal)<<24)|(accent&0xffffff),0);}
            if(desktopHome()&&festiveReserve()>0)FestiveArt.strip(g,left+10,right-10,panelBottom-51-festiveReserve(),panelBottom-51,festival(),ls(),atmosphereTime,lyricDisplay.animate());if(dockVisible())drawDock(g,mx+pageSlide,my,view,art);popup(g,mx+pageSlide,my);if(pickerOpen){int x=pickerX()-2,y=pickerY()-2,r=pickerR()+2,b=y+168;float revealModal=settingsMotion.modal(now,lyricDisplay.animate(),chromeDuration());g.enableScissor(x,y,r,y+Math.max(1,Math.round((b-y)*revealModal)));try{drawColorPicker(g,mx+pageSlide,my,partial);}finally{g.disableScissor();}}else if(choiceItem>=0){int x=choiceX()-2,y=choiceY()-2,r=choiceR()+2,b=y+32+21*choiceSlots();float revealModal=settingsMotion.modal(now,lyricDisplay.animate(),chromeDuration());g.enableScissor(x,y,r,y+Math.max(1,Math.round((b-y)*revealModal)));try{drawChoice(g,mx+pageSlide,my);}finally{g.disableScissor();}}else drawTip(g,mx+pageSlide,my,now);}
    }
    private void drawQuick(GuiGraphicsExtractor g,int mx,int my,float partial,PlaybackCoordinator.View view,String art){
        homeActions.clear();motion.frame(quickNowPlaying?2:queueTab()?1:0,scrollDt,menuAnimations());motion.section(quickNowPlaying?"quick-now-playing":queueTab()?"quick-queue":"quick-search");
        int bg=menuBackground();
        panel(g,left,top,right,panelBottom,mixColor(bg,0xff101016,.2f),mixColor(bg,0xff101016,.58f));
        var header=quickLayout;
        var titleRect=header.title();
        if(titleRect.width()>0)text(g,font,trim(quickNowPlaying?"Now playing":queueTab()?"Up next":"Quick search",Math.max(8,titleRect.width())),titleRect.x(),top+10,0xfff5effa,true);
        var nowRect=header.now();if(nowRect.width()>0)homeButton(g,nowRect.x(),nowRect.y(),nowRect.right(),nowRect.bottom(),nowRect.width()>=34?"Now":"N",mx,my,()->setQuickNowPlaying(true));
        var queueRect=header.queue();if(queueRect.width()>0)homeButton(g,queueRect.x(),queueRect.y(),queueRect.right(),queueRect.bottom(),queueRect.width()>=40?(queueTab()?"Search":"Queue"):(queueTab()?"S":"Q"),mx,my,()->{setQuickNowPlaying(false);if(queueTab())setTab(false);else goQueue();homeActions.clear();});
        var fullRect=header.fullMenu();if(fullRect.width()>0){boolean compact=fullRect.width()<30;homeButton(g,fullRect.x(),fullRect.y(),fullRect.right(),fullRect.bottom(),fullRect.width()>=48?"Full menu":fullRect.width()>=30?"Menu":"",mx,my,()->expandQuick());if(compact)iconGlyph(g,"chevron-right",(fullRect.x()+fullRect.right())/2,(fullRect.y()+fullRect.bottom())/2,0xfff4edf8);}
        var closeRect=header.close();if(closeRect.width()>0){homeButton(g,closeRect.x(),closeRect.y(),closeRect.right(),closeRect.bottom(),"",mx,my,()->onClose());iconGlyph(g,"close",(closeRect.x()+closeRect.right())/2,(closeRect.y()+closeRect.bottom())/2,0xfff4edf8);}
        float reveal=motion.reveal();if(reveal>.01f)fill(g,left+9,top+26,right-9,top+27,((int)(80*reveal)<<24)|(accent&0xffffff));
        if(quickNowPlaying){drawQuickNowPlaying(g,mx,my,view,art);}
        else if(queueTab()){drawQueue(g,mx,my,view);}
        else{
            var searchInput=quickLayout.searchInput();var searchButton=quickLayout.searchButton();
            int searchRight=searchButton.width()>0?searchButton.x()-4:searchInput.right()+4;
            if(searchRight>left+9)panel(g,left+9,top+29,searchRight,top+52,mixColor(bg,accent,.16f),bg);
            query.extractRenderState(g,mx,my,partial);
            if(searchButton.width()>0)homeButton(g,searchButton.x(),searchButton.y(),searchButton.right(),searchButton.bottom(),searchButton.width()>=48?(searching?"Wait…":"Search"):(searching?"…":"Go"),mx,my,()->submit());
            var moods=io.github.katsuraz.shatsu.search.DiscoveryService.Mood.values();
            for(int i=0;i<moods.length;i++){final int n=i;var r=PlayerLayout.column(left+9,right-9,top+55,top+71,moods.length,i,3);homeButton(g,r.x(),r.y(),r.right(),r.bottom(),moods[i].label(),mx,my,()->moodSearch(n));}
            boolean predicting=predictionMode();var suggestions=predicting?suggestions():List.<String>of();var hits=predicting?List.<Hit>of():displayedHits();
            int total=predicting?suggestions.size():hits.size(),start=quickStart(),end=quickEnd(),slots=quickSlots();
            if(!browseId.isEmpty()){button(g,left+9,start-2,right-9,start+13,"Back • "+browseTitle,mx,my,true);action(left+9,start-2,right-9,start+13,()->backBrowse());start+=16;slots=Math.max(0,(end-start)/34);}
            searchScroll.animate(total,slots,scrollDt);if(!menuAnimations())searchScroll.snap();int first=searchScroll.visualFirst(),offset=searchScroll.pixelOffset(34);
            if(end>start){clip(g,left+8,start,right-8,end);try{
                for(int i=0;i<=slots&&first+i<total;i++){int y=start+i*34-offset,b=y+32;if(y>=end||b<=start)continue;int l=left+9,r=right-13;
                    if(predicting){String q=suggestions.get(first+i);button(g,l,y,r,b,q,mx,my,true);action(l,Math.max(y,start),r,Math.min(b,end),()->{query.setValue(q);submit();});}
                    else{Hit h=hits.get(first+i);int cardRight=catalog(h)?r:r-31;homeCard(g,h,l,y,cardRight,b,mx,my,start,end);action(l,Math.max(y,start),cardRight,Math.min(b,end),()->play(h));if(!catalog(h)){button(g,r-28,y+3,r,b-3,"+ Q",mx,my,true);action(r-28,Math.max(y+3,start),r,Math.min(b-3,end),()->enqueue(h,false));}}
                }
            }finally{unclip(g);}}
            if(total==0)text(g,font,trim(!usable()?"MCEF Modern required":searching?"Searching…":homeMode()?"Search or select a mood":predicting?"Press Enter to search":notice,right-left-22),left+12,start+6,0xffc7b8db,false);
            scrollBar(g,searchScroll,total,slots,start,end);
        }
        if(!quickNowPlaying&&right-left>=170)drawDock(g,mx,my,view,art);drawTip(g,mx,my,System.nanoTime());
    }
    private void setQuickNowPlaying(boolean enabled){
        if(enabled){cancelDrag();draggingScroll=false;volumeSlider.cancel();}
        quickNowPlaying=enabled;homeActions.clear();
        if(query!=null){
            boolean visible=!enabled&&!nowPlaying()&&!queueTab()&&!libraryTab()&&!lyricsTab()&&!audioTab();
            query.visible=visible;
            boolean restoreFocus=io.github.katsuraz.shatsu.core.QuickSearchFocus.shouldFocus(quickMode,enabled,visible);
            query.setFocused(restoreFocus);
            if(restoreFocus)setFocused(query);
            else if(enabled)setFocused(null);
        }
    }
    private PlayerLayout.QuickPlayer quickPlayerLayout(){return PlayerLayout.quickPlayer(left+8,right-8,top+31,panelBottom-10);}
    private void drawQuickNowPlaying(GuiGraphicsExtractor g,int mx,int my,PlaybackCoordinator.View view,String art){
        var layout=quickPlayerLayout();if(layout==null){text(g,font,"Increase the window height to view playback controls",left+14,top+91,0xffc7b8db,false);return;}
        var snap=view.snapshot();
        if(snap==null||snap.track()==null){
            text(g,font,"Nothing playing",left+14,top+72,0xfff2ebfa,true);
            text(g,font,trim(usable()?"Search for a song or open your library":"Install MCEF Modern to search YouTube Music",right-left-30),left+14,top+90,0xffc7b8db,false);
            homeButton(g,left+14,top+112,left+112,top+134,"Browse music",mx,my,()->{setQuickNowPlaying(false);if(queueTab())setTab(false);});
            return;
        }
        var track=snap.track();var artRect=layout.artwork();
        if(!coverTransition(g,art,artRect.x(),artRect.y(),artRect.width())){
            panel(g,artRect.x(),artRect.y(),artRect.right(),artRect.bottom(),mixColor(menuBackground(),accent,.24f),mixColor(menuBackground(),0xff101016,.55f));
            musicGlyph(g,artRect.x()+artRect.width()/2,artRect.y()+(artRect.bottom()-artRect.y())/2,Math.min(24,artRect.width()-4),accent);
        }
        var detail=layout.details();
        text(g,font,trim(track.title(),detail.width()),detail.x(),detail.y()+8,0xfff7f2fa,true);
        text(g,font,trim(track.artist(),detail.width()),detail.x(),detail.y()+23,0xffc7bbd4,false);
        String state=snap.status()==Status.PLAYING?"Playing":snap.status()==Status.PAUSED?"Paused":snap.status()==Status.BUFFERING?"Buffering":snap.status()==Status.ERROR?"Playback unavailable":snap.status()==Status.ENDED?"Ended":"Ready";
        int stateY=Math.min(detail.y()+40,detail.bottom()-9);text(g,font,state,detail.x(),stateY,snap.status()==Status.ERROR?0xffe3a6a6:accent,false);
        var queue=layout.queue();homeButton(g,queue.x(),queue.y(),queue.right(),queue.bottom(),"Queue",mx,my,()->{setQuickNowPlaying(false);goQueue();});
        var lyricsAction=layout.lyrics();homeButton(g,lyricsAction.x(),lyricsAction.y(),lyricsAction.right(),lyricsAction.bottom(),"Lyrics",mx,my,()->{expandQuick();goLyrics();});
        drawTransport(g,layout.controls(),mx,my,view);
        var seek=layout.seek();fill(g,seek.x(),seek.y(),seek.right(),seek.bottom(),0x664b4358);
        long duration=track.durationMs();
        boolean previewingSeek=seeking&&seekGeneration==snap.generation()&&track.id().equals(seekId);
        long position=Math.max(0,previewingSeek?seekPreview:view.estimatedPositionMs());
        if(duration>0){float progress=(float)Math.max(0,Math.min(1,position/(double)duration));int end=seek.x()+Math.round(seek.width()*motion.progress(track.id(),progress,previewingSeek));if(end>seek.x())fill(g,seek.x(),seek.y(),end,seek.bottom(),accent);}
        if(duration>0&&snap.capabilities().contains(Capability.SEEK))soundArea(seek.x()-4,seek.y()-5,seek.right()+4,seek.bottom()+5);
        String elapsed=time(position),total=time(duration);text(g,font,elapsed,seek.x(),layout.statusY(),0xffc7bbd4,false);text(g,font,total,seek.right()-textWidth(total),layout.statusY(),0xffc7bbd4,false);
    }
    private boolean clickQuick(MouseButtonEvent e,boolean doubled){
        if(e.button()!=1)return true;double x=e.x(),y=e.y();
        if(!quickNowPlaying&&right-left>=170&&clickDock(x,y)){if(nowPlaying())expandQuick();return true;}
        for(var a:List.copyOf(homeActions))if(inside(x,y,a.x(),a.y(),a.r(),a.b())){homeActions.clear();a.run().run();return true;}
        if(quickNowPlaying)return clickQuickNowPlaying(x,y);
        if(scrollAt(x,y)){draggingScroll=true;seekScroll(y);return true;}
        if(queueTab())return clickQueue(x,y);
        return super.mouseClicked(e,doubled);
    }
    private boolean clickQuickNowPlaying(double x,double y){
        var layout=quickPlayerLayout();if(layout==null)return true;var snap=playback.view().snapshot();
        if(snap==null||snap.track()==null)return true;
        if(TrackNavigation.at(layout.controls(),x,y)!=null){clickTransport(layout.controls(),x,y);return true;}
        var seek=layout.seek();
        if(snap.track().durationMs()>0&&snap.capabilities().contains(Capability.SEEK)
            &&inside(x,y,seek.x()-4,seek.y()-5,seek.right()+4,seek.bottom()+5)){
            beginSeek(snap,x,seek.x(),seek.right());
        }
        return true;
    }
    private boolean wideDock(){return right-left>=400;}
    private io.github.katsuraz.shatsu.core.PlayerLayout.Dock dockLayout(){return io.github.katsuraz.shatsu.core.PlayerLayout.dock(left,right,dockY());}
    private int dockVolumeLeft(){return dockLayout().volume().x();}private int dockVolumeRight(){return dockLayout().volume().right();}private int dockY(){return panelBottom-46;}
    private int dragVolumeLeft(){return !nowPlaying()&&dockVisible()&&wideDock()?dockVolumeLeft():volumeLeft();}
    private int dragVolumeRight(){return !nowPlaying()&&dockVisible()&&wideDock()?dockVolumeRight():volumeRight();}
    private void drawDock(GuiGraphicsExtractor g,int mx,int my,PlaybackCoordinator.View view,String art){if(wideDock()){drawWideDock(g,mx,my,view,art);return;}drawCompactDock(g,mx,my,view,art,left,right,panelBottom-46,true,null);}
    /** The same compact dock is available in auxiliary native pages without starting a second player. */
    void drawAuxiliaryPlayer(GuiGraphicsExtractor g,int mx,int my,int l,int r,int footer,HudCover auxiliaryCover){
        var view=playback.view();var s=view.snapshot();boolean playing=s!=null&&s.status()==Status.PLAYING;
        long now=System.nanoTime();double dt=Math.min(.12,Math.max(0,(now-lastFrame)/1e9));lastFrame=now;clickSounds.clear();overflow.clear();motion.frame(0,dt,menuAnimations());playMorph=io.github.katsuraz.shatsu.core.MenuMotion.approach((float)playMorph,playing?1:0,dt,15,menuAnimations());drawCompactDock(g,mx,my,view,s!=null&&s.track()!=null?s.track().artworkUrl():"",l,r,footer,false,auxiliaryCover);
    }
    boolean clickAuxiliaryPlayer(double x,double y,int l,int r,int footer){
        if(!inside(x,y,l+8,footer,r-8,footer+42))return false;var s=playback.view().snapshot();if(s==null||s.track()==null)return true;
        if(y>=footer+34&&y<footer+43&&x>=l+16&&x<r-16){stats.cancelResume();TrackNavigation.seek(playback,TrackNavigation.seekPosition(s.track().durationMs(),x,l+16,r-16));return true;}
        var controls=io.github.katsuraz.shatsu.core.PlayerLayout.compactTransport(r,footer+2);var action=TrackNavigation.at(controls,x,y);if(action!=null&&TrackNavigation.available(playback,sequence,action)){MenuChrome.click(minecraft);clickTransport(controls,x,y);}return true;
    }
    private void drawCompactDock(GuiGraphicsExtractor g,int mx,int my,PlaybackCoordinator.View view,String art,int l,int r,int footer,boolean main,HudCover auxiliaryCover){
        var snap=view.snapshot();panel(g,l+9,footer,r-9,footer+41,tint(0xff40334d,.24f),0xff242031);
        if(snap==null||snap.track()==null){text(g,font,trim(main?usable()?notice:"MCEF Modern required • install the matching dependency":"Nothing playing",Math.max(12,r-l-34)),l+16,footer+8,0xffc7b8db,false);return;}
        panel(g,l+15,footer+5,l+44,footer+34,tint(0xff73528c,.4f),0xff342444);
        if(auxiliaryCover!=null)auxiliaryCover.draw(g,snap.track(),l+16,footer+6,27,menuAnimations(),menuBackground());else if(artwork==null||!cover(g,art,l+16,footer+6,27))musicGlyph(g,l+29,footer+19,16,0xffeee4ff);
        int max=Math.max(8,r-l-158);text(g,font,trim(snap.track().title(),max),l+50,footer+6,0xffeee4ff,false);text(g,font,trim(snap.track().artist(),max),l+50,footer+18,0xffb8a9cc,false);
        var c=io.github.katsuraz.shatsu.core.PlayerLayout.compactTransport(r,footer+2);transportIcon(g,c.previous(),"previous",mx,my,trackAvailable(false),false,false);transportIcon(g,c.play(),snap.status()==Status.PLAYING?"pause":"play",mx,my,TrackNavigation.available(playback,sequence,TrackNavigation.Action.PLAY_PAUSE),false,false);transportIcon(g,c.next(),"next",mx,my,trackAvailable(true),false,false);
        int x=l+16,end=r-16,y=footer+37;if(end>x){fill(g,x,y,end,y+3,0xff4e405b);long duration=snap.track().durationMs();if(duration>0){long position=main&&seeking&&snap.generation()==seekGeneration&&snap.track().id().equals(seekId)?seekPreview:view.estimatedPositionMs();float p=(float)Math.max(0,Math.min(1,position/(double)duration));if(main)p=motion.progress(snap.track().id(),p,seeking);fill(g,x,y,x+Math.round((end-x)*p),y+3,accent);}}
    }
    private void stroke(GuiGraphicsExtractor g,int x,int y,int r,int b,int color){MenuChrome.stroke((l,t,rr,bb,c)->fill(g,l,t,rr,bb,c),x,y,r,b,color);}
    private void transportIcon(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.PlayerLayout.Rect r,String kind,int mx,int my,boolean enabled,boolean active,boolean one){
        if(enabled)soundArea(r.x(),r.y(),r.right(),r.bottom());int x=TransportGeometry.centerX(r),y=TransportGeometry.centerY(r);String hint=switch(kind){case "play"->"Play";case "pause"->"Pause";case "previous"->"Previous / restart";case "next"->"Next track";case "shuffle"->active?"Shuffle: on":"Shuffle: off";case "repeat"->one?"Repeat: one":active?"Repeat: all":"Repeat: off";default->kind;};tip(hint,r.x(),r.y(),r.right(),r.bottom(),mx,my);boolean hover=enabled&&r.contains(mx,my);boolean primary=kind.equals("play")||kind.equals("pause");float h=motion.hover("transport:"+(primary?"primary":kind)+":"+r.x()+":"+r.y(),hover);
        int color=enabled?(active?accent:mixColor(0xffc4c1ce,0xffffffff,h)):0xff65636d;
        if(primary){int radius=TransportGeometry.primaryRadius(r);int bg=enabled?mixColor(0xffe9e7ee,0xffffffff,h):0xff777580;MenuChrome.primaryCircle((l,t,rr,bb,c)->fill(g,l,t,rr,bb,c),x,y,radius,bg);color=0xff17171c;}
        else if(h>.01f)rounded(g,x-10,y-10,x+10,y+10,7,mixColor(menuBackground(),accent,.09f+.12f*h));
        MenuChrome.transport((l,t,rr,bb,c)->fill(g,l,t,rr,bb,c),kind,x,y,color,playMorph,one);
        if(active&&!primary)rounded(g,x-1,y+10,x+2,y+13,1,color);
    }
    private void drawTransport(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.PlayerLayout.Controls c,int mx,int my,PlaybackCoordinator.View view){
        var s=view.snapshot();var q=sequence.view();boolean ready=TrackNavigation.ready(view),playing=s!=null&&s.status()==Status.PLAYING;
        transportIcon(g,c.shuffle(),"shuffle",mx,my,ready,q.shuffle(),false);transportIcon(g,c.previous(),"previous",mx,my,trackAvailable(false),false,false);
        transportIcon(g,c.play(),playing?"pause":"play",mx,my,TrackNavigation.available(playback,sequence,TrackNavigation.Action.PLAY_PAUSE),false,false);
        transportIcon(g,c.next(),"next",mx,my,trackAvailable(true),false,false);transportIcon(g,c.repeat(),"repeat",mx,my,ready,q.repeat()!=io.github.katsuraz.shatsu.core.PlaylistSequence.Repeat.OFF,q.repeat()==io.github.katsuraz.shatsu.core.PlaylistSequence.Repeat.ONE);
    }
    private boolean clickTransport(io.github.katsuraz.shatsu.core.PlayerLayout.Controls c,double x,double y){
        var action=TrackNavigation.at(c,x,y);if(action==null)return false;
        if(action==TrackNavigation.Action.PREVIOUS)trackMove(false);else if(action==TrackNavigation.Action.NEXT)trackMove(true);else TrackNavigation.perform(playback,sequence,action);
        return true;
    }
    private void drawWideDock(GuiGraphicsExtractor g,int mx,int my,PlaybackCoordinator.View view,String art){
        var s=view.snapshot();var d=dockLayout();int f=dockY();panel(g,left+8,f,right-8,panelBottom-4,0xff25232c,0xff19191f);
        var q=d.queue();var l=d.lyrics();tip("Open queue",q.x(),q.y(),q.right(),q.bottom(),mx,my);tip("Open lyrics",l.x(),l.y(),l.right(),l.bottom(),mx,my);button(g,q.x(),q.y(),q.right(),q.bottom(),"Queue",mx,my,true);button(g,l.x(),l.y(),l.right(),l.bottom(),"Lyrics",mx,my,true);
        if(s==null||s.track()==null){text(g,font,trim(notice,Math.max(12,right-left-136)),left+15,f+15,0xffc7b8db,false);return;}
        int titleX=d.title().x()+35,max=Math.max(8,d.title().right()-titleX-4);if(!cover(g,art,d.title().x()+1,f+7,28))musicGlyph(g,d.title().x()+15,f+21,16,accent);
        text(g,font,trim(s.track().title(),max),titleX,f+9,0xfff7f2fa,true);text(g,font,trim(s.track().artist(),max),titleX,f+22,0xffb1a9bd,false);
        drawTransport(g,d.controls(),mx,my,view);
        long duration=s.track().durationMs(),position=seeking&&s.generation()==seekGeneration&&s.track().id().equals(seekId)?seekPreview:view.estimatedPositionMs();var seek=d.seek();int sy=seek.y(),sx=seek.x(),sr=seek.right();
        rounded(g,sx,sy,sr,sy+3,1,0xff4a4551);if(duration>0){int ve=sx+Math.round((sr-sx)*motion.progress(s.track().id(),position/(double)duration,seeking));rounded(g,sx,sy,ve,sy+3,1,accent);float hover=motion.seek(seeking||inside(mx,my,sx-3,sy-5,sr+4,sy+6));if(hover>.05)rounded(g,ve-2,sy-2,ve+3,sy+5,2,0xffeee8f5);}
        String pos=time(position),end=time(duration);text(g,font,pos,sx-5-textWidth(pos),sy-3,0xffc1b9cb,false);text(g,font,end,sr+5,sy-3,0xffc1b9cb,false);
        var volume=d.volume();int vx=volume.x(),vr=volume.right(),vy=volume.y();volumeSlider.animate(s.volume(),inside(mx,my,vx-3,vy-5,vr+4,vy+8),scrollDt);
        rounded(g,vx,vy,vr,vy+3,1,0xff4a4551);if(volumeSlider.display()>=0){int ve=vx+Math.round((vr-vx)*(float)volumeSlider.display()/100f);rounded(g,vx,vy,ve,vy+3,1,accent);rounded(g,ve-2,vy-2,ve+3,vy+5,2,0xffeee8f5);}musicGlyph(g,vx-8,vy+1,8,0xffc1b9cb);
    }
    private boolean clickWideDock(double x,double y){var d=dockLayout();var s=playback.view().snapshot();if(d.queue().contains(x,y)){goQueue();return true;}if(d.lyrics().contains(x,y)){goLyrics();return true;}if(s==null||s.track()==null)return true;if(d.title().contains(x,y)){setTab(true);return true;}if(clickTransport(d.controls(),x,y))return true;
        var seek=d.seek();if(inside(x,y,seek.x()-3,seek.y()-5,seek.right()+4,seek.bottom()+5)&&s.track().durationMs()>0&&s.capabilities().contains(Capability.SEEK)){beginSeek(s,x,seek.x(),seek.right());return true;}
        var vol=d.volume();if(inside(x,y,vol.x()-4,vol.y()-6,vol.right()+4,vol.bottom()+5)&&s.capabilities().contains(Capability.VOLUME)){volumeSlider.begin(s.generation(),io.github.katsuraz.shatsu.core.VolumeSlider.percent(x,vol.x(),vol.right()));volumeSlider.update(playback,System.nanoTime());return true;}return true;
    }
    private boolean clickDock(double x,double y){
        if(!dockVisible()||!inside(x,y,left+8,panelBottom-46,right-8,panelBottom-4))return false;if(wideDock())return clickWideDock(x,y);
        var s=playback.view().snapshot();if(s==null||s.track()==null)return true;int f=panelBottom-46;
        if(inside(x,y,left+16,f+34,right-16,f+43)&&s.track().durationMs()>0&&s.capabilities().contains(Capability.SEEK)){beginSeek(s,x,left+16,right-16);return true;}
        if(clickTransport(io.github.katsuraz.shatsu.core.PlayerLayout.compactTransport(right,f+2),x,y))return true;if(inside(x,y,left+12,f+3,right-102,f+33))setTab(true);return true;
    }
    // Only the active root route is mutually exclusive; existing child state is preserved.
    private record PageState(boolean appearance,boolean versions,int style,boolean advancedLyrics,boolean advancedColors,
                             boolean tools,boolean statistics,boolean lists,boolean favorites,String playlist,boolean audioDetails,
                             double[] scroll){}
    private final MenuNavigation<PageState> navigation=new MenuNavigation<>();
    private PageState pageState(){
        return new PageState(lyricAppearance,versionPicker,styleTab,lyricAdvanced,rgbAdvanced,libraryTools,statsPage,
            playlistsTab,favoritesTab,playlistId,diagnostics,new double[]{searchScroll.visual(),feedScroll.visual(),sideScroll.visual(),
            queueScroll.visual(),libraryScroll.visual(),playlistScroll.visual(),styleScroll.visual(),plainScroll.visual(),versionScroll.visual()});
    }
    private void clearRouteInteractions(){
        contextTrack=null;renameId="";colorDrag=-1;choiceItem=-1;if(pickerOpen)closePicker();cancelDrag();
        clearQueueArmed=false;clearStatsArmed=false;lyricMotion.reset();renderedLyricView=null;
        if(playlistName!=null){playlistName.visible=false;playlistName.setFocused(false);}
        playlistPending=null;albumPending=List.of();albumPendingName="";deleteArmed="";playlistTransfer=false;
        draggingScroll=false;if(volumeSlider.dragging())volumeSlider.release();
        if(settingsQuery!=null){settingsQuery.visible=false;settingsQuery.setFocused(false);}
        if(query!=null){query.setFocused(false);query.visible=false;}
        setFocused(null);homeActions.clear();trackAreas.clear();clickSounds.clear();previewQueue=List.of();
    }
    private void routeFocus(){
        if(navigation.route()==LIBRARY)syncPlaylistInput();
        if(query!=null){boolean visible=navigation.route()==BROWSE;query.visible=visible;query.setFocused(visible);if(visible)setFocused(query);}
        updateBody();
    }
    private void navigate(MenuNavigation.Route target){
        var prior=pageState();
        clearRouteInteractions();
        if(target!=BROWSE)discovery.cancelPredictions();
        navigation.navigate(target,prior);
        routeFocus();
    }
    private void setTab(boolean playing){navigate(playing?PLAYER:BROWSE);}
    private boolean backRoute(){
        if(!navigation.canBack())return false;
        clearRouteInteractions();var entry=navigation.back().orElseThrow();var state=entry.state();
        switch(entry.route()){
            case LYRICS->{lyricAppearance=state.appearance();versionPicker=state.versions();styleTab=state.style();lyricAdvanced=state.advancedLyrics();rgbAdvanced=state.advancedColors();}
            case LIBRARY->{libraryTools=state.tools();statsPage=state.statistics();playlistsTab=state.lists();favoritesTab=state.favorites();playlistId=state.playlist();
                if(!playlistId.isEmpty()&&library.playlist(playlistId).isEmpty())playlistId="";}
            case AUDIO->diagnostics=state.audioDetails();
            default->{}
        }
        var positions=state.scroll();ScrollList[] lists={searchScroll,feedScroll,sideScroll,queueScroll,libraryScroll,playlistScroll,styleScroll,plainScroll,versionScroll};
        // Each list clamps restored position against the current contents on its next layout.
        switch(entry.route()){
            case BROWSE->{for(int i=0;i<3;i++)lists[i].restore(positions[i]);}
            case QUEUE->lists[3].restore(positions[3]);
            case LIBRARY->{lists[4].restore(positions[4]);lists[5].restore(positions[5]);}
            case LYRICS->{for(int i=6;i<9;i++)lists[i].restore(positions[i]);}
            default->{}
        }
        renderedHits=List.of();renderedSearchStart=-1;renderedLibrary=List.of();renderedPlaylists=List.of();renderedQueue=List.of();
        routeFocus();return true;
    }
    private boolean nowPlaying(){return navigation.route()==PLAYER;}
    private boolean queueTab(){return navigation.route()==QUEUE;}
    private boolean libraryTab(){return navigation.route()==LIBRARY;}
    private boolean lyricsTab(){return navigation.route()==LYRICS;}
    private boolean audioTab(){return navigation.route()==AUDIO;}
    private boolean cleanChrome(){return right-left>=400;}
    private boolean searchPage(){return !secondaryPage()&&!nowPlaying();}
    private int headerSearchX(){return left+105;}
    private int headerSearchR(){return right-154;}
    private boolean settingsPage(){return audioTab()||lyricsTab()&&lyricAppearance;}
    private void goHome(){setTab(false);accountPage=false;shelf=io.github.katsuraz.shatsu.search.DiscoveryService.Shelf.FOR_YOU;query.setValue("");queryChanged("");feedScroll.reset();}
    private void openOfflineMusic(){minecraft.gui.setScreen(new LocalMusicScreen(this,playback,sequence,stats,acoustics));}
    private void goLibrary(){navigate(LIBRARY);libraryTools=false;playlistsTab=false;libraryScroll.reset();renderedLibrary=List.of();syncPlaylistInput();}
    private void goQueue(){navigate(QUEUE);queueScroll.reset();}
    private void goLyrics(){navigate(LYRICS);lyricAppearance=false;versionPicker=false;plainScroll.reset();}
    private void goAudio(){navigate(AUDIO);}
    private void goProfile(){setTab(false);query.setValue("");queryChanged("");openProfile();}
    private static final String[] COMPACT_NAV={"Home","Play","Queue","Library","Lyrics","Audio","Setup"};
    private static final String[] WIDE_NAV={"Playing","Queue","Lyrics"};
    private PlayerLayout.Rect compactNavRect(int i){return PlayerLayout.headerTab(left+8,right-31,top+5,COMPACT_NAV.length,i);}
    private PlayerLayout.Rect wideNavRect(int i){return PlayerLayout.headerTab(headerSearchX(),right-107,top+5,WIDE_NAV.length,i);}
    private boolean compactNavActive(int i){return switch(i){case 0->searchPage();case 1->nowPlaying();case 2->queueTab();case 3->libraryTab();case 4->lyricsTab()&&!lyricAppearance;case 5->audioTab();case 6->lyricsTab()&&lyricAppearance;default->false;};}
    private void selectCompactNav(int i){
        switch(i){case 0->goHome();case 1->setTab(true);case 2->goQueue();case 3->goLibrary();case 4->goLyrics();case 5->goAudio();case 6->openDisplay();default->{}}
    }
    private void drawCleanHeader(GuiGraphicsExtractor g,int mx,int my){
        var home=new PlayerLayout.Rect(left+8,top+5,left+52,top+24);
        var lib=new PlayerLayout.Rect(left+55,top+5,left+100,top+24);
        navButton(g,home,"shatsu.",mx,my,searchPage());tip("Home",home.x(),home.y(),home.right(),home.bottom(),mx,my);
        navButton(g,lib,"Library",mx,my,libraryTab());
        if(searchPage()){
            rounded(g,headerSearchX(),top+5,headerSearchR(),top+24,MenuStyle.RADIUS,chromeStyle().surface());
            button(g,headerSearchR()+3,top+5,right-107,top+24,"Search",mx,my,!searching);
        }else if(settingsPage()){
            for(int i=0;i<2;i++)navButton(g,PlayerLayout.headerTab(headerSearchX(),right-107,top+5,2,i),i==0?"Settings":"Audio",mx,my,i==0?!audioTab():audioTab());
        }else{
            for(int i=0;i<WIDE_NAV.length;i++)navButton(g,wideNavRect(i),WIDE_NAV[i],mx,my,compactNavActive(i==0?1:i==1?2:4));
        }
        navButton(g,new PlayerLayout.Rect(right-103,top+5,right-57,top+24),"Settings",mx,my,settingsPage());
        if(updateNotice()){fill(g,right-101,top+5,right-98,top+8,accent);tip("Update available in Settings",right-103,top+5,right-57,top+24,mx,my);}
        var p=io.github.katsuraz.shatsu.browser.AccountProfile.view();tip(accountLabel(),right-53,top+5,right-30,top+24,mx,my);
        if(!p.avatar().isBlank()&&cover(g,p.avatar(),right-49,top+6,17)){soundArea(right-53,top+5,right-30,top+24);}else button(g,right-53,top+5,right-30,top+24,"Me",mx,my,true);
        if(p.state()==io.github.katsuraz.shatsu.browser.AccountProfile.State.SIGNED_IN)fill(g,right-34,top+20,right-30,top+24,0xff65d995);
        iconButton(g,right-27,top+5,right-8,top+24,"close",mx,my,true,false,false);
    }
    private boolean clickCleanHeader(double x,double y){
        if(y<top+5||y>=top+24)return false;
        if(inside(x,y,left+8,top+5,left+52,top+24)){goHome();return true;}
        if(inside(x,y,left+55,top+5,left+100,top+24)){goLibrary();return true;}
        if(inside(x,y,right-103,top+5,right-57,top+24)){openDisplay();return true;}
        if(inside(x,y,right-53,top+5,right-30,top+24)){goProfile();return true;}
        if(searchPage()){if(inside(x,y,headerSearchR()+3,top+5,right-107,top+24)){if(!searching)submit();return true;}return false;}
        if(settingsPage()){
            for(int i=0;i<2;i++)if(PlayerLayout.headerTab(headerSearchX(),right-107,top+5,2,i).contains(x,y)){if(i==0)openDisplay();else goAudio();return true;}
        }else for(int i=0;i<WIDE_NAV.length;i++)if(wideNavRect(i).contains(x,y)){selectCompactNav(i==0?1:i==1?2:4);return true;}
        return false;
    }
    private void navButton(GuiGraphicsExtractor g,PlayerLayout.Rect r,String label,int mx,int my,boolean active){
        if(r.width()<=0)return;
        soundArea(r.x(),r.y(),r.right(),r.bottom());boolean hover=r.contains(mx,my);
        var style=chromeStyle();float h=motion.hover("nav:"+label,hover);
        int surface=style.button(active,true,h);
        if(active||h>.005f)MenuChrome.round((l,t,rr,bb,c)->fill(g,l,t,rr,bb,c),r.x(),r.y(),r.right(),r.bottom(),MenuStyle.RADIUS,surface);
        String name=MarqueeText.truncate(font,this::styled,label,Math.max(0,r.width()-6));
        if(!name.equals(label))tip(label,r.x(),r.y(),r.right(),r.bottom(),mx,my);
        if(!name.isEmpty())g.text(font,styled(name),r.x()+(r.width()-textWidth(name))/2,r.y()+5,style.buttonText(active||h>.005f?surface:style.background(),true),false);
    }
    private List<Track> libraryTracks(MusicLibrary.View v){
        return favoritesTab?v.favorites().reversed():v.history().stream().map(MusicLibrary.Entry::track).toList();
    }
    private void drawLibrary(GuiGraphicsExtractor g,int mx,int my){
        if(libraryTools){drawLibraryTools(g,mx,my);return;}
        var v=library.view();
        int cx=center(),y=top+33;
        int a=left+12,b=a+(right-left-24)/4,c=a+2*(right-left-24)/4,d=a+3*(right-left-24)/4;
        button(g,a,y,b-2,y+20,"History",mx,my,true);if(!favoritesTab&&!playlistsTab)fill(g,a+4,y+18,b-6,y+19,accent);
        button(g,b,y,c-2,y+20,"Favorites",mx,my,true);if(favoritesTab&&!playlistsTab)fill(g,b+4,y+18,c-6,y+19,accent);
        button(g,c,y,d-2,y+20,"Playlists",mx,my,true);if(playlistsTab)fill(g,c+4,y+18,d-6,y+19,accent);button(g,d,y,right-12,y+20,"YT Music",mx,my,usable());
        if(playlistsTab){drawPlaylists(g,mx,my);return;}
        var tracks=libraryTracks(v);
        int slots=queueSlots();
        libraryScroll.animate(tracks.size(),slots,scrollDt);if(!menuAnimations())libraryScroll.snap();int from=libraryScroll.visualFirst();libraryPixel=libraryScroll.pixelOffset(30);
        int end=Math.min(tracks.size(),from+slots+(libraryPixel>0?1:0));
        renderedLibrary=List.copyOf(tracks.subList(from,end));
        if(!v.ready()||tracks.isEmpty()){
            String label=!v.ready()?(v.writeFailed()?"Library unavailable; saved file preserved":"Loading local library…"):(favoritesTab?"Save a song in Now Playing":"Played songs appear here");
            text(g,font,trim(label,right-left-28),left+14,top+65,0xffd8c7e9,false);
        }
        clip(g,left+10,top+63,right-10,bottom-26);
        for(int i=0;i<renderedLibrary.size();i++){
            Track t=renderedLibrary.get(i);int row=top+63+i*30-libraryPixel;trackArea(left+12,Math.max(row,top+63),right-12,Math.min(row+28,bottom-26),t);
            boolean hover=inside(mx,my,left+12,row,right-12,row+28);
            panel(g,left+12,row,right-12,row+28,hover?0xff65507a:lyricDisplay.rowSurface(0xff3a304e),lyricDisplay.rowSurface(0xff211a30));
            String art=t.artworkUrl().isBlank()?"https://i.ytimg.com/vi/"+t.id()+"/hqdefault.jpg":t.artworkUrl();
            if(!lyricDisplay.rowArtwork()||!cover(g,art,left+16,row+4,20))musicGlyph(g,left+26,row+14,12,0xffe7d4ff);
            int space=Math.max(10,right-left-107);
            text(g,font,trim(t.title(),space),left+43,row+4,0xfffaf0ff,false);
            text(g,font,trim(t.artist()+" • "+time(t.durationMs()),space),left+43,row+16,0xffbaa9ce,false);
            iconButton(g,right-61,row+3,right-42,row+25,"play",mx,my,v.ready(),false,true);
            boolean favorite=library.isFavorite(t);
            iconButton(g,right-32,row+3,right-13,row+25,favorite?"favorite-filled":"favorite",
                mx,my,v.ready(),favorite,false);
        }
        unclip(g);
        int py=bottom-23;
        scrollBar(g,libraryScroll,tracks.size(),slots,top+63,bottom-26);
        String status=v.writeFailed()?"Save unavailable":tracks.size()+" tracks • Scroll";
        status=trim(status,Math.max(8,right-left-88));
        text(g,font,trim(status,right-left-100),left+14,py+4,0xffcfbcdf,false);
        button(g,right-65,py-1,right-12,py+16,"Backup",mx,my,true);
    }
    private boolean clickLibrary(double x,double y){
        if(libraryTools){
            if(!statsPage&&inside(x,y,right-100,bottom-24,right-12,bottom-7)){minecraft.gui.setScreen(new LocalMusicScreen(this,playback,sequence,stats,acoustics));return true;}
            if(inside(x,y,right-75,top+31,right-12,top+48)){statsPage=!statsPage;return true;}
            if(statsPage&&right-left>=370&&inside(x,y,right-94,top+49,right-12,top+65)){if(clearStatsArmed){stats.resetTotals();clearStatsArmed=false;}else clearStatsArmed=true;return true;}
            if(statsPage&&right-left>=270&&inside(x,y,right-205,bottom-24,right-109,bottom-7)){minecraft.gui.setScreen(new LocalMusicScreen(this,playback,sequence,stats,acoustics));return true;}
            if(statsPage&&inside(x,y,right-105,bottom-24,right-12,bottom-7)){resumeLast();return true;}
            if(inside(x,y,left+12,bottom-24,left+60,bottom-7)){libraryTools=false;statsPage=false;syncPlaylistInput();}
            else if(statsPage)return true;
            else if(inside(x,y,left+14,top+65,right-14,top+87))library.exportLibrary();
            else if(inside(x,y,left+14,top+99,right-14,top+121))library.importLibrary();
            return true;
        }
        if(!playlistsTab&&inside(x,y,right-65,bottom-24,right-12,bottom-7)){libraryTools=true;syncPlaylistInput();return true;}
        int a=left+12,b=a+(right-left-24)/4,c=a+2*(right-left-24)/4,d=a+3*(right-left-24)/4;
        if(y>=top+33&&y<top+53&&x>=a&&x<right-12){
            if(x>=d){if(usable())openAccountLibrary();return true;}playlistsTab=x>=c;favoritesTab=x>=b&&x<c;playlistId="";playlistPending=null;deleteArmed="";
            libraryScroll.reset();playlistScroll.reset();renderedLibrary=List.of();renderedPlaylists=List.of();syncPlaylistInput();return true;
        }
        if(playlistsTab)return clickPlaylists(x,y);
        if(y<top+63||y>=bottom-26)return true;
        for(int i=0;i<renderedLibrary.size();i++){
            Track t=renderedLibrary.get(i);int row=top+63+i*30-libraryPixel;
            if(inside(x,y,right-32,row+3,right-13,row+25)){library.toggleFavorite(t);renderedLibrary=List.of();return true;}
            if(inside(x,y,left+12,row,right-33,row+28)){playTrack(t.id(),t.title());return true;}
        }
        return true;
    }
    private void drawLibraryTools(GuiGraphicsExtractor g,int mx,int my){
        text(g,font,statsPage?"LISTENING STATS":"LIBRARY BACKUP",left+14,top+36,0xffefe0ff,true);
        button(g,right-75,top+31,right-12,top+48,statsPage?"Backup":"Stats",mx,my,true);
        if(statsPage){drawStats(g,mx,my);return;}
        text(g,font,trim("config/shatsu_music/",right-left-28),left+14,top+49,0xffbaa9ce,false);
        button(g,left+14,top+65,right-14,top+87,"Export to library-export.json",mx,my,library.view().ready());
        button(g,left+14,top+99,right-14,top+121,"Merge library-import.json",mx,my,library.view().ready());
        if(top+145<bottom-25)text(g,font,trim("Import preserves existing entries.",right-left-28),left+14,top+133,0xffbaa9ce,false);
        if(top+160<bottom-25)text(g,font,trim(library.transferStatus(),right-left-28),left+14,top+148,0xffe5cbff,false);
        button(g,left+12,bottom-24,left+60,bottom-7,"Back",mx,my,true);button(g,right-100,bottom-24,right-12,bottom-7,"Local music",mx,my,true);
    }
    private boolean clearStatsArmed;
    private void drawStats(GuiGraphicsExtractor g,int mx,int my){
        var data=stats.view();
        text(g,font,"Estimated listening: "+(data.playedMillis()/60000)+" min",left+14,top+52,0xffe5cbff,true);
        text(g,font,"Confirmed plays: "+data.plays(),left+14,top+66,0xffd5c4e7,false);
        text(g,font,"Today: "+stats.recentDays(1)/60000+" min  /  Last 7 days: "+stats.recentDays(7)/60000+" min",left+14,top+80,0xffd5c4e7,false);
        text(g,font,"YouTube: "+data.providers().getOrDefault("youtube_music",0L)/60000+" min  /  Local: "+data.providers().getOrDefault("local_audio",0L)/60000+" min",left+14,top+94,0xffd5c4e7,false);
        text(g,font,"Provider and daily totals since this update",left+14,top+108,0xffbaa9ce,false);
        if(right-left>=370)button(g,right-94,top+49,right-12,top+65,clearStatsArmed?"Confirm reset":"Reset stats",mx,my,stats.ready());
        var ranked=data.artists().entrySet().stream().sorted(java.util.Map.Entry.<String,Long>comparingByValue().reversed()).limit(5).toList();
        for(int i=0;i<ranked.size()&&top+126+i*19<bottom-52;i++){
            var a=ranked.get(i);text(g,font,trim(a.getKey(),right-left-98),left+14,top+126+i*19,0xffe5cbff,false);
            String time=a.getValue()/60000+" min";text(g,font,time,right-14-textWidth(time),top+126+i*19,0xffd5c4e7,false);
        }
        button(g,left+12,bottom-24,left+60,bottom-7,"Back",mx,my,true);
        button(g,right-105,bottom-24,right-12,bottom-7,"Resume online",mx,my,stats.view().resume()!=null);if(right-left>=270)button(g,right-205,bottom-24,right-109,bottom-7,"Local music",mx,my,true);
    }
    private void resumeLast(){
        var r=stats.view().resume();if(r==null||!usable())return;
        playTrack(r.track().id(),r.track().title());stats.armResume(r,System.nanoTime());
    }
    private boolean playlistOverview(){return libraryTab()&&!libraryTools&&playlistsTab&&playlistId.isEmpty();}
    private void syncPlaylistInput(){
        if(playlistName!=null){playlistName.visible=playlistOverview();if(!playlistName.visible){playlistName.setFocused(false);setFocused(null);}}
    }
    private void resetPlaylistRows(){cancelPlaylistDrag();playlistOffsets.clear();playlistTransfer=false;playlistScroll.reset();renderedPlaylists=List.of();renderedLibrary=List.of();deleteArmed="";syncPlaylistInput();}
    private int playlistSlots(){return Math.max(0,(bottom-top-109)/30);}
    private int playlistTotal(){return playlistId.isEmpty()?library.view().playlists().size():library.playlist(playlistId).map(p->p.tracks().size()).orElse(0);}
    private void openPlaylist(String id){
        if(!albumPending.isEmpty()){var result=library.addAlbumToPlaylist(id,albumPending);playlistNotice="Added "+result.added()+" of "+albumPending.size()+" loaded tracks • "+result.skipped()+" skipped";albumPending=List.of();albumPendingName="";}else if(playlistPending!=null){
            playlistNotice=library.addToPlaylist(id,playlistPending)?"Track added":"Already saved or playlist full";
            playlistPending=null;
        }else playlistNotice="";
        playlistId=id;resetPlaylistRows();
    }
    private void createPlaylist(){
        if(playlistName==null)return;
        if(!renameId.isEmpty()){if(library.renamePlaylist(renameId,playlistName.getValue())){renameId="";playlistName.setValue("");playlistNotice="Playlist renamed";resetPlaylistRows();}else playlistNotice="Use a unique name (1–48 characters)";return;}
        var id=library.createPlaylist(playlistName.getValue());
        if(id.isEmpty()){playlistNotice="Use a unique name (1–48 characters)";return;}
        playlistName.setValue("");openPlaylist(id.get());
    }
    private void cancelPlaylistDrag(){playlistDrag=playlistDrop=-1;dragPlaylist="";playlistDragOrder=List.of();}
    private boolean playlistDragValid(){return playlistDrag>=0&&libraryTab()&&playlistsTab&&!libraryTools&&playlistId.equals(dragPlaylist)&&library.playlist(playlistId).map(p->p.tracks().equals(playlistDragOrder)).orElse(false);}
    private void playlistDropAt(double y){if(!playlistDragValid()){cancelPlaylistDrag();return;}playlistPointer=y;playlistDrop=Math.max(0,Math.min(playlistDragOrder.size()-1,playlistScroll.visualFirst()+(int)Math.floor((y-top-83+playlistPixel)/30.0)));}
    private void finishPlaylistDrag(boolean commit){int from=playlistDrag,to=playlistDrop;var previous=playlistDragOrder;String id=dragPlaylist;boolean moved=commit&&playlistDragValid()&&library.moveTrack(id,previous,from,to);cancelPlaylistDrag();if(moved){playlistTransfer=false;playlistNotice="Playlist reordered";if(lyricDisplay.animate()){var updated=library.playlist(id).orElseThrow().tracks();for(int i=Math.min(from,to);i<=Math.max(from,to);i++)playlistOffsets.put(updated.get(i).id(),(float)Math.max(-90,Math.min(90,(previous.indexOf(updated.get(i))-i)*30)));}renderedLibrary=List.of();}}
    private void drawPlaylists(GuiGraphicsExtractor g,int mx,int my){
        var v=library.view();int y=top+55;
        var p=library.playlist(playlistId).orElse(null);
        if(p==null&&!playlistId.isEmpty()){playlistId="";resetPlaylistRows();}
        syncPlaylistInput();
        if(p==null){
            panel(g,left+12,y,right-77,y+23,0xff3b334e,0xff211e31);
            button(g,right-70,y,right-12,y+23,renameId.isEmpty()?"Create":"Rename",mx,my,v.ready());
        }else{
            button(g,left+12,y,left+46,y+22,"Back",mx,my,true);
            text(g,font,trim(p.name(),Math.max(8,right-left-203)),left+52,y+7,0xfff0e1ff,true);
            iconButton(g,right-146,y,right-112,y+22,"play",mx,my,!p.tracks().isEmpty(),false,true);
            button(g,right-108,y,right-64,y+22,"+ Song",mx,my,playback.view().snapshot()!=null);
            button(g,right-60,y,right-12,y+22,deleteArmed.equals(p.id())?"Confirm":"Delete",mx,my,true);
        }
        int slots=playlistSlots(),total=playlistTotal(),topRow=top+83;
        playlistScroll.animate(total,slots,scrollDt);if(!menuAnimations())playlistScroll.snap();int first=playlistScroll.visualFirst();playlistPixel=playlistScroll.pixelOffset(30);
        int end=Math.min(total,first+slots+(playlistPixel>0?1:0));
        renderedPlaylists=p==null?List.copyOf(v.playlists().subList(first,end)):List.of();
        renderedLibrary=p==null?List.of():List.copyOf(p.tracks().subList(first,end));
        if(slots>0){
            clip(g,left+10,topRow,right-10,bottom-26);
            for(int i=0;i<end-first;i++){
                int row=topRow+i*30-playlistPixel;int actual=first+i;if(p!=null&&playlistDrag<0){String id=renderedLibrary.get(i).id();float offset=playlistOffsets.getOrDefault(id,0f);offset=io.github.katsuraz.shatsu.core.MenuMotion.approach(offset,0,scrollDt,18,lyricDisplay.animate());if(Math.abs(offset)<.5f)playlistOffsets.remove(id);else playlistOffsets.put(id,offset);row+=Math.round(offset);}boolean hover=my>=topRow&&my<bottom-26&&inside(mx,my,left+12,row,right-12,row+28);
                panel(g,left+12,row,right-12,row+28,hover?0xff65507a:lyricDisplay.rowSurface(0xff3a304e),lyricDisplay.rowSurface(0xff211a30));
                if(p==null){
                    var item=renderedPlaylists.get(i);String image=item.tracks().isEmpty()?"":item.tracks().getFirst().artworkUrl();if(image.isBlank()&&!item.tracks().isEmpty())image="https://i.ytimg.com/vi/"+item.tracks().getFirst().id()+"/hqdefault.jpg";if(!cover(g,image,left+16,row+4,20))musicNotesGlyph(g,left+26,row+14,12,accent);
                    text(g,font,trim(item.name(),right-left-106),left+39,row+4,0xfffaf0ff,true);
                    text(g,font,item.tracks().size()+" tracks",left+39,row+16,0xffbaa9ce,false);
                    text(g,font,playlistPending==null&&albumPending.isEmpty()?"Open":"Add",right-45,row+10,accent,true);
                }else{
                    Track t=renderedLibrary.get(i);if(playlistDrag<0&&playlistOffsets.isEmpty())trackArea(left+12,Math.max(row,topRow),right-12,Math.min(row+28,bottom-26),t);
                    String art=t.artworkUrl().isBlank()?"https://i.ytimg.com/vi/"+t.id()+"/hqdefault.jpg":t.artworkUrl();
                    if(!lyricDisplay.rowArtwork()||!cover(g,art,left+16,row+4,20))musicGlyph(g,left+26,row+14,12,0xffe7d4ff);
                    text(g,font,trim(t.title(),Math.max(10,right-left-128)),left+43,row+4,0xfffaf0ff,false);
                    text(g,font,trim(t.artist(),Math.max(10,right-left-128)),left+43,row+16,0xffbaa9ce,false);
                    iconButton(g,right-61,row+3,right-42,row+25,"play",mx,my,true,false,true);
                    iconGlyph(g,"grip",right-74,row+14,accent);tip("Drag to reorder",right-84,row,right-65,row+28,mx,my);
                    iconButton(g,right-32,row+3,right-13,row+25,"close",mx,my,true,false,false);
                    if(actual==playlistDrag)fill(g,left+12,row,right-12,row+28,0x66000000);if(actual==playlistDrop)fill(g,left+12,row+(playlistDrop>playlistDrag?26:0),right-12,row+(playlistDrop>playlistDrag?28:2),accent);
                }
            }
            unclip(g);
        }
        scrollBar(g,playlistScroll,total,slots,topRow,bottom-26);
        String status=!v.ready()?"Library unavailable":v.writeFailed()?"Save unavailable":!albumPending.isEmpty()?"Select playlist for "+albumPendingName:playlistPending!=null?"Select playlist for "+playlistPending.title():!playlistNotice.isEmpty()?playlistNotice:total==0?(p==null?"Create your first playlist":"+ Song adds the current track"):total+(p==null?" playlists":" tracks")+" • Local";
        button(g,right-70,bottom-24,right-12,bottom-7,p==null?"Import":"Export",mx,my,v.ready());
        if(playlistTransfer)status=library.transferStatus();
        text(g,font,trim(status,right-left-90),left+14,bottom-19,0xffcfbcdf,false);
        if(playlistDrag>=0&&playlistDragValid()){int yy=Math.max(topRow,Math.min(bottom-49,(int)playlistPointer-11));rounded(g,left+16,yy,right-16,yy+22,4,0xf022202c);text(g,font,trim(playlistDragOrder.get(playlistDrag).title(),right-left-54),left+24,yy+7,0xfff6effa,false);}
    }
    private boolean clickPlaylists(double x,double y){
        var p=library.playlist(playlistId).orElse(null);if(inside(x,y,right-70,bottom-24,right-12,bottom-7)){playlistTransfer=true;if(p==null)library.importPlaylist();else library.exportPlaylist(p.id());return true;}
        if(p==null){
            if(inside(x,y,right-70,top+55,right-12,top+78)){createPlaylist();return true;}
            if(inside(x,y,left+12,top+55,right-77,top+78))return false;
        }else{
            if(inside(x,y,left+12,top+55,left+46,top+77)){playlistId="";playlistNotice="";resetPlaylistRows();return true;}
            if(inside(x,y,right-146,top+55,right-112,top+77)){startPlaylist(p,0);return true;}
            if(inside(x,y,right-108,top+55,right-64,top+77)){
                var s=playback.view().snapshot();playlistNotice=s!=null&&s.track()!=null&&library.addToPlaylist(p.id(),s.track())?"Track added":"No track, duplicate or playlist full";
                renderedLibrary=List.of();deleteArmed="";return true;
            }
            if(inside(x,y,right-60,top+55,right-12,top+77)){
                if(deleteArmed.equals(p.id())){library.deletePlaylist(p.id());playlistId="";playlistNotice="Playlist deleted";resetPlaylistRows();}else deleteArmed=p.id();return true;
            }
        }
        if(y<top+83||y>=bottom-26||!playlistOffsets.isEmpty())return true;
        if(p==null){
            for(int i=0;i<renderedPlaylists.size();i++){int row=top+83+i*30-playlistPixel;if(inside(x,y,left+12,row,right-12,row+28)){openPlaylist(renderedPlaylists.get(i).id());return true;}}
        }else{
            for(int i=0;i<renderedLibrary.size();i++){
                int row=top+83+i*30-playlistPixel;Track t=renderedLibrary.get(i);
                if(inside(x,y,right-84,row,right-65,row+28)){int index=p.tracks().indexOf(t);if(index>=0){playlistDragOrder=p.tracks();dragPlaylist=p.id();playlistDrag=playlistDrop=index;playlistPointer=y;}return true;}
                if(inside(x,y,right-32,row+3,right-13,row+25)){library.removeFromPlaylist(p.id(),t);renderedLibrary=List.of();deleteArmed="";return true;}
                if(inside(x,y,left+12,row,right-33,row+28)){startPlaylist(p,p.tracks().indexOf(t));return true;}
            }
        }
        return true;
    }
    private void startPlaylist(MusicLibrary.Playlist p,int index){
        if(!usable()||index<0||index>=p.tracks().size())return;
        queueMemory.capture(sequence,playback.view().snapshot());stats.cancelResume();setTab(true);sequence.start(p.name(),p.tracks(),index);
    }
    private int queueSlots(){return Math.max(0,(bottom-top-89)/30);}
    private List<QueueEntry> upcoming(Snapshot s){
        var local=sequence.view();
        return local.active()?queueProjection.local(local.order(),local.index()):s==null?List.of():queueProjection.provider(s.queue(),s.currentQueueEntryId());
    }
    private boolean queueClickable(Snapshot s,QueueEntry e){
        if(sequence.view().active())return e.queueEntryId().startsWith("local:");
        return s!=null&&s.capabilities().contains(Capability.SELECT_QUEUE)&&queueProjection.unique(s.queue(),e.track().id());
    }
    private void drawQueue(GuiGraphicsExtractor g,int mx,int my,PlaybackCoordinator.View view){
        var s=view.snapshot();var upcoming=upcoming(s);
        var local=sequence.view();renderedLocalIndex=local.active()?local.index():-1;renderedLocalOrder=local.active()?local.order():List.of();
        renderedQueueGeneration=s==null?-1:s.generation();renderedQueueRevision=s==null?-1:s.queueRevision();
        int slots=queueSlots();
        queueScroll.animate(upcoming.size(),slots,scrollDt);if(!menuAnimations())queueScroll.snap();int start=queueScroll.visualFirst();queuePixel=queueScroll.pixelOffset(30);
        int end=Math.min(upcoming.size(),start+slots+(queuePixel>0?1:0));
        renderedQueue=List.copyOf(upcoming.subList(start,end));
        if(queueDrag<0){var visibleIds=renderedQueue.stream().map(e->e.track().id()).collect(java.util.stream.Collectors.toSet());queueOffsets.keySet().retainAll(visibleIds);}
        String count=upcoming.size()+" tracks";
        int countX=quickMode&&right-left<240?right-14-textWidth(count):right-(right-left>=340?140:78)-textWidth(count);
        int titleWidth=quickMode?Math.max(8,countX-left-22):right-left-(right-left>=340?220:155);
        text(g,font,local.active()?trim("PLAYLIST • "+local.name(),titleWidth):"UP NEXT",left+14,top+36,0xffe5cbff,true);
        if(!quickMode||right-left>=100)text(g,font,count,countX,top+36,0xffb9a4ce,false);
        if(!quickMode||right-left>=240)button(g,right-73,top+31,right-12,top+46,"Add mix",mx,my,s!=null&&s.track()!=null);if(right-left>=340)button(g,right-134,top+31,right-77,top+46,"Radio",mx,my,s!=null&&s.track()!=null);if(right-left>=300)button(g,left+14,top+47,left+112,top+61,sequence.autoplay()?"Autoplay ON":"Autoplay OFF",mx,my,true);
        if(s!=null&&s.track()!=null)text(g,font,trim(local.active()&&(local.status().startsWith("Reconnect")||local.status().startsWith("Restoring")||local.status().equals("Buffering")||local.status().startsWith("Retrying"))?local.status():notice.endsWith("tracks queued")||notice.equals("No new recommended tracks")?notice:"Now: "+s.track().title(),right-left-(right-left>=300?130:28)),left+(right-left>=300?120:14),top+49,0xffc5b2d8,false);
        if(upcoming.isEmpty())text(g,font,trim(local.active()||s!=null&&!s.currentQueueEntryId().isEmpty()?"No upcoming songs":"Waiting for YouTube Music queue…",right-left-28),left+14,top+65,0xffe2d3ef,false);
        boolean ready=view.result().outcome()!=PlaybackCoordinator.Outcome.PENDING;
        clip(g,left+10,top+63,right-10,bottom-26);
        for(int i=0;i<renderedQueue.size();i++){
            var e=renderedQueue.get(i);var t=e.track();int y=top+63+i*30-queuePixel;
            boolean can=ready&&queueClickable(s,e),hover=can&&inside(mx,my,left+12,y,right-12,y+28);
            int idx=local.active()?Integer.parseInt(e.queueEntryId().substring(6)):-1;
            float target=queueDrag<0||idx<0?0:io.github.katsuraz.shatsu.core.PlayerLayout.rowShift(queueDrag,queueDrop,idx);
            float offset=io.github.katsuraz.shatsu.core.MenuMotion.approach(queueOffsets.getOrDefault(t.id(),0f),target,scrollDt,19,lyricDisplay.animate());if(Math.abs(offset)<.3f)queueOffsets.remove(t.id());else queueOffsets.put(t.id(),offset);y+=Math.round(offset);
            if(idx>=0&&idx==queueDrag)continue;trackArea(left+12,Math.max(y,top+63),right-12,Math.min(y+28,bottom-26),t);
            rowSurface(g,left+12,y,right-12,y+28,motion.hover("queue:"+e.queueEntryId(),hover));
            if(!lyricDisplay.rowArtwork()||!cover(g,t.artworkUrl(),left+16,y+4,20))musicGlyph(g,left+26,y+14,12,0xffe7d4ff);
            int space=quickMode?Math.max(0,right-left-((right-left>=150)?112:75)):Math.max(10,right-left-(local.active()?145:177));
            text(g,font,trim(t.title(),space),left+43,y+4,0xfffaf0ff,false);
            text(g,font,trim(t.artist(),space),left+43,y+16,0xffbaa9ce,false);
            if(local.active()){
                if(!quickMode||right-left>=150)iconButton(g,right-69,y+3,right-35,y+25,"grip",mx,my,true,false,false);
                iconButton(g,right-32,y+3,right-13,y+25,"close",mx,my,true,false,false);
            }else{
                String len=time(t.durationMs());text(g,font,len,right-77-textWidth(len),y+10,0xffd1c0df,false);
                if(!quickMode||right-left>=150)iconButton(g,right-69,y+3,right-35,y+25,"grip",mx,my,ready&&s!=null&&!s.currentQueueEntryId().isEmpty(),false,false);
                if(right-left>=300)iconButton(g,right-35,y+3,right-13,y+25,"next",mx,my,can,false,false);
                else iconGlyph(g,"play",right-22,y+14,can?accent:0xff91829e);
            }
        }
        if(queueDrag>=0&&queueDragValid()){
            queueLift=io.github.katsuraz.shatsu.core.MenuMotion.approach(queueLift,1,scrollDt,22,lyricDisplay.animate());
            var t=local.order().get(queueDrag);int yy=(int)Math.round(queuePointer-queueGrab);yy=Math.max(top+63,Math.min(bottom-54,yy));
            int inset=Math.round(3*queueLift);panel(g,left+9-inset,yy-2,right-9+inset,yy+30,0x99100918,0x99100918);panel(g,left+12-inset,yy,right-12+inset,yy+28,mixColor(0xff3a304e,accent,.5f),0xff282036);
            if(!lyricDisplay.rowArtwork()||!cover(g,t.artworkUrl(),left+16-inset,yy+4,20))musicGlyph(g,left+26-inset,yy+14,12,0xffe7d4ff);
            text(g,font,trim(t.title(),Math.max(10,right-left-95)),left+43,yy+4,0xffffffff,true);text(g,font,trim(t.artist(),Math.max(10,right-left-95)),left+43,yy+16,0xffd4c3e5,false);iconGlyph(g,"grip",right-30,yy+10,accent);
        }else queueLift=0;
        if(queueOffsets.size()>220)queueOffsets.clear();
        unclip(g);
        int py=bottom-23;
        scrollBar(g,queueScroll,upcoming.size(),slots,top+63,bottom-26);
        String status=view.result().outcome()==PlaybackCoordinator.Outcome.PENDING?"Switching…":
            view.result().outcome()==PlaybackCoordinator.Outcome.FAILED||view.result().outcome()==PlaybackCoordinator.Outcome.TIMED_OUT?"Selection not confirmed":
            upcoming.size()+" tracks • Scroll";
        int footerWidth=quickMode?Math.max(0,Math.min(88,(right-left-28)/2)):88;
        int sleepLeft=left+12,sleepRight=sleepLeft+footerWidth,actionLeft=quickMode?right-12-footerWidth:right-80,actionRight=right-12;
        if(sleepRight>sleepLeft)button(g,sleepLeft,py-1,sleepRight,py+16,quickMode&&footerWidth<60?"Sleep":sleep.label(),mx,my,true);
        if(!local.active()){
            if(actionRight>actionLeft)button(g,actionLeft,py-1,actionRight,py+16,quickMode&&footerWidth<60?(queueMemory.available()?"Load":"Edit"):queueMemory.available()?"Restore":"Edit local",mx,my,queueMemory.available()||s!=null&&s.track()!=null);
            if(queueMemory.available()&&right-left>=270&&!quickMode)button(g,right-146,py-1,right-84,py+16,clearQueueArmed?"Confirm":"Forget",mx,my,true);
        }else{
            if(actionRight>actionLeft)button(g,actionLeft,py-1,actionRight,py+16,clearQueueArmed?"Confirm":"Clear",mx,my,true);
            if(!quickMode)text(g,font,trim("Drag to reorder",right-left-200),left+107,py+4,0xffcfbcdf,false);
        }
    }
    private boolean clickQueue(double x,double y){
        var view=playback.view();var s=view.snapshot();int slots=queueSlots();
        if(right-left>=340&&inside(x,y,right-134,top+31,right-77,top+46)){if(s!=null)startRadio(s.track());return true;}if((!quickMode||right-left>=240)&&inside(x,y,right-73,top+31,right-12,top+46)){queueMix();return true;}if(right-left>=300&&inside(x,y,left+14,top+47,left+112,top+61)){sequence.toggleAutoplay();return true;}
        int footerWidth=quickMode?Math.max(0,Math.min(88,(right-left-28)/2)):88;
        int sleepLeft=left+12,sleepRight=sleepLeft+footerWidth,actionLeft=quickMode?right-12-footerWidth:right-80,actionRight=right-12;
        if(sleepRight>sleepLeft&&inside(x,y,sleepLeft,bottom-24,sleepRight,bottom-7)){sleep.cycle();return true;}
        if(actionRight>actionLeft&&inside(x,y,actionLeft,bottom-24,actionRight,bottom-7)){
            if(sequence.view().active()){
                if(clearQueueArmed){sequence.cancel();queueMemory.clear();stats.cancelResume();clearQueueArmed=false;}else clearQueueArmed=true;
            }else if(queueMemory.available()){stats.cancelResume();queueMemory.restore(sequence,stats,System.nanoTime());clearQueueArmed=false;}
            else sequence.adopt(s);
            renderedQueue=List.of();queueScroll.reset();return true;
        }
        if(!quickMode&&!sequence.view().active()&&queueMemory.available()&&right-left>=270&&inside(x,y,right-146,bottom-24,right-84,bottom-7)){
            if(clearQueueArmed){queueMemory.clear();clearQueueArmed=false;}else clearQueueArmed=true;return true;
        }
        clearQueueArmed=false;
        if(slots==0)return true;
        var local=sequence.view();
        if(local.active()){
            if(local.index()!=renderedLocalIndex||!local.order().equals(renderedLocalOrder)||y<top+63||y>=bottom-26)return true;
            for(int i=0;i<renderedQueue.size();i++){int row=top+63+i*30-queuePixel;var entry=renderedQueue.get(i);
                if(inside(x,y,left+12,row,right-12,row+28)&&entry.queueEntryId().startsWith("local:")){
                    int target=Integer.parseInt(entry.queueEntryId().substring(6));
                    if(inside(x,y,right-32,row+3,right-13,row+25)){sequence.remove(target);renderedQueue=List.of();}
                    else if((!quickMode||right-left>=150)&&x>=right-69&&x<right-35){beginQueueDrag(target,y,row);}
                    else sequence.jump(target);return true;
                }}
            return true;
        }
        if(s==null||renderedLocalIndex>=0)return true;
        if(s.generation()!=renderedQueueGeneration||s.queueRevision()!=renderedQueueRevision||view.result().outcome()==PlaybackCoordinator.Outcome.PENDING)return true;
        if(y<top+63||y>=bottom-26)return true;
        for(int i=0;i<renderedQueue.size();i++){int row=top+63+i*30-queuePixel;var e=renderedQueue.get(i);
            if(inside(x,y,left+12,row,right-12,row+28)){
                if((!quickMode||right-left>=150)&&x>=right-69&&x<right-35){if(sequence.adopt(s)){var adopted=sequence.view();int target=adopted.order().indexOf(e.track());if(target>adopted.index())beginQueueDrag(target,y,row);}return true;}
                if(right-left>=300&&x>=right-35&&x<right-13){
                    if(queueClickable(s,e)&&sequence.adopt(s)){
                        var adopted=sequence.view();int target=adopted.order().indexOf(e.track());
                        if(target>adopted.index()+1)sequence.move(target,adopted.index()+1);
                        renderedQueue=List.of();
                    }
                    return true;
                }
                if(queueClickable(s,e))playback.command(Command.select(e.queueEntryId(),renderedQueueRevision));return true;}
        }
        return true;
    }
    private Component lyricComponent(String value){return MenuTypography.component(value,lyricDisplay.effectiveFont());}
    private int lyricWidth(String value){return textWidth(value);}
    private String lyricTrim(String value,int width){if(width<=0)return "";if(lyricWidth(value)<=width)return value;int low=0,high=value.codePointCount(0,value.length());while(low<high){int mid=(low+high+1)/2;String out=value.substring(0,value.offsetByCodePoints(0,mid))+"…";if(lyricWidth(out)<=width)low=mid;else high=mid-1;}return low==0?"":value.substring(0,value.offsetByCodePoints(0,low))+"…";}
    private int lyricInk(int index,int alpha){return lyricDisplay.menuLook().lyric(lyricDisplay,index,alpha);}
    private void lyricText(GuiGraphicsExtractor g,String value,int x,int y,int ink,boolean shadow){
        if((ink>>>24)<4)return;var c=lyricComponent(value);int sh=lyricInk(5,Math.min(75,(ink>>>24)*100/255));
        if(shadow&&lyricDisplay.atmosphere().shadow()>0){g.text(font,c,x+1,y+1,sh,false);remember(o->o.text(font,c,x+1,y+1,sh,false));}
        g.text(font,c,x,y,ink,false);remember(o->o.text(font,c,x,y,ink,false));
    }
    private void lyricHighlight(GuiGraphicsExtractor g,String value,int x,int y,List<io.github.katsuraz.shatsu.lyrics.LrcLyrics.Line> lines,int index,long pos){
        int opacity=ls().overlayOpacity(),base=lyricInk(0,opacity),hi=lyricInk(3,opacity),style=ls().highlight(),width=lyricWidth(value);if(width<=0||opacity==0)return;
        var sw=io.github.katsuraz.shatsu.lyrics.LrcLyrics.sweep(value,lines,index,pos);
        int completed=Math.min(width,lyricWidth(sw.completed())),sweep=io.github.katsuraz.shatsu.core.VisualMotion.sweep(width,completed,lyricWidth(sw.current()),sw.fraction());
        if(style==1){lyricText(g,value,x,y,hi,true);return;}
        lyricText(g,value,x,y,base,true);
        if(style==2){if(sweep>0)fill(g,x,y+10,x+sweep,y+12,hi);return;}
        if(style==3&&sweep>0){rounded(g,x-2,y-2,x+sweep+2,y+11,3,(Math.min(70,hi>>>24)<<24)|(hi&0xffffff));}
        if(style==6)sweep=Math.min(width,completed+(sw.fraction()>0?lyricWidth(sw.current()):0));
        if(sweep<=0)return;
        if(style==5){int segments=Math.min(10,Math.max(1,sweep/5));for(int k=0;k<segments;k++){int xx=x+k*sweep/segments,rr=x+(k+1)*sweep/segments;clip(g,xx,y-2,rr,y+12);int col=(hi&0xff000000)|(mixColor(hi,lyricInk(7,opacity),(k+.5f)/segments)&0xffffff);lyricText(g,value,x,y,col,false);unclip(g);}return;}
        clip(g,x,y-2,x+sweep,y+12);
        if(ls().glow()&&(style==4||lyricDisplay.glow())){int glow=lyricInk(6,Math.min(40,opacity));lyricText(g,value,x-1,y,glow,false);lyricText(g,value,x+1,y,glow,false);if(style==4)lyricText(g,value,x,y-1,glow,false);}
        lyricText(g,value,x,y,hi,false);unclip(g);if(lyricDisplay.animate()&&style==0&&sweep<width&&sw.fraction()>0&&sw.fraction()<1){clip(g,x+sweep,y-2,x+Math.min(width,sweep+2),y+12);lyricText(g,value,x,y,((hi>>>24)/3<<24)|(hi&0xffffff),false);unclip(g);}
    }
    private void drawLyricFragments(GuiGraphicsExtractor g,List<io.github.katsuraz.shatsu.lyrics.LrcLyrics.Line> lines,int active,int start,int end){
        if(!ls().cinematic()||ls().layout()==2||!ls().fragments()||ls().fragmentOpacity()==0||active<0||right-left<220||end-start<55)return;
        int count=Math.min(ls().fragmentCount(),lyricDisplay.lightweight()||lyricDisplay.extras().budget().reduced()?2:6);double time=menuAnimations()?atmosphereTime:0;
        for(int i=0;i<count;i++){int index=active+(i%2==0?-1:1)*(1+i/2);if(index<0||index>=lines.size())continue;String original=lines.get(index).text();if(original.isBlank())continue;
            String[] words=original.strip().split("\\s+");StringBuilder frag=new StringBuilder();for(int n=0;n<Math.min(4,words.length);n++){if(n>0)frag.append(' ');frag.append(words[n]);}
            float scale=1.15f+ls().fragmentSize()/100f*1.65f;int ink=lyricInk(4,Math.round(ls().fragmentOpacity()*ls().overlayOpacity()/100f));if((ink>>>24)<4)continue;
            boolean onLeft=ls().placement()==1||ls().placement()!=2&&i%2==0;int w=(int)(lyricWidth(frag.toString())*scale);
            int x=onLeft?left+14:right-14-w;if(ls().placement()==3&&i%3==2)x=center()-w/2;
            int yy=start+12+(end-start-28)*(i+1)/(count+1);
            if(ls().motion()!=0&&menuAnimations()){if(ls().motion()==2){x+=(int)((atmosphereMouseX-center())*.035);yy+=(int)((atmosphereMouseY-(top+bottom)/2)*.025);}else if(ls().motion()==1){x+=(int)(6*Math.sin(time*.75+i));yy+=(int)(3*Math.cos(time*.5+i));}else scale*=1+.035f*(float)Math.sin(time*2+i);}
            var c=lyricComponent(frag.toString());var pose=g.pose();pose.pushMatrix();pose.translate(x,yy);pose.scale(scale,scale);g.text(font,c,0,0,ink,false);pose.popMatrix();
        }
    }
    private void drawLyrics(GuiGraphicsExtractor g,int mx,int my,PlaybackCoordinator.View view){
        var s=view.snapshot();var l=lyrics.displayView(lyricDisplay.lyricsBox().variant());int cx=center();renderedLyricView=null;
        if(!lyricAppearance)text(g,font,trim(s==null||s.track()==null?"LYRICS":s.track().title(),right-left-90),left+14,top+36,0xffefe0ff,true);
        if(!cleanChrome()&&!lyricAppearance)button(g,right-70,top+31,right-12,top+46,"Playing",mx,my,true);
        if(lyricAppearance){rounded(g,left+12,top+31,right-110,top+46,4,0xff302b3a);button(g,right-106,top+31,right-61,top+46,"Undo",mx,my,!undoSettings.isEmpty());button(g,right-58,top+31,right-12,top+46,"Clear",mx,my,!settingsTerm.isBlank());drawLyricAppearance(g,mx,my);return;}
        if(versionPicker){drawVersions(g,mx,my,s);return;}
        button(g,right-68,top+47,right-12,top+61,"Style",mx,my,true);
        button(g,right-126,top+47,right-72,top+61,"Versions",mx,my,s!=null&&s.track()!=null);if(right-left>=340)button(g,right-179,top+47,right-130,top+61,"HUD",mx,my,true);if(right-left>=410)button(g,right-238,top+47,right-183,top+61,"Saved",mx,my,true);
        boolean same=s!=null&&s.track()!=null&&l.trackKey().equals(io.github.katsuraz.shatsu.lyrics.LyricsService.key(s.track()));
        String status=!same?"Waiting for music":switch(l.state()){
            case SYNCED->l.source()+" • "+(io.github.katsuraz.shatsu.lyrics.LrcLyrics.hasWordSync(l.lines())?"Word sync":"Estimated karaoke");case PLAIN->l.source()+" • Unsynchronized";case LOADING->"Finding matching lyrics…";case INSTRUMENTAL->"Instrumental track";case NOT_FOUND->"No matching lyrics";case ERROR->l.source().equals("Invalid local LRC")?"Invalid local LRC":"Lyrics service unavailable";default->"Waiting for music";};
        if(same&&lyricDisplay.lyricsBox().variant()!=0&&l==lyrics.view())status=lyricDisplay.lyricsBox().variantName()+" unavailable • original";
        text(g,font,trim(notice.startsWith("config/shatsu_music/lyrics/")?notice:status,right-left-(right-left>=410?256:right-left>=340?197:145)),left+14,top+49,0xffc1a9d8,false);
        int step=ls().cinematic()?ls().spacing():17,start=top+64,end=bottom-32;int lyricLeft=left+10,lyricRight=right-10;renderedLyricLeft=left+12;
        if(ls().layout()==4&&s!=null&&s.track()!=null&&right-left>=420&&end-start>=75){
            int artSize=Math.min(116,Math.min((right-left)/3-16,Math.max(42,end-start-35))),ax=left+17,ay=start+4;
            int ar=left+Math.min((right-left)/3,artSize+28);if(ar-ax>=artSize){rounded(g,left+10,start,ar,end,6,mixColor(menuBackground(),accent,.15f));if(!cover(g,displayedArt,ax,ay,artSize))musicGlyph(g,ax+artSize/2,ay+artSize/2,24,accent);
                if(ay+artSize+15<end)text(g,font,trim(s.track().title(),ar-ax-5),ax,ay+artSize+7,0xfff8f3fa,true);
                if(ay+artSize+27<end)text(g,font,trim(s.track().artist(),ar-ax-5),ax,ay+artSize+19,0xffd5cadf,false);
                lyricLeft=ar+5;renderedLyricLeft=lyricLeft+2;cx=(lyricLeft+lyricRight)/2;}}
        int count=Math.max(0,(end-start)/step);renderedLyricStep=step;
        if(same&&l.state()==io.github.katsuraz.shatsu.lyrics.LyricsService.State.SYNCED&&count>0){
            long position=Math.max(0,view.estimatedPositionMs()+lyrics.offset(lyricDisplay.offset()));
            int active=io.github.katsuraz.shatsu.lyrics.LrcLyrics.active(l.lines(),position);boolean gap=io.github.katsuraz.shatsu.lyrics.LrcLyrics.instrumentalGap(l.lines(),active,position);
            int focus=ls().anchor()==1?count/3:ls().anchor()==2?count*2/3:count/2;double origin=lyricMotion.update(l,active,l.lines().size(),count,scrollDt,lyricDisplay.animate(),focus);
            int from=(int)Math.floor(origin),pixel=(int)Math.round((origin-from)*step);
            renderedLyricView=l;renderedLyricGeneration=s.generation();renderedLyricFirst=from;renderedLyricPixel=pixel;renderedLyricCount=Math.min(l.lines().size()-from,count+(pixel>0?1:0));
            clip(g,lyricLeft,start,lyricRight,bottom-32);
            if(!gap&&ls().layout()!=4)drawLyricFragments(g,l.lines(),active,start,end);
            for(int i=0;i<renderedLyricCount;i++){
                int idx=from+i,y=start+i*step-pixel+(step-13)/2;String line=l.lines().get(idx).text();int distance=Math.abs(idx-active);if(ls().layout()==2&&distance>1)continue;
                if(idx==active&&!gap&&ls().separator()){int a=Math.round(ls().overlayOpacity()*.55f);rounded(g,lyricLeft+2,y-3,lyricRight-2,y+13,4,(a<<24)|(lyricInk(3,100)&0xffffff));}
                else if(!line.isBlank()&&inside(mx,my,lyricLeft+2,y-2,lyricRight-2,y+13)&&my>=start&&my<bottom-32)fill(g,lyricLeft+2,y-2,lyricRight-2,y+13,0x224b3c61);
                int available=Math.max(1,lyricRight-lyricLeft-10),pixels=lyricWidth(line);boolean over=pixels>available;int tx=over?lyricLeft+5:cx-pixels/2;if(over&&menuAnimations())tx-=marquee.offset(line,pixels,available,true);else if(over){line=lyricTrim(line,available);tx=cx-lyricWidth(line)/2;}if(bookmarks.contains(s.track(),Math.max(0,l.lines().get(idx).atMs()-lyrics.offset(lyricDisplay.offset()))))iconGlyph(g,"favorite-filled",right-23,y+5,accent);
                if(over)clip(g,lyricLeft+5,y-3,lyricRight-5,y+14);try{if(idx==active&&!gap)lyricHighlight(g,line,tx,y,l.lines(),idx,position);
                else{int opacity=ls().overlayOpacity();if(ls().layout()==1)opacity=(int)(opacity*Math.max(.25,1-distance*.12));else if(ls().layout()==3||ls().layout()==4)opacity=(int)(opacity*Math.max(.65,1-distance*.055));lyricText(g,line,tx,y,lyricInk(idx<active?2:1,opacity),false);}}finally{if(over)unclip(g);}
            }
            unclip(g);
            if(gap){int cy=(start+end)/2;rounded(g,cx-55,cy-13,cx+55,cy+17,5,0xe5000000|(menuBackground()&0xffffff));LyricWaiting.draw(g,cx,cy-4,accent,menuAnimations());String label=active<0?"Intro":"Instrumental";text(g,font,label,cx-textWidth(label)/2,cy+5,0xffe0d4ee,false);}
        }else if(same&&l.state()==io.github.katsuraz.shatsu.lyrics.LyricsService.State.PLAIN&&count>0){
            count=io.github.katsuraz.shatsu.core.SettingsStudio.visibleRows(end-start,17);plainScroll.animate(l.plain().size(),count,scrollDt);if(!menuAnimations())plainScroll.snap();int from=plainScroll.visualFirst(),pixel=plainScroll.pixelOffset(17);
            scrollBar(g,plainScroll,l.plain().size(),count,start,bottom-32);
            clip(g,lyricLeft,start,lyricRight,bottom-32);
            for(int i=0;i<count+(pixel>0?1:0)&&from+i<l.plain().size();i++){
                String line=l.plain().get(from+i);int yy=start+i*17-pixel,available=lyricRight-lyricLeft-10,pixels=lyricWidth(line);if(pixels>available&&menuAnimations()){clip(g,lyricLeft+5,yy-2,lyricRight-5,yy+12);try{lyricText(g,line,lyricLeft+5-marquee.offset(line,pixels,available,true),yy,lyricInk(0,ls().overlayOpacity()),false);}finally{unclip(g);}}else{line=lyricTrim(line,available);lyricText(g,line,cx-lyricWidth(line)/2,yy,lyricInk(0,ls().overlayOpacity()),false);}
            }
            unclip(g);
        }
        if(s!=null&&s.track()!=null&&(!same||l.state()!=io.github.katsuraz.shatsu.lyrics.LyricsService.State.SYNCED&&l.state()!=io.github.katsuraz.shatsu.lyrics.LyricsService.State.PLAIN)){String label=LyricWaiting.label(l,same,-1,true);int cy=(start+end)/2;if(LyricWaiting.animated(label))LyricWaiting.draw(g,cx,cy-8,accent,menuAnimations());text(g,font,label,cx-textWidth(label)/2,cy+5,0xffd9c4eb,false);}
        int y=bottom-27;
        boolean plain=same&&l.state()==io.github.katsuraz.shatsu.lyrics.LyricsService.State.PLAIN;
        if(!plain){button(g,left+12,y,left+45,y+18,"-0.1",mx,my,true);
        button(g,left+49,y,left+82,y+18,"+0.1",mx,my,true);}
        String offset=plain?"Scroll lyrics":String.format(java.util.Locale.ROOT,"%+.1fs",lyrics.offset(lyricDisplay.offset())/1000.0);
        if(right-left>=440)button(g,left+87,y,left+177,y+18,lyricDisplay.lyricsBox().variantName(),mx,my,true);
        text(g,font,offset,center()-textWidth(offset)/2,y+5,0xffd9c4eb,false);
        button(g,right-60,y,right-12,y+18,"Retry",mx,my,true);
        if(s!=null&&s.track()!=null&&right-left>=340)button(g,right-124,y,right-64,y+18,"Edit LRC",mx,my,true);
    }
    private void openBookmarks(){minecraft.gui.setScreen(new BookmarkScreen(this,bookmarks,m->{var snap=playback.view().snapshot();if(snap!=null&&snap.track()!=null&&snap.track().id().equals(m.track().id())&&snap.capabilities().contains(Capability.SEEK)){stats.cancelResume();playback.command(Command.seek(m.position()));}else{playTrack(m.track().id(),m.track().title());stats.armResume(new io.github.katsuraz.shatsu.core.ListeningStats.Resume(m.track(),m.position()),System.nanoTime());}}));}
    private boolean clickLyrics(double x,double y){
        if(!cleanChrome()&&!lyricAppearance&&inside(x,y,right-70,top+31,right-12,top+46)){setTab(true);return true;}
        if(lyricAppearance)return clickLyricAppearance(x,y);
        if(versionPicker)return clickVersions(x,y);if(right-left>=410&&inside(x,y,right-238,top+47,right-183,top+61)){openBookmarks();return true;}if(right-left>=340&&inside(x,y,right-179,top+47,right-130,top+61)){openHudLooks();return true;}
        if(inside(x,y,right-126,top+47,right-72,top+61)){var s=playback.view().snapshot();if(s!=null&&s.track()!=null){versionPicker=true;versionScroll.reset();shownVersions=List.of();lyrics.findVersions(s.track());}return true;}
        if(inside(x,y,right-68,top+47,right-12,top+61)){lyricAppearance=true;styleTab=4;lyricAdvanced=false;styleScroll.reset();return true;}
        int row=bottom-27;
        if(renderedLyricView!=null&&inside(x,y,renderedLyricLeft,top+64,right-12,bottom-32)){
            var v=playback.view();var s=v.snapshot();int slot=(int)Math.floor((y-(top+64)+renderedLyricPixel)/renderedLyricStep);
            if(slot>=0&&slot<renderedLyricCount&&s!=null&&s.track()!=null&&s.generation()==renderedLyricGeneration&&lyrics.displayView(lyricDisplay.lyricsBox().variant())==renderedLyricView&&renderedLyricView.trackKey().equals(io.github.katsuraz.shatsu.lyrics.LyricsService.key(s.track()))&&s.capabilities().contains(Capability.SEEK)){
                int idx=renderedLyricFirst+slot;if(ls().overlayOpacity()==0||ls().layout()==2&&Math.abs(idx-io.github.katsuraz.shatsu.lyrics.LrcLyrics.active(renderedLyricView.lines(),Math.max(0,v.estimatedPositionMs()+lyrics.offset(lyricDisplay.offset()))))>1)return true;var line=renderedLyricView.lines().get(idx);long target=Math.max(0,line.atMs()-lyrics.offset(lyricDisplay.offset()));
                if(!line.text().isBlank()&&target<=s.track().durationMs()){stats.cancelResume();playback.command(Command.seek(target));}
            }return true;
        }
        boolean plain=lyrics.displayView(lyricDisplay.lyricsBox().variant()).state()==io.github.katsuraz.shatsu.lyrics.LyricsService.State.PLAIN;
        if(!plain&&inside(x,y,left+12,row,left+45,row+18)){var snap=playback.view().snapshot();if(snap!=null&&snap.track()!=null)lyrics.adjustOffset(snap.track(),lyricDisplay.offset(),-100);return true;}
        if(!plain&&inside(x,y,left+49,row,left+82,row+18)){var snap=playback.view().snapshot();if(snap!=null&&snap.track()!=null)lyrics.adjustOffset(snap.track(),lyricDisplay.offset(),100);return true;}
        if(right-left>=440&&inside(x,y,left+87,row,left+177,row+18)){lyricDisplay.lyricsBox().cycleVariant();lyrics.reloadVariants();lyricMotion.reset();return true;}
        if(inside(x,y,right-60,row,right-12,row+18)){lyrics.retry();return true;}
        if(right-left>=340&&inside(x,y,right-124,row,right-64,row+18)){var s=playback.view().snapshot();if(s!=null&&s.track()!=null){minecraft.gui.setScreen(new LyricEditScreen(this,playback,lyrics,lyricDisplay,s.track()));}return true;}
        return true;
    }
    private void drawVersions(GuiGraphicsExtractor g,int mx,int my,Snapshot s){
        var v=lyrics.versions();String key=s==null||s.track()==null?"":io.github.katsuraz.shatsu.lyrics.LyricsService.key(s.track());
        boolean same=key.equals(v.trackKey());shownVersionKey=same?key:"";
        var entries=same?v.entries():List.<io.github.katsuraz.shatsu.lyrics.LyricsService.Version>of();
        text(g,font,trim(same?v.message():"Track changed • reopen versions",right-left-24),left+14,top+49,0xffc1a9d8,false);
        int slots=io.github.katsuraz.shatsu.core.SettingsStudio.visibleRows(bottom-top-96,30);versionScroll.animate(entries.size(),slots,scrollDt);if(!menuAnimations())versionScroll.snap();int first=versionScroll.visualFirst();shownVersionPixel=versionScroll.pixelOffset(30);
        shownVersions=List.copyOf(entries.subList(first,Math.min(entries.size(),first+slots+(shownVersionPixel>0?1:0))));
        clip(g,left+10,top+65,right-10,bottom-31);try{for(int i=0;i<shownVersions.size();i++){
            var row=shownVersions.get(i);int y=top+65+i*30-shownVersionPixel;
            panel(g,left+12,y,right-12,y+28,inside(mx,my,left+12,y,right-12,y+28)?0xff65507a:lyricDisplay.rowSurface(0xff3a304e),lyricDisplay.rowSurface(0xff211a30));
            text(g,font,trim(row.artist()+" • "+time(row.duration()),right-left-44),left+18,y+4,0xfffaf0ff,true);
            text(g,font,trim(row.album()+" • "+row.lyrics().state().name(),right-left-44),left+18,y+16,0xffbaa9ce,false);
        }
        }finally{unclip(g);}scrollBar(g,versionScroll,entries.size(),slots,top+65,bottom-31);
        button(g,left+12,bottom-25,left+60,bottom-9,"Back",mx,my,true);
        button(g,right-80,bottom-25,right-12,bottom-9,"Auto match",mx,my,true);
    }
    private boolean clickVersions(double x,double y){
        if(inside(x,y,left+12,bottom-25,left+60,bottom-9)){versionPicker=false;return true;}
        if(inside(x,y,right-80,bottom-25,right-12,bottom-9)){lyrics.autoMatch();versionPicker=false;return true;}
        var s=playback.view().snapshot();if(s==null||s.track()==null||!shownVersionKey.equals(io.github.katsuraz.shatsu.lyrics.LyricsService.key(s.track())))return true;
        for(int i=0;i<shownVersions.size();i++){int row=top+65+i*30-shownVersionPixel;if(y>=top+65&&y<bottom-31&&inside(x,y,left+12,row,right-12,row+28)){if(lyrics.chooseVersion(shownVersionKey,shownVersions.get(i).id()))versionPicker=false;return true;}}
        return true;
    }
    private io.github.katsuraz.shatsu.core.SettingsStudio.Audio audioStudio(){return io.github.katsuraz.shatsu.core.SettingsStudio.audio(left,right,top,bottom);}
    private static final String[] AUDIO_PRESETS={"Off","Subtle","Balanced","Immersive","Cinematic"};
    private static final String[] AUDIO_DESC={"Original audio","Light ambience","Natural balance","Strong acoustics","Maximum effect"};
    private void studioChoice(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.PlayerLayout.Rect p,String label,boolean selected,int mx,int my){soundArea(p.x(),p.y(),p.right(),p.bottom());
        int bg=mixColor(menuBackground(),0xff26252d,.65f);boolean hover=p.contains(mx,my);float hoverEase=motion.hover("studio:"+label+":"+p.x()+":"+p.y(),hover);int c=selected?mixColor(bg,accent,.34f):mixColor(bg,accent,.16f*hoverEase);
        rounded(g,p.x(),p.y(),p.right(),p.bottom(),4,c);if(selected)rounded(g,p.x()+3,p.bottom()-3,p.right()-3,p.bottom()-1,1,accent);
        String name=trim(label,Math.max(1,p.width()-6));text(g,font,name,io.github.katsuraz.shatsu.core.PlayerLayout.centered(p.x(),p.right(),textWidth(name)),(p.y()+p.bottom()-9)/2,chromeStyle().buttonText(c,true),false);tip(label,p.x(),p.y(),p.right(),p.bottom(),mx,my);
    }
    private void studioSubtab(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.PlayerLayout.Rect p,String label,boolean selected,int mx,int my){
        boolean hover=p.contains(mx,my);
        String name=trim(label,p.width()-8);int tw=textWidth(name),cx=p.x()+p.width()/2;
        float hoverEase=motion.hover("nested:"+label+":"+p.x()+":"+p.y(),hover);if(hoverEase>.01f&&!selected)rounded(g,p.x()+2,p.y()+1,p.right()-2,p.bottom()-1,3,mixColor(menuBackground(),accent,.11f*hoverEase));
        text(g,font,name,cx-tw/2,(p.y()+p.bottom()-9)/2,selected?chromeStyle().accentText():chromeStyle().mutedText(),false);
        if(selected){int half=Math.max(4,Math.min(tw/2,17));rounded(g,cx-half,p.bottom()-2,cx+half,p.bottom(),1,accent);}
        tip(label,p.x(),p.y(),p.right(),p.bottom(),mx,my);
    }
    private void drawAudio(GuiGraphicsExtractor g,int mx,int my){
        var l=audioStudio();int x=l.left(),r=l.right(),y=l.top(),bg=mixColor(menuBackground(),0xff1c1c24,.7f);var panelStyle=MenuStyle.of(bg,accent,0xfff4edf8);
        text(g,font,diagnostics?"Audio diagnostics":"Immersive audio",x,y+4,chromeStyle().primaryText(),true);
        studioChoice(g,l.diagnostics(),diagnostics?"Back":"Diagnostics",diagnostics,mx,my);
        if(diagnostics){
            long now=System.nanoTime();if(now-lastDiagnostics>500_000_000L){lastDiagnostics=now;var rt=Runtime.getRuntime();diagnosticSummary="JVM heap "+((rt.totalMemory()-rt.freeMemory())/1048576)+" MiB / "+(rt.maxMemory()/1048576)+" MiB";}
            var s=playback.view().snapshot();var f=protection.view();String[] rows={diagnosticSummary,"MCEF: "+(usable()?"present":"missing"),"Playback: "+(s==null?"idle":s.status()),"Command: "+playback.view().result().outcome(),"Filter: "+f.state()+" • "+f.removedFields()+" fields","Lyrics: "+lyrics.displayView(lyricDisplay.lyricsBox().variant()).state(),acoustics.sourceStatus(),"Audio: "+acoustics.status()};
            for(int i=0;i<rows.length&&y+23+i*15<bottom-12;i++){int yy=y+22+i*15;if(i%2==0)rounded(g,x,yy,r,yy+14,3,bg);text(g,font,trim(rows[i],r-x-12),x+6,yy+3,panelStyle.secondaryText(),false);tip(rows[i],x,yy,r,yy+14,mx,my);}return;
        }
        text(g,font,trim("Sound Physics • "+AUDIO_DESC[acoustics.preset().ordinal()],r-x),x,y+21,chromeStyle().secondaryText(),false);
        for(int i=0;i<AUDIO_PRESETS.length;i++){var p=l.preset(i);if(p.bottom()<=l.bottom())studioChoice(g,p,AUDIO_PRESETS[i],acoustics.preset().ordinal()==i,mx,my);}
        text(g,font,"Audio processing",x,y+69,chromeStyle().primaryText(),true);
        for(int i=0;i<2;i++){var p=l.route(i);if(p.bottom()<=l.bottom())studioChoice(g,p,i==0?"Full + media":"Reverb only",acoustics.mediaCompatibility()==(i==1),mx,my);}
        var env=l.environment();if(env.bottom()-env.y()<18)return;
        rounded(g,env.x(),env.y(),env.right(),env.bottom(),6,bg);int ey=env.y(),ex=env.x()+8,er=env.right()-8;
        String environment=acoustics.worldActive()?switch(acoustics.environment()){case OPEN->"Open air";case SHELTERED->"Sheltered";case UNDERWATER->"Underwater";}:"No active world";
        text(g,font,trim(environment,er-ex),ex,ey+6,panelStyle.primaryText(),true);
        if(env.bottom()-ey<36){tip(acoustics.status(),ex,ey,er,env.bottom(),mx,my);return;}
        String source=acoustics.sourceStatus(),route=acoustics.routeStatus();text(g,font,trim(source,er-ex),ex,ey+20,panelStyle.secondaryText(),false);tip(source,ex,ey+17,er,ey+30,mx,my);
        if(env.bottom()-ey>=49){text(g,font,trim(route,er-ex),ex,ey+34,panelStyle.secondaryText(),false);tip(route,ex,ey+31,er,ey+45,mx,my);}
        var data=acoustics.effectivePhysics();if(data==null||env.bottom()-ey<86)return;
        float[] bands=data.coefficients();boolean measured=acoustics.physics()!=null;
        int barY=ey+53,barBottom=Math.min(env.bottom()-15,barY+40),bw=Math.max(1,(er-ex-15)/4);
        for(int i=0;i<4;i++){int bx=ex+i*(bw+5),height=Math.round((barBottom-barY)*Math.max(0,Math.min(1,bands[i])));rounded(g,bx,barY,bx+bw,barBottom,3,0xff383440);if(height>0)rounded(g,bx,barBottom-height,bx+bw,barBottom,2,accent);tip("Reverb band "+(i+1)+": "+Math.round(bands[i]*100)+"%",bx,barY,bx+bw,barBottom,mx,my);}
        text(g,font,measured?"Measured reverb coefficients":"Estimated reverb coefficients",ex,barBottom+4,panelStyle.mutedText(),false);
    }
    private boolean clickAudio(double x,double y){
        var l=audioStudio();if(l.diagnostics().contains(x,y)){diagnostics=!diagnostics;return true;}if(diagnostics)return true;
        for(int i=0;i<5;i++)if(l.preset(i).bottom()<=l.bottom()&&l.preset(i).contains(x,y)){var selected=io.github.katsuraz.shatsu.audio.AcousticProfile.Preset.values()[i];if(acoustics.preset()!=selected)acoustics.set(selected);return true;}
        for(int i=0;i<2;i++)if(l.route(i).bottom()<=l.bottom()&&l.route(i).contains(x,y)){if(acoustics.mediaCompatibility()!=(i==1))acoustics.toggleRoute();return true;}return true;
    }
    private static final int[] LYRIC_ADVANCED={79,45,47,48,49,51,52,53,54,55,1,2,3,57,58,59,60,61,62,63,64,65,66,67};
    private static final int[] RGB_ADVANCED={80,14,15,16,17,18,19,20,21,27,28,37,38,40};
    private int studioItem(int row){return searchingSettings()?matches[row]:styleTab==10?albumRows()[row]:styleTab==3?hudRows()[row]:styleTab==4&&lyricAdvanced?LYRIC_ADVANCED[row]:styleTab==1&&rgbAdvanced?RGB_ADVANCED[row]:STYLE_GROUPS[styleTab][row];}
    private String itemLabel(int i){if(i>=200)return switch(i){case 200->"Color style";case 201->"Lyrics background transparency";case 202->"Layout & placement";case 203->"Active lyrics";case 204->"Other lyrics";case 205->"Highlight";case 206->"Karaoke";case 207->"Gradient end";case 208->"Background color";case 209->"Reset custom colors";case 210->"HUD width";case 211->"Visible lines";case 212->"Text size";case 213->"Song title";case 214->"Cover art";case 215->"Smooth lyrics";case 216->"Keep lyrics with F1";case 217->"Lyrics language";case 218->"Mini player layout";case 219->"Missing lyrics display";case 220->"Album Sync";case 221->"Minecraft color source";case 222->"Theme intensity";case 223->"Theme opacity";case 224->"Menu backgrounds";case 225->"Button accents";case 226->"Use Shatsu without album";case 227->"Restore vanilla";case 228->"Custom red";case 229->"Custom green";case 230->"Custom blue";case 231->"Inventory & containers";case 232->"Hotbar accents";case 233->"Chat backgrounds";case 234->"Scoreboard sidebar";case 235->"Player list background";case 236->"Boss bar background";default->"HUD";};return i>=100?io.github.katsuraz.shatsu.lyrics.LyricDisplay.fontName(i-100):STUDIO_LABELS[i];}
    private String itemHelp(int i){if(i>=220&&i<=236)return switch(i){case 220->"Optional vanilla pause/options visual theme; off by default";case 221->"Follow current cover, Shatsu, custom RGB or vanilla";case 222->"Strength of decorative accents";case 223->"Opacity of menu tint and outlines";case 224->"Color wash behind vanilla menu content";case 225->"Decorative borders on supported vanilla controls";case 226->"Otherwise restore vanilla if artwork is missing";case 227->"Disable and reset Minecraft UI styling";case 231->"Tint supported vanilla container textures before items and text";case 232->"Decorative hotbar and selection, not status bars";case 233->"Tint neutral chat backdrop; preserve message colors and fade";case 234->"Tint only the neutral scoreboard sidebar";case 235->"Tint only the neutral player-list panel";case 236->"Tint only the boss-bar background, not its progress";default->"Custom RGB source only";};if(i>=200)return i==219?"Lyrics HUD only: when timed lyrics are unavailable":i==202?"Drag either HUD; corner resizes; choose sample or live preview":i==201?"Background only, independent of text and artwork":i==200?"Follow menu, adapt to album artwork or customize":"HUD appearance";return i>=100?"Select this typeface":STUDIO_HELP[i];}
    private static final String[] STUDIO_LABELS={"Preset","Lyric highlight","Lyric glow","Next lyric","Mini player","Theme","Performance","Position","Size","Mini player transparency","Surface","Motion","Mini artwork","Artwork size","Accent palette","Background palette","Accent red","Accent green","Accent blue","Background red","Background green","Background blue","Reset colors","List density","Row artwork","Glass opacity","Font","Transparency","Gloss intensity","Particle style","Quality","Particle density","Particle speed","Adaptive font","Adaptive text","Color picker","Background gradient","Gradient angle","Animated gradient","Text shadow","Text color","Reset text","Play on startup","Wait for world","Resume position","Overlay layout","Highlight style","Focus anchor","Fragment motion","Line spacing","Lyric opacity","Fragment opacity","Fragment size","Fragment count","Fragments","Fragment placement","Focus separator","Lyric font","Lyric shadow","Active color","Upcoming color","Passed color","Highlight color","Fragment color","Shadow color","Glow color","Gradient color","Reset lyric colors","Festive theme","Decoration opacity","Decoration size","Decoration speed","Fairy lights","Illustrated objects","Lyric glow","Festive particles","Lyrics HUD","HUD editor","Lyric colors","More lyric settings","Fine RGB controls","Custom theme library","Load profile","Song notifications","Pause on disconnect","Smart shuffle","Artwork style","Ambient listening","Quick setup","Adaptive performance","Saved lyric moments","Context playlists","Album theme","Menu size","Export profile","Import profile","About / Updates","Blurred artwork","Visualizer style","Reactive accents"};
    private static final String[] STUDIO_HELP={"","Highlight color in lyrics","Soft highlight effect","Show upcoming lyric","Show player in the world","","Render quality and effects","Screen corner","Player scale","Player transparency","Modern, matte, outline or glass","Animation speed and reduced motion","Cover visibility","Cover scale","Choose a color preset","Choose a background preset","Red channel","Green channel","Blue channel","Red channel","Green channel","Blue channel","Restore theme colors","Spacing of music rows","Cover art in lists","Transparency for glass surfaces","Menu typeface","0 opaque • 100 clear","Reflective edge strength","Seasonal ambient particles","Particle budget","Number of particles","Movement speed","Match theme typography","Readable artwork-aware text","Pick any color visually","Two-color background","Direction of gradient","Slow moving light","None / soft / outline / glow","Open color studio","Use default text","Restore last song automatically","Start only after joining world","Continue saved song position","Classic, immersive, focus or hybrid","Word timing and visual treatment","Position of active line","Movement of background words","Distance between lyric rows","Independent lyrics opacity","Background fragment visibility","Decorative lyric text scale","Maximum floating fragments","Show background lyric fragments","Left, right or surround","Highlight the current row","Independent lyric typeface","Soft text shadow","Choose active line color","Choose upcoming line color","Choose passed line color","Choose timed word color","Choose faded fragment color","Choose text shadow color","Choose glow color","Choose gradient endpoint","Restore default lyric palette","Menu-only illustrated seasonal theme","Visibility of festive decorations","Size of menu ornaments","Animation speed of ornaments","Animated border lights","Snowmen, trees and other objects","Enable lyric highlight glow","Seasonal particles match festive theme","Show small synchronized box while playing","Drag, resize and customize your HUD","Choose individual lyric colors in one picker","Advanced menu lyric layout and effects","Optional precise channel adjustment","Save current settings to a portable JSON slot","Load a saved settings profile","Show a small song-change toast","Pause when leaving a world or server","Prefer songs not played recently","Album art style in ambient view","Distraction-free player","Choose a ready-made setup","Reduce decorative effects when menu frame time is high","Right-click a timed lyric to bookmark it; play saved moments here","Assign local playlists to a world, biome or activity","Match menu colors and gradient to the current cover","Compact, normal or large floating window","Write profiles/export.json for sharing","Copy a profile to profiles/import.json, then apply","Check compatible Shatsu releases and official download links","Use a softened album cover behind menus, disabled in lightweight mode","Choose a layout using measured audio frequency bands","Subtle accent glow driven by measured audio, disabled in reduced motion"};
    private String studioValue(int i){if(i>=220&&i<=236){var a=lyricDisplay.albumSync();return switch(i){case 220->a.enabled()?"ON":"OFF";case 221->a.sourceName();case 222->a.intensity()+"%";case 223->a.opacity()+"%";case 224->a.menus()?"ON":"OFF";case 225->a.widgets()?"ON":"OFF";case 226->a.fallback()?"ON":"OFF";case 227->"Reset";case 231->a.containers()?"ON":"OFF";case 232->a.hotbar()?"ON":"OFF";case 233->a.chat()?"ON":"OFF";case 234->a.scoreboard()?"ON":"OFF";case 235->a.playerList()?"ON":"OFF";case 236->a.bossBar()?"ON":"OFF";default->Integer.toString(a.channel(i-228));};}if(i>=200){var ap=lyricDisplay.lyricsBox().appearance();return switch(i){case 200->ap.colorModeName();case 201->lyricDisplay.lyricsBox().backgroundTransparency()+"%";case 202->"Edit placement";case 209->"Reset";case 210->""+lyricDisplay.lyricsBox().width();case 211->""+lyricDisplay.lyricsBox().rows();case 212->lyricDisplay.lyricsBox().scale()+"%";case 213->lyricDisplay.lyricsBox().title()?"ON":"OFF";case 214->lyricDisplay.lyricsBox().artwork()?"ON":"OFF";case 215->lyricDisplay.lyricsBox().smooth()?"ON":"OFF";case 216->lyricDisplay.lyricsBox().showWhenHidden()?"ON":"OFF";case 217->lyricDisplay.lyricsBox().variantName();case 218->lyricDisplay.extras().miniLayoutName();case 219->lyricDisplay.lyricsBox().fallbackName();default->"Pick color";};}return switch(i){
        case 1->lyricDisplay.colorName();case 2->lyricDisplay.glowConfigured()?"ON":"OFF";case 3->lyricDisplay.nextLine()?"ON":"OFF";case 4->lyricDisplay.miniPlayer()?"ON":"OFF";case 6->lyricDisplay.performanceName();case 7->lyricDisplay.miniCornerName();case 8->lyricDisplay.miniSizeName();case 9->lyricDisplay.miniOpacityName();case 10->lyricDisplay.finishName();case 11->lyricDisplay.motionName();case 12->lyricDisplay.miniArtName();case 13->lyricDisplay.artSizeName();case 14->lyricDisplay.accentName();case 15->lyricDisplay.backgroundName();case 22->"Restore";case 23->lyricDisplay.densityName();case 24->lyricDisplay.artworkVisibilityName();case 25->lyricDisplay.panelOpacityName();case 26->lyricDisplay.fontName();case 29->io.github.katsuraz.shatsu.lyrics.Atmosphere.PARTICLES[lyricDisplay.atmosphere().particles()];case 30->io.github.katsuraz.shatsu.lyrics.Atmosphere.QUALITY[lyricDisplay.atmosphere().quality()];case 33->lyricDisplay.atmosphere().adaptiveFont()?"ON":"OFF";case 34->lyricDisplay.atmosphere().adaptiveColor()?"ON":"OFF";case 35,40->"Open picker";case 36->lyricDisplay.atmosphere().gradient()?"ON":"OFF";case 38->lyricDisplay.atmosphere().animateGradient()?"ON":"OFF";case 39->new String[]{"Default","Soft","Outline","Glow"}[lyricDisplay.atmosphere().shadow()];case 41->"Restore";case 42->lyricDisplay.atmosphere().startup()?"ON":"OFF";case 43->lyricDisplay.atmosphere().worldOnly()?"ON":"OFF";case 44->lyricDisplay.atmosphere().resumePosition()?"ON":"OFF";case 45->io.github.katsuraz.shatsu.lyrics.LyricStudio.LAYOUTS[ls().layout()];case 46->io.github.katsuraz.shatsu.lyrics.LyricStudio.HIGHLIGHTS[ls().highlight()];case 47->io.github.katsuraz.shatsu.lyrics.LyricStudio.ANCHORS[ls().anchor()];case 48->io.github.katsuraz.shatsu.lyrics.LyricStudio.MOTIONS[ls().motion()];case 54->ls().fragments()?"ON":"OFF";case 55->io.github.katsuraz.shatsu.lyrics.LyricStudio.FRAGMENTS[ls().placement()];case 56->ls().separator()?"ON":"OFF";case 57->ls().independentFont()?io.github.katsuraz.shatsu.lyrics.LyricDisplay.fontName(ls().font(0)):"Follow menu";case 58->ls().shadow()?"ON":"OFF";case 59,60,61,62,63,64,65,66->"Pick color";case 67->"Restore";case 68->io.github.katsuraz.shatsu.lyrics.LyricStudio.FESTIVALS[ls().festival()];case 72->ls().lights()?"ON":"OFF";case 73->ls().objects()?"ON":"OFF";case 74->ls().glow()?"ON":"OFF";case 75->ls().festiveParticles()?"ON":"OFF";case 76->lyricDisplay.lyricsBox().enabled()?"ON":"OFF";case 77->"Open editor";case 78->"Edit palette";case 79->lyricAdvanced?"Basic settings":"Advanced";case 80->rgbAdvanced?"Basic colors":"Fine controls";case 81->"Open library";case 82->"Choose slot";case 83->lyricDisplay.extras().songToast()?"ON":"OFF";case 84->lyricDisplay.extras().pauseOnLeave()?"ON":"OFF";case 85->lyricDisplay.extras().smartShuffle()?"ON":"OFF";case 86->io.github.katsuraz.shatsu.lyrics.PlayerExtras.ART[lyricDisplay.extras().artworkStyle()];case 87->"Open player";case 88->"Choose preset";case 89->lyricDisplay.extras().autoQuality()?"ON":"OFF";case 90->"Open saved";case 91->"Configure";case 92->lyricDisplay.atmosphere().albumTheme()?"ON":"OFF";case 93->lyricDisplay.atmosphere().menuSizeName();case 94->"Export";case 95->"Import";case 96->"Open";case 97->lyricDisplay.extras().blurredArtwork()?"ON":"OFF";case 98->io.github.katsuraz.shatsu.lyrics.PlayerExtras.VISUALIZERS[lyricDisplay.extras().visualizer()];case 99->lyricDisplay.extras().reactiveAccents()?"ON":"OFF";default->"";};}
    private void themeMock(GuiGraphicsExtractor g,int x,int y,int r,int b,int bg,int ac){
        if(r-x<14||b-y<12)return;rounded(g,x,y,r,b,4,bg);int w=r-x,h=b-y,side=Math.max(5,w/5),gap=3;int surface=mixColor(bg,0xff88818f,.15f);
        rounded(g,x+3,y+3,r-3,y+Math.max(5,h/6),2,surface);
        int yy=y+Math.max(7,h/6+2),end=b-Math.max(5,h/5);
        if(end>yy){rounded(g,x+3,yy,x+side,end,2,surface);rounded(g,x+side+gap,yy,r-3,end,2,surface);int xx=x+side+gap+3,sz=Math.max(3,Math.min((end-yy)-4,(r-xx-9)/2));if(sz>2){rounded(g,xx,yy+2,xx+sz,yy+2+sz,2,ac);fill(g,xx+sz+3,yy+3,r-6,yy+5,0xffb5acbc);}}
        int cy=b-Math.max(3,h/10);rounded(g,x+4,cy-2,r-4,cy+2,1,surface);rounded(g,(x+r)/2-3,cy-3,(x+r)/2+4,cy+4,3,ac);
    }
    private void drawStudioPreview(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.SettingsStudio.Appearance s){
        if(!s.preview())return;int x=s.previewLeft(),r=s.previewRight(),y=s.contentTop(),b=s.contentBottom(),bg=menuBackground(),ac=lyricDisplay.themeAccent(accent),previewBg=mixColor(bg,0xff292831,.6f);var previewStyle=MenuStyle.of(previewBg,ac,0xfff5eef9);
        rounded(g,x,y,r,b,6,previewBg);text(g,font,"Live preview",x+8,y+8,previewStyle.primaryText(),true);
        int previewHeight=Math.min(112,Math.max(45,b-y-28));
        if(styleTab==10){drawAlbumSyncPreview(g,x+8,y+24,r-8,b-6);return;}
        if((styleTab==1||styleTab==3)&&previewHeight>=48){
            var ap=lyricDisplay.lyricsBox().appearance();int l=x+8,rr=r-8,py=y+23,miniY=py+Math.min(46,Math.max(0,previewHeight-29));
            var style=(java.util.function.Function<String,Component>)(v->MenuTypography.component(v,ap.font(lyricDisplay)));
            if(previewHeight>=78){MenuChrome.hudSurface(g,lyricDisplay,l,py,rr,py+42,lyricDisplay.lyricsBox().backgroundAlpha());marquee.draw(g,font,style,"Lyrics HUD",l+5,py+5,rr-l-10,ap.lyric(lyricDisplay,1,100),false,true,false);marquee.draw(g,font,style,"This is our moment",l+5,py+18,rr-l-10,ap.lyric(lyricDisplay,3,100),false,true,false);marquee.draw(g,font,style,"Next lyric",l+5,py+29,rr-l-10,ap.lyric(lyricDisplay,1,100),false,true,false);}
            else {miniY=py;marquee.draw(g,font,style,"Mini player",l+5,py-1,rr-l-10,ap.lyric(lyricDisplay,1,100),false,true,false);miniY+=11;}
            int mb=Math.min(b-3,miniY+29);if(mb-miniY>=17){MenuChrome.hudSurface(g,lyricDisplay,l,miniY,rr,mb,lyricDisplay.miniAlpha());var view=playback.view();var snap=view.snapshot();String song=snap!=null&&snap.track()!=null?snap.track().title():"Midnight Reverie",artist=snap!=null&&snap.track()!=null?snap.track().artist():"Shatsu preview";marquee.draw(g,font,style,song,l+5,miniY+3,rr-l-10,ap.lyric(lyricDisplay,0,100),false,false,menuAnimations());if(mb-miniY>=26){marquee.draw(g,font,style,artist,l+5,miniY+14,rr-l-10,ap.lyric(lyricDisplay,1,100),false,false,menuAnimations());g.fill(l+5,mb-3,rr-5,mb-2,MenuChrome.tint(ap.accent(lyricDisplay),65));long duration=snap!=null&&snap.track()!=null?snap.track().durationMs():0;double fraction=duration>0?Math.max(0,Math.min(1,view.estimatedPositionMs()/(double)duration)):.4;g.fill(l+5,mb-3,l+5+(int)Math.round((rr-l-10)*fraction),mb-2,ap.accent(lyricDisplay));}}
        }else themeMock(g,x+8,y+23,r-8,y+23+previewHeight,bg,ac);
        int yy=y+previewHeight+30;if(styleTab==6&&festival()>=2&&b-yy>=30){FestiveArt.strip(g,x+7,r-7,yy,b-4,festival(),ls(),atmosphereTime,lyricDisplay.animate());return;}if(yy+53<b){int finishBg=mixColor(bg,ac,.25f);panel(g,x+8,yy+31,r-8,yy+50,finishBg,bg);text(g,font,trim(lyricDisplay.finishName(),r-x-24),x+13,yy+36,MenuStyle.of(finishBg,ac,0xfff5effb).primaryText(),true);}if(yy+11<b)text(g,font,trim(lyricDisplay.themeName(),r-x-16),x+8,yy,previewStyle.primaryText(),true);
        if(yy+25<b){rounded(g,x+8,yy+15,x+20,yy+27,3,ac);rounded(g,x+25,yy+15,x+37,yy+27,3,bg);text(g,font,trim(lyricDisplay.fontName(),r-x-51),x+43,yy+17,previewStyle.secondaryText(),false);}
    }
    private void drawAlbumSyncPreview(GuiGraphicsExtractor g,int x,int y,int r,int b){
        if(r-x<40||b-y<80)return;
        var sync=lyricDisplay.albumSync();var p=sync.style(lyricDisplay);
        int width=r-x,menuBottom=y+34;
        rounded(g,x,y,r,menuBottom,4,0xff252525);
        if(p.background()!=0)g.fill(x+1,y+1,r-1,menuBottom-1,p.background());
        text(g,font,trim("Menu • "+(sync.enabled()?sync.sourceName():"Vanilla (off)"),width-8),x+4,y+4,0xfff0f0f0,false);
        for(int i=0;i<2;i++){int yy=y+16+i*9;
            g.fill(x+4,yy,r-4,yy+8,0xff404040);
            int edge=i==0?p.focused():p.border();if(edge!=0)g.outline(x+4,yy,r-x-8,8,edge);
        }
        int gap=4,cellWidth=(width-gap)/2,gridTop=menuBottom+5,available=b-gridTop;
        int cellHeight=Math.max(1,(available-2*gap)/3);
        drawAlbumPreviewCell(g,x,gridTop,x+cellWidth,gridTop+cellHeight,"Containers",p.container(),0);
        drawAlbumPreviewCell(g,x+cellWidth+gap,gridTop,r,gridTop+cellHeight,"Hotbar",p.hotbar(),1);
        drawAlbumPreviewCell(g,x,gridTop+cellHeight+gap,x+cellWidth,gridTop+2*cellHeight+gap,"Chat",p.chat(),2);
        drawAlbumPreviewCell(g,x+cellWidth+gap,gridTop+cellHeight+gap,r,gridTop+2*cellHeight+gap,"Scoreboard",p.scoreboard(),3);
        drawAlbumPreviewCell(g,x,gridTop+2*(cellHeight+gap),x+cellWidth,b,"Player list",p.playerList(),4);
        drawAlbumPreviewCell(g,x+cellWidth+gap,gridTop+2*(cellHeight+gap),r,b,"Boss bar",p.bossBar(),5);
    }
    private void drawAlbumPreviewCell(GuiGraphicsExtractor g,int x,int y,int r,int b,String label,int tint,int kind){
        if(r-x<12||b-y<8)return;
        int bottom=Math.max(y+1,b-10);
        g.fill(x,y,r,bottom,0xff424047);
        if(tint!=0)g.fill(x+1,y+1,r-1,bottom-1,tint);
        if(kind==0||kind==1){int slots=kind==0?3:5,cell=Math.max(2,(r-x-8)/slots);for(int i=0;i<slots;i++){int xx=x+4+i*cell;if(xx+cell-1<r)g.outline(xx,y+2,cell-1,Math.max(3,bottom-y-4),kind==1&&i==2&&tint!=0?0xffe6d5ff:0xffa9a4ae);}}
        else if(kind==5){int mid=x+4;g.fill(mid,y+Math.max(2,(bottom-y)/2),r-4,y+Math.max(3,(bottom-y)/2+3),0xff8b3540);}
        text(g,font,trim(label,r-x-4),x+2,b-9,0xffe8e4ec,false);
    }
    private String[] choiceOptions(int i){return switch(i){case 200->io.github.katsuraz.shatsu.lyrics.HudAppearance.COLOR_MODES;case 217->new String[]{"Original","Translation","Romanized"};case 218->new String[]{"Classic","Slim","Artwork card"};case 219->io.github.katsuraz.shatsu.lyrics.LyricsBoxSettings.FALLBACKS;case 221->io.github.katsuraz.shatsu.lyrics.AlbumSync.SOURCES;
        case 26,57->{int extra=i==57?1:0;String[] a=new String[io.github.katsuraz.shatsu.lyrics.LyricDisplay.fontCount()+extra];if(extra==1)a[0]="Follow menu";for(int k=extra;k<a.length;k++)a[k]=io.github.katsuraz.shatsu.lyrics.LyricDisplay.fontName(k-extra);yield a;}
        case 10->new String[]{"Modern","Matte","Outline","Glass","Liquid Glass","Silver Gloss","Slime Gel","Frosted Crystal"};
        case 11->new String[]{"Smooth","Reduced","Fluid","Fast","Slow"};case 6->new String[]{"Balanced","Lightweight","Quality"};
        case 23->new String[]{"Normal","Compact","Spacious"};case 24->new String[]{"Auto","Hidden","Always"};
        case 7->new String[]{"Top left","Top right","Bottom left","Bottom right"};case 8->new String[]{"Normal","Compact","Wide"};
        case 29->io.github.katsuraz.shatsu.lyrics.Atmosphere.PARTICLES;case 30->io.github.katsuraz.shatsu.lyrics.Atmosphere.QUALITY;
        case 39->new String[]{"Default","Soft","Outline","Glow"};case 45->io.github.katsuraz.shatsu.lyrics.LyricStudio.LAYOUTS;case 46->io.github.katsuraz.shatsu.lyrics.LyricStudio.HIGHLIGHTS;
        case 47->io.github.katsuraz.shatsu.lyrics.LyricStudio.ANCHORS;case 48->io.github.katsuraz.shatsu.lyrics.LyricStudio.MOTIONS;case 55->io.github.katsuraz.shatsu.lyrics.LyricStudio.FRAGMENTS;
        case 68->io.github.katsuraz.shatsu.lyrics.LyricStudio.FESTIVALS;case 78->io.github.katsuraz.shatsu.lyrics.LyricStudio.COLORS;case 82->new String[]{"Profile 1","Profile 2","Profile 3"};case 86->io.github.katsuraz.shatsu.lyrics.PlayerExtras.ART;case 88->io.github.katsuraz.shatsu.lyrics.LyricDisplay.QUICK_SETUPS;case 12->new String[]{"Off","Left","Right"};case 13->new String[]{"Medium","Small","Large"};case 25->new String[]{"Balanced","Translucent","Solid"};case 93->new String[]{"Normal","Compact","Large"};case 98->io.github.katsuraz.shatsu.lyrics.PlayerExtras.VISUALIZERS;default->null;};}
    private int choiceSlots(){return Math.max(1,Math.min(choiceValues.length,(Math.min(255,panelBottom-top-22)-28)/21));}
    private int choiceX(){return center()-Math.min(125,(right-left-14)/2);}private int choiceR(){return center()+Math.min(125,(right-left-14)/2);}
    private int choiceY(){return (top+panelBottom-(28+21*choiceSlots()))/2;}
    private void openChoice(int i){settingsMotion.openModal(System.nanoTime());choiceItem=i;choiceValues=choiceOptions(i);int selected=choiceSelected();choiceScroll.jump(selected-choiceSlots()/2,choiceValues.length,choiceSlots());}
    private int choiceSelected(){if(choiceItem==78)return -1;if(choiceItem==26)return lyricDisplay.fontChoice();if(choiceItem==57)return ls().independentFont()?ls().font(0)+1:0;String s=studioValue(choiceItem);for(int k=0;k<choiceValues.length;k++)if(choiceValues[k].equals(s))return k;return -1;}
    private void drawChoice(GuiGraphicsExtractor g,int mx,int my){int x=choiceX(),r=choiceR(),y=choiceY(),b=y+28+choiceSlots()*21;rounded(g,x-2,y-2,r+2,b+2,6,0xcc000000);rounded(g,x,y,r,b,5,0xff201d29);var modalStyle=MenuStyle.of(0xff201d29,chromeStyle().accent(),0xfff4edf8);text(g,font,trim(itemLabel(choiceItem),r-x-40),x+8,y+7,modalStyle.primaryText(),true);iconButton(g,r-25,y+3,r-5,y+18,"close",mx,my,true,false,false);int selected=choiceSelected();choiceScroll.animate(choiceValues.length,choiceSlots(),scrollDt);if(!menuAnimations())choiceScroll.snap();g.enableScissor(x+4,y+23,r-4,y+23+choiceSlots()*21);try{
        for(int k=0;k<=choiceSlots()&&choiceScroll.visualFirst()+k<choiceValues.length;k++){int i=choiceScroll.visualFirst()+k,t=y+23+k*21-choiceScroll.pixelOffset(21);var rect=new io.github.katsuraz.shatsu.core.PlayerLayout.Rect(x+5,t,r-5,t+19);boolean trailing=choiceItem==26||choiceItem==57&&i>0||((choiceItem==81||choiceItem==82)&&profiles.exists(i));boolean leading=choiceItem==78;var labelRect=new io.github.katsuraz.shatsu.core.PlayerLayout.Rect(rect.x()+(leading?20:0),rect.y(),rect.right()-(trailing?40:0),rect.bottom());studioChoice(g,rect,"",selected==i,mx,my);int rowBg=mixColor(mixColor(menuBackground(),0xff26252d,.65f),accent,selected==i?.34f:0);marquee.draw(g,font,this::styled,choiceValues[i],labelRect.x()+3,(labelRect.y()+labelRect.bottom()-9)/2,labelRect.width()-6,chromeStyle().buttonText(rowBg,true),false,true,menuAnimations());if(choiceItem==26||choiceItem==57&&i>0){int fontId=choiceItem==57?i-1:i;g.text(font,MenuTypography.component("Aa",fontId),r-31,t+5,MenuStyle.of(rowBg,chromeStyle().accent(),0xfff4edf8).accentText(),false);}if((choiceItem==81||choiceItem==82)&&profiles.exists(i))text(g,font,"Saved",r-42,t+5,0xffb9e5a3,false);if(choiceItem==78)rounded(g,x+9,t+4,x+20,t+15,3,ls().color(i,0xff000000|lyricDisplay.color()));}}finally{g.disableScissor();}MenuChrome.scroll(g,choiceScroll,choiceValues.length,choiceSlots(),r-3,y+23,y+23+choiceSlots()*21,accent);}
    private boolean clickChoice(double x,double y){int l=choiceX(),r=choiceR(),t=choiceY();if(!inside(x,y,l,t,r,t+28+21*choiceSlots())||inside(x,y,r-25,t+3,r-5,t+18)){choiceItem=-1;return true;}int i=choiceScroll.rowAt(y,t+23,21);if(y<t+23||y>=t+23+choiceSlots()*21||i<0||i>=choiceValues.length)return true;int id=choiceItem;String value=choiceValues[i];choiceItem=-1;rememberSettings();
        if(id==221){lyricDisplay.albumSync().source(i);styleScroll.reset();return true;}if(id==217){lyricDisplay.lyricsBox().variant(i);lyrics.reloadVariants();return true;}if(id==219){lyricDisplay.lyricsBox().fallback(i);return true;}if(id==218){lyricDisplay.extras().miniLayout(i);return true;}if(id==200){lyricDisplay.lyricsBox().appearance().colorMode(i);filterSettings(settingsTerm);return true;}if(id==93){lyricDisplay.atmosphere().menuSize(i);resizeMenu();return true;}if(id==81){profileMessage=profiles.save(i,lyricDisplay.preferences())?"Profile saved • config/shatsu_music/profiles":"Could not save profile";return true;}if(id==82){var p=profiles.load(i);if(p!=null){int oldSize=lyricDisplay.atmosphere().menuSize();lyricDisplay.restore(p);if(oldSize!=lyricDisplay.atmosphere().menuSize())resizeMenu();trimCache.clear();lyricMotion.reset();profileMessage="Profile loaded";}else profileMessage="Profile empty or invalid";return true;}if(id==86){lyricDisplay.extras().artworkStyle(i);return true;}if(id==98){lyricDisplay.extras().visualizer(i);return true;}if(id==88){lyricDisplay.applyQuickSetup(i);trimCache.clear();lyricMotion.reset();profileMessage=io.github.katsuraz.shatsu.lyrics.LyricDisplay.QUICK_SETUPS[i]+" applied";return true;}if(id==45){ls().selectLayout(i);if(i==4)lyricDisplay.atmosphere().albumTheme(true);lyricMotion.reset();return true;}if(id==78){lyricPicker=true;pickerTarget=i;openPicker();return true;}if(id==26){lyricDisplay.selectFont(i);trimCache.clear();return true;}if(id==57){ls().selectFont(i-1);return true;}
        for(int attempt=0;attempt<choiceValues.length&&!studioValue(id).equals(value);attempt++)switch(id){case 6->lyricDisplay.cyclePerformance();case 7->lyricDisplay.cycleMiniCorner();case 8->lyricDisplay.cycleMiniSize();case 10->lyricDisplay.cycleFinish();case 11->lyricDisplay.cycleMotion();case 12->lyricDisplay.cycleMiniArt();case 13->lyricDisplay.cycleArtSize();case 25->lyricDisplay.cyclePanelOpacity();case 23->lyricDisplay.cycleDensity();case 24->lyricDisplay.cycleArtworkVisibility();case 29->lyricDisplay.atmosphere().cycleParticles();case 30->lyricDisplay.atmosphere().cycleQuality();case 39->lyricDisplay.atmosphere().cycleShadow();case 45->ls().cycleLayout();case 46->ls().cycleHighlight();case 47->ls().cycleAnchor();case 48->ls().cycleMotion();case 55->ls().cyclePlacement();case 68->ls().cycleFestival();}
        if(id==45||id==47)lyricMotion.reset();if(id==68)layoutChanged();return true;}
    private void drawLyricAppearance(GuiGraphicsExtractor g,int mx,int my){
        var s=studio();int y=s.contentTop(),total=styleTotal(),slots=styleSlots();styleScroll.animate(total,slots,scrollDt);if(!menuAnimations())styleScroll.snap();int first=styleScroll.visualFirst(),pixel=styleScroll.pixelOffset(styleStep());
        boolean compactLabels=s.right()-s.left()<320;for(int k=0;k<SETTINGS_CATEGORIES.length;k++){var tab=s.tab(k);studioChoice(g,tab,io.github.katsuraz.shatsu.core.SettingsStudio.categoryLabel(k,compactLabels),settingsCategory()==k,mx,my);tip(SETTINGS_CATEGORIES[k],tab.x(),tab.y(),tab.right(),tab.bottom(),mx,my);}
        int[] pages=SETTINGS_PAGES[settingsCategory()];if(pages.length>1&&!searchingSettings()){fill(g,s.left(),s.tabsTop()+17,s.right(),s.tabsTop()+18,0x30000000|(accent&0xffffff));for(int k=0;k<pages.length;k++){var sub=s.subtab(k,pages.length);studioSubtab(g,sub,io.github.katsuraz.shatsu.core.SettingsStudio.subtabLabel(pages[k],compactLabels),styleTab==pages[k],mx,my);tip(STYLE_TABS[pages[k]],sub.x(),sub.y(),sub.right(),sub.bottom(),mx,my);}}
        settingsMotion.section(styleTab+":"+lyricAdvanced+":"+rgbAdvanced+":"+searchingSettings(),System.nanoTime());float progress=settingsMotion.page(System.nanoTime(),menuAnimations(),chromeDuration());int contentEnd=s.contentBottom();
        int revealBottom=Math.min(contentEnd,y+Math.max(1,Math.round((contentEnd-y)*progress)));boolean revealing=progress<.999f&&contentEnd>y;
        if(revealing)g.enableScissor(s.left(),y,Math.max(s.right(),s.previewRight()),revealBottom);
        try{drawStudioPreview(g,s);if(total==0)text(g,font,styleTab==0?"No matching themes":"No matching settings",s.left()+5,y+5,chromeStyle().secondaryText(),false);
        g.enableScissor(s.left(),y,s.right(),contentEnd);try{if(styleTab==0&&!searchingSettings()){
            for(int row=0;row<=slots&&first+row<total;row++)for(int k=0;k<presetCols();k++){
                int i=presetId((first+row)*presetCols()+k);if(i<0)break;var p=offsetRect(s.theme(k,row),pixel);soundArea(p.x(),p.y(),p.right(),p.bottom());
                int bg=io.github.katsuraz.shatsu.lyrics.LyricDisplay.presetBackground(i),ac=io.github.katsuraz.shatsu.lyrics.LyricDisplay.presetAccent(i);String name=io.github.katsuraz.shatsu.lyrics.LyricDisplay.presetName(i);boolean selected=i==lyricDisplay.presetIndex();
                rounded(g,p.x(),p.y(),p.right(),p.bottom(),5,selected?mixColor(bg,ac,.35f):mixColor(bg,0xff5b5560,p.contains(mx,my)?.28f:.13f));
                themeMock(g,p.x()+4,p.y()+4,p.right()-4,p.bottom()-15,bg,ac);
                text(g,font,trim(name,p.width()-10),p.x()+5,p.bottom()-11,MenuStyle.of(bg,ac,0xfff5edf8).primaryText(),false);if(selected)fill(g,p.x()+4,p.bottom()-2,p.right()-4,p.bottom()-1,ac);tip(name,p.x(),p.y(),p.right(),p.bottom(),mx,my);
            }
        }else for(int row=0;row<=slots&&first+row<total;row++){
            int i=studioItem(first+row);var p=offsetRect(s.row(row),pixel);var c=offsetRect(s.control(row),pixel);soundArea(c.x(),c.y(),c.right(),c.bottom());int bg=mixColor(menuBackground(),0xff26242e,.65f);
            float rowHover=motion.hover("setting-row:"+i,p.contains(mx,my));if(rowHover>.01f)rounded(g,p.x(),p.y(),p.right(),p.bottom(),3,mixColor(menuBackground(),accent,.18f*rowHover));fill(g,p.x()+5,p.bottom()-1,p.right()-5,p.bottom(),0x22000000|(accent&0xffffff));text(g,font,trim(itemLabel(i),c.x()-p.x()-13),p.x()+7,(p.y()+p.bottom()-9)/2,chromeStyle().primaryText(),false);
            tip(itemHelp(i),p.x(),p.y(),c.x(),p.bottom(),mx,my);
            if(i>=100&&i<200){String sample="Aa • Shatsu";var comp=MenuTypography.component(sample,i-100);studioChoice(g,c,"",lyricDisplay.fontChoice()==i-100,mx,my);g.text(font,comp,c.x()+(c.width()-font.width(comp))/2,(c.y()+c.bottom()-9)/2,chromeStyle().primaryText(),false);}
            else if(i==222||i==223||i>=228&&i<=230||i==9||i==201||i>=210&&i<=212||i==27||i==28||i==31||i==32||i==37||i>=49&&i<=53||i>=69&&i<=71){var a=lyricDisplay.atmosphere();int value=switch(i){case 222->lyricDisplay.albumSync().intensity();case 223->lyricDisplay.albumSync().opacity();case 228,229,230->lyricDisplay.albumSync().channel(i-228);case 9->lyricDisplay.miniTransparency();case 201->lyricDisplay.lyricsBox().backgroundTransparency();case 210->lyricDisplay.lyricsBox().width();case 211->lyricDisplay.lyricsBox().rows();case 212->lyricDisplay.lyricsBox().scale();case 27->a.transparency();case 28->a.gloss();case 31->a.density();case 32->a.speed();case 37->a.angle();case 49->ls().spacing();case 50->ls().overlayOpacity();case 51->ls().fragmentOpacity();case 52->ls().fragmentSize();case 53->ls().fragmentCount();case 69->ls().decorOpacity();case 70->ls().decorSize();default->ls().decorSpeed();};int max=i>=228&&i<=230?255:i==210?420:i==211?9:i==212?160:i==37?360:i==49?30:i==53?6:100,min=i==210?100:i==211?1:i==212?65:i==49?13:0;var sl=offsetRect(s.slider(row),pixel);int cy=(sl.y()+sl.bottom())/2,k=sl.x()+Math.round(sl.width()*(value-min)/(float)(max-min));rounded(g,sl.x(),cy-2,sl.right(),cy+2,2,0xff514952);rounded(g,sl.x(),cy-2,k,cy+2,2,accent);rounded(g,k-3,cy-4,k+4,cy+5,3,0xffeeeeee);String val=value+(i==37?"°":i==49||i==53||i==210||i==211||i>=228&&i<=230?"":"%");text(g,font,val,c.right()-textWidth(val),cy-4,chromeStyle().secondaryText(),false);}
            else if(i>=16&&i<=21){boolean back=i>=19;int channel=i-(back?19:16),value=lyricDisplay.colorChannel(back,channel);var sl=offsetRect(s.slider(row),pixel);int cy=(sl.y()+sl.bottom())/2;
                int color=new int[]{0xffec7777,0xff7ddc9c,0xff83acff}[channel],knob=sl.x()+Math.round(sl.width()*value/255f);rounded(g,sl.x(),cy-2,sl.right(),cy+2,2,0xff514952);rounded(g,sl.x(),cy-2,knob,cy+2,2,color);rounded(g,knob-3,cy-4,knob+4,cy+5,3,0xfff3eef8);text(g,font,Integer.toString(value),c.right()-textWidth(Integer.toString(value)),cy-4,chromeStyle().secondaryText(),false);tip(STUDIO_LABELS[i]+": "+value,c.x(),c.y(),c.right(),c.bottom(),mx,my);
            }else if(io.github.katsuraz.shatsu.core.SettingsStudio.toggleSetting(i)){boolean on=studioValue(i).equals("ON");int rr=c.right()-4,xx=rr-27,cy=(c.y()+c.bottom())/2;float toggle=settingsMotion.toggle(i,on,scrollDt,menuAnimations());rounded(g,xx,cy-6,rr,cy+7,6,mixColor(0xff514b59,accent,toggle));int k=Math.round(xx+7+(rr-xx-14)*toggle);rounded(g,k-5,cy-5,k+5,cy+5,5,0xfff5f0fa);text(g,font,on?"On":"Off",c.x()+2,cy-4,chromeStyle().secondaryText(),false);tip(itemLabel(i)+": "+(on?"On":"Off"),c.x(),c.y(),c.right(),c.bottom(),mx,my);
            }else{boolean dropdown=choiceOptions(i)!=null;if(dropdown){studioChoice(g,c,"",false,mx,my);var label=trim(studioValue(i),Math.max(1,c.width()-17));text(g,font,label,io.github.katsuraz.shatsu.core.PlayerLayout.centered(c.x()+3,c.right()-11,textWidth(label)),(c.y()+c.bottom()-9)/2,chromeStyle().secondaryText(),false);MenuChrome.chevron(g,c.right()-6,(c.y()+c.bottom())/2-2,true,chromeStyle().secondaryText());}else studioChoice(g,c,studioValue(i),false,mx,my);if(i>=203&&i<=208){rounded(g,c.x()-9,c.y()+2,c.x()-3,c.bottom()-2,2,lyricDisplay.lyricsBox().appearance().swatch(lyricDisplay,i-203));}if(i==14||i==15||i>=59&&i<=66){int ac=i>=59?ls().color(i-59,0xff000000|lyricDisplay.color()):i==14?lyricDisplay.themeAccent(accent):menuBackground();rounded(g,c.x()-9,c.y()+2,c.x()-3,c.bottom()-2,2,ac);}}
        }
        }finally{g.disableScissor();}
        scrollBar(g,styleScroll,total,slots,y,s.contentBottom());
        }finally{if(revealing)g.disableScissor();}
        if(revealing){int edge=Math.min(contentEnd,revealBottom+2);if(edge>revealBottom)g.fill(s.left(),revealBottom,s.right(),edge,((int)(90*(1-progress))<<24)|(accent&0xffffff));}
        int footer=bottom-21;button(g,left+12,footer,left+60,footer+16,"Back",mx,my,true);
        if(styleTab==0)text(g,font,presetMatches.length+" themes",left+67,footer+4,chromeStyle().mutedText(),false);else if(!profileMessage.isEmpty()&&(styleTab==9||styleTab==1||searchingSettings()))text(g,font,trim(profileMessage,right-left-80),left+67,footer+4,chromeStyle().mutedText(),false);
    }
    private io.github.katsuraz.shatsu.core.PlayerLayout.Rect offsetRect(io.github.katsuraz.shatsu.core.PlayerLayout.Rect r,int offset){return new io.github.katsuraz.shatsu.core.PlayerLayout.Rect(r.x(),r.y()-offset,r.right(),r.bottom()-offset);}
    private boolean clickLyricAppearance(double x,double y){if(inside(x,y,right-106,top+31,right-61,top+46)){undoSetting();return true;}if(inside(x,y,right-58,top+31,right-12,top+46)){settingsQuery.setValue("");filterSettings("");return true;}
        if(inside(x,y,left+12,bottom-21,left+60,bottom-5)){lyricAppearance=false;return true;}
        var s=studio();for(int k=0;k<SETTINGS_CATEGORIES.length;k++)if(s.tab(k).contains(x,y)){settingsQuery.setValue("");filterSettings("");styleTab=SETTINGS_PAGES[k][0];lyricAdvanced=rgbAdvanced=false;styleScroll.reset();colorDrag=-1;return true;}int[] pages=SETTINGS_PAGES[settingsCategory()];for(int k=0;k<pages.length&&pages.length>1&&!searchingSettings();k++)if(s.subtab(k,pages.length).contains(x,y)){settingsQuery.setValue("");filterSettings("");styleTab=pages[k];lyricAdvanced=rgbAdvanced=false;styleScroll.reset();colorDrag=-1;return true;}
        int total=styleTotal(),slots=styleSlots(),first=styleScroll.visualFirst(),pixel=styleScroll.pixelOffset(styleStep());if(y<s.contentTop()||y>=s.contentBottom())return true;
        if(settingsMotion.page(System.nanoTime(),menuAnimations(),chromeDuration())<.98f)return true;
        if(styleTab==0&&!searchingSettings()){for(int row=0;row<=slots&&first+row<total;row++)for(int k=0;k<presetCols();k++){int i=presetId((first+row)*presetCols()+k);if(i>=0&&offsetRect(s.theme(k,row),pixel).contains(x,y)){rememberSettings();lyricDisplay.applyDisplayPreset(i);trimCache.clear();return true;}}return true;}
        for(int row=0;row<=slots&&first+row<total;row++){int i=studioItem(first+row);var c=offsetRect(s.control(row),pixel);boolean slider=i==222||i==223||i>=228&&i<=230||i==9||i==201||i>=210&&i<=212||i>=16&&i<=21||i==27||i==28||i==31||i==32||i==37||i>=49&&i<=53||i>=69&&i<=71;if(!(slider?c:offsetRect(s.row(row),pixel)).contains(x,y))continue;rememberSettings();
            if(i>=231&&i<=236||i==220||i>=224&&i<=227){var a=lyricDisplay.albumSync();switch(i){case 220->a.enabled(!a.enabled());case 224->a.menus(!a.menus());case 225->a.widgets(!a.widgets());case 226->a.fallback(!a.fallback());case 227->a.reset();case 231->a.containers(!a.containers());case 232->a.hotbar(!a.hotbar());case 233->a.chat(!a.chat());case 234->a.scoreboard(!a.scoreboard());case 235->a.playerList(!a.playerList());case 236->a.bossBar(!a.bossBar());}if(i==227)styleScroll.reset();return true;}
            if(i>=213&&i<=216){var hud=lyricDisplay.lyricsBox();switch(i){case 213->hud.toggleTitle();case 214->hud.toggleArtwork();case 215->hud.toggleSmooth();case 216->hud.toggleHidden();}return true;}if(i==202){minecraft.gui.setScreen(new LyricsBoxEditor(this,playback,lyrics,lyricDisplay));return true;}if(i>=203&&i<=208){hudPicker=true;lyricPicker=false;pickerTarget=i-203;openPicker();return true;}if(i==209){for(int k=0;k<6;k++)lyricDisplay.lyricsBox().appearance().resetColor(k);return true;}if(i>=100&&i<200){lyricDisplay.selectFont(i-100);trimCache.clear();return true;}
            if(i==222||i==223||i>=228&&i<=230||i==9||i==201||i>=210&&i<=212||i==27||i==28||i==31||i==32||i==37||i>=49&&i<=53||i>=69&&i<=71){var sl=offsetRect(s.slider(row),pixel);colorDrag=i;colorDragLeft=sl.x();colorDragRight=sl.right();colorAt(x);return true;}
            if(i==78){lyricPicker=true;pickerTarget=3;openPicker();return true;}if(i==35||i==40){lyricPicker=false;pickerTarget=i==40?2:0;openPicker();return true;}if(i>=59&&i<=66){lyricPicker=true;pickerTarget=i-59;openPicker();return true;}
            if(i>=16&&i<=21){var sl=offsetRect(s.slider(row),pixel);colorDrag=i;colorDragLeft=sl.x();colorDragRight=sl.right();colorAt(x);return true;}
            if(i==81){minecraft.gui.setScreen(new ThemeLibraryScreen(this,profiles,lyricDisplay::preferences,p->{rememberSettings();int oldSize=lyricDisplay.atmosphere().menuSize();lyricDisplay.restore(p);if(oldSize!=lyricDisplay.atmosphere().menuSize())resizeMenu();trimCache.clear();lyricMotion.reset();profileMessage="Theme applied";}));return true;}
            if(choiceOptions(i)!=null){openChoice(i);return true;}
            switch(i){case 1->lyricDisplay.cycleColor();case 2->lyricDisplay.toggleGlow();case 3->lyricDisplay.toggleNextLine();case 4->lyricDisplay.toggleMiniPlayer();case 6->lyricDisplay.cyclePerformance();case 7->lyricDisplay.cycleMiniCorner();case 8->lyricDisplay.cycleMiniSize();case 10->lyricDisplay.cycleFinish();case 11->lyricDisplay.cycleMotion();case 12->lyricDisplay.cycleMiniArt();case 13->lyricDisplay.cycleArtSize();case 14->lyricDisplay.cycleAccent();case 15->lyricDisplay.cycleBackground();case 22->lyricDisplay.resetPalette();case 23->lyricDisplay.cycleDensity();case 24->lyricDisplay.cycleArtworkVisibility();case 25->lyricDisplay.cyclePanelOpacity();case 29->lyricDisplay.atmosphere().cycleParticles();case 30->lyricDisplay.atmosphere().cycleQuality();case 33->lyricDisplay.atmosphere().toggleAdaptiveFont();case 34->lyricDisplay.atmosphere().toggleAdaptiveColor();case 36->lyricDisplay.atmosphere().toggleGradient();case 38->lyricDisplay.atmosphere().toggleAnimateGradient();case 39->lyricDisplay.atmosphere().cycleShadow();case 41->lyricDisplay.atmosphere().resetText();case 42->lyricDisplay.atmosphere().toggleStartup();case 43->lyricDisplay.atmosphere().toggleWorldOnly();case 44->lyricDisplay.atmosphere().toggleResumePosition();case 45->{ls().cycleLayout();lyricMotion.reset();}case 46->ls().cycleHighlight();case 47->{ls().cycleAnchor();lyricMotion.reset();}case 48->ls().cycleMotion();case 54->ls().toggleFragments();case 55->ls().cyclePlacement();case 56->ls().toggleSeparator();case 57->ls().cycleFont();case 58->ls().toggleShadow();case 67->ls().resetColors();case 68->{ls().cycleFestival();layoutChanged();}case 72->ls().toggleLights();case 73->{ls().toggleObjects();layoutChanged();}case 74->ls().toggleGlow();case 75->ls().toggleFestiveParticles();case 76->lyricDisplay.lyricsBox().toggle();case 77->openHudLooks();case 79->{lyricAdvanced=!lyricAdvanced;styleScroll.reset();}case 80->{rgbAdvanced=!rgbAdvanced;styleScroll.reset();}case 83->lyricDisplay.extras().toggleToast();case 84->lyricDisplay.extras().togglePause();case 85->lyricDisplay.extras().toggleShuffle();case 87->minecraft.gui.setScreen(new AmbientScreen(this,playback,sequence,lyrics,lyricDisplay,acoustics));case 89->lyricDisplay.extras().toggleAutoQuality();case 90->openBookmarks();case 91->minecraft.gui.setScreen(new ContextPlaylistScreen(this,contextRules,musicContext,library));case 92->lyricDisplay.atmosphere().toggleAlbumTheme();case 96->openUpdates();case 97->lyricDisplay.extras().toggleBlur();case 99->lyricDisplay.extras().toggleReactive();case 94->profileMessage=profiles.exportCurrent(lyricDisplay.preferences())?"Saved profiles/export.json":"Export failed";case 95->{var imported=profiles.importCurrent();if(imported==null){profileMessage="Missing or invalid profiles/import.json";}else{int oldSize=lyricDisplay.atmosphere().menuSize();lyricDisplay.restore(imported);if(oldSize!=lyricDisplay.atmosphere().menuSize())resizeMenu();trimCache.clear();lyricMotion.reset();profileMessage="Profile imported";}}}return true;
        }return true;
    }
    private io.github.katsuraz.shatsu.core.ScrollList activeScroll(){
        if(audioTab())return null;
        if(lyricsTab()&&lyricAppearance)return styleScroll;
        if(lyricsTab()&&versionPicker)return versionScroll;
        if(lyricsTab())return lyrics.displayView(lyricDisplay.lyricsBox().variant()).state()==io.github.katsuraz.shatsu.lyrics.LyricsService.State.PLAIN?plainScroll:null;
        if(libraryTab())return libraryTools?null:playlistsTab?playlistScroll:libraryScroll;if(queueTab())return queueScroll;if(nowPlaying())return null;return searchScroll;
    }
    private int scrollTotal(){
        if(lyricsTab())return lyricAppearance?styleTotal():versionPicker?lyrics.versions().entries().size():lyrics.displayView(lyricDisplay.lyricsBox().variant()).plain().size();
        if(libraryTab())return playlistsTab?playlistTotal():libraryTracks(library.view()).size();
        if(queueTab())return upcoming(playback.view().snapshot()).size();
        return searchTotal();
    }
    private int scrollVisible(){if(quickMode&&!queueTab())return quickSlots();return lyricsTab()?(lyricAppearance?styleSlots():versionPicker?io.github.katsuraz.shatsu.core.SettingsStudio.visibleRows(bottom-top-96,30):io.github.katsuraz.shatsu.core.SettingsStudio.visibleRows(bottom-top-96,17)):libraryTab()&&playlistsTab?playlistSlots():libraryTab()||queueTab()?queueSlots():homeSlots();}
    private int scrollTop(){if(quickMode&&!queueTab())return quickListTop();return lyricsTab()?(lyricAppearance?styleTop():versionPicker?top+65:top+64):libraryTab()&&playlistsTab?top+83:libraryTab()||queueTab()?top+63:homeRowsY();}
    private int scrollBottom(){if(quickMode&&!queueTab())return quickEnd();return lyricsTab()?(lyricAppearance?studio().contentBottom():versionPicker?bottom-31:bottom-32):libraryTab()||queueTab()?bottom-26:bottom-67;}
    private void scrollBar(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.ScrollList s,int total,int visible,int y,int end){
        if(visible<=0||total<=visible||end-y<10)return;
        int h=end-y,thumb=Math.min(h,Math.max(12,h*visible/total)),offset=(int)Math.round((h-thumb)*s.visual()/Math.max(1,s.max(total,visible)));
        fill(g,right-8,y,right-5,end,0x605b496e);
        fill(g,right-9,y+offset,right-4,y+offset+thumb,accent);
    }
    private boolean scrollAt(double x,double y){return activeScroll()!=null&&scrollVisible()>0&&scrollTotal()>scrollVisible()&&inside(x,y,right-12,scrollTop(),right-1,scrollBottom());}
    private void seekScroll(double y){
        var s=activeScroll();int total=scrollTotal(),visible=scrollVisible(),h=scrollBottom()-scrollTop();
        if(s==null||h<=0||visible<=0||total<=visible)return;
        int thumb=Math.min(h,Math.max(12,h*visible/total));
        s.seek((y-scrollTop()-thumb/2.0)/Math.max(1,h-thumb),total,visible);
        renderedQueue=List.of();renderedLibrary=List.of();renderedPlaylists=List.of();renderedSearchStart=-1;if(quickMode)homeActions.clear();
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        x=inputX(x);y=inputY(y);
        if(quickMode&&quickNowPlaying)return true;
        if(pickerOpen)return true;if(choiceItem>=0){choiceScroll.wheel(vertical,choiceValues.length,choiceSlots());return true;}
        if(!quickMode&&nowPlaying()){
            var split=playerSplit();var view=playback.view();var q=split==null?null:split.queue(playerDetailMode);
            if(q!=null&&q.contains(x,y)&&y>=q.y()+16){
                var upcoming=upcoming(view.snapshot());previewQueueScroll.wheel(vertical,upcoming.size(),PlayerLayout.previewRows(q));return true;
            }
        }
        var s=activeScroll();
        if(transition.active())return true;
        if(desktopHome()){var cols=homeColumns();if(cols.library().contains(x,y)){sideScroll.wheel(vertical,sideCount,sideSlots);return true;}if(cols.feed().contains(x,y)){feedScroll.wheel(vertical,feedCount,feedSlots);return true;}return super.mouseScrolled(x,y,horizontal,vertical);}
        if(s!=null&&scrollVisible()>0&&inside(x,y,left,scrollTop(),right,scrollBottom())){
            s.wheel(vertical,scrollTotal(),scrollVisible());if(quickMode)homeActions.clear();
            renderedQueue=List.of();renderedLibrary=List.of();renderedPlaylists=List.of();renderedSearchStart=-1;return true;
        }
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    private void beginQueueDrag(int target,double y,int row){var local=sequence.view();queueDrag=queueDrop=target;queueDragIndex=local.index();queueDragOrder=local.order();queuePointer=y;queueGrab=y-row;queueLift=0;queueOffsets.clear();}
    private void cancelDrag(){cancelPlaylistDrag();playlistOffsets.clear();queueDrag=queueDrop=-1;queueDragOrder=List.of();queueOffsets.clear();queueLift=0;seeking=false;}
    private void finishQueueDrag(boolean commit){var old=queueDragOrder;int from=queueDrag,to=queueDrop;var offsets=new java.util.HashMap<>(queueOffsets);double liftY=queuePointer-queueGrab;boolean moved=commit&&queueDragValid()&&sequence.move(from,to);cancelDrag();if(moved&&lyricDisplay.animate()){var current=sequence.view().order();for(int i=Math.min(from,to);i<=Math.max(from,to);i++){var t=current.get(i);int before=old.indexOf(t);float d=offsets.getOrDefault(t.id(),0f)+(before-i)*30;if(before==from)d=(float)(liftY-(top+63+(i-sequence.view().index()-1-queueScroll.visualFirst())*30-queuePixel));queueOffsets.put(t.id(),Math.max(-90,Math.min(90,d)));}}renderedQueue=List.of();}
    private boolean queueDragValid(){var v=sequence.view();return v.active()&&v.index()==queueDragIndex&&v.order().equals(queueDragOrder);}
    private void queueDropAt(double y){
        if(!queueDragValid()){cancelDrag();return;}
        queuePointer=y;if(y<top+63||y>=bottom-26)return;
        var local=sequence.view();int row=(int)Math.floor((y-top-63+queuePixel)/30.0);
        queueDrop=Math.max(local.index()+1,Math.min(local.order().size()-1,local.index()+1+queueScroll.visualFirst()+row));
    }
    private int seekStart,seekEnd;
    private void beginSeek(Snapshot s,double x,int l,int r){stats.cancelResume();seeking=true;seekGeneration=s.generation();seekId=s.track().id();seekDuration=s.track().durationMs();seekStart=l;seekEnd=r;seekAt(x);}
    private void seekAt(double x){seekPreview=TrackNavigation.seekPosition(seekDuration,x,seekStart,seekEnd);}
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        e=logicalEvent(e);dx=viewport.logical(dx)/quickFrame.scale();dy=viewport.logical(dy)/quickFrame.scale();
        if(pickerDrag>0){pickAt(e.x(),e.y());return true;}
        if(colorDrag>=0){colorAt(e.x());return true;}
        if(playlistDrag>=0){playlistDropAt(e.y());return true;}if(queueDrag>=0){queueDropAt(e.y());return true;}
        if(seeking){seekAt(e.x());return true;}
        if(volumeSlider.dragging()){volumeSlider.drag(io.github.katsuraz.shatsu.core.VolumeSlider.percent(e.x(),dragVolumeLeft(),dragVolumeRight()));return true;}
        if(draggingScroll){seekScroll(e.y());return true;}return super.mouseDragged(e,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){
        e=logicalEvent(e);
        if(pickerDrag>0){pickAt(e.x(),e.y());pickerDrag=0;return true;}
        if(colorDrag>=0){colorAt(e.x());colorDrag=-1;return true;}
        if(playlistDrag>=0){playlistDropAt(e.y());finishPlaylistDrag(e.x()>=left+10&&e.x()<right-10&&e.y()>=top+83&&e.y()<bottom-26);return true;}if(queueDrag>=0){queueDropAt(e.y());finishQueueDrag(queueDrag>=0&&e.x()>=left+10&&e.x()<right-10&&e.y()>=top+63&&e.y()<bottom-26);return true;}
        if(seeking){seekAt(e.x());var s=playback.view().snapshot();if(s!=null&&s.track()!=null&&s.generation()==seekGeneration&&s.track().id().equals(seekId))TrackNavigation.seek(playback,seekPreview);seeking=false;return true;}
        if(volumeSlider.dragging()){volumeSlider.drag(io.github.katsuraz.shatsu.core.VolumeSlider.percent(e.x(),dragVolumeLeft(),dragVolumeRight()));volumeSlider.release();volumeSlider.update(playback,System.nanoTime());return true;}
        if(draggingScroll){draggingScroll=false;return true;}return super.mouseReleased(e);
    }
    private int center(){return (left+right)/2;}
    private int playerControlsY(){return bottom-67;}
    private int seekY(){return bottom-87;}
    private int volumeY(){return bottom-39;}
    private int volumeLeft(){return io.github.katsuraz.shatsu.core.PlayerLayout.volumeStart(left,right);}
    private int volumeRight(){return io.github.katsuraz.shatsu.core.PlayerLayout.volumeEnd(right);}
    @Override public void tick(){super.tick();updateBody();volumeSlider.update(playback,System.nanoTime());if(playlistDrag>=0){if(!playlistDragValid())cancelPlaylistDrag();else{if(playlistPointer<top+96)playlistScroll.wheel(1.0/3,playlistDragOrder.size(),playlistSlots());else if(playlistPointer>bottom-39)playlistScroll.wheel(-1.0/3,playlistDragOrder.size(),playlistSlots());playlistDropAt(playlistPointer);}}if(queueDrag>=0){if(!queueDragValid()){cancelDrag();return;}int total=upcoming(playback.view().snapshot()).size();if(queuePointer<top+75)queueScroll.wheel(1.0/3,total,queueSlots());else if(queuePointer>bottom-39)queueScroll.wheel(-1.0/3,total,queueSlots());queueDropAt(queuePointer);}}
    private static String time(long ms){return ms<0?"--:--":String.format(java.util.Locale.ROOT,"%d:%02d",ms/60000,(ms/1000)%60);}
    private void drawPlaying(GuiGraphicsExtractor g,int mx,int my,PlaybackCoordinator.View view,String art){
        var snap=view.snapshot();
        int cx=center(),contentTop=top+33,avail=seekY()-contentTop;
        boolean wide=right-left>=340&&avail>=65;
        int cover=playerCover(wide,avail);
        var split=playerSplit();
        if(split!=null){drawSplitPlayer(g,mx,my,view,art,split);}else{
        if(wide)panel(g,left+12,contentTop-1,right-12,seekY()-7,mixColor(menuBackground(),accent,.12f),mixColor(menuBackground(),0xff101016,.35f));
        if(cover>=20){
            int x=left+19,y=contentTop;
            panel(g,x-3,y-3,x+cover+3,y+cover+3,mixColor(menuBackground(),accent,.35f),0xff1c1628);
            boolean loaded=coverTransition(g,art,x,y,cover);
            if(!loaded){
                panel(g,x,y,x+cover,y+cover,mixColor(menuBackground(),accent,.23f),0xff30263d);
                musicGlyph(g,x+cover/2,y+cover/2,Math.min(24,cover-4),0xfff8efff);
            }
            String key=snap==null||snap.track()==null?"":snap.track().id()+":"+art;
            int fade=Math.round(185*motion.cover(key,loaded));
            if(fade>0)fill(g,x,y,x+cover,y+cover,(fade<<24)|(menuBackground()&0xffffff));
        }
        int tx=cover>=20?left+19+cover+12:left+13;
        int ty=contentTop+19;
        int tw=Math.max(8,right-tx-13);
        String title=snap!=null&&snap.track()!=null?snap.track().title():sequence.view().active()?sequence.view().status():selected.isEmpty()?"Nothing playing":"Opening selected song…";
        String artist=snap!=null&&snap.track()!=null?snap.track().artist():"";
        if(ty+10<seekY())text(g,font,trim(title,tw),tx,ty,0xfffaf1ff,true);
        if(ty+22<seekY())text(g,font,trim(artist.isBlank()?"YouTube Music":artist,tw),tx,ty+12,0xffc8b8d9,false);
        if(wide&&ty+35<seekY()){String state=switch(view.result().outcome()){case PENDING->"Sending playback command…";case FAILED->"Command failed • try again";case TIMED_OUT->"No response • reconnect";default->!stats.resumeStatus().isEmpty()?stats.resumeStatus():sequence.view().active()?sequence.view().status():snap==null?notice:snap.status().name();};text(g,font,trim(state,tw),tx,ty+26,accent,false);}
        if(snap!=null&&snap.track()!=null&&snap.track().providerId().equals("youtube_music")&&wide&&ty+74<seekY())button(g,tx,ty+54,Math.min(right-14,tx+68),ty+72,"Reconnect",mx,my,true);
        if(snap==null&&!selected.isBlank()&&ty+44<seekY())button(g,tx,ty+26,Math.min(right-14,tx+74),ty+43,"Retry song",mx,my,true);
        if(snap!=null&&snap.track()!=null&&snap.status()==Status.PLAYING&&wide&&ty+74<seekY()){var spectrum=acoustics.spectrum(snap.track().id(),System.nanoTime());int bx=tx+76,bw=Math.min(96,right-15-bx);if(spectrum!=null&&bw>=36&&!lyricDisplay.lightweight())playingMeter.draw(g,snap.track().id(),spectrum.bands(),lyricDisplay.extras().visualizer(),bx,ty+55,bw,15,accent,scrollDt,lyricDisplay.animate());else playingMeter.clear();}else playingMeter.clear();
        var next=upcoming(snap);
        if(!next.isEmpty()&&ty+48<seekY())text(g,font,trim("Up next: "+next.get(0).track().title(),tw),tx,ty+39,0xffc6b3dc,false);
        if(wide&&ty+111<seekY())drawPlayerLyric(g,view,tx,ty+78,right-19);
        }
        if(snap!=null&&snap.track()!=null&&right-left>=340)button(g,right-151,top+32,right-92,top+51,"Ambient",mx,my,true);
        if(snap!=null&&snap.track()!=null&&snap.track().providerId().equals("local_audio"))button(g,right-88,top+32,right-12,top+51,"Local music",mx,my,true);
        if(snap!=null&&snap.track()!=null&&snap.track().providerId().equals("youtube_music")&&right-left>=180){button(g,right-51,top+32,right-12,top+51,library.isFavorite(snap.track())?"Saved":"Save",mx,my,library.view().ready());button(g,right-88,top+32,right-55,top+51,"Add",mx,my,library.view().ready());}
        long duration=snap==null||snap.track()==null?-1:snap.track().durationMs();
        long position=seeking&&snap!=null&&snap.track()!=null&&snap.generation()==seekGeneration&&snap.track().id().equals(seekId)?seekPreview:view.estimatedPositionMs();
        int sx=left+17,sr=right-17,sy=seekY();
        if(sr>sx){
            fill(g,sx,sy,sr,sy+4,0x884f435f);
            if(duration>0){int end=sx+Math.round((sr-sx)*motion.progress(snap.track().id(),position/(double)duration,seeking));float a=motion.seek(seeking||inside(mx,my,sx-4,sy-5,sr+4,sy+10));int k=1+Math.round(2*a);fill(g,sx,sy,end,sy+4,accent);fill(g,end-k,sy-k,end+k+1,sy+4+k,0xfff3f0f7);}
            text(g,font,time(position),sx,sy+7,0xffe0cde9,false);
            String end=time(duration);text(g,font,end,sr-textWidth(end),sy+7,0xffe0cde9,false);
        }
        int cy=playerControlsY();var ctl=controls();
        boolean playing=snap!=null&&snap.status()==Status.PLAYING;
        boolean ready=snap!=null&&snap.track()!=null&&view.result().outcome()!=PlaybackCoordinator.Outcome.PENDING;
        drawTransport(g,ctl,mx,my,view);
        drawVolume(g,mx,my,snap);
        var filter=protection.view();
        String flag=filter.enabled()?"Filter ON":"Filter OFF";
        button(g,left+12,bottom-28,left+80,bottom-10,flag,mx,my,true);
        String filterStatus=switch(filter.state()){
            case IDLE -> "Applies on next song";
            case INSTALLING -> "Installing…";
            case DISABLED -> "Disabled for this song";
            case UNAVAILABLE -> "Unavailable • unfiltered";
            case ACTIVE -> filter.scriptRunning()?(filter.late()?"Live ":"Early ")+filter.removedFields()+" • Net "+filter.inspectorBlocks():"Filter registered • awaiting page";
        };
        if(filter.state()!=AdProtection.State.IDLE&&filter.enabled()!=filter.sessionEnabled())filterStatus="Change applies next song";
        text(g,font,trim(filterStatus,Math.max(8,right-left-105)),left+86,bottom-23,0xffcbb9dc,false);
    }
    private void rowSurface(GuiGraphicsExtractor g,int x,int y,int r,int b,float hover){
        var style=chromeStyle();int base=style.button(false,true,hover*.8f);
        if(lyricDisplay.modern()&&!lyricDisplay.glossy())rounded(g,x,y,r,b,MenuStyle.RADIUS,base);
        else panel(g,x,y,r,b,mixColor(menuBackground(),accent,.12f+.20f*hover),mixColor(menuBackground(),0xff141218,.3f));
    }
    private int playerDetailMode;
    private List<QueueEntry> previewQueue=List.of();
    private final ScrollList previewQueueScroll=new ScrollList();
    private int previewQueueStart,previewQueueOffset,previewQueueVisible;
    private long previewScrollGeneration=-1,previewScrollRevision=-1;
    private String previewScrollCurrentEntry="";
    private List<Track> previewLocalOrder=List.of();
    private int previewLocalIndex=-1;
    private long previewGeneration=-1,previewRevision=-1;
    private String previewCurrentEntry="";
    private PlayerLayout.PlayerSplit playerSplit(){return PlayerLayout.playerSplit(left+12,right-12,top+57,seekY()-7);}
    private void drawSplitPlayer(GuiGraphicsExtractor g,int mx,int my,PlaybackCoordinator.View view,String art,PlayerLayout.PlayerSplit split){
        var snap=view.snapshot();var t=split.track();var d=split.details();var a=split.artwork();
        var style=chromeStyle();
        panel(g,t.x(),t.y(),t.right(),t.bottom(),style.surface(),style.background());
        panel(g,d.x(),d.y(),d.right(),d.bottom(),style.surface(),style.background());
        if(!coverTransition(g,art,a.x(),a.y(),a.width())){
            rounded(g,a.x(),a.y(),a.right(),a.bottom(),5,style.button(false,true,0));
            musicGlyph(g,a.x()+a.width()/2,a.y()+a.width()/2,Math.min(24,a.width()-4),accent);
        }
        int tx=t.x()+7,tw=t.width()-14,ty=split.titleY();
        String title=snap!=null&&snap.track()!=null?snap.track().title():selected.isEmpty()?"Nothing playing":"Opening selected song…";
        String artist=snap!=null&&snap.track()!=null?snap.track().artist():"";
        text(g,font,trim(title,tw),tx,ty,0xfff7f2fa,true);
        text(g,font,trim(artist.isBlank()?(snap!=null&&snap.track()!=null&&"local_audio".equals(snap.track().providerId())?"Local music":""):artist,tw),tx,ty+12,0xffbdb1c7,false);
        String status=switch(view.result().outcome()){
            case PENDING->"Switching…";case FAILED->"Command failed";case TIMED_OUT->"No response";
            default->!stats.resumeStatus().isEmpty()?stats.resumeStatus():sequence.view().active()?sequence.view().status():snap==null?notice:snap.status().name();
        };
        text(g,font,trim(status,tw),tx,ty+24,accent,false);
        var act=split.action();
        if(snap!=null&&snap.track()!=null&&"youtube_music".equals(snap.track().providerId()))button(g,act.x(),act.y(),act.right(),act.bottom(),"Reconnect",mx,my,true);
        else if(snap==null&&!selected.isBlank())button(g,act.x(),act.y(),act.right(),act.bottom(),"Retry song",mx,my,true);
        if(snap!=null&&snap.track()!=null&&snap.status()==Status.PLAYING&&!lyricDisplay.lightweight()&&!lyricDisplay.extras().budget().reduced()){
            var spectrum=acoustics.spectrum(snap.track().id(),System.nanoTime());int x=act.right()+4,w=t.right()-6-x;
            if(spectrum!=null&&w>=36)playingMeter.draw(g,snap.track().id(),spectrum.bands(),lyricDisplay.extras().visualizer(),x,act.y(),w,13,accent,scrollDt,menuAnimations());else playingMeter.clear();
        }else playingMeter.clear();
        String[] tabs={"Both","Lyrics","Queue"};
        for(int i=0;i<tabs.length;i++)navButton(g,split.tab(i),tabs[i],mx,my,playerDetailMode==i);
        var l=split.lyrics(playerDetailMode);if(l!=null)drawSplitLyrics(g,view,l,mx,my);
        var q=split.queue(playerDetailMode);previewQueue=List.of();
        if(q!=null&&q.bottom()-q.y()>=16)drawPreviewQueue(g,view,q,mx,my);
    }
    private void drawSplitLyrics(GuiGraphicsExtractor g,PlaybackCoordinator.View view,PlayerLayout.Rect l,int mx,int my){
        int x=l.x(),r=l.right(),y=l.y(),b=l.bottom();
        text(g,font,"Lyrics",x,y+1,0xffbdb1c7,true);
        button(g,r-49,y,r,y+14,"Open",mx,my,true);
        var snap=view.snapshot();var lyric=lyrics.displayView(lyricDisplay.lyricsBox().variant());
        boolean current=snap!=null&&snap.track()!=null&&lyric.trackKey().equals(io.github.katsuraz.shatsu.lyrics.LyricsService.key(snap.track()));
        long pos=Math.max(0,view.estimatedPositionMs()+lyrics.offset(lyricDisplay.offset()));
        int index=current&&lyric.state()==io.github.katsuraz.shatsu.lyrics.LyricsService.State.SYNCED?io.github.katsuraz.shatsu.lyrics.LrcLyrics.active(lyric.lines(),pos):-1;
        boolean gap=index>=0&&io.github.katsuraz.shatsu.lyrics.LrcLyrics.instrumentalGap(lyric.lines(),index,pos);
        if(index<0||gap){
            String state=snap==null||snap.track()==null?"Play a song to see lyrics":!current?"Loading lyrics…":gap?"Instrumental":switch(lyric.state()){
                case PLAIN->"Unsynced lyrics • Open";case INSTRUMENTAL->"Instrumental";case LOADING,IDLE->"Loading lyrics…";case ERROR->"Lyrics unavailable • Open to retry";case NOT_FOUND->"No lyrics found";default->"Waiting for lyrics…";};
            text(g,font,trim(state,r-x),x,y+20,0xffbdb1c7,false);return;
        }
        int lineY=y+19;
        // Draw the original timed line, clipped rather than retiming a truncated string.
        String line=lyric.lines().get(index).text();
        if(lineY+12<=b){int width=lyricWidth(line);int offset=menuAnimations()&&width>r-x?marquee.offset(line,width,r-x,true):0;
            clip(g,x,lineY-2,r,Math.min(b,lineY+13));try{lyricHighlight(g,line,x-offset,lineY,lyric.lines(),index,pos);}finally{unclip(g);}}
        for(int n=1;n<=Math.min(4,(b-lineY-12)/14)&&index+n<lyric.lines().size();n++){
            if(n==1&&!lyricDisplay.nextLine())break;
            text(g,font,trim(lyric.lines().get(index+n).text(),r-x),x,lineY+n*14,0xffbdb1c7,false);
        }
    }
    private void drawPreviewQueue(GuiGraphicsExtractor g,PlaybackCoordinator.View view,PlayerLayout.Rect q,int mx,int my){
        var snap=view.snapshot();var local=sequence.view();var upcoming=upcoming(snap);
        previewGeneration=snap==null?-1:snap.generation();previewRevision=snap==null?-1:snap.queueRevision();previewCurrentEntry=snap==null?"":snap.currentQueueEntryId();
        previewLocalIndex=local.active()?local.index():-1;previewLocalOrder=local.active()?local.order():List.of();
        if(previewScrollGeneration!=previewGeneration||previewScrollRevision!=previewRevision
            ||!java.util.Objects.equals(previewScrollCurrentEntry,previewCurrentEntry)){
            previewQueueScroll.reset();previewScrollGeneration=previewGeneration;previewScrollRevision=previewRevision;
            previewScrollCurrentEntry=previewCurrentEntry;
        }
        text(g,font,trim("Up next • "+upcoming.size(),q.width()-55),q.x(),q.y()+2,0xffbdb1c7,true);
        button(g,q.right()-49,q.y(),q.right(),q.y()+14,"Open",mx,my,true);
        int slots=PlayerLayout.previewRows(q);
        previewQueueScroll.animate(upcoming.size(),slots,scrollDt);if(!menuAnimations())previewQueueScroll.snap();
        previewQueueStart=previewQueueScroll.visualFirst();previewQueueOffset=previewQueueScroll.pixelOffset(25);previewQueueVisible=slots;
        int end=Math.min(upcoming.size(),previewQueueStart+slots+(previewQueueOffset>0?1:0));
        previewQueue=List.copyOf(upcoming.subList(Math.min(previewQueueStart,upcoming.size()),end));
        if(upcoming.isEmpty()&&q.bottom()-q.y()>=30)text(g,font,"No upcoming songs",q.x(),q.y()+18,0xffbdb1c7,false);
        clip(g,q.x(),q.y()+16,q.right(),q.bottom());
        for(int i=0;i<previewQueue.size();i++){
            var entry=previewQueue.get(i);var base=PlayerLayout.previewRow(q,i);
            var row=new PlayerLayout.Rect(base.x(),base.y()-previewQueueOffset,base.right(),base.bottom()-previewQueueOffset);
            if(row.bottom()<=q.y()+16||row.y()>=q.bottom())continue;
            boolean enabled=TrackNavigation.ready(view)&&queueClickable(snap,entry);float hover=motion.hover("preview:"+entry.queueEntryId(),enabled&&row.contains(mx,my));
            rowSurface(g,row.x(),row.y(),row.right(),row.bottom(),hover);
            int xx=row.x()+4;
            if(lyricDisplay.rowArtwork()){if(!cover(g,entry.track().artworkUrl(),xx,row.y()+3,17))musicGlyph(g,xx+8,row.y()+11,10,accent);xx+=22;}
            text(g,font,trim(entry.track().title(),row.right()-xx-22),xx,row.y()+3,0xfff5f0f8,false);
            text(g,font,trim(entry.track().artist(),row.right()-xx-22),xx,row.y()+13,0xffbdb1c7,false);
            iconGlyph(g,"play",row.right()-13,row.y()+12,enabled?accent:0xff91829e);
            if(enabled)soundArea(row.x(),row.y(),row.right(),row.bottom());
        }
        unclip(g);
    }
    private boolean clickSplitPlayer(PlayerLayout.PlayerSplit split,double x,double y,PlaybackCoordinator.View view){
        for(int i=0;i<3;i++)if(split.tab(i).contains(x,y)){playerDetailMode=i;previewQueue=List.of();return true;}
        var l=split.lyrics(playerDetailMode);if(l!=null&&inside(x,y,l.right()-49,l.y(),l.right(),l.y()+14)){goLyrics();return true;}
        var q=split.queue(playerDetailMode);if(q==null||!q.contains(x,y))return false;
        if(inside(x,y,q.right()-49,q.y(),q.right(),q.y()+14)){goQueue();return true;}
        var snap=view.snapshot();var local=sequence.view();if(!TrackNavigation.ready(view))return true;
        if(snap.generation()!=previewGeneration||snap.queueRevision()!=previewRevision||!java.util.Objects.equals(snap.currentQueueEntryId(),previewCurrentEntry))return true;
        if(local.active()!=(previewLocalIndex>=0)||local.active()&&(local.index()!=previewLocalIndex||!local.order().equals(previewLocalOrder)))return true;
        for(int i=0;i<Math.min(previewQueue.size(),previewQueueVisible);i++){
            var base=PlayerLayout.previewRow(q,i);var row=new PlayerLayout.Rect(base.x(),base.y()-previewQueueOffset,base.right(),base.bottom()-previewQueueOffset);
            if(row.contains(x,y)&&y>=q.y()+16&&y<q.bottom()){
            var entry=previewQueue.get(i);var fresh=upcoming(snap);int absolute=previewQueueStart+i;
            if(absolute>=fresh.size()||!entry.equals(fresh.get(absolute)))return true;if(queueClickable(snap,entry)){
                if(local.active())sequence.jump(Integer.parseInt(entry.queueEntryId().substring(6)));
                else playback.command(Command.select(entry.queueEntryId(),previewRevision));
            }return true;
            }
        }return true;
    }
    private static int playerCover(boolean wide,int available){return Math.min(wide?112:57,Math.max(0,available-8));}
    private void drawPlayerLyric(GuiGraphicsExtractor g,PlaybackCoordinator.View view,int x,int y,int r){
        var s=view.snapshot();var l=lyrics.displayView(lyricDisplay.lyricsBox().variant());
        if(s==null||s.track()==null||r-x<45||l.state()!=io.github.katsuraz.shatsu.lyrics.LyricsService.State.SYNCED||!l.trackKey().equals(io.github.katsuraz.shatsu.lyrics.LyricsService.key(s.track())))return;
        long position=Math.max(0,view.estimatedPositionMs()+lyrics.offset(lyricDisplay.offset()));
        int index=io.github.katsuraz.shatsu.lyrics.LrcLyrics.active(l.lines(),position);
        if(index<0||io.github.katsuraz.shatsu.lyrics.LrcLyrics.instrumentalGap(l.lines(),index,position))return;
        fill(g,x,y,r,y+1,0x48000000|(accent&0xffffff));
        text(g,font,"LIVE LYRICS",x,y+5,0xffaaa6b5,false);
        String line=l.lines().get(index).text();int pixels=lyricWidth(line);if(!line.isBlank()){if(pixels>r-x&&menuAnimations()){clip(g,x,y+15,r,y+29);try{lyricHighlight(g,line,x-marquee.offset(line,pixels,r-x,true),y+17,l.lines(),index,position);}finally{unclip(g);}}else lyricHighlight(g,lyricTrim(line,r-x),x,y+17,l.lines(),index,position);}
        if(lyricDisplay.nextLine()&&index+1<l.lines().size())text(g,font,trim(l.lines().get(index+1).text(),r-x),x,y+28,0xffaaa6b5,false);
    }
    private void drawVolume(GuiGraphicsExtractor g,int mx,int my,Snapshot snap){
        int x=volumeLeft(),r=volumeRight(),y=volumeY();
        int observed=snap==null?-1:snap.volume();
        boolean enabled=snap!=null&&snap.capabilities().contains(Capability.VOLUME);
        boolean hover=enabled&&inside(mx,my,x-4,y-7,r+5,y+9);
        long now=System.nanoTime();volumeSlider.animate(observed,hover,(now-volumeFrame)/1e9);volumeFrame=now;
        double active=volumeSlider.activity();int half=2+(int)Math.round(active*2);
        if(observed>0&&!volumeSlider.previewing())unmuteVolume=observed;
        button(g,left+12,y-7,x-5,y+10,observed==0?"Unmute":"Mute",mx,my,enabled);
        if(r>x){
            fill(g,x,y+2-half,r,y+2+half,0xa04f435f);
            if(volumeSlider.display()>=0){
                int end=x+(int)Math.round((r-x)*volumeSlider.display()/100);
                if(end>x){
                    if(active>.1)fill(g,x,y-half,end,y+4+half,((int)(50*active)<<24)|(accent&0xffffff));
                    gradient(g,x,y+2-half,end,y+2+half,tint(0xffdac1ff,.6f),accent);
                    fill(g,x,y+2-half,end,y+3-half,0x88ffffff);
                }
                int knob=3+(int)Math.round(active*2);
                fill(g,end-knob-1,y+1-knob,end+knob+1,y+3+knob,((int)(65+50*active)<<24)|(accent&0xffffff));
                fill(g,end-knob,y+3-knob,end+knob,y+1+knob,0xfff0ddff);
                fill(g,end-knob+1,y+2-knob,end+knob-1,y+2+knob,0xfffaf1ff);
            }
        }
        int vol=volumeSlider.shown(observed);
        String label=vol<0?"—":vol+"%";
        text(g,font,label,right-13-textWidth(label),y-3,volumeSlider.previewing()?0xfff6e8ff:0xffd8c8e7,false);
    }
    private boolean clickPlaying(double x,double y){
        if(inside(x,y,left+12,bottom-28,left+80,bottom-10)){protection.setEnabled(!protection.view().enabled());return true;}
        var view=playback.view();var snap=view.snapshot();
        var ctl=controls();
        if(clickTransport(ctl,x,y))return true;
        var split=playerSplit();if(split!=null&&clickSplitPlayer(split,x,y,view))return true;
        if(snap==null||snap.track()==null){if(split!=null){if(!selected.isBlank()&&split.action().contains(x,y)){String retry=selected;playback.disconnect();playTrack(retry,retry);}return true;}int ct=top+33,available=seekY()-ct;boolean w=right-left>=340&&available>=65;int c=playerCover(w,available),tx=c>=20?left+19+c+12:left+13,ty=ct+19;if(!selected.isBlank()&&ty+44<seekY()&&inside(x,y,tx,ty+26,Math.min(right-14,tx+74),ty+43)){String retry=selected;playback.disconnect();playTrack(retry,retry);return true;}return false;}if(right-left>=340&&inside(x,y,right-151,top+32,right-92,top+51)){minecraft.gui.setScreen(new AmbientScreen(this,playback,sequence,lyrics,lyricDisplay,acoustics));return true;}
        int contentTop=top+33,avail=seekY()-contentTop;
        if(snap.track().providerId().equals("local_audio")&&inside(x,y,right-88,top+32,right-12,top+51)){minecraft.gui.setScreen(new LocalMusicScreen(this,playback,sequence,stats,acoustics));return true;}
        if(snap.track().providerId().equals("youtube_music")&&(split!=null||right-left>=340&&avail>=65&&contentTop+19+74<seekY())){
            int tx=left+19+playerCover(true,avail)+12,ty=contentTop+19;
            if(split!=null?split.action().contains(x,y):inside(x,y,tx,ty+54,Math.min(right-14,tx+68),ty+72)){
                var r=new io.github.katsuraz.shatsu.core.ListeningStats.Resume(snap.track(),Math.max(0,snap.positionMs()));
                if(sequence.view().active())sequence.jump(sequence.view().index());else{playback.disconnect();playTrack(snap.track().id(),snap.track().title());}
                stats.armResume(r,System.nanoTime());return true;
            }
        }
        if(snap.track().providerId().equals("youtube_music")&&right-left>=180&&inside(x,y,right-88,top+32,right-55,top+51)){navigate(LIBRARY);playlistsTab=true;playlistId="";playlistPending=snap.track();playlistNotice="";resetPlaylistRows();return true;}
        if(snap.track().providerId().equals("youtube_music")&&right-left>=180&&inside(x,y,right-51,top+32,right-12,top+51)){library.toggleFavorite(snap.track());return true;}
        int vx=volumeLeft(),vr=volumeRight(),vy=volumeY();
        if(snap.capabilities().contains(Capability.VOLUME)&&inside(x,y,left+12,vy-7,vx-5,vy+10)){int current=volumeSlider.shown(snap.volume());if(current>0)unmuteVolume=current;volumeSlider.begin(snap.generation(),current==0?unmuteVolume:0);volumeSlider.release();volumeSlider.update(playback,System.nanoTime());return true;}
        if(vr>vx&&snap.capabilities().contains(Capability.VOLUME)&&inside(x,y,vx-4,vy-7,vr+5,vy+9)){
            volumeSlider.begin(snap.generation(),io.github.katsuraz.shatsu.core.VolumeSlider.percent(x,vx,vr));volumeSlider.update(playback,System.nanoTime());return true;
        }
        if(view.result().outcome()==PlaybackCoordinator.Outcome.PENDING)return true;
        int sx=left+17,sr=right-17,sy=seekY();
        if(sr>sx&&snap.track().durationMs()>0&&snap.capabilities().contains(Capability.SEEK)&&inside(x,y,sx,sy-4,sr,sy+6)){
            beginSeek(snap,x,left+17,right-17);return true;
        }
        return false;
    }
    private int tint(int base,float amount){return io.github.katsuraz.shatsu.artwork.Artwork.mix(base,accent,amount);}
    private List<String> wrapText(String s,int width){var lines=new java.util.ArrayList<String>();String line="";for(String word:s.split("\\s+")){String next=line.isEmpty()?word:line+" "+word;if(!line.isEmpty()&&textWidth(next)>width){lines.add(line);line=word;}else line=next;if(lines.size()>=5)break;}if(!line.isEmpty()&&lines.size()<6)lines.add(trim(line,width));return lines;}
    private String trim(String s,int w){
        if(w<=0)return "";
        String key=lyricDisplay.effectiveFont()+":"+w+"\u0000"+s;String cached=trimCache.get(key);if(cached!=null){if(!cached.equals(s))overflow.put(cached,new Overflow(s,w));return cached;}
        String result=s;if(textWidth(s)>w){int limit=Math.max(0,w-textWidth("…")),low=0,high=s.codePointCount(0,s.length());while(low<high){int mid=(low+high+1)/2;if(textWidth(s.substring(0,s.offsetByCodePoints(0,mid)))<=limit)low=mid;else high=mid-1;}result=s.substring(0,s.offsetByCodePoints(0,low))+"…";}
        if(trimCache.size()>=512)trimCache.remove(trimCache.keySet().iterator().next());
        trimCache.put(key,result);if(!result.equals(s))overflow.put(result,new Overflow(s,w));return result;
    }
    private static boolean inside(double x,double y,int x1,int y1,int x2,int y2){return x>=x1&&x<x2&&y>=y1&&y<y2;}
    private void rounded(GuiGraphicsExtractor g,int x,int y,int r,int b,int radius,int color){MenuChrome.round((l,t,rr,bb,c)->fill(g,l,t,rr,bb,c),x,y,r,b,radius,color);}
    private void panel(GuiGraphicsExtractor g,int x,int y,int r,int b,int hi,int lo){
        if(r-x<7||b-y<7)return;
        if(lyricDisplay.glossy()){glossPanel(g,x,y,r,b,hi,lo);return;}
        if(lyricDisplay.modern()){rounded(g,x,y,r,b,Math.min(5,(b-y)/3),mixColor(hi,lo,.45f));return;}
        if(lyricDisplay.matte()){gradient(g,x+1,y+1,r-1,b-1,hi,lo);if(lyricDisplay.outlined()){int c=0x50000000|(accent&0xffffff);fill(g,x+1,y,r-1,y+1,c);fill(g,x+1,b-1,r-1,b,c);fill(g,x,y+1,x+1,b-1,c);fill(g,r-1,y+1,r,b-1,c);}return;}
        if(r-x<18||b-y<12){gradient(g,x+1,y+1,r-1,b-1,hi,lo);return;}
        // Translucent gradient with a bright specular edge. Preserve explicit shadow alpha.
        int opacity=Math.round(255*(1-lyricDisplay.atmosphere().transparency()/100f));if((hi>>>24)==255)hi=(hi&0xffffff)|(opacity<<24);
        if((lo>>>24)==255)lo=(lo&0xffffff)|(opacity<<24);
        gradient(g,x+3,y,r-3,b,hi,lo);
        gradient(g,x,y+3,x+3,b-3,hi,lo);
        gradient(g,r-3,y+3,r,b-3,hi,lo);
        fill(g,x+1,y+1,x+3,y+3,hi);fill(g,r-3,y+1,r-1,y+3,hi);
        fill(g,x+1,b-3,x+3,b-1,lo);fill(g,r-3,b-3,r-1,b-1,lo);
        fill(g,x+5,y+1,r-5,y+2,0x26ffffff);
        gradient(g,x+4,y+2,r-4,y+Math.max(3,(b-y)/3),0x0bffffff,0x00ffffff);
        fill(g,x+5,b-2,r-5,b-1,0x18000000|(accent&0xffffff));
    }
    private void glossPanel(GuiGraphicsExtractor g,int x,int y,int r,int b,int hi,int lo){
        var p=lyricDisplay.atmosphere();int mode=lyricDisplay.surface(),a=Math.round(255*(1-p.transparency()/100f)),shine=Math.round(90*p.gloss()/100f);int radius=Math.min(mode==6?9:6,(b-y)/3);
        int base=mixColor(hi,lo,.55f);if(mode==5)base=mixColor(base,0xffb9bdc7,.36f);else if(mode==6)base=mixColor(base,accent,.32f);else if(mode==7)base=mixColor(base,0xffc0cadb,.2f);
        if((hi>>>24)<255&&(lo>>>24)<255)a=Math.min(a,Math.max(hi>>>24,lo>>>24));
        if(a>0)rounded(g,x,y,r,b,radius,(a<<24)|(base&0xffffff));
        if(shine>0&&r-x>12&&b-y>10){int edge=Math.round(shine*.65f);fill(g,x+radius,y+1,r-radius,y+2,(edge<<24)|0xffffff);int depth=Math.min(18,Math.max(3,(b-y)/4));
            gradient(g,x+radius,y+2,r-radius,y+2+depth,(shine<<24)|0xffffff,0x00ffffff);
            if(mode==5||mode==6){int cy=y+(b-y)*2/3;gradient(g,x+3,cy,r-3,b-2,0x00ffffff,((shine/3)<<24)|0xffffff);}
            if(p.animateGradient()&&lyricDisplay.animate()&&b-y>20&&r-x>60){int yy=y+3+(int)((b-y-10)*(.5+.5*Math.sin(atmosphereTime*.7)));gradient(g,x+4,yy,r-4,Math.min(b-2,yy+5),((shine/4)<<24)|0xffffff,0x00ffffff);}
            fill(g,x+radius,b-2,r-radius,b-1,((shine/3)<<24)|(accent&0xffffff));
        }
    }
    private void drawAtmosphere(GuiGraphicsExtractor g){drawAtmosphere(g,left+5,top+4,right-5,panelBottom-5,true);}
    private void drawAtmosphere(GuiGraphicsExtractor g,int x,int y,int r,int b,boolean background){
        var p=lyricDisplay.atmosphere();int w=r-x,h=b-y;if(w<20||h<20)return;
        if(background&&(p.gradient()||albumPalette!=null)){int start=menuBackground(),end=albumPalette!=null?albumEnd:p.gradientEnd();double rad=Math.toRadians(p.angle())+(p.animateGradient()&&lyricDisplay.animate()?Math.sin(atmosphereTime*.45)*.35:0);int count=lyricDisplay.extras().budget().reduced()?8:20;
            for(int i=0;i<count;i++){int xx=x+i*w/count,rr=x+(i+1)*w/count;float px=(i+.5f)/count-.5f;float t0=(float)Math.max(0,Math.min(1,.5+px*Math.cos(rad)-.5*Math.sin(rad))),t1=(float)Math.max(0,Math.min(1,.5+px*Math.cos(rad)+.5*Math.sin(rad)));int alpha=Math.round(145*(1-p.transparency()/100f));gradient(g,xx,y,rr,b,(alpha<<24)|(mixColor(start,end,t0)&0xffffff),(alpha<<24)|(mixColor(start,end,t1)&0xffffff));}}
        if(lyricDisplay.extras().blurredArtwork()&&!lyricDisplay.lightweight()&&!lyricDisplay.extras().budget().reduced()&&!displayedArt.isBlank()&&artwork.drawBlur(g,displayedArt,x,y,r,b,105))g.fill(x,y,r,b,0x55090912);
        int style=p.particles()==1&&festival()>=2&&ls().festiveParticles()?io.github.katsuraz.shatsu.lyrics.LyricStudio.festiveParticleStyle(festival()):p.resolvedParticles(lyricDisplay.themeName());if(style==0)return;boolean reduced=lyricDisplay.lightweight()||lyricDisplay.extras().budget().reduced();int count=background?p.particleCount(reduced):Math.min(p.particleCount(reduced),Math.max(0,p.particleCount(reduced)/2+1));double t=lyricDisplay.animate()?atmosphereTime*(.25+p.speed()/65.0):0;double parallaxX=Math.max(-1,Math.min(1,(atmosphereMouseX-(x+r)/2.0)/w))*5,parallaxY=Math.max(-1,Math.min(1,(atmosphereMouseY-(y+b)/2.0)/h))*3;
        g.enableScissor(x,y,r,b);
        try{for(int i=0;i<count;i++){double seed=fract(Math.sin((i+1)*72.413)*43758.5453),seed2=fract(Math.sin((i+7)*23.781)*19342.71),phase=t*(.022+seed*.038);boolean rising=style==5||style==7;double py=fract(seed2+(rising?-phase:phase)),px=fract(seed+Math.sin(t*.55+i)*.035+phase*.16);int xx=x+(int)(px*w+parallaxX*(.3+seed)),yy=y+(int)(py*h+parallaxY),size=1+(int)(seed*3);int alpha=(int)(105+115*(.5+.5*Math.sin(t*1.8+i)));int color=(alpha<<24)|switch(style){case 2->0xffb7d4;case 3->i%2==0?0xffb36b:0xc86d3f;case 4->0xe4f4ff;case 5->0xe2ff9b;case 6->0xc8bbff;default->0x9bdbff;};
            switch(style){case 2,3->{int lean=(int)Math.round(Math.sin(t*1.2+i)*2);fill(g,xx,yy,xx+size+2,yy+1,color);fill(g,xx+lean,yy+1,xx+lean+size+1,yy+3,color);fill(g,xx+lean+1,yy+3,xx+lean+size,yy+4,color);}case 4->{fill(g,xx-1,yy,xx+2,yy+1,color);fill(g,xx,yy-1,xx+1,yy+2,color);}case 5->{rounded(g,xx-3,yy-3,xx+4,yy+4,3,(alpha/5<<24)|(color&0xffffff));fill(g,xx,yy,xx+2,yy+2,color);}case 6->{fill(g,xx,yy,xx+2,yy+2,color);if(i%9==0){fill(g,xx-2,yy,xx+3,yy+1,color);fill(g,xx,yy-2,xx+1,yy+3,color);}}case 7->{int sz=size+2;stroke(g,xx,yy,xx+sz,yy,color);stroke(g,xx,yy,xx,yy+sz,color);stroke(g,xx+sz,yy,xx+sz,yy+sz,color);stroke(g,xx,yy+sz,xx+sz,yy+sz,color);}}
        }}finally{g.disableScissor();}
    }
    private static double fract(double x){return x-Math.floor(x);}
    private void drawPageReveal(GuiGraphicsExtractor g){
        int a=Math.round(110*motion.reveal());
        if(a>0&&right-left>24&&bottom-top>40)fill(g,left+9,top+29,right-9,bottom-5,(a<<24)|(menuBackground()&0xffffff));
    }
    private static int mixColor(int a,int b,float t){return 0xff000000|(io.github.katsuraz.shatsu.artwork.Artwork.mix(a,b,t)&0xffffff);}
    private void button(GuiGraphicsExtractor g,int x,int y,int r,int b,String text,int mx,int my,boolean enabled){
        if(r<=x||b<=y)return;
        if(enabled)soundArea(x,y,r,b);boolean hover=enabled&&inside(mx,my,x,y,r,b);
        int base=menuBackground();
        float a=motion.hover("button:"+text+":"+x+":"+y+":"+r+":"+b,hover);
        if(lyricDisplay.glossy()){glossPanel(g,x,y,r,b,mixColor(base,accent,.20f+.22f*a),mixColor(base,0xff101015,.3f));}else if(lyricDisplay.modern()){rounded(g,x,y,r,b,MenuStyle.RADIUS,chromeStyle().button(false,enabled,a));}else panel(g,x,y,r,b,mixColor(base,accent,enabled?.24f+.19f*a:.08f),mixColor(base,accent,enabled?.12f+.10f*a:.03f));
        if(!lyricDisplay.modern()&&a>.01f&&r-x>8)fill(g,x+4,b-2,r-4,b-1,((int)(110*a)<<24)|(accent&0xffffff));
        String label=trim(text,Math.max(2,r-x-6));if(!label.equals(text))tip(text,x,y,r,b,mx,my);
        if(lyricDisplay.modern()&&!lyricDisplay.glossy()){var style=chromeStyle();label(g,font,label,(x+r-textWidth(label))/2,(y+b-9)/2,style.buttonText(style.button(false,enabled,a),enabled),false);}else text(g,font,label,(x+r-textWidth(label))/2,(y+b-9)/2,enabled?0xfffcf4ff:0xff898092,false);
    }
    @Override public boolean keyPressed(KeyEvent event){
        if(event.isEscape()){
            if(pickerOpen){closePicker();return true;}
            if(choiceItem>=0){choiceItem=-1;return true;}
            if(contextTrack!=null){contextTrack=null;return true;}
            if(seeking||queueDrag>=0||playlistDrag>=0||draggingScroll||colorDrag>=0||volumeSlider.dragging()){cancelDrag();draggingScroll=false;colorDrag=-1;volumeSlider.cancel();return true;}
            if(quickMode){onClose();return true;}
            if(lyricsTab()&&versionPicker){versionPicker=false;return true;}
            if(lyricsTab()&&lyricAppearance){if(lyricAdvanced||rgbAdvanced){lyricAdvanced=rgbAdvanced=false;styleScroll.reset();return true;}lyricAppearance=false;return true;}
            if(libraryTab()&&libraryTools){libraryTools=statsPage=false;syncPlaylistInput();return true;}
            if(libraryTab()&&playlistsTab&&!playlistId.isEmpty()){playlistId="";resetPlaylistRows();return true;}
            if(audioTab()&&diagnostics){diagnostics=false;return true;}
            if(searchPage()&&!browseId.isEmpty()){backBrowse();return true;}
            if(backRoute())return true;
            onClose();return true;
        }
        if(choiceItem>=0&&event.isConfirmation()){choiceItem=-1;return true;}if(pickerOpen&&event.isConfirmation()){rememberSettings();applyHex();return true;}
        if(pickerOpen){hexColor.visible=true;return super.keyPressed(event);}
        if(transition.active()&&event.isConfirmation())return true;
        if(playlistOverview()&&event.isConfirmation()&&playlistName!=null&&playlistName.isFocused()){createPlaylist();return true;}
        if(QuickPanelInputPolicy.shouldSubmitSearch(event.isConfirmation(),quickNowPlaying,nowPlaying(),queueTab(),libraryTab(),lyricsTab(),audioTab())){submit();return true;}
        return super.keyPressed(event);
    }
    @Override public void mouseMoved(double x,double y){super.mouseMoved(inputX(x),inputY(y));}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){
        e=logicalEvent(e);final double x=e.x(),y=e.y();
        boolean sound=e.button()==1&&!transition.active()&&(clickSounds.stream().anyMatch(a->a.contains(x,y))||trackAreas.stream().anyMatch(a->inside(x,y,a.x(),a.y(),a.r(),a.b())));
        boolean handled=quickMode?clickQuick(e,doubled):clickScaled(e,doubled);if(sound&&handled)menuClick();return handled;
    }
    private boolean clickScaled(MouseButtonEvent e,boolean doubled){
        // Minecraft 26.3 MouseButtonEvent uses SDL button values (left = 1).
        if(pickerOpen)return e.button()==1?clickPicker(e,doubled):true;if(choiceItem>=0)return e.button()==1?clickChoice(e.x(),e.y()):true;
        if(e.button()==3)return rightClick(e.x(),e.y());if(e.button()!=1)return super.mouseClicked(e,doubled);if(clickPopup(e.x(),e.y()))return true;
        double x=e.x(),y=e.y();updateBody();
        if(inside(x,y,right-27,top+5,right-8,top+24)){onClose();return true;}
        if(transition.active())return true;
        if(cleanChrome()){if(clickCleanHeader(x,y))return true;if(y<top+29)return super.mouseClicked(e,doubled);}
        else if(y>=top+5&&y<top+24){for(int i=0;i<COMPACT_NAV.length;i++)if(compactNavRect(i).contains(x,y)){selectCompactNav(i);return true;}return true;}
        if(clickDock(x,y))return true;
        if(desktopHome()&&y>=homeColumns().library().y()){for(var a:List.copyOf(homeActions))if(inside(x,y,a.x(),a.y(),a.r(),a.b())){a.run().run();return true;}return true;}
        if(Math.abs(pageSlide)>2&&y>=top+29)return true;
        if(audioTab())return clickAudio(x,y);
        if(scrollAt(x,y)){draggingScroll=true;seekScroll(y);return true;}
        if(lyricsTab()&&lyricAppearance&&inside(x,y,left+12,top+31,right-110,top+46))return super.mouseClicked(e,doubled);if(lyricsTab())return clickLyrics(x,y);
        if(libraryTab()){if(clickLibrary(x,y))return true;return super.mouseClicked(e,doubled);}
        if(queueTab()){if(queueOffsets.values().stream().anyMatch(n->Math.abs(n)>2))return true;return clickQueue(x,y);}
        if(nowPlaying())return clickPlaying(x,y);
        if(!cleanChrome()&&inside(x,y,right-70,top+30,right-12,top+53)){submit();return true;}
        if(homeMode()){int aw=right-left>=330?106:73;if(inside(x,y,right-aw,top+55,right-12,top+69)&&usable()){if(!accountPage){openProfile();discovery.checkAccount();}else openAccountBrowser();return true;}
            if(right-left>=330&&inside(x,y,right-166,top+55,right-110,top+69)){if(accountPage){refreshAccount();discovery.refreshPersonal(shelf,true);discovery.checkAccount();}else openDisplay();return true;}
            for(int k=0;k<activeShelves().length;k++)if(inside(x,y,shelfLeft(k),shelfY(k),shelfRight(k),shelfY(k)+16)){setShelf(k);if(accountPage)discovery.selectPersonal(shelf);return true;}}
        if(predictionMode()&&inside(x,y,right-82,top+55,right-12,top+69)){discovery.setOnline(!discovery.online());queryChanged(query.getValue());return true;}
        if(!homeMode()&&!predictionMode()&&inside(x,y,right-58,top+55,right-12,top+69)){if(!browseId.isEmpty())backBrowse();else{query.setValue("");queryChanged("");}return true;}
        if(albumPage()&&inside(x,y,right-178,top+55,right-122,top+69)){addAlbum();return true;}
        if(!homeMode()&&browseId.isEmpty()&&!predictionMode()&&inside(x,y,left+12,top+55,left+100,top+69)){resultFilter=(resultFilter+1)%RESULT_FILTERS.length;searchScroll.reset();renderedHits=List.of();renderedSearchStart=-1;return true;}if(!browseId.isEmpty()&&right-left>=270&&inside(x,y,right-118,top+55,right-62,top+69)){if(!searching)playCatalog();return true;}
        if(renderedSearchSlots>0&&y>=homeRowsY()&&y<bottom-67){
            for(int slot=0;slot<renderedSearchSlots;slot++){
                int idx=renderedSearchStart+slot;int row=homeRowsY()+slot*searchStride()-searchPixel;
                if(renderedSearchStart>=0&&idx>=0&&inside(x,y,left+12,row,right-12,row+29)){
                    if(predictionMode()&&idx<renderedPredictions.size()){query.setValue(renderedPredictions.get(idx));submit();return true;}
                    if(!predictionMode()&&idx<renderedHits.size()){
                        Hit h=renderedHits.get(idx);
                        if(catalog(h))play(h);
                        else if(inside(x,y,right-88,row+4,right-49,row+25))enqueue(h,true);
                        else if(inside(x,y,right-45,row+4,right-13,row+25))enqueue(h,false);
                        else play(h);return true;
                    }
                }
            }
        }
        return super.mouseClicked(e,doubled);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void removed(){resetTransition();removed=true;searchRequest++;searching=false;cancelPlaylistDrag();cancelDrag();volumeSlider.cancel();discovery.cancelPredictions();if(artwork!=null){artwork.close();artwork=null;}}
}
