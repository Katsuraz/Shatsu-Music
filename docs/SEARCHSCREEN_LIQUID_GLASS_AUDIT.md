# SearchScreen Liquid Glass Audit & Ready Patch

**Date:** 2026-12-23  
**Target:** `src/client/java/io/github/katsuraz/shatsu/ui/SearchScreen.java` (lines 1983–1994 & 2018–2021)  
**Status:** Verified against `beta-1.6.9` (`133a216`). Not yet applied because `SearchScreen.java` is 266 KB (patch provided below for clean `git apply`).

## Verified Gaps

1. **`glossPanel` (lines 1983–1994):** Renders rounded translucent base, top specular sheen, and bottom accent edge, but omits the 1 px left/right bevel rim highlights now shared by `MenuChrome.panel` and `MenuChrome.hudCard`.
2. **`button` disabled state (line 2018):** When `lyricDisplay.glossy()` is true, `button(...)` renders `mixColor(base, accent, .20f + .22f * a)` regardless of `enabled`, so disabled buttons look visually identical to enabled buttons in Liquid Glass mode.
3. **`button` text contrast (line 2021):** When `lyricDisplay.glossy()` is true, button text uses hardcoded `0xfffcf4ff` / `0xff898092` instead of `chromeStyle().buttonText(...)`, risking low contrast on light themes (e.g., Paper, Silver Gloss, or bright custom palettes).

## Ready-to-Apply Patch

```diff
--- a/src/client/java/io/github/katsuraz/shatsu/ui/SearchScreen.java
+++ b/src/client/java/io/github/katsuraz/shatsu/ui/SearchScreen.java
@@ -1989,6 +1989,11 @@
             gradient(g,x+radius,y+2,r-radius,y+2+depth,(shine<<24)|0xffffff,0x00ffffff);
             if(mode==5||mode==6){int cy=y+(b-y)*2/3;gradient(g,x+3,cy,r-3,b-2,0x00ffffff,((shine/3)<<24)|0xffffff);}
             if(p.animateGradient()&&lyricDisplay.animate()&&b-y>20&&r-x>60){int yy=y+3+(int)((b-y-10)*(.5+.5*Math.sin(atmosphereTime*.7)));gradient(g,x+4,yy,r-4,Math.min(b-2,yy+5),((shine/4)<<24)|0xffffff,0x00ffffff);}
+            if(b-y>12){
+                var rim=MenuStyle.of(base,accent,0xfffcf4ff);
+                fill(g,x+1,y+radius,x+2,b-radius,rim.rimHighlight(a));
+                fill(g,r-2,y+radius,r-1,b-radius,rim.rimShade(a));
+            }
             fill(g,x+radius,b-2,r-radius,b-1,((shine/3)<<24)|(accent&0xffffff));
         }
     }
@@ -2015,10 +2020,10 @@
         if(enabled)soundArea(x,y,r,b);boolean hover=enabled&&inside(mx,my,x,y,r,b);
         int base=menuBackground();
         float a=motion.hover("button:"+text+":"+x+":"+y+":"+r+":"+b,hover);
-        if(lyricDisplay.glossy()){glossPanel(g,x,y,r,b,mixColor(base,accent,.20f+.22f*a),mixColor(base,0xff101015,.3f));}else if(lyricDisplay.modern()){rounded(g,x,y,r,b,MenuStyle.RADIUS,chromeStyle().button(false,enabled,a));}else panel(g,x,y,r,b,mixColor(base,accent,enabled?.24f+.19f*a:.08f),mixColor(base,accent,enabled?.12f+.10f*a:.03f));
+        if(lyricDisplay.glossy()){glossPanel(g,x,y,r,b,mixColor(base,accent,enabled?.20f+.22f*a:.06f),mixColor(base,0xff101015,.3f));}else if(lyricDisplay.modern()){rounded(g,x,y,r,b,MenuStyle.RADIUS,chromeStyle().button(false,enabled,a));}else panel(g,x,y,r,b,mixColor(base,accent,enabled?.24f+.19f*a:.08f),mixColor(base,accent,enabled?.12f+.10f*a:.03f));
         if(!lyricDisplay.modern()&&a>.01f&&r-x>8)fill(g,x+4,b-2,r-4,b-1,((int)(110*a)<<24)|(accent&0xffffff));
         String label=trim(text,Math.max(2,r-x-6));if(!label.equals(text))tip(text,x,y,r,b,mx,my);
-        if(lyricDisplay.modern()&&!lyricDisplay.glossy()){var style=chromeStyle();label(g,font,label,(x+r-textWidth(label))/2,(y+b-9)/2,style.buttonText(style.button(false,enabled,a),enabled),false);}else text(g,font,label,(x+r-textWidth(label))/2,(y+b-9)/2,enabled?0xfffcf4ff:0xff898092,false);
+        if(lyricDisplay.modern()||lyricDisplay.glossy()){var style=chromeStyle();int backdrop=lyricDisplay.glossy()?mixColor(mixColor(base,accent,enabled?.20f+.22f*a:.06f),mixColor(base,0xff101015,.3f),.55f):style.button(false,enabled,a);label(g,font,label,(x+r-textWidth(label))/2,(y+b-9)/2,style.buttonText(backdrop,enabled),false);}else text(g,font,label,(x+r-textWidth(label))/2,(y+b-9)/2,enabled?0xfffcf4ff:0xff898092,false);
     }
```

## Notes
- Preserves all hitboxes, routes, scroll state, transition snapshots, and input routing.
- Keeps `SearchScreen` as the single native UI owner with zero duplicate renderers or theme stores.
