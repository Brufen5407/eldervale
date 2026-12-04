package net.mcreator.eldervale.client.ui.rpg;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import com.mojang.blaze3d.systems.RenderSystem;
import net.mcreator.eldervale.client.party.PartyGfx;
import net.mcreator.eldervale.client.party.PartyScreen;
import net.mcreator.eldervale.client.stats.AttributesScreen;
import net.mcreator.eldervale.client.ui.inventory.EldervaleInventoryOpenEvents;
import net.mcreator.eldervale.client.ui.inventory.ItemInfo;
import net.mcreator.eldervale.client.ui.kit.UiKit;
import net.mcreator.eldervale.client.ui.kit.MenuGlyphs;
import net.mcreator.eldervale.client.ui.kit.EldervaleV2;
import net.mcreator.eldervale.client.ui.kit.FantasyUi;
import net.mcreator.eldervale.client.ui.settings.EldervaleSettingsScreen;
import net.mcreator.eldervale.client.ui.settings.RpgPreferences;
import net.mcreator.eldervale.network.EldervaleModVariables;
import net.mcreator.eldervale.stats.AttributeSpendPayload;
import net.mcreator.eldervale.stats.ClassProfile;
import net.mcreator.eldervale.stats.ClientStatsState;
import net.mcreator.eldervale.stats.StatAttribute;
import net.mcreator.eldervale.stats.StatsConfig;
import net.mcreator.eldervale.party.PartyActionPayload;
import net.mcreator.eldervale.init.EldervaleModKeyMappings;

