package io.github.katsuraz.shatsu.lyrics;

/** Shared session appearance; shader-safe HUD remains available in every mode. */
public final class LyricDisplay {
    public enum Mode { HUD, SKY }
    private final SpatialSettings spatial=new SpatialSettings();
    public SpatialSettings spatial(){return spatial;}
    public void toggleSpatial(){spatial.toggle();}
    private static final int[] COLORS={0xc39aff,0x89e3ff,0xffffff,0xffc18b,0x9be4ac};
    private static final String[] NAMES={"Lavender","Ice","White","Amber","Mint"};
    private volatile boolean enabled=true,shaderActive,shaderFallback=true;
    private volatile Mode mode=Mode.HUD;
    private volatile boolean miniPlayer,glow=true,hideNext,skyFailed;
    private volatile int theme,performance,miniCorner,miniSize=2,miniOpacity,menuFinish,motion,miniArt=1,lyricArt,artSize,distance,skyAnchor;
    public String miniArtName(){return sideName(miniArt);}
    public String lyricArtName(){return sideName(lyricArt);}
    private static String sideName(int n){return n==1?"Left":n==2?"Right":"Off";}
    public int miniArt(){return miniArt;}
    public int lyricArt(){return lyricArt;}
    public void cycleMiniArt(){miniArt=(miniArt+1)%3;}
    public void cycleLyricArt(){lyricArt=(lyricArt+1)%3;}
    public int artPixels(){return artSize==1?20:artSize==2?36:28;}
    public String artSizeName(){return artSize==1?"Small":artSize==2?"Large":"Medium";}
    public void cycleArtSize(){artSize=(artSize+1)%3;}
    public float skyDistance(){return distance==1?16:distance==2?48:28;}
    public String distanceName(){return distance==1?"Near":distance==2?"Far":"Medium";}
    public void cycleDistance(){distance=(distance+1)%3;}
    public boolean fixedHeading(){return skyAnchor==1;}
    public String anchorName(){return fixedHeading()?"Fixed heading":"Follow view";}
    public void cycleAnchor(){skyAnchor=1-skyAnchor;}
    public String miniCornerName(){if(extras.customMini())return "Custom";return switch(miniCorner){case 1->"Top right";case 2->"Bottom left";case 3->"Bottom right";default->"Top left";};}
    public void cycleMiniCorner(){extras.resetMini();miniCorner=(miniCorner+1)%4;}
    public int miniX(int width,int box){if(extras.customMini())return extras.miniX(width,box);return Math.max(4,(miniCorner&1)==1?width-box-8:8);}
    public int miniY(int height,int box){if(extras.customMini())return extras.miniY(height,box);return Math.max(4,miniCorner>=2?height-box-8:8);}
    public String miniSizeName(){if(extras.customMiniWidth())return "Custom";return switch(miniSize){case 1->"Compact";case 2->"Wide";default->"Normal";};}
    public void cycleMiniSize(){if(extras.customMiniWidth()){extras.setMiniWidth(null);miniSize=0;}else miniSize=(miniSize+1)%3;}
    public int miniWidth(int width){return Math.max(64,Math.min(extras.miniWidth(switch(miniSize){case 1->116;case 2->204;default->204;}),extras.customMiniWidth()?Math.max(64,width-8):width/2-10));}
    public record MiniBounds(int x,int y,int width,int height,int layout){}
    public MiniBounds miniBounds(int sw,int sh){int layout=extras.miniLayout();if(sh<90&&layout==2)layout=0;int h=layout==1?24:layout==2?66:38;h=Math.min(h,Math.max(1,sh-8));int w=Math.min(miniWidth(sw),Math.max(1,sw-8));return new MiniBounds(Math.max(0,Math.min(sw-w,miniX(sw,w))),Math.max(0,Math.min(sh-h,miniY(sh,h))),w,h,layout);}
    public int miniTransparency(){return extras.miniTransparency(switch(miniOpacity){case 1->56;case 2->4;default->20;});}
    public void miniTransparency(int n){extras.setMiniTransparency(n);}
    public int miniAlpha(){return HudAppearance.backgroundAlpha(miniTransparency());}
    public String miniOpacityName(){return miniTransparency()+"%";}
    public void cycleMiniOpacity(){miniOpacity=(miniOpacity+1)%3;extras.setMiniTransparency(null);}
    public boolean matte(){return menuFinish==1||menuFinish==2||lightweight();}
    public boolean outlined(){return menuFinish==2;}
    public boolean modern(){return menuFinish==0;}
    public String finishName(){return switch(menuFinish){case 1->"Matte";case 2->"Outline";case 3->"Glass";case 4->"Liquid Glass";case 5->"Silver Gloss";case 6->"Slime Gel";case 7->"Frosted Crystal";default->"Modern";};}
    public void cycleFinish(){menuFinish=(menuFinish+1)%8;}public int surface(){return menuFinish;}public boolean glossy(){return menuFinish>=4;}public void setPaletteColor(boolean bg,int color){if(bg)backgroundOverride=0xff000000|color;else accentOverride=0xff000000|color;}
    public String motionName(){return switch(motion){case 1->"Reduced";case 2->"Fluid";case 3->"Fast";case 4->"Slow";default->"Smooth";};}
    public void cycleMotion(){motion=(motion+1)%5;}
    public boolean animate(){return motion!=1&&!lightweight();}
    public long pageTransitionNanos(){return switch(motion){case 1->1L;case 2->380_000_000L;case 3->270_000_000L;case 4->500_000_000L;default->360_000_000L;};}
    private volatile int fontChoice;
    private final AlbumSync albumSync=new AlbumSync();public AlbumSync albumSync(){return albumSync;}
    private final MenuLook menuLook=new MenuLook(),albumLook=new MenuLook();public MenuLook menuLook(){return menuLook;}public MenuLook albumLook(){return albumLook;}
    private final Atmosphere atmosphere=new Atmosphere();public Atmosphere atmosphere(){return atmosphere;}
    private final LyricStudio lyricStudio=new LyricStudio();public LyricStudio lyricStudio(){return lyricStudio;}
    private final LyricsBoxSettings lyricsBox=new LyricsBoxSettings();public LyricsBoxSettings lyricsBox(){return lyricsBox;}
    private final PlayerExtras extras=new PlayerExtras();public PlayerExtras extras(){return extras;}
    private static final String[] FONTS={"Minecraft","DM Sans","Space Grotesk","Libre Baskerville","Inter","Manrope","Poppins","Outfit","Sora","Plus Jakarta Sans","Montserrat","Playfair Display","Cormorant Garamond","Quicksand","JetBrains Mono","Nunito"};
    public static int fontCount(){return FONTS.length;}public static String fontName(int i){return FONTS[Math.max(0,Math.min(FONTS.length-1,i))];}
    public int effectiveFont(){if(!atmosphere.adaptiveFont())return fontChoice;return switch(Atmosphere.themeParticles(themeName())){case 2->11;case 3->12;case 4->5;case 5->13;case 6->8;case 7->7;default->4;};}
    private volatile boolean libraryCollapsed,playingCollapsed;
    public boolean libraryCollapsed(){return libraryCollapsed;}public boolean playingCollapsed(){return playingCollapsed;}
    public void toggleLibraryPanel(){libraryCollapsed=!libraryCollapsed;}public void togglePlayingPanel(){playingCollapsed=!playingCollapsed;}
    public int fontChoice(){return fontChoice;}
    public String fontName(){return fontName(effectiveFont());}
    public void cycleFont(){fontChoice=(fontChoice+1)%FONTS.length;}
    public void selectFont(int choice){if(atmosphere.adaptiveFont())atmosphere.toggleAdaptiveFont();fontChoice=Math.max(0,Math.min(FONTS.length-1,choice));}
    public int colorChannel(boolean bg,int channel){return ((bg?themeBackground():themeAccent(0xffb89be6))>>>((2-Math.floorMod(channel,3))*8))&255;}
    public void setColorChannel(boolean bg,int channel,int value){int shift=(2-Math.floorMod(channel,3))*8,c=bg?themeBackground():themeAccent(0xffb89be6);int out=0xff000000|(c&0xffffff&~(255<<shift))|(Math.max(0,Math.min(255,value))<<shift);if(bg)backgroundOverride=out;else accentOverride=out;}
    public long transitionNanos(){return animate()?(motion==2?320_000_000L:200_000_000L):1;}
    public boolean glowConfigured(){return glow;}
    public boolean lightweight(){return performance==1;}
    public String performanceName(){return switch(performance){case 1->"Lightweight";case 2->"Quality";default->"Balanced";};}
    public void cyclePerformance(){performance=(performance+1)%3;}
    public int rankingIntervalMs(){return lightweight()?1200:performance==2?150:300;}
    public boolean rowArtwork(){return artVisibility==2||artVisibility==0&&!lightweight();}
    public double animationDelta(double seconds){return animate()?seconds*(motion==3?1.6:motion==4?.65:1):.12;}
    private volatile double skyPitch;
    private volatile long skyFrame;
    public void skyFailed(){skyFailed=true;}
    public void skyCamera(double pitch){skyPitch=pitch;skyFrame=System.nanoTime();}
    public int projectedY(int height){
        return Math.max(16,(int)(height*elevation()));
    }
    public int projectedSpatialY(int height){
        if(System.nanoTime()-skyFrame>1_000_000_000L)return -1;
        double angle=Math.atan(spatial.elevation())-skyPitch;
        if(Math.abs(angle)>1.2)return -1;
        int y=(int)Math.round(height*.5-height*.5*Math.tan(angle)/Math.tan(Math.toRadians(35)));
        return y>=12&&y<height-30?y:-1;
    }
    private static final String[] THEMES={"Artwork","Midnight","Sage","Rose","Ocean","Graphite","Emerald","AMOLED","Sunset","Lavender","Sandstone","Frost","Crimson","Mono","Obsidian","Matcha","Cherry Blossom","Deep Sea","Cyber Violet","Mocha","Nordic","Golden Hour","Blue Hour","Forest","Terracotta","Soft Lilac","Onyx Green","Arcade","Ink","Peach","Obsidian Gold","Moonlight","Rainy Cafe","Sakura Mist","Aurora","Ember","Velvet","Retro Terminal","Glacier","Moss","Noir","Dusk","Cloud Slate","Olive Canvas","Cocoa Linen","Rose Quartz","Indigo Night","Jade Glass","Arctic Blue","Amber Vinyl","Plum Silk","Black Pearl","Autumn Maple","Forest Rain"};
    private static final int[] ACCENTS={0,0xffb89be6,0xff9bc5a1,0xffe5a2bf,0xff84c5ed,0xffb9bac3,0xff35dc85,0xffa8d3b6,0xfff6a669,0xffc6adff,0xffe4c696,0xffa9e6f4,0xffed809a,0xffe1e1e1,0xffa8b2c9,0xffb7d88d,0xfff3b5cc,0xff72d9d5,0xffce99ff,0xffd1aa90,0xffb2cfeb,0xffffcf81,0xff8ba8ff,0xffa7d6b5,0xffe8a17d,0xffd9b8ff,0xff42e3a0,0xffff80c4,0xffd6dce8,0xffffbd9b,0xffe5c37e,0xffb9c8ff,0xffd6b69e,0xffffc1d9,0xff82e9c8,0xffff9976,0xffdda0cf,0xff8fe7a3,0xffa5e0ff,0xffbdce8b,0xffe5e8ef,0xffb8a0e9,0xffb5c9dc,0xffd3d5a1,0xffdfba9b,0xfff2c5cf,0xffa9b6ff,0xff9ee6c6,0xffbde9ff,0xfff1c58b,0xffd9b8eb,0xffd4e0ed,0xffeab18b,0xffa7cbb7};
    private static final int[] BACKGROUNDS={0xff322941,0xff25223c,0xff253c32,0xff402b38,0xff223848,0xff23252a,0xff142a20,0xff08090b,0xff423025,0xff342b49,0xff383128,0xff263740,0xff40242c,0xff262626,0xff14171e,0xff293a28,0xff432d3b,0xff102e35,0xff281642,0xff382a26,0xff29343f,0xff453221,0xff222a48,0xff1b3028,0xff442b26,0xff352b48,0xff101e18,0xff301b40,0xff171c27,0xff432e2d,0xff191711,0xff1d243c,0xff322925,0xff392938,0xff15323b,0xff3b211c,0xff302039,0xff101f18,0xff203542,0xff252f23,0xff191a20,0xff32263e,0xff25313e,0xff30362a,0xff352923,0xff3b2934,0xff1d2340,0xff19352f,0xff243746,0xff38281e,0xff35253e,0xff11151d,0xff412b24,0xff20352d};
    public static int[] matchingPresets(String query){String q=query==null?"":query.strip().toLowerCase(java.util.Locale.ROOT);String[] tokens=q.split("\\s+");return java.util.stream.IntStream.range(0,THEMES.length).filter(i->{String name=THEMES[i].toLowerCase(java.util.Locale.ROOT);for(String word:tokens)if(!name.contains(word))return false;return true;}).toArray();}
    public static int themeCount(){return THEMES.length;}
    public int presetIndex(){return theme;}
    public static String presetName(int i){return THEMES[Math.floorMod(i,THEMES.length)];}
    public static int presetAccent(int i){return i==0?0xffb89be6:ACCENTS[Math.floorMod(i,THEMES.length)];}
    public static int presetBackground(int i){return BACKGROUNDS[Math.floorMod(i,THEMES.length)];}
    public void cycleTheme(){theme=(theme+1)%THEMES.length;}
    public String themeName(){return THEMES[theme];}
    private volatile int accentOverride,backgroundOverride,density,artVisibility,panelOpacity;
    public int themeAccent(int artwork){return accentOverride!=0?accentOverride:theme==0?artwork:ACCENTS[theme];}
    public int themeBackground(){return backgroundOverride!=0?backgroundOverride:BACKGROUNDS[theme];}
    public String accentName(){return accentOverride==0?"Theme":String.format("#%06X",accentOverride&0xffffff);}
    public String backgroundName(){return backgroundOverride==0?"Theme":String.format("#%06X",backgroundOverride&0xffffff);}
    public void cycleAccent(){accentOverride=nextColor(accentOverride,ACCENTS);}
    public void cycleBackground(){backgroundOverride=nextColor(backgroundOverride,BACKGROUNDS);}
    private static int nextColor(int current,int[] palette){if(current==0)return palette[1];for(int i=1;i<palette.length;i++)if(palette[i]==current)return i+1<palette.length?palette[i+1]:0;return 0;}
    public void editColor(boolean bg,int channel,int direction){int c=bg?themeBackground():themeAccent(0xffb89be6);int shift=(2-Math.floorMod(channel,3))*8;int value=(c>>>shift)&255;int next=Math.floorMod(value+direction*17,256);int out=0xff000000|(c&0xffffff&~(255<<shift))|(next<<shift);if(bg)backgroundOverride=out;else accentOverride=out;}
    public void resetPalette(){accentOverride=backgroundOverride=0;}
    public String densityName(){return switch(density){case 1->"Compact";case 2->"Spacious";default->"Normal";};}
    public int searchRowHeight(){return density==1?30:density==2?40:32;}
    public void cycleDensity(){density=(density+1)%3;}
    public String artworkVisibilityName(){return switch(artVisibility){case 1->"Hidden";case 2->"Always";default->"Auto";};}
    public void cycleArtworkVisibility(){artVisibility=(artVisibility+1)%3;}
    public String panelOpacityName(){return switch(panelOpacity){case 1->"Translucent";case 2->"Solid";default->"Balanced";};}
    public int glassAlpha(int base){return switch(panelOpacity){case 1->Math.max(80,base-50);case 2->255;default->base;};}
    public void cyclePanelOpacity(){panelOpacity=(panelOpacity+1)%3;}
    public void applyDisplayPreset(int index){theme=Math.floorMod(index,THEMES.length);resetPalette();menuFinish=theme==5||theme==6||theme==7||theme==13||theme==14||theme==26||theme==28?1:0;miniOpacity=theme==7?2:0;artSize=theme==8||theme==9||theme==21||theme==27?2:0;density=theme==7||theme==13?1:theme==16||theme==25?2:0;panelOpacity=theme==7||theme==14||theme==28?2:0;artVisibility=0;
        atmosphere.applyTheme(theme==0,theme>=30?io.github.katsuraz.shatsu.artwork.Artwork.mix(BACKGROUNDS[theme],ACCENTS[theme],.22f):BACKGROUNDS[theme],theme>=30&&theme!=37&&theme!=40);
        if(theme>=42){int n=theme-42;menuFinish=new int[]{1,1,0,3,3,4,7,1,3,2,0,3}[n];selectFont(new int[]{4,5,3,13,8,7,4,11,12,4,5,5}[n]);density=n==9?1:0;panelOpacity=n==9?2:0;atmosphere.transparency(menuFinish>=3?15:0);atmosphere.gloss(menuFinish>=3?35:0);if(n==9)atmosphere.applyTheme(false,BACKGROUNDS[theme],false);}
        else if(theme>=30){int n=theme-30;menuFinish=new int[]{1,3,0,3,4,1,3,2,7,0,1,3}[n];motion=2;density=n==7||n==10?1:0;performance=0;selectFont(new int[]{3,8,5,13,7,2,11,14,4,5,4,8}[n]);atmosphere.transparency(menuFinish>=3?18:0);atmosphere.gloss(menuFinish>=3?45:0);}
    }
    public static final String[] QUICK_SETUPS={"Cinematic","Normal","Minimal"};
    /** Quick setups affect appearance only, not playback, audio, positions or library data. */
    public void applyQuickSetup(int n){
        int mode=Math.max(0,Math.min(2,n));if(motion!=1)motion=2;
        menuFinish=mode==0?3:mode==1?0:1;density=mode==2?1:0;panelOpacity=mode==0?1:0;
        atmosphere.transparency(mode==0?22:mode==1?12:0);atmosphere.gloss(mode==0?35:0);atmosphere.density(mode==0?55:0);
        atmosphere.particles(mode==0?1:0);atmosphere.gradient(mode==0);atmosphere.albumTheme(mode==0);
        lyricStudio.selectLayout(mode==0?4:0);lyricStudio.spacing(mode==0?24:17);lyricStudio.selectHighlight(0);lyricStudio.selectFont(-1);
        extras.visualizer(mode==0?0:3);extras.blurredArtwork(mode==0);extras.reactiveAccents(mode==0);
        lyricsBox.appearance().followMenu();
    }
    public void nextDisplayPreset(){applyDisplayPreset(theme+1);}
    public int rowSurface(int original){return theme>=5?0xff000000|(io.github.katsuraz.shatsu.artwork.Artwork.mix(themeBackground(),themeAccent(0xffb89be6),.10f)&0xffffff):original;}
    public boolean miniPlayer(){return miniPlayer;}
    public void toggleMiniPlayer(){miniPlayer=!miniPlayer;}
    public boolean glow(){return glow&&!lightweight();}
    public void toggleGlow(){glow=!glow;}
    public boolean nextLine(){return !hideNext;}
    public void toggleNextLine(){hideNext=!hideNext;}
    private volatile int hudHeader;
    public int hudHeader(){return hudHeader;}
    public String hudHeaderName(){return switch(hudHeader){case 1->"Off";case 2->"Title";case 3->"Title + artist";default->"Playing now";};}
    public void cycleHudHeader(){hudHeader=(hudHeader+1)%4;}
    private volatile int offset,color,size=1,height=1;
    public boolean enabled(){return enabled;}
    public void toggle(){enabled=!enabled;}
    public Mode mode(){return mode;}
    public void cycleMode(){toggleSpatial();}
    public boolean sky(){return spatial.enabled()&&!skyFailed&&!(shaderActive&&spatial.fallback());}
    public boolean hud(){return enabled;}
    public boolean fallback(){return spatial.enabled()&&(skyFailed||shaderActive&&spatial.fallback());}
    public boolean shaderFallback(){return spatial.fallback();}
    public void toggleShaderFallback(){spatial.cycle(6);}
    public void shaderActive(boolean value){shaderActive=value;}
    public int offset(){return offset;}
    public void adjust(int delta){offset=Math.max(-10000,Math.min(10000,offset+delta));}
    public void reset(){offset=0;}
    public int color(){return COLORS[color];}
    public String colorName(){return NAMES[color];}
    public void cycleColor(){color=(color+1)%COLORS.length;}
    public int size(){return size;}
    public String sizeName(){return switch(size){case 0->"Small";case 2->"Large";default->"Medium";};}
    public float scale(){return switch(size){case 0->.78f;case 2->1.28f;default->1f;};}
    public void cycleSize(){size=(size+1)%3;}
    public int height(){return height;}
    public String heightName(){return switch(height){case 0->"Low";case 2->"High";default->"Mid";};}
    public double elevation(){return switch(height){case 0->.12;case 2->.36;default->.24;};}
    public void cycleHeight(){height=(height+1)%3;}
    public record Preferences(boolean enabled,Mode mode,int offset,int color,int size,int height,boolean shaderFallback,boolean miniPlayer,boolean noGlow,boolean hideNext,int theme,int performance,int miniCorner,int miniSize,int miniOpacity,int menuFinish,int motion,int miniArt,int lyricArt,int artSize,int distance,int skyAnchor,SpatialSettings.Preferences spatial,int hudHeader,int accentOverride,int backgroundOverride,int density,int artVisibility,int panelOpacity,int fontChoice,boolean libraryCollapsed,boolean playingCollapsed,Atmosphere.Preferences atmosphere,LyricStudio.Preferences lyricStudio,LyricsBoxSettings.Preferences lyricsBox,PlayerExtras.Preferences extras){
        public Preferences(boolean enabled,Mode mode,int offset,int color,int size,int height,boolean shaderFallback){this(enabled,mode,offset,color,size,height,shaderFallback,false,false,false,0,0,0,0,0,0,0,0,0,0,0,0,null,0,0,0,0,0,0,0,false,false,null,null,null,null);}
    }
    public Preferences preferences(){return new Preferences(enabled,mode,offset,color,size,height,shaderFallback,miniPlayer,!glow,hideNext,theme,performance,miniCorner,miniSize,miniOpacity,menuFinish,motion,miniArt,lyricArt,artSize,distance,skyAnchor,spatial.preferences(),hudHeader,accentOverride,backgroundOverride,density,artVisibility,panelOpacity,fontChoice,libraryCollapsed,playingCollapsed,atmosphere.preferences(),lyricStudio.preferences(),lyricsBox.preferences(),extras.preferences());}
    public void restore(Preferences p){if(p==null)return;enabled=p.enabled();mode=p.mode()==null?Mode.HUD:p.mode();offset=Math.max(-10000,Math.min(10000,p.offset()));color=Math.max(0,Math.min(COLORS.length-1,p.color()));size=Math.max(0,Math.min(2,p.size()));height=Math.max(0,Math.min(2,p.height()));shaderFallback=p.shaderFallback();miniPlayer=p.miniPlayer();glow=!p.noGlow();hideNext=p.hideNext();theme=Math.max(0,Math.min(THEMES.length-1,p.theme()));performance=Math.max(0,Math.min(2,p.performance()));miniCorner=Math.max(0,Math.min(3,p.miniCorner()));miniSize=Math.max(0,Math.min(2,p.miniSize()));miniOpacity=Math.max(0,Math.min(2,p.miniOpacity()));menuFinish=Math.max(0,Math.min(7,p.menuFinish()));motion=Math.max(0,Math.min(4,p.motion()));accentOverride=p.accentOverride()==0?0:0xff000000|(p.accentOverride()&0xffffff);backgroundOverride=p.backgroundOverride()==0?0:0xff000000|(p.backgroundOverride()&0xffffff);density=Math.max(0,Math.min(2,p.density()));artVisibility=Math.max(0,Math.min(2,p.artVisibility()));panelOpacity=Math.max(0,Math.min(2,p.panelOpacity()));fontChoice=Math.max(0,Math.min(FONTS.length-1,p.fontChoice()));libraryCollapsed=p.libraryCollapsed();playingCollapsed=p.playingCollapsed();atmosphere.restore(p.atmosphere());lyricStudio.restore(p.lyricStudio());lyricsBox.restore(p.lyricsBox());extras.restore(p.extras());miniArt=Math.max(0,Math.min(2,p.miniArt()));lyricArt=Math.max(0,Math.min(2,p.lyricArt()));artSize=Math.max(0,Math.min(2,p.artSize()));distance=Math.max(0,Math.min(2,p.distance()));skyAnchor=Math.max(0,Math.min(1,p.skyAnchor()));hudHeader=Math.max(0,Math.min(3,p.hudHeader()));if(p.spatial()!=null)spatial.restore(p.spatial());else spatial.migrate(p.enabled()&&p.mode()==Mode.SKY,p.color(),p.size(),p.height(),p.distance(),p.skyAnchor(),p.shaderFallback());}
}
