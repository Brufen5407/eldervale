package net.mcreator.eldervale.client.ui.kit;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.mcreator.eldervale.client.ui.settings.RpgPreferences;

/** Shared fantasy glass rendering. All coordinates are in the caller's coordinate space. */
public final class FantasyUi {
    public static final int IVORY=0xFFF8E9CC, MUTED=0xFFB4B5DB, GOLD=0xFFF6D187, CYAN=0xFF53DEF9,
        VIOLET=0xFFAC70FF, GREEN=0xFF7EE6A0, RED=0xFFFF7889;
    private FantasyUi(){}
    public static void panel(GuiGraphics g,int x,int y,int w,int h,int accent){
        if(w<4||h<4)return;
        float opacity=RpgPreferences.contrast()?1F:RpgPreferences.opacity();
        UiKit.glowRect(g,x,y,w,h,accent,0.12F,4);
        g.fill(x-2,y-2,x+w+2,y+h+2,0x77040813);
        g.fillGradient(x,y,x+w,y+h,UiKit.withAlpha(0x21184D,opacity),UiKit.withAlpha(0x0C1737,opacity));
        EldervaleV2.outline(g,x,y,w,h,GOLD);
        EldervaleV2.outline(g,x+3,y+3,w-6,h-6,0x805B65A9);
        UiKit.ornateCorners(g,x,y,w,h);
        UiKit.gradientH(g,x+12,y+1,w-24,1,0x00A77DFF,0xFF63CBFF);
    }
    public static void inset(GuiGraphics g,int x,int y,int w,int h){
        if(w<3||h<3)return;
        g.fillGradient(x,y,x+w,y+h,RpgPreferences.contrast()?0xFF1E2242:0xA5242554,0xC40B1733);
        EldervaleV2.outline(g,x,y,w,h,0x997D75B8);
    }
    public static void card(GuiGraphics g,int x,int y,int w,int h,int accent,boolean selected){
        if(w<4||h<4)return;
        if(selected)UiKit.glowRect(g,x,y,w,h,accent,0.35F,3);
        g.fillGradient(x,y,x+w,y+h,RpgPreferences.contrast()?(selected?0xFF3B255F:0xFF1E243C):(selected?0xD448347D:0xB92B255B),RpgPreferences.contrast()?0xFF090D19:0xE00D1835);
        EldervaleV2.outline(g,x,y,w,h,selected?accent:0xAAAE91CA);
        if(selected)EldervaleV2.outline(g,x+2,y+2,w-4,h-4,0xAA5BCFFF);
        g.fill(x+3,y+3,x+4,y+h-3,selected?accent:0x7BC3A0F0);
    }
    public static void center(GuiGraphics g,Font f,String label,int cx,int y,float scale,int color){
        g.pose().pushPose();g.pose().translate(cx,y,0);g.pose().scale(scale,scale,1);
        g.drawString(f,label,-f.width(label)/2,0,color,true);g.pose().popPose();
    }
    public static void title(GuiGraphics g,Font f,String label,int cx,int y,float scale){
        EldervaleV2.heading(g,f,label,cx,y,scale,GOLD);
    }
    public static void gem(GuiGraphics g,int cx,int cy,int radius,int accent){
        UiKit.glowRect(g,cx-radius,cy-radius,radius*2,radius*2,accent,0.22F,3);
        UiKit.diamond(g,cx,cy,radius,GOLD);
        UiKit.diamond(g,cx,cy,Math.max(1,radius-1),accent);
        UiKit.diamond(g,cx-1,cy-1,Math.max(1,radius/3),0xFFE9F7FF);
    }
    public static void item(GuiGraphics g,Font font,ItemStack stack,int x,int y,int size){
        if(stack.isEmpty())return;
        g.pose().pushPose();g.pose().translate(x,y,0);
        float s=size/16F;g.pose().scale(s,s,1);
        g.renderItem(stack,0,0);g.pose().popPose();
    }
    public static void slot(GuiGraphics g,int x,int y,int size,boolean selected){
        UiKit.nineSlice(g,UiKit.SLOT,x,y,size,size,0,0,18,18,18,18,2);
        if(selected){UiKit.glowRect(g,x,y,size,size,CYAN,0.27F,2);EldervaleV2.outline(g,x,y,size,size,CYAN);}
    }
    public static String fit(Font f,String s,int w){
        if(s==null)return "";
        if(f.width(s)<=w)return s;
        return f.plainSubstrByWidth(s,Math.max(1,w-f.width("...")))+"...";
    }
    public static void bar(GuiGraphics g,int x,int y,int w,int h,double ratio,int color){
        g.fill(x-1,y-1,x+w+1,y+h+1,0xFF070C1B);
        g.fill(x,y,x+w,y+h,0xFF171434);
        int a=(int)Math.round(w*Math.max(0,Math.min(1,Double.isFinite(ratio)?ratio:0)));
        if(a>0){
            g.fillGradient(x,y,x+a,y+h,UiKit.lerpColor(color,0xFFFFFFFF,0.30F)|0xFF000000,color);
            g.fill(x,y,x+a,y+1,0x88FFFFFF);
        }
        EldervaleV2.outline(g,x-1,y-1,w+2,h+2,0xBFAE8CDA);
    }
}