/** RPG launcher and read-only views. The real inventory and party have their own screens. */
public class RpgMenuScreen extends Screen {
    // Preserve enum order: existing pause shortcuts and atlas use these exact indices.
    public enum Tab {
        CHARACTER("Character"), EQUIPMENT("Equipment"), INVENTORY("Inventory"), SKILLS("Skills"), STATUS("Status"), QUESTS("Quests"), MAP("Map"), SETTINGS("Settings");
        public final String label;
        Tab(String label){this.label=label;}
        public boolean placeholder(){return false;}
    }
    private static final int PW=630, PH=334;
    private static final int WHITE=FantasyUi.IVORY,DIM=FantasyUi.MUTED,GOOD=FantasyUi.GREEN,BAD=FantasyUi.RED;
    private static final int HP_COLOR=0xFFDA5265,MANA_COLOR=0xFF3FBCF1,XP_COLOR=0xFF9B64EA;
    private static final String[] ATTR_NAMES={"Strength","Vitality","Defense","Agility","Intelligence","Dexterity"};
    private static final String[] STAT_LABELS={"HP","DEF","ATT SPEED","ATT","MANA","MANA REGEN","SPEED","CRIT CHANCE","CRIT DAMAGE"};
    private record Hit(int x,int y,int w,int h,Runnable action){}
    private record EqSlot(String label,EquipmentSlot slot){}
    private static final EqSlot[] EQUIPMENT={new EqSlot("Head",EquipmentSlot.HEAD),new EqSlot("Chest",EquipmentSlot.CHEST),new EqSlot("Legs",EquipmentSlot.LEGS),new EqSlot("Feet",EquipmentSlot.FEET),new EqSlot("Main hand",EquipmentSlot.MAINHAND),new EqSlot("Offhand",EquipmentSlot.OFFHAND)};
    private final Screen parent;
    private Tab tab;
    private final List<Hit> hits=new ArrayList<>();
    private final long openedAt=System.nanoTime();
    private float curScale=1F;
    private double mpx,mpy;
    private int rawMouseX,rawMouseY,accent=FantasyUi.CYAN,eqIndex=4,focusIndex=-1;
    private Component tooltip;
    private ItemStack tooltipStack=ItemStack.EMPTY;
    public RpgMenuScreen(Screen parent,Tab tab){super(Component.literal("Eldervale"));this.parent=parent;this.tab=tab;}
    /** Route direct shortcuts to their actual functional screens. */
    public static void open(Screen parent,Tab tab){
        Minecraft mc=Minecraft.getInstance();
        if(tab==Tab.SETTINGS){mc.setScreen(new EldervaleSettingsScreen(new RpgMenuScreen(parent,null)));return;}
        if(mc.player==null)return;
        if(tab==Tab.INVENTORY){
            Screen home=new RpgMenuScreen(parent,null);
            if(EldervaleInventoryOpenEvents.ENABLED&&mc.gameMode!=null&&!mc.gameMode.hasInfiniteItems()&&!mc.player.isSpectator())
                EldervaleInventoryOpenEvents.request(home);
            else mc.setScreen(new InventoryScreen(mc.player));
            return;
        }
        mc.setScreen(new RpgMenuScreen(parent,tab));
    }
    @Override protected void init(){
        if(this.minecraft.player!=null&&this.minecraft.getConnection()!=null)
            PacketDistributor.sendToServer(new AttributeSpendPayload(-1,0));
    }
    @Override public boolean isPauseScreen(){return parent!=null&&parent.isPauseScreen();}
    @Override public void onClose(){
        if(tab!=null){tab=null;focusIndex=-1;return;}
        this.minecraft.setScreen(parent);
    }
    private void updateScale(){
        float base=Math.max(0.1F,Math.min(3F,Math.min((width-12F)/PW,(height-12F)/PH)));
        double t=RpgPreferences.animations()?Math.min(1.0,(System.nanoTime()-openedAt)/1.8E8):1;
        curScale=base*(0.96F+0.04F*(float)(1-Math.pow(1-t,3)));
    }
    private double toPx(double x){return (x-width/2D)/curScale+PW/2D;}
    private double toPy(double y){return (y-height/2D)/curScale+PH/2D;}
    private static boolean in(double px,double py,int x,int y,int w,int h){return px>=x&&px<x+w&&py>=y&&py<y+h;}
    private boolean hot(int x,int y,int w,int h){return in(mpx,mpy,x,y,w,h);}
    private void click(Runnable r){PartyGfx.playUi(SoundEvents.UI_BUTTON_CLICK,1.15F,0.5F);r.run();}
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(button==0){for(Hit hit:hits)if(in(toPx(mx),toPy(my),hit.x,hit.y,hit.w,hit.h)){click(hit.action);return true;}}
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(RpgMenuClientEvents.OPEN.matches(key,scan)){minecraft.setScreen(parent);return true;}
        if(key==GLFW.GLFW_KEY_TAB&&!hits.isEmpty()){
            focusIndex=Math.floorMod(focusIndex+(Screen.hasShiftDown()?-1:1),hits.size());return true;
        }
        if((key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER)&&focusIndex>=0&&focusIndex<hits.size()){
            click(hits.get(focusIndex).action);return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    private void choose(Tab t){
        if(t==Tab.INVENTORY||t==Tab.SETTINGS)open(parent,t);
        else{tab=t;focusIndex=-1;}
    }
    private void party(){
        PacketDistributor.sendToServer(new PartyActionPayload(PartyActionPayload.SYNC,""));
        minecraft.setScreen(new PartyScreen(new RpgMenuScreen(parent,null)));
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float pt){g.fillGradient(0,0,width,height,0x350A1028,0x550A0820);}
    @Override public void render(GuiGraphics g,int mx,int my,float pt){
        if(minecraft.player==null)return;
        updateScale();rawMouseX=mx;rawMouseY=my;mpx=toPx(mx);mpy=toPy(my);hits.clear();tooltip=null;tooltipStack=ItemStack.EMPTY;
        Player player=minecraft.player;
        var v=player.getData(EldervaleModVariables.PLAYER_VARIABLES);
        accent=PartyGfx.classColor(v.PLAYER_CLASS);
        renderBackground(g,mx,my,pt);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        g.pose().pushPose();g.pose().translate(width/2F,height/2F,0);g.pose().scale(curScale,curScale,1);g.pose().translate(-PW/2F,-PH/2F,0);
        FantasyUi.panel(g,0,0,PW,PH,accent);
        FantasyUi.gem(g,PW/2,4,8,FantasyUi.VIOLET);
        FantasyUi.title(g,font,tab==null?"ELDERVALE":tab.label.toUpperCase(java.util.Locale.ROOT),PW/2,16,1.65F);
        UiKit.divider(g,16,PW-16,40,FantasyUi.GOLD);
        button(g,14,12,76,22,tab==null?"Close":"Home",false,this::onClose);
        if(tab==null){
            drawHomeSettings(g);
            drawHome(g,player,v);
        }else{
            switch(tab){
                case CHARACTER->drawCharacter(g,player,v,14,51,PW-28,PH-68);
                case EQUIPMENT->drawEquipment(g,player,14,51,PW-28,PH-68);
                case SKILLS->drawSkills(g,v,14,51,PW-28,PH-68);
                case STATUS->drawStatus(g,v,14,51,PW-28,PH-68);
                case QUESTS->drawQuests(g);
                case MAP->drawMap(g,player);
                case INVENTORY->button(g,215,145,200,30,"Open inventory",true,()->choose(Tab.INVENTORY));
                case SETTINGS->button(g,215,145,200,30,"Open settings",true,()->choose(Tab.SETTINGS));
            }
        }
        if(focusIndex>=0&&focusIndex<hits.size()){Hit hit=hits.get(focusIndex);EldervaleV2.outline(g,hit.x-1,hit.y-1,hit.w+2,hit.h+2,FantasyUi.CYAN);}
        g.pose().popPose();
        if(!tooltipStack.isEmpty())g.renderTooltip(font,tooltipStack,mx,my);
        else if(tooltip!=null)g.renderTooltip(font,tooltip,mx,my);
    }
    private void button(GuiGraphics g,int x,int y,int w,int h,String label,boolean primary,Runnable run){
        boolean hover=hot(x,y,w,h);FantasyUi.card(g,x,y,w,h,primary?accent:FantasyUi.CYAN,primary||hover);
        FantasyUi.center(g,font,label,x+w/2,y+(h-9)/2,1F,WHITE);
        hits.add(new Hit(x,y,w,h,run));
    }
    private void heading(GuiGraphics g,String text,int x,int y,int w){FantasyUi.title(g,font,text,x+w/2,y,1.05F);UiKit.divider(g,x+5,x+w-5,y+15,FantasyUi.GOLD);}
    private void text(GuiGraphics g,String text,int x,int y,int color){g.drawString(font,text,x,y,color,false);}
    private void right(GuiGraphics g,String text,int x,int y,int color){g.drawString(font,text,x-font.width(text),y,color,false);}
    private void wrap(GuiGraphics g,Component c,int x,int y,int w,int max,int color){
        var rows=font.split(c,Math.max(1,w));for(int i=0;i<Math.min(rows.size(),max);i++)g.drawString(font,rows.get(i),x,y+i*10,color,false);
    }
    private void drawHomeSettings(GuiGraphics g){
        int x=PW-95,y=12,w=81,h=22;
        boolean hover=hot(x,y,w,h);
        FantasyUi.card(g,x,y,w,h,FantasyUi.CYAN,hover);
        RenderSystem.setShaderColor(1F,1F,1F,1F);
        g.blit(UiKit.RPG_ICONS,x+7,y+3,Tab.SETTINGS.ordinal()*16.0F,hover?16.0F:0.0F,16,16,128,32);
        FantasyUi.center(g,font,"Settings",x+50,y+(h-9)/2,1F,WHITE);
        hits.add(new Hit(x,y,w,h,()->choose(Tab.SETTINGS)));
    }
    /** Enlarged tabs reuse the exact original gold corner and icon artwork. */
    private void drawHomeIcon(GuiGraphics g,int icon,int x,int y,boolean hover){
        if(icon<0){
            MenuGlyphs.drawBadge(g,MenuGlyphs.Glyph.PARTY,x,y,48,hover);
            return;
        }
        RenderSystem.setShaderColor(1F,1F,1F,1F);
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(2F,2F,1F);
        UiKit.drawSectionTab(g,0,0,hover?1:0,icon,hover);
        g.pose().popPose();
    }
    private void drawHome(GuiGraphics g,Player p,EldervaleModVariables.PlayerVariables v){
        int top=48;FantasyUi.inset(g,14,top,PW-28,48);
        PartyGfx.head(g,p.getUUID(),22,top+7,34,false);
        text(g,p.getGameProfile().getName(),66,top+8,WHITE);
        text(g,PartyGfx.classLabel(v.PLAYER_CLASS)+"  •  Level "+(int)v.LEVEL,66,top+22,accent);
        int x=275;bar(g,x,top+9,332,"EXP",RpgFormat.num(v.XP,0,0)+" / "+RpgFormat.num(v.XP_NEXT_LEVEL,0,0),v.XP/Math.max(1,v.XP_NEXT_LEVEL),XP_COLOR);
        String[] names={"Character","Inventory","Equipment","Skills","Status","Party","Quests","Map"};
        String[] sub={"Your adventurer","Items & hotbar","Worn gear","Class abilities","Attributes","Companions","Quest journal","World atlas"};
        // The same gold atlas used by the eight original pause-menu section tabs.
        // Party uses its companion gold glyph from MenuGlyphs.
        int[] icons={Tab.CHARACTER.ordinal(),Tab.INVENTORY.ordinal(),Tab.EQUIPMENT.ordinal(),Tab.SKILLS.ordinal(),Tab.STATUS.ordinal(),-1,Tab.QUESTS.ordinal(),Tab.MAP.ordinal()};
        Runnable[] actions={()->choose(Tab.CHARACTER),()->choose(Tab.INVENTORY),()->choose(Tab.EQUIPMENT),()->choose(Tab.SKILLS),()->choose(Tab.STATUS),this::party,()->choose(Tab.QUESTS),()->choose(Tab.MAP)};
        for(int i=0;i<8;i++){
            int xx=14+(i%4)*152,yy=106+(i/4)*102,w=146,h=96;
            boolean hover=hot(xx,yy,w,h);FantasyUi.card(g,xx,yy,w,h,accent,hover);
            drawHomeIcon(g,icons[i],xx+w/2-24,yy+8,hover);
            FantasyUi.title(g,font,names[i],xx+w/2,yy+63,1.12F);
            FantasyUi.center(g,font,sub[i],xx+w/2,yy+79,0.86F,DIM);
            hits.add(new Hit(xx,yy,w,h,actions[i]));
        }
        FantasyUi.center(g,font,RpgMenuClientEvents.OPEN.getTranslatedKeyMessage().getString()+" / ESC  •  Close",PW/2,PH-14,0.85F,DIM);
    }
	private void drawModel(GuiGraphics g, int x, int y, int w, int h) {
		FantasyUi.inset(g,x,y,w,h);
		float cs = curScale;
		int x1 = Math.round(this.width / 2.0F + (x + 2 - PW / 2.0F) * cs);
		int y1 = Math.round(this.height / 2.0F + (y + 2 - PH / 2.0F) * cs);
		int x2 = Math.round(this.width / 2.0F + (x + w - 2 - PW / 2.0F) * cs);
		int y2 = Math.round(this.height / 2.0F + (y + h - 2 - PH / 2.0F) * cs);
		int scale = Math.max(8, Math.round(Math.min(105.0F, (h - 20) / 2.0F) * cs));
		g.pose().pushPose();
		g.pose().setIdentity();
		InventoryScreen.renderEntityInInventoryFollowsMouse(g, x1, y1, x2, y2, scale, 0.0625F, (float) rawMouseX, (float) rawMouseY, Minecraft.getInstance().player);
		g.pose().popPose();
	}

	private void bar(GuiGraphics g, int x, int y, int w, String label, String value, double ratio, int color) {
		g.drawString(this.font, label, x, y, DIM, false);
		g.drawString(this.font, value, x + w - this.font.width(value), y, WHITE, false);
		int by = y + 10, bh = 6;
		g.fill(x - 1, by - 1, x + w + 1, by + bh + 1, 0xFF0A090D);
		g.fill(x, by, x + w, by + bh, 0xFF120D26);
		int fw = (int) Math.round(Math.max(0.0, Math.min(1.0, ratio)) * w);
		if (fw > 0) {
			g.fillGradient(x, by, x + fw, by + bh, UiKit.lerpColor(color, 0xFFFFFF, 0.25F) | 0xFF000000, color);
			g.fill(x, by, x + fw, by + 1, UiKit.lerpColor(color & 0xFFFFFF, 0xFFFFFF, 0.25F) | 0xFF000000);
		}
	}

	private void statRow(GuiGraphics g, int x, int y, int w, String label, String value, int valueColor) {
		FantasyUi.inset(g, x - 3, y - 2, w + 6, 12);
		g.drawString(this.font, label, x, y, DIM, false);
		g.drawString(this.font, value, x + w - this.font.width(value), y, valueColor, false);
	}

	private void notClassYet(GuiGraphics g, int ix, int iy, int iw) {
		String t = "Choose a class first.";
		g.drawString(this.font, t, ix + (iw - this.font.width(t)) / 2, iy + 60, DIM, false);
	}

    private void drawCharacter(GuiGraphics g,Player player,EldervaleModVariables.PlayerVariables v,int ix,int iy,int iw,int ih){
        int lw=154,mw=242,rx=ix+lw+mw+12,rw=iw-lw-mw-12;
        FantasyUi.inset(g,ix,iy,lw,ih);FantasyUi.inset(g,rx,iy,rw,ih);
        heading(g,"Adventurer",ix,iy+8,lw);heading(g,"Current stats",rx,iy+8,rw);
        PartyGfx.head(g,player.getUUID(),ix+52,iy+30,50,false);
        FantasyUi.center(g,font,FantasyUi.fit(font,player.getGameProfile().getName(),lw-12),ix+lw/2,iy+86,1.05F,WHITE);
        FantasyUi.center(g,font,PartyGfx.classLabel(v.PLAYER_CLASS),ix+lw/2,iy+103,1.1F,accent);
        FantasyUi.center(g,font,"LEVEL "+(int)v.LEVEL,ix+lw/2,iy+126,1.35F,FantasyUi.GOLD);
        bar(g,ix+10,iy+150,lw-20,"EXP",RpgFormat.num(v.XP,0,0)+" / "+RpgFormat.num(v.XP_NEXT_LEVEL,0,0),v.XP/Math.max(1,v.XP_NEXT_LEVEL),XP_COLOR);
        FantasyUi.center(g,font,"Free attribute points: "+(int)Math.floor(v.STAT_POINT),ix+lw/2,iy+195,0.9F,WHITE);
        button(g,ix+9,iy+ih-36,lw-18,27,"Spend points",true,this::spend);
        int mx=ix+lw+6;
        FantasyUi.inset(g,mx,iy,mw,ih);
        FantasyUi.gem(g,mx+mw/2,iy+ih-23,19,accent);
        drawModel(g,mx+12,iy+5,mw-24,ih-38);
        FantasyUi.title(g,font,"Character",mx+mw/2,iy+ih-14,0.9F);
        int x=rx+10,w=rw-20;
        bar(g,x,iy+29,w,"HP",RpgFormat.num(v.HEALT,1,0)+" / "+RpgFormat.num(v.HEALT_MAX,1,0),v.HEALT/Math.max(1,v.HEALT_MAX),HP_COLOR);
        bar(g,x,iy+54,w,"MANA",RpgFormat.num(v.MANA,0,0)+" / "+RpgFormat.num(v.MANA_MAX,0,0),v.MANA/Math.max(1,v.MANA_MAX),MANA_COLOR);
        String[] labels={"ATT","DEF","ATT SPEED","SPEED","MANA REGEN","CRIT CHANCE","CRIT DAMAGE"};
        String[] vals={RpgFormat.num(v.ATTACK,2,1),RpgFormat.num(v.DEFENCE*100,1,0),RpgFormat.num(v.ATTACK_SPEED,2,1),RpgFormat.num(v.SPEED,3,2),RpgFormat.num(v.MANA_REGEN,1,0)+"/s",RpgFormat.num(v.CRITICAL_CHANCE,1,1)+"%","x"+RpgFormat.num(v.CRITICAL_DAMAGE/100,2,2)};
        for(int i=0;i<labels.length;i++)statRow(g,x,iy+86+i*23,w,labels[i],vals[i],WHITE);
    }
    private void spend(){
        PacketDistributor.sendToServer(new AttributeSpendPayload(-1,0));
        minecraft.setScreen(new AttributesScreen(this));
    }
    private void drawEquipment(GuiGraphics g,Player player,int ix,int iy,int iw,int ih){
        int left=112,mid=288,rx=ix+left+mid+12,rw=iw-left-mid-12;
        FantasyUi.inset(g,ix,iy,left,ih);heading(g,"Equipment",ix,iy+8,left);
        PartyGfx.head(g,player.getUUID(),ix+36,iy+32,40,false);
        FantasyUi.center(g,font,FantasyUi.fit(font,player.getGameProfile().getName(),left-8),ix+left/2,iy+81,0.9F,WHITE);
        FantasyUi.center(g,font,"Accessories",ix+left/2,iy+110,0.9F,DIM);
        for(int i=0;i<3;i++){FantasyUi.slot(g,ix+12+i*30,iy+127,24,false);FantasyUi.gem(g,ix+24+i*30,iy+139,4,FantasyUi.VIOLET);}
        FantasyUi.center(g,font,"Reserved",ix+left/2,iy+157,0.8F,DIM);
        button(g,ix+7,iy+ih-31,left-14,24,"Inventory",true,()->choose(Tab.INVENTORY));
        int mx=ix+left+6;
        FantasyUi.inset(g,mx,iy,mid,ih);
        drawModel(g,mx+73,iy+9,mid-146,ih-36);
        FantasyUi.gem(g,mx+mid/2,iy+ih-22,17,accent);
        for(int i=0;i<EQUIPMENT.length;i++){
            EqSlot e=EQUIPMENT[i];ItemStack s=player.getItemBySlot(e.slot);
            int k=i%3, x=mx+(i<3?7:mid-69), y=iy+24+k*74;
            boolean hover=hot(x,y,62,64);
            FantasyUi.card(g,x,y,62,64,accent,hover||eqIndex==i);
            FantasyUi.slot(g,x+18,y+6,26,eqIndex==i);
            FantasyUi.item(g,font,s,x+20,y+8,22);
            FantasyUi.center(g,font,e.label,x+31,y+38,0.82F,WHITE);
            FantasyUi.center(g,font,s.isEmpty()?"Empty":"Equipped",x+31,y+49,0.75F,DIM);
            int sel=i;hits.add(new Hit(x,y,62,64,()->eqIndex=sel));
            if(hover&&!s.isEmpty())tooltipStack=s;
        }
        FantasyUi.inset(g,rx,iy,rw,ih);heading(g,"Item details",rx,iy+8,rw);
        ItemStack stack=player.getItemBySlot(EQUIPMENT[eqIndex].slot);
        if(stack.isEmpty()){FantasyUi.center(g,font,"Empty "+EQUIPMENT[eqIndex].label,rx+rw/2,iy+85,1F,DIM);return;}
        ItemInfo info=ItemInfo.of(minecraft,stack);
        FantasyUi.slot(g,rx+12,iy+30,38,true);FantasyUi.item(g,font,stack,rx+15,iy+33,32);
        wrap(g,info.name(),rx+58,iy+33,rw-66,3,WHITE);
        text(g,"Quantity: "+info.count(),rx+12,iy+76,DIM);
        int yy=iy+89;
        if(info.durabilityMax()>0){bar(g,rx+12,yy,rw-24,"Durability",info.durabilityLeft()+" / "+info.durabilityMax(),info.durabilityLeft()/(double)info.durabilityMax(),FantasyUi.CYAN);yy+=26;}
        for(Component line:info.extraLines()){
            for(var row:font.split(line,rw-24)){
                if(yy>iy+ih-20){text(g,"Hover your item for full tooltip",rx+12,iy+ih-13,DIM);return;}
                g.drawString(font,row,rx+12,yy,WHITE,false);yy+=10;
            }
        }
    }
	private void drawSkills(GuiGraphics g, EldervaleModVariables.PlayerVariables v, int ix, int iy, int iw, int ih) {
		ClassCatalog.Info info = ClassCatalog.get(v.PLAYER_CLASS);
		if (info == null) {
			notClassYet(g, ix, iy, iw);
			return;
		}
		String[] keys = {EldervaleModKeyMappings.SKILL_1.getTranslatedKeyMessage().getString(), EldervaleModKeyMappings.SKILL_2.getTranslatedKeyMessage().getString(), ""};
		int n = info.skills().length;
		int gap = 7, cardW = (iw - (n - 1) * gap) / n;
		int accent = PartyGfx.classColor(v.PLAYER_CLASS);
		for (int i = 0; i < n; i++) {
			ClassCatalog.Skill s = info.skills()[i];
			int x = ix + i * (cardW + gap), mid = x + cardW / 2;
			FantasyUi.card(g,x,iy,cardW,ih,accent,in(mpx,mpy,x,iy,cardW,ih));
			Component kind = UiKit.title(s.kind() + (keys[i].isEmpty() ? "" : " [" + keys[i] + "]"));
			g.drawString(this.font, kind, mid - this.font.width(kind) / 2, iy + 6, UiKit.GOLD_LIGHT, true);
			UiKit.divider(g, x + 8, x + cardW - 8, iy + 19, accent);
			int iconX = mid - 28, iconY = iy + 27;
			UiKit.glowRect(g, iconX, iconY, 56, 56, accent, 0.19F, 3);
			UiKit.nineSlice(g, UiKit.SLOT, iconX, iconY, 56, 56, 0, 0, 18, 18, 18, 18, 2);
			if (s.iconTexture() != null)
				g.blit(s.iconTexture(), iconX + 7, iconY + 7, 42, 42, 0.0F, 0.0F, 26, 26, 26, 26);
			else
				g.blit(UiKit.RPG_ICONS, iconX + 20, iconY + 20, 3 * 16.0F, 0.0F, 16, 16, 128, 32);
			Component name = UiKit.title(s.name());
			float nameScale = Math.min(1.0F, (cardW - 12.0F) / Math.max(1, this.font.width(name)));
			g.pose().pushPose();
			g.pose().translate(mid, iy + 91, 0.0F);
			g.pose().scale(nameScale, nameScale, 1.0F);
			g.drawString(this.font, name, -this.font.width(name) / 2, 0, WHITE, true);
			g.pose().popPose();

			String state;
			int stateColor;
			if (s.passive()) {
				state = "PASSIVE";
				stateColor = DIM;
			} else {
				double cd = i == 0 ? v.SKILL1_CD : v.SKILL2_CD;
				if (cd > 0.5) {
					state = "COOLDOWN " + RpgFormat.num(cd / 20.0, 1, 1) + "s";
					stateColor = UiKit.GOLD;
				} else if (v.MANA < s.mana()) {
					state = "NOT ENOUGH MANA";
					stateColor = BAD;
				} else {
					state = "READY";
					stateColor = GOOD;
				}
			}
			g.drawString(this.font, state, mid - this.font.width(state) / 2, iy + 106, stateColor, false);
			if (!s.passive()) {
				String meta = s.mana() + " mana  /  CD " + s.cooldown() + "s";
				g.drawString(this.font, meta, mid - this.font.width(meta) / 2, iy + 121, 0xFF8EC7E8, false);
			}
			UiKit.divider(g, x + 9, x + cardW - 9, iy + 137, accent);
			List<FormattedCharSequence> lines = this.font.split(Component.literal(s.desc()), cardW - 16);
			int max = Math.max(1, (ih - 148) / 9);
			for (int l = 0; l < Math.min(max, lines.size()); l++)
				g.drawString(this.font, lines.get(l), x + 8, iy + 146 + l * 9, WHITE, false);
			if (lines.size() > max && in(mpx, mpy, x, iy, cardW, ih))
				tooltip = Component.literal(s.desc());
		}
	}

    private void drawStatus(GuiGraphics g,EldervaleModVariables.PlayerVariables v,int ix,int iy,int iw,int ih){
        ClassProfile profile=ClassProfile.get(v.PLAYER_CLASS);
        int lw=(iw-8)/2,rx=ix+lw+8,rw=iw-lw-8;
        FantasyUi.inset(g,ix,iy,lw,ih);FantasyUi.inset(g,rx,iy,rw,ih);
        heading(g,"Attributes",ix,iy+8,lw);heading(g,"Current stats",rx,iy+8,rw);
        if(profile==null){notClassYet(g,ix,iy,lw);return;}
        int free=(int)Math.floor(v.STAT_POINT);
        text(g,"Available points: "+free,ix+10,iy+32,FantasyUi.GOLD);
        StatAttribute[] attrs=StatAttribute.values();
        for(int i=0;i<attrs.length;i++){
            StatAttribute a=attrs[i];int y=iy+51+i*27,pts=ClientStatsState.get(a);
            FantasyUi.card(g,ix+8,y,lw-16,24,accent,hot(ix+8,y,lw-16,24));
            EldervaleV2.attributeIcon(g,i,ix+13,y+4,16);
            text(g,ATTR_NAMES[a.ordinal()],ix+35,y+7,WHITE);
            right(g,"x"+RpgFormat.num(profile.multiplier(a),2,1),ix+lw-80,y+7,accent);
            right(g,pts+" / "+StatsConfig.MAX_POINTS_PER_ATTRIBUTE,ix+lw-15,y+7,GOOD);
        }
        button(g,ix+8,iy+ih-39,lw-16,29,"Spend points",free>0,this::spend);
        double[] cur={v.HEALT_MAX,v.DEFENCE*100,v.ATTACK_SPEED,v.ATTACK,v.MANA_MAX,v.MANA_REGEN,v.SPEED,v.CRITICAL_CHANCE,v.CRITICAL_DAMAGE/100};
        int[] dec={1,1,2,2,1,1,3,1,2},min={0,0,1,1,0,0,2,1,2};
        for(int i=0;i<cur.length;i++){
            String val=(i==8?"x":"")+RpgFormat.num(cur[i],dec[i],min[i])+(i==5?"/s":i==7?"%":"");
            statRow(g,rx+12,iy+32+i*21,rw-24,STAT_LABELS[i],val,WHITE);
        }
        UiKit.divider(g,rx+8,rx+rw-8,iy+225,FantasyUi.CYAN);
        text(g,"Active effects: "+minecraft.player.getActiveEffects().size(),rx+12,iy+233,WHITE);
        int count=0;
        for(var effect:minecraft.player.getActiveEffects()){
            if(count>=2)break;
            String name=effect.getEffect().value().getDisplayName().getString();
            text(g,FantasyUi.fit(font,name,rw-24),rx+12,iy+244+count*10,DIM);count++;
        }
    }
    private void drawQuests(GuiGraphics g){
        FantasyUi.inset(g,14,51,PW-28,70);heading(g,"Adventurer's path",14,59,PW-28);
        for(int i=0;i<3;i++){
            int x=128+i*187;FantasyUi.gem(g,x,94,15,0xFF615D83);
            if(i<2)g.fill(x+16,93,x+171,95,0x706F6C9D);
        }
        FantasyUi.inset(g,14,130,204,186);FantasyUi.inset(g,224,130,392,186);
        heading(g,"Side quests",14,140,204);heading(g,"Quest details",224,140,392);
        FantasyUi.center(g,font,"Quest system not available yet",115,206,0.85F,DIM);
        FantasyUi.item(g,font,new ItemStack(Items.WRITABLE_BOOK),400,175,40);
        FantasyUi.center(g,font,"No quest selected",420,225,1.1F,WHITE);
        FantasyUi.center(g,font,"Objectives and rewards will appear when quests exist.",420,245,0.85F,DIM);
    }
    private void drawMap(GuiGraphics g,Player p){
        int x=14,y=51,w=448,h=266;
        FantasyUi.inset(g,x,y,w,h);FantasyUi.inset(g,470,y,146,h);
        heading(g,"World atlas",x,y+8,w);heading(g,"Legend",470,y+8,146);
        int cx=x+w/2,cy=y+h/2;
        for(int i=0;i<7;i++)g.fill(x+15+i*68,y+31,x+16+i*68,y+h-22,0x355E6090);
        for(int i=0;i<6;i++)g.fill(x+12,y+36+i*39,x+w-12,y+37+i*39,0x355E6090);
        FantasyUi.gem(g,cx,cy-10,23,0xFF625C8B);
        FantasyUi.item(g,font,new ItemStack(Items.FILLED_MAP),cx-16,cy-26,32);
        FantasyUi.center(g,font,"World cartography not available",cx,cy+22,1.1F,WHITE);
        FantasyUi.center(g,font,"A real atlas and discovery data are required.",cx,cy+37,0.9F,DIM);
        text(g,"Player position",480,y+36,FantasyUi.GOLD);
        text(g,"X: "+p.blockPosition().getX(),480,y+55,WHITE);
        text(g,"Y: "+p.blockPosition().getY(),480,y+68,WHITE);
        text(g,"Z: "+p.blockPosition().getZ(),480,y+81,WHITE);
        wrap(g,Component.literal("Exploration fog and markers will use the actual world."),480,y+107,126,6,DIM);
    }
}
