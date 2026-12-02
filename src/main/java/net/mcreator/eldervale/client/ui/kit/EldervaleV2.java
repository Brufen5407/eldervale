package net.mcreator.eldervale.client.ui.kit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.systems.RenderSystem;

/** Review-02 skin. Deliberately opt-in: the HUD and unapproved screens keep their existing art. */
public final class EldervaleV2 {
    public static final int GOLD = 0xffcbb68b, IVORY = 0xffe6e2d7, MUTED = 0xffa4b3bd;
    public static final int CYAN = 0xff97d8de, LINE = 0xff4b626f, GREEN = 0xff9fceaa;
    public static final ResourceLocation BRAND = UiKit.tex("brand_v2");
    public static final ResourceLocation CREST = UiKit.tex("crest_v2");
    public static final ResourceLocation LOCK = UiKit.tex("lock_v2");
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath("eldervale", "eldervale_body");

    private EldervaleV2() {}
    public static Component body(String s) { return Component.literal(s).withStyle(style -> style.withFont(BODY)); }
    public static float width(String s, float scale) { return Minecraft.getInstance().font.width(body(s))*scale; }
    public static String ellipsize(String s, float max, float scale) {
        if(width(s,scale)<=max) return s;
        while(s.length()>1 && width(s+"...",scale)>max) s=s.substring(0,s.length()-1);
        return s+"...";
    }
    public static void plain(GuiGraphics g,String s,float x,float y,float scale,int color) {
        if(s == null || s.isEmpty()) return;
        g.pose().pushPose(); g.pose().translate(x,y,0); g.pose().scale(scale,scale,1);
        g.drawString(Minecraft.getInstance().font,body(s),0,0,color,false); g.pose().popPose();
    }
    public static void outlined(GuiGraphics g,String s,float x,float y,float scale,int color,int unused) { plain(g,s,x,y,scale,color); }
    public static void outlinedC(GuiGraphics g,String s,float x,float y,float scale,int color,int unused) { plain(g,s,x-width(s,scale)/2,y,scale,color); }
    public static void outlinedR(GuiGraphics g,String s,float x,float y,float scale,int color,int unused) { plain(g,s,x-width(s,scale),y,scale,color); }
    public static void heading(GuiGraphics g,Font f,String s,int cx,int y,float scale,int color) {
        Component c=UiKit.title(s);g.pose().pushPose();g.pose().translate(cx,y,0);g.pose().scale(scale,scale,1);
        g.drawString(f,c,-f.width(c)/2,0,color,false);g.pose().popPose();
    }
    public static void outline(GuiGraphics g,int x,int y,int w,int h,int color) {
        if(w<=1||h<=1)return;
        g.fill(x,y,x+w,y+1,color);g.fill(x,y+h-1,x+w,y+h,color);
        g.fill(x,y+1,x+1,y+h-1,color);g.fill(x+w-1,y+1,x+w,y+h-1,color);
    }
    public static void panel(GuiGraphics g,int x,int y,int w,int h) {
        g.fill(x-2,y-2,x+w+2,y+h+2,0x74020a10);
        g.fillGradient(x,y,x+w,y+h,0xeb1a2c3d,0xf00c1824);
        outline(g,x,y,w,h,0xff796d52);
        outline(g,x+3,y+3,w-6,h-6,0x903d5664);
        for(int i=0;i<4;i++){
            int xx=(i%2==0?x:x+w-9),yy=(i<2?y:y+h-9);
            int hy=i<2?yy:yy+8,vx=i%2==0?xx:xx+8;
            g.fill(xx,hy,xx+9,hy+1,GOLD);g.fill(vx,yy,vx+1,yy+9,GOLD);
            UiKit.diamond(g,vx+(i%2==0?3:-3),hy+(i<2?3:-3),1,GOLD);
        }
    }
    public static void inset(GuiGraphics g,int x,int y,int w,int h){
        g.fillGradient(x,y,x+w,y+h,0xc0142532,0xa9091520);outline(g,x,y,w,h,0xa34b616e);
    }
    public static void row(GuiGraphics g,int x,int y,int w,int h,boolean selected){
        g.fillGradient(x,y,x+w,y+h,selected?0xd82a4958:0xb51b2c39,0xa90d1b25);
        outline(g,x,y,w,h,selected?CYAN:0x99485e69);
    }
    public static void button(GuiGraphics g,int x,int y,int w,int h,boolean selected,boolean hover,boolean enabled,boolean danger){
        button(g,x,y,w,h,selected,hover,enabled,danger,1.0F);
    }
    public static void button(GuiGraphics g,int x,int y,int w,int h,boolean selected,boolean hover,boolean enabled,boolean danger,float alpha){
        int top=!enabled?0x26323a:danger?0x4c3235:selected||hover?0x2d5663:0x20323f;
        int bottom=!enabled?0x18202a:danger?0x241d24:selected||hover?0x142f3e:0x101f2a;
        int edge=!enabled?0x53606b:danger?0xb57b75:selected||hover?CYAN:GOLD;
        if(enabled&&(selected||hover))UiKit.glowRect(g,x,y,w,h,CYAN,0.12F*alpha,2);
        g.fillGradient(x,y,x+w,y+h,UiKit.argb(top,Math.round(230*alpha)),UiKit.argb(bottom,Math.round(244*alpha)));
        outline(g,x,y,w,h,UiKit.argb(edge,Math.round(205*alpha)));
        if(w>=12&&h>=9){int c=UiKit.argb(edge,Math.round(255*alpha));g.fill(x+1,y+1,x+5,y+2,c);g.fill(x+w-5,y+h-2,x+w-1,y+h-1,c);}
    }
    public static void texture(GuiGraphics g,ResourceLocation id,int x,int y,int w,int h,int tw,int th){
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        g.blit(id,x,y,w,h,0F,0F,tw,th,tw,th);
    }
    public static void attributeIcon(GuiGraphics g,int index,int x,int y,int size){
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        g.blit(UiKit.tex("attribute_icons_v2"),x,y,size,size,index*16F,0F,16,16,96,16);
    }
    public static void background(GuiGraphics g,int w,int h){
        g.fillGradient(0,0,w,h,0x330a1824,0x69050e18);
    }
}
