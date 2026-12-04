package net.mcreator.eldervale.client.ui.settings;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.mcreator.eldervale.client.ui.kit.EldervaleButton;
import net.mcreator.eldervale.client.ui.kit.FantasyUi;
import net.mcreator.eldervale.client.ui.kit.MenuGlyphs;
import net.mcreator.eldervale.client.ui.kit.UiKit;

/**
 * Concept 01: category hub with Eldervale-rendered controls throughout.
 * Native option controls stay registered for their original input, validation,
 * device-dependent limits, tooltips, narration and callbacks, but not their sprites.
 */
public final class EldervaleSettingsScreen extends Screen {
    public enum Category { GRAPHICS, AUDIO, CONTROLS, INTERFACE, ACCESSIBILITY }
    private final Screen parent;
    private Category category;
    private int page, x,y,w,h,perPage;
    private KeyMapping capture;
    private String information="";
    private final List<OptionInstance<?>> resets=new ArrayList<>();
    private final List<String> preferenceKeys=new ArrayList<>();
    private final List<Entry> entries=new ArrayList<>();
    private record Entry(String label,Factory factory,boolean nativeOption){
        Entry(String label,Factory factory){this(label,factory,false);}
    }
    // Mojang-mapped 1.21.1 slider position, read only for the cosmetic live thumb.
    private static final Field NATIVE_SLIDER_VALUE=findNativeSliderField();
    private boolean drawingWidgets;
    @FunctionalInterface private interface Factory {AbstractWidget create(int x,int y,int w);}
    public EldervaleSettingsScreen(Screen parent){this(parent,null);}
    public EldervaleSettingsScreen(Screen parent,Category start){super(Component.literal("Settings"));this.parent=parent;this.category=start;}
    @Override public boolean isPauseScreen(){return parent!=null&&parent.isPauseScreen();}
    @Override public void onClose(){
        if(capture!=null){capture=null;rebuild();return;}
        minecraft.options.save();
        if(category!=null){category=null;page=0;rebuild();return;}
        minecraft.setScreen(parent);
    }
    @Override protected void init(){
        w=Math.min(width-10,440);h=Math.min(height-8,292);x=(width-w)/2;y=(height-h)/2;
        rebuild();
    }
    private void rebuild(){
        clearWidgets();entries.clear();resets.clear();preferenceKeys.clear();
        if(category==null){hub();return;}
        switch(category){
            case GRAPHICS->{
                nativeOption("Render distance","renderDistance");nativeOption("Simulation distance","simulationDistance");
                nativeOption("FPS limit","framerateLimit");nativeOption("VSync","enableVsync");nativeOption("Fullscreen","fullscreen");
                nativeOption("Graphics quality","graphicsMode");nativeOption("Brightness","gamma");nativeOption("Normal FOV","fov");
                nativeOption("Entity render distance","entityDistanceScaling");nativeOption("Clouds","cloudStatus");nativeOption("Smooth lighting","ambientOcclusion");
                nativeOption("Entity shadows","entityShadows");
                preset("Low",8,5,0.75);preset("Medium",12,8,1.0);preset("High",20,10,1.25);preset("Ultra",28,16,1.5);
            }
            case AUDIO->{
                for(SoundSource sound:SoundSource.values()){
                    OptionInstance<Double> source=minecraft.options.getSoundSourceOptionInstance(sound);
                    option(source);
                }
                rpgSlider("Skill effects","skillVolume",1F,0F,1F);
                rpgSlider("RPG interface","uiVolume",1F,0F,1F);
            }
            case CONTROLS->{
                nativeOption("Mouse sensitivity","sensitivity");nativeOption("Invert mouse","invertYMouse");
                for(KeyMapping k:minecraft.options.keyMappings)key(k);
            }
            case INTERFACE->{
                nativeOption("GUI scale","guiScale");
                nativeOption("Chat visibility","chatVisibility");nativeOption("Chat opacity","chatOpacity");
                nativeOption("Chat scale","chatScale");nativeOption("Chat line spacing","chatLineSpacing");nativeOption("Chat background","textBackgroundOpacity");
                nativeOption("Chat width","chatWidth");nativeOption("Chat height focused","chatHeightFocused");
                nativeOption("Chat height unfocused","chatHeightUnfocused");nativeOption("Chat delay","chatDelay");
                rpgSlider("RPG HUD scale","hudScale",1F,0.8F,1.3F);
                rpgSlider("Menu opacity","opacity",0.86F,0.60F,1F);
                toggle("Combat text","combatText",true);toggle("Party HUD","partyHud",true);
                toggle("RPG notifications","notifications",true);toggle("Menu animations","animations",true);
                for(String code:minecraft.getLanguageManager().getLanguages().keySet()){
                    String label="Language: "+code+(minecraft.options.languageCode.equals(code)?" (selected)":"");
                    action(label,()->{minecraft.getLanguageManager().setSelected(code);minecraft.options.languageCode=code;minecraft.options.save();minecraft.reloadResourcePacks();information="Language: "+code;rebuild();});
                }
            }
            case ACCESSIBILITY->{
                nativeOption("Subtitles","showSubtitles");nativeOption("Narrator","narrator");
                nativeOption("Screen effect scale","screenEffectScale");nativeOption("Damage tilt","damageTiltStrength");
                nativeOption("Darkness effect scale","darknessEffectScale");nativeOption("Glint speed","glintSpeed");
                nativeOption("Glint strength","glintStrength");nativeOption("Auto jump","autoJump");
                toggle("Reduce camera shake","reduceShake",false);toggle("Reduce flashes","reduceFlash",false);
                toggle("High contrast RPG menu","contrast",false);
            }
        }
        int cols=w>=260?2:1,rows=Math.max(1,(h-82)/24);
        perPage=rows*cols;int total=Math.max(1,(entries.size()+perPage-1)/perPage);
        page=Math.max(0,Math.min(page,total-1));
        int left=x+9,colW=(w-18-(cols-1)*5)/cols;
        for(int i=0;i<perPage&&page*perPage+i<entries.size();i++){
            int xx=left+(i%cols)*(colW+5),yy=y+32+(i/cols)*24;
            Entry entry=entries.get(page*perPage+i);
            AbstractWidget widget=entry.factory().create(xx,yy,colW);
            if(entry.nativeOption()){
                // One real listener/narratable + one visual adapter; never register a second input target.
                addWidget(widget);
                addRenderableOnly((g,mx,my,pt)->renderNativeOption(g,widget,mx,my,pt));
            }else{
                addRenderableWidget(widget);
            }
        }
        btn(x+8,y+6,47,19,"Back",()->{category=null;page=0;capture=null;rebuild();});
        btn(x+8,y+h-26,43,19,"Prev",()->{if(page>0){page--;capture=null;rebuild();}}).active=page>0;
        btn(x+55,y+h-26,43,19,"Next",()->{if(page+1<total){page++;capture=null;rebuild();}}).active=page+1<total;
        btn(x+w-103,y+h-26,95,19,"Reset category",this::resetCategory);
    }
    private void hub(){
        btn(x+8,y+6,51,19,"Back",()->{minecraft.options.save();minecraft.setScreen(parent);});
        int gap=5,cardW=(w-20-2*gap)/3,cardH=Math.max(34,(h-66-gap)/2);
        Category[] cats=Category.values();
        for(int i=0;i<cats.length;i++){
            int index=i,xx=i<3?x+10+i*(cardW+gap):x+(w-2*cardW-gap)/2+(i-3)*(cardW+gap),yy=y+32+(i<3?0:cardH+gap);
            // Real widget; draw the large illustrated label in render() over its empty visual button.
            addRenderableWidget(new CardButton(xx,yy,cardW,cardH,cats[i],()->{category=cats[index];page=0;rebuild();}));
        }
        btn(x+w-61,y+h-23,53,17,"Done",()->{minecraft.options.save();minecraft.setScreen(parent);});
    }
    private final class CardButton extends EldervaleButton{
        private final Category cat;
        CardButton(int x,int y,int w,int h,Category cat,Runnable r){super(x,y,w,h,Component.literal(label(cat)),b->r.run());this.cat=cat;}
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float pt){
            int x=getX(),y=getY(),w=getWidth(),h=getHeight();
            FantasyUi.card(g,x,y,w,h,FantasyUi.CYAN,isHoveredOrFocused());
            int size=Math.max(12,Math.min(48,Math.min(w-8,h-20)));
            MenuGlyphs.Glyph glyph=switch(cat){
                case GRAPHICS->MenuGlyphs.Glyph.GRAPHICS;
                case AUDIO->MenuGlyphs.Glyph.AUDIO;
                case CONTROLS->MenuGlyphs.Glyph.CONTROLS;
                case INTERFACE->MenuGlyphs.Glyph.INTERFACE;
                case ACCESSIBILITY->MenuGlyphs.Glyph.ACCESSIBILITY;
            };
            // Centre the badge in the icon region, leaving the original label/hitbox intact.
            int iconY=y+Math.max(2,(h-15-size)/2);
            MenuGlyphs.drawBadge(g,glyph,x+(w-size)/2,iconY,size,isHoveredOrFocused());
            FantasyUi.center(g,font,label(cat),x+w/2,y+h-13,Math.min(1F,(w-5F)/Math.max(1,font.width(label(cat)))),FantasyUi.IVORY);
        }
    }
    private static String label(Category c){return switch(c){case GRAPHICS->"Graphics";case AUDIO->"Audio";case CONTROLS->"Controls";case INTERFACE->"Interface";case ACCESSIBILITY->"Accessibility";};}
    private EldervaleButton btn(int x,int y,int w,int h,String label,Runnable r){
        return addRenderableWidget(new EldervaleButton(x,y,w,h,Component.literal(label),b->r.run()).accent(FantasyUi.CYAN));
    }
    // A small compatibility adapter: if an optional vanilla option is absent in this build, do not invent a setting.
    private OptionInstance<?> findOption(String getter){
        try{
            Object v=minecraft.options.getClass().getMethod(getter).invoke(minecraft.options);
            return v instanceof OptionInstance<?> opt?opt:null;
        }catch(ReflectiveOperationException e){return null;}
    }
    private void nativeOption(String label,String getter){
        OptionInstance<?> opt=findOption(getter);
        if(opt!=null)option(opt);
        else entries.add(new Entry(label,(x,y,w)->{
            var b=new EldervaleButton(x,y,w,20,Component.literal(FantasyUi.fit(font,label+" (unavailable)",w-8)),v->{});b.active=false;return b;
        }));
    }
    private void option(OptionInstance<?> opt){
        resets.add(opt);
        entries.add(new Entry("",(x,y,w)->opt.createButton(minecraft.options,x,y,w),true));
    }
    private static Field findNativeSliderField(){
        try{
            Field f=AbstractSliderButton.class.getDeclaredField("value");
            f.setAccessible(true);
            return f;
        }catch(ReflectiveOperationException|RuntimeException e){return null;}
    }
    private static double nativeSliderPosition(AbstractSliderButton slider){
        if(NATIVE_SLIDER_VALUE!=null)try{
            return NATIVE_SLIDER_VALUE.getDouble(slider);
        }catch(IllegalAccessException|RuntimeException ignored){}
        // Do not display a made-up value if a future mapping changes the field.
        return Double.NaN;
    }
    private void renderNativeOption(GuiGraphics g,AbstractWidget widget,int mx,int my,float pt){
        if(!widget.visible)return;
        // Run the native render lifecycle, including hover/tooltip and deferred slider
        // changes, outside the viewport. Keep the actual mouse coordinates and avoid
        // scissoring: AbstractWidget uses the active scissor to determine hover.
        g.pose().pushPose();
        g.pose().translate(-width-32.0F,-height-32.0F,0);
        try{
            widget.render(g,mx,my,pt);
        }finally{
            g.pose().popPose();
        }
        if(!widget.visible)return;
        if(widget instanceof AbstractSliderButton slider){
            renderSettingControl(g,slider,true,nativeSliderPosition(slider));
        }else{
            renderSettingControl(g,widget,false,Double.NaN);
        }
    }
    private void renderSettingControl(GuiGraphics g,AbstractWidget widget,boolean slider,double progress){
        int x=widget.getX(), y=widget.getY(), w=widget.getWidth(), h=widget.getHeight();
        boolean focused=widget.active&&widget.isHoveredOrFocused();
        int accent=widget.active?FantasyUi.CYAN:FantasyUi.MUTED;
        int textColor=widget.active?FantasyUi.IVORY:FantasyUi.MUTED;
        FantasyUi.card(g,x,y,w,h,accent,focused);
        if(w<16||h<12)return;
        String text=widget.getMessage().getString();
        int textWidth=Math.max(1,w-(slider?12:20));
        float scale=Math.min(0.90F,textWidth/(float)Math.max(1,font.width(text)));
        if(scale<0.7F){
            scale=0.7F;
            text=FantasyUi.fit(font,text,(int)(textWidth/scale));
        }
        if(slider){
            FantasyUi.center(g,font,text,x+w/2,y+2,scale,textColor);
            int start=x+7, length=w-14, trackY=y+h-7;
            boolean known=Double.isFinite(progress);
            double fill=known?Math.max(0,Math.min(1,progress)):0;
            FantasyUi.bar(g,start,trackY,length,3,fill,widget.active?FantasyUi.VIOLET:FantasyUi.MUTED);
            if(known){
                int thumb=start+(int)Math.round(length*fill);
                UiKit.diamond(g,thumb,trackY+1,3,focused?FantasyUi.CYAN:FantasyUi.GOLD);
                UiKit.diamond(g,thumb,trackY+1,1,textColor);
            }
        }else{
            FantasyUi.center(g,font,text,x+w/2-2,y+(h-8)/2,scale,textColor);
            // Custom gold cycle marker (also visible on keyboard focus).
            int cx=x+w-7,cy=y+h/2;
            UiKit.diamond(g,cx,cy,2,widget.active?FantasyUi.GOLD:FantasyUi.MUTED);
        }
    }
    private void preset(String name,int render,int sim,double entities){
        action("Preset: "+name,()->{
            setOption("renderDistance",render);setOption("simulationDistance",sim);setOption("entityDistanceScaling",entities);
            boolean low=name.equals("Low"), medium=name.equals("Medium");
            minecraft.options.graphicsMode().set(low?GraphicsStatus.FAST:GraphicsStatus.FANCY);
            minecraft.options.cloudStatus().set(low?CloudStatus.OFF:medium?CloudStatus.FAST:CloudStatus.FANCY);
            minecraft.options.entityShadows().set(!low);
            minecraft.options.ambientOcclusion().set(!low);
            minecraft.options.save();information="Applied "+name+" performance preset";rebuild();
        });
    }
    @SuppressWarnings({"rawtypes","unchecked"}) private void setOption(String getter,Object value){
        OptionInstance opt=findOption(getter);if(opt!=null)opt.set(value);
    }
    private void action(String name,Runnable act){
        entries.add(new Entry(name,(x,y,w)->new EldervaleButton(x,y,w,20,Component.literal(FantasyUi.fit(font,name,w-8)),b->act.run())));
    }
    private void toggle(String name,String key,boolean def){
        preferenceKeys.add(key);
        entries.add(new Entry(name,(x,y,w)->new EldervaleButton(x,y,w,20,Component.literal(FantasyUi.fit(font,name+": "+(RpgPreferences.flag(key,def)?"ON":"OFF"),w-8)),b->{RpgPreferences.put(key,!RpgPreferences.flag(key,def));rebuild();})));
    }
    private void rpgSlider(String name,String key,float def,float min,float max){
        preferenceKeys.add(key);
        entries.add(new Entry(name,(x,y,w)->new GlassSlider(x,y,w,name,key,def,min,max)));
    }
    private final class GlassSlider extends AbstractSliderButton{
        private final String name,key;private final float min,max;
        GlassSlider(int x,int y,int w,String name,String key,float def,float min,float max){
            super(x,y,w,20,Component.literal(name),(RpgPreferences.number(key,def,min,max)-min)/(max-min));
            this.name=name;this.key=key;this.min=min;this.max=max;updateMessage();
        }
        @Override protected void updateMessage(){if(name!=null)setMessage(Component.literal(name+": "+Math.round((min+value*(max-min))*100)+"%"));}
        @Override protected void applyValue(){if(key!=null)RpgPreferences.put(key,(float)(min+value*(max-min)));}
        @Override public void renderWidget(GuiGraphics g,int mx,int my,float pt){
            renderSettingControl(g,this,true,value);
        }
    }
    private void key(KeyMapping k){
        entries.add(new Entry(k.getName(),(x,y,w)->{
            String name=Component.translatable(k.getName()).getString();
            String current=k==capture?"Press a key":k.getTranslatedKeyMessage().getString();
            int available=Math.max(8,w-12-font.width(current));
            String label=FantasyUi.fit(font,name,available)+": "+current;
            return new EldervaleButton(x,y,w,20,Component.literal(FantasyUi.fit(font,label,w-6)),b->{capture=k;rebuild();});
        }));
    }
    private void finishKey(InputConstants.Key key){
        if(capture==null)return;
        capture.setKey(key);KeyMapping.resetMapping();minecraft.options.save();
        String conflict="";
        for(KeyMapping other:minecraft.options.keyMappings)
            if(other!=capture&&!capture.isUnbound()&&other.same(capture)){conflict="Conflicts with "+Component.translatable(other.getName()).getString();break;}
        information=conflict.isEmpty()?"Key saved":conflict;capture=null;rebuild();
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(capture!=null){
            finishKey(key==256?InputConstants.UNKNOWN:InputConstants.getKey(key,scan));return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(capture!=null){finishKey(InputConstants.Type.MOUSE.getOrCreate(button));return true;}
        return super.mouseClicked(mx,my,button);
    }
    @SuppressWarnings({"rawtypes","unchecked"}) private void resetCategory(){
        // OptionInstance's initialValue is its own validated default; do not reset locked or unrelated options.
        for(OptionInstance opt:resets)try{
            Field f=OptionInstance.class.getDeclaredField("initialValue");f.setAccessible(true);opt.set(f.get(opt));
        }catch(ReflectiveOperationException|RuntimeException e){information="Some native defaults could not be restored";}
        for(String key:preferenceKeys)RpgPreferences.reset(key);
        if(category==Category.CONTROLS){for(KeyMapping k:minecraft.options.keyMappings)k.setKey(k.getDefaultKey());KeyMapping.resetMapping();}
        minecraft.options.save();rebuild();
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float pt){
        if(drawingWidgets)return;
        if(minecraft.level==null)super.renderBackground(g,mx,my,pt);
        else g.fillGradient(0,0,width,height,0x350A1028,0x550A0820);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        renderBackground(g,mx,my,pt);FantasyUi.panel(g,x,y,w,h,FantasyUi.VIOLET);
        FantasyUi.title(g,font,category==null?"Settings":label(category),x+w/2,y+8,1.2F);
        UiKit.divider(g,x+8,x+w-8,y+28,FantasyUi.GOLD);
        if(category==null){
            g.drawString(font,FantasyUi.fit(font,"Dynamic FOV: OFF (locked) \u2022 Particles: locked",Math.max(1,w-76)),x+8,y+h-18,FantasyUi.MUTED,false);
        }else{
            int total=Math.max(1,(entries.size()+perPage-1)/perPage);
            FantasyUi.center(g,font,(page+1)+" / "+total,x+w/2,y+h-18,0.8F,FantasyUi.MUTED);
            if(!information.isBlank())g.drawString(font,FantasyUi.fit(font,information,w-18),x+9,y+h-36,FantasyUi.GOLD,false);
        }
        // Screen.render normally starts by rendering its background. Ours has already
        // been drawn, so avoid a second dim/blur pass on top of the fantasy panel.
        drawingWidgets=true;
        try{
            super.render(g,mx,my,pt);
        }finally{
            drawingWidgets=false;
        }
    }
    @Override public void removed(){if(minecraft!=null)minecraft.options.save();super.removed();}
}
