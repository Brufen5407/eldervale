package net.mcreator.eldervale.client.ui.loading;

import java.io.InputStream;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.mcreator.eldervale.client.ui.kit.EldervaleV2;
import net.mcreator.eldervale.client.ui.kit.UiKit;

/** Draws an overlay only. Vanilla/NeoForge own progress, errors, lifecycle and resource reload. */
public final class EldervaleLoadingArt {
    private static final ResourceLocation EARLY_BRAND=ResourceLocation.fromNamespaceAndPath("eldervale","runtime_loading_brand");
    private static final ResourceLocation VILLAGE=UiKit.tex("bg_glass_village");
    private static boolean brandReady=false;
    private static long retryAt=0L;
    private EldervaleLoadingArt(){}

    /** The main resource pack can be reloading; use an embedded immutable PNG, not a font/resource-pack dependency. */
    public static boolean prepareResourceBrand(){
        if(brandReady)return true;
        long now=System.currentTimeMillis();
        if(now<retryAt)return false;
        retryAt=now+1000L;
        try(InputStream in=EldervaleLoadingArt.class.getResourceAsStream("/assets/eldervale/textures/gui/menu/brand_v2.png")){
            if(in==null)return false;
            DynamicTexture texture=new DynamicTexture(NativeImage.read(in));
            Minecraft.getInstance().getTextureManager().register(EARLY_BRAND,texture);
            brandReady=true;
            return true;
        }catch(Exception e){
            return false; // leave native loading screen running rather than interrupt its startup
        }
    }

    /** Progress is the real reload instance. Null/negative progress is deliberately indeterminate. */
    public static void resources(GuiGraphics g,float progress){
        if(!prepareResourceBrand())return;
        draw(g,false,"Loading resources",progress,EARLY_BRAND);
    }
    public static void world(GuiGraphics g,int progress){
        g.pose().pushPose();
        try {
            g.pose().translate(0,0,500);
            draw(g,true,"Entering Eldervale",progress<0?-1F:progress/100F,EldervaleV2.BRAND);
            g.flush();
        } finally { g.pose().popPose(); }
    }
    private static void draw(GuiGraphics g,boolean scene,String status,float progress,ResourceLocation brand){
        int w=g.guiWidth(),h=g.guiHeight();
        if(w<=0||h<=0)return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1F,1F,1F,1F);
        g.fillGradient(0,0,w,h,0xff172d3d,0xff08131f);
        if(scene){
            float scale=Math.max(w/1280F,h/720F);
            int sw=Math.round(1280*scale),sh=Math.round(720*scale);
            EldervaleV2.texture(g,VILLAGE,(w-sw)/2,(h-sh)/2,sw,sh,1280,720);
            g.fillGradient(0,0,w,h,0x65101e2c,0xbd081520);
        }
        // Fine gold perimeter and geometric compass rings, intentionally static.
        EldervaleV2.outline(g,6,6,w-12,h-12,0x887d6e53);
        int sz=Math.min(w/2,Math.round(h*0.68F));
        int bh=Math.round(sz*360F/512F),bx=(w-sz)/2,by=Math.max(9,(h*53/100-bh)/2);
        EldervaleV2.texture(g,brand,bx,by,sz,bh,512,360);
        int cx=w/2,sy=Math.min(h-48,Math.max(by+bh+6,h*65/100));
        Minecraft mc=Minecraft.getInstance();
        if(mc.font!=null){
            // During the initial resource reload the Minecraft font is already initialized; use its
            // safe default until the Eldervale TTF is available. World loading uses the custom font.
            if(scene)EldervaleV2.heading(g,mc.font,status,cx,sy,1.15F,EldervaleV2.IVORY);
            else g.drawCenteredString(mc.font,status,cx,sy,EldervaleV2.IVORY);
        }
        int tw=Math.min(Math.max(80,w*42/100),w-28),th=9,tx=(w-tw)/2,ty=Math.min(h-22,sy+22);
        g.fill(tx,ty,tx+tw,ty+th,0xd8091721);
        EldervaleV2.outline(g,tx,ty,tw,th,EldervaleV2.GOLD);
        int inner=tw-4;
        if(progress>=0F){
            float p=Math.max(0F,Math.min(1F,progress));
            int fw=Math.round(inner*p);
            if(fw>0)g.fillGradient(tx+2,ty+2,tx+2+fw,ty+th-2,0xffb7e7e5,0xff4b8fa0);
            if(mc.font!=null){
                String pct=Math.round(p*100F)+"%";
                int px=tx+tw+6;
                if(px+mc.font.width(pct)<=w-2)g.drawString(mc.font,pct,px,ty,EldervaleV2.IVORY,false);
            }
        }else{
            int seg=Math.max(7,inner/4);
            double f=(System.currentTimeMillis()%1500L)/1500.0;
            int x=tx+2+(int)((inner-seg)*(0.5-0.5*Math.cos(f*2*Math.PI)));
            g.fillGradient(x,ty+2,x+seg,ty+th-2,0xffb7e7e5,0xff4b8fa0);
        }
    }
}
