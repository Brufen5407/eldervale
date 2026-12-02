package net.mcreator.eldervale.client.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.core.Holder;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.Minecraft;

import com.mojang.blaze3d.systems.RenderSystem;

import net.mcreator.eldervale.world.inventory.ClassselectionMenu;
import net.mcreator.eldervale.network.EldervaleModVariables;
import net.mcreator.eldervale.network.ClassselectionButtonMessage;
import net.mcreator.eldervale.client.ui.kit.UiKit;
import net.mcreator.eldervale.client.ui.kit.EldervaleV2;
import net.mcreator.eldervale.client.ui.rpg.ClassCatalog;
import net.mcreator.eldervale.stats.ClassProfile;
import net.mcreator.eldervale.client.gui.ClassselectionScreen;

/**
 * Class selection screen (replaces the MCreator ClassselectionScreen when it opens; the menu, the button ids and the
 * ClassselectionButtonMessage are the same as before).
 *
 * Phase 5 (restyle, with the changes the user authorised for this screen):
 *  - Previous / Next / Select are now real widgets (ClassButton): they get their position and size from the same
 *    layout constants and scale as the drawing, so the clickable area can no longer drift away from what is shown.
 *    They also support hover, keyboard focus (TAB) and narration. press() and the packets are unchanged.
 *  - Look: purple / gold, ornate frame, pointed title banner, class-coloured glow, Cinzel headings.
 *  - Data (update after the restyle): stats come from ClassProfile and skills (names, costs, cooldowns, texts) from
 *    ClassCatalog, the same sources the RPG menu uses, so nothing is duplicated here any more. The texts describe what
 *    the gameplay code really does; the COMING SOON labels are gone because every class is implemented.
 */
@EventBusSubscriber(value = Dist.CLIENT)
public class FancyClassScreen extends AbstractContainerScreen<ClassselectionMenu> {

	// Button IDs of the MCreator GUI (if the arrows go the wrong way, swap PREV and NEXT)
	private static final int PREV_ID = 0;
	private static final int NEXT_ID = 1;
	private static final int CONFIRM_ID = 2;

	// ---- Sounds ----
	private static final boolean SOUNDS_ENABLED = true;
	private static final float SOUND_VOLUME = 1.0F; // global multiplier, 0.0 - 1.0

	// ---------------------------------------------------------------
	//  CLASS DATA (presentation only: name, picture, colour). Stats and skills are read from
	//  ClassProfile and ClassCatalog, the single sources shared with the RPG menu.
	//  stats = {HP, DEF %, ATT SPEED, ATT, MANA, MANA REGEN, SPEED}
	// ---------------------------------------------------------------
	private record Cls(String name, String icon, int color) {}

	private static final String[] LABELS = {"HP", "DEF", "ATT SPEED", "ATT", "MANA", "MANA REGEN", "SPEED"};
	private static final int[] STAT_COLORS = {0xE04848, 0x8FA4BF, 0xFFB347, 0xFF6B3D, 0x4AA3FF, 0x55D6E0, 0x6EE06E};
	private static final String[] KINDS = {"SKILL 1", "SKILL 2", "PASSIVE"};

	private static final Cls[] CLASSES = {
			new Cls("PALADIN", "paladin_image.png", 0xF2D27A),
			new Cls("BERSERKER", "berserker_icon.png", 0xE0453A),
			new Cls("RANGER", "ranger_icom.png", 0x5FCF6B),
			new Cls("MAGE", "mage_icon.png", 0x6EA8FF),
			new Cls("ASSASSIN", "assassin_icon.png", 0xA55CFF),
			new Cls("MONK", "monk_icon.png", 0xFFA24A),
			new Cls("WEREWOLF", "werewolf_icon.png", 0xB08E6A),
			new Cls("ALCHEMIST", "alchemist_icon.png", 0x4FE0C0),
			new Cls("SPELLBLADE", "spellblade_icon.png", 0xFF6BD6)};

	private static final ResourceLocation[] ICONS = new ResourceLocation[CLASSES.length];
	private static final double[] MAX = new double[7];
	private static final double[][] STATS = new double[CLASSES.length][7];
	private static final ClassCatalog.Skill[][] SKILLS = new ClassCatalog.Skill[CLASSES.length][];

	static {
		for (int i = 0; i < CLASSES.length; i++) {
			ICONS[i] = ResourceLocation.fromNamespaceAndPath("eldervale", "textures/screens/" + CLASSES[i].icon());
			String id = CLASSES[i].name().toLowerCase(Locale.ROOT);
			ClassProfile p = ClassProfile.get(id);
			if (p != null)
				STATS[i] = new double[]{p.hp(), p.def() * 100.0, p.attSpeed(), p.att(), p.mana(), p.manaRegen(), p.speed()};
			ClassCatalog.Info info = ClassCatalog.get(id);
			SKILLS[i] = info == null ? null : info.skills();
			for (int k = 0; k < 7; k++)
				MAX[k] = Math.max(MAX[k], STATS[i][k]);
		}
	}

	// ---------------------------------------------------------------
	//  Colors and layout (logical units; the whole panel is scaled)
	// ---------------------------------------------------------------
	private static final int PW = 600;
	private static final int PH = 306;

	private static final int FRAME_DARK = 0xFF0B0810;
	private static final int GOLD_LIGHT = 0xFFF2D27A;
	private static final int GOLD = 0xFFC9A24A;
	private static final int GOLD_DARK = 0xFF7A5A1E;
	private static final int BG_TOP = 0xFF1F1648;
	private static final int BG_BOTTOM = 0xFF0A0620;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int BLACK = 0xFF000000;

	// buttons: x, y, width, height in logical units (single source of truth for drawing and clicking)
	private static final int[] BTN_PREV = {14, 269, 22, 22};
	private static final int[] BTN_NEXT = {118, 269, 22, 22};
	private static final int[] BTN_CONFIRM = {330, 269, 256, 22};

	// ---------------------------------------------------------------
	//  Replaces the old MCreator screen when it opens
	// ---------------------------------------------------------------
	@SubscribeEvent
	public static void onOpening(ScreenEvent.Opening event) {
		if (event.getNewScreen() instanceof ClassselectionScreen old) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null)
				return;
			event.setNewScreen(new FancyClassScreen(old.getMenu(), mc.player.getInventory(), old.getTitle()));
		}
	}

	// ---------------------------------------------------------------
	//  Screen state
	// ---------------------------------------------------------------
	private final Player player;
	private final int menuX, menuY, menuZ;

	private int page = -1;
	private int dir = 1;
	private float anim = 1.0F;
	private final double[] cur = new double[7];
	private boolean curInit = false;
	private long lastNanos = 0L;
	private int lastHover = -1;
	private ClassCatalog.Skill hoveredSkill;
	private boolean openSoundPlayed = false;
	private final List<ClassButton> buttons = new ArrayList<>();

	public FancyClassScreen(ClassselectionMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.player = menu.entity;
		this.menuX = menu.x;
		this.menuY = menu.y;
		this.menuZ = menu.z;
	}

	@Override
	protected void init() {
		super.init();
		if (!openSoundPlayed) {
			openSoundPlayed = true;
			playUi(SoundEvents.ENCHANTMENT_TABLE_USE, 1.3F, 0.5F);
		}
		// real widgets, placed from the same scale and origin used to draw the panel (init also runs on every resize)
		buttons.clear();
		float s = panelScale();
		float ox = (this.width - PW * s) / 2.0F;
		float oy = (this.height - PH * s) / 2.0F;
		buttons.add(new ClassButton(0, BTN_PREV, ox, oy, s, Component.literal("Previous class")));
		buttons.add(new ClassButton(1, BTN_NEXT, ox, oy, s, Component.literal("Next class")));
		buttons.add(new ClassButton(2, BTN_CONFIRM, ox, oy, s, Component.literal("Select class")));
        for(int i=0;i<CLASSES.length;i++)
            buttons.add(new ClassButton(3+i,new int[]{14,38+i*25,126,22},ox,oy,s,Component.literal(CLASSES[i].name())));
        buttons.add(new ClassButton(12,new int[]{PW-27,7,18,18},ox,oy,s,Component.literal("Close")));
		for (ClassButton b : buttons)
			this.addWidget(b);
	}

	@Override
	protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
	}

	// ---------------------------------------------------------------
	//  Sounds
	// ---------------------------------------------------------------
	private static void playUi(SoundEvent sound, float pitch, float volume) {
		if (!SOUNDS_ENABLED || volume <= 0.0F)
			return;
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, Math.min(1.0F, volume * SOUND_VOLUME)));
	}

	private static void playUi(Holder<SoundEvent> sound, float pitch, float volume) {
		playUi(sound.value(), pitch, volume);
	}

	// ---------------------------------------------------------------
	//  Input
	// ---------------------------------------------------------------
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		// only the three class buttons react; nothing falls through to the container (it has no slots to click)
		for (GuiEventListener child : this.children()) {
			if (child.mouseClicked(mouseX, mouseY, button))
				return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(int key, int scancode, int mods) {
		if (key == 256) { // ESC
			playUi(SoundEvents.UI_BUTTON_CLICK, 0.7F, 0.8F);
			this.minecraft.player.closeContainer();
			return true;
		}
		if (key == 263) { // left arrow
			press(0);
			return true;
		}
		if (key == 262) { // right arrow
			press(1);
			return true;
		}
		if (key == 257 || key == 335) { // Enter
			press(2);
			return true;
		}
		return super.keyPressed(key, scancode, mods);
	}

	// 0 = previous, 1 = next, 2 = confirm
	private void press(int which) {
		int id = which == 0 ? PREV_ID : which == 1 ? NEXT_ID : CONFIRM_ID;
		if (which == 2) {
			playUi(SoundEvents.UI_BUTTON_CLICK, 1.0F, 1.0F);
			playUi(SoundEvents.PLAYER_LEVELUP, 1.0F, 0.6F);
		} else {
			playUi(SoundEvents.UI_BUTTON_CLICK, which == 1 ? 1.2F : 0.9F, 1.0F);
		}
		PacketDistributor.sendToServer(new ClassselectionButtonMessage(id, menuX, menuY, menuZ));
		ClassselectionButtonMessage.handleButtonAction(player, id, menuX, menuY, menuZ);
	}

	/** Jump using the existing bounded previous/next actions; no new class selection protocol. */
    private void selectPage(int target) {
        int start=readPage();
        if(target==start)return;
        int id=target>start?NEXT_ID:PREV_ID;
        for(int i=0;i<Math.abs(target-start);i++){
            PacketDistributor.sendToServer(new ClassselectionButtonMessage(id,menuX,menuY,menuZ));
            ClassselectionButtonMessage.handleButtonAction(player,id,menuX,menuY,menuZ);
        }
        playUi(SoundEvents.UI_BUTTON_CLICK,1.1F,0.7F);
    }
    // ---------------------------------------------------------------
    //  Class widgets
	// ---------------------------------------------------------------
	/**
	 * Real widget. Its screen rectangle is the logical rectangle times the panel scale; renderWidget draws it back in
	 * logical units under the same scale, so what you see is exactly what you can click.
	 */
	private final class ClassButton extends AbstractWidget {

		private final int which;
		private final int lw, lh;

		ClassButton(int which, int[] box, float ox, float oy, float scale, Component narration) {
			super(Math.round(ox + box[0] * scale), Math.round(oy + box[1] * scale), Math.max(1, Math.round(box[2] * scale)), Math.max(1, Math.round(box[3] * scale)), narration);
			this.which = which;
			this.lw = box[2];
			this.lh = box[3];
		}

		@Override
		public void onClick(double mouseX, double mouseY) {
			if(which==12){if(minecraft!=null&&minecraft.player!=null)minecraft.player.closeContainer();}
            else if(which>=3)selectPage(which-3);
            else press(which);
        }

		@Override
		public void playDownSound(SoundManager handler) {
			// press() plays its own sounds
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}

		@Override
		protected void renderWidget(GuiGraphics g,int mouseX,int mouseY,float partialTick) {
            boolean hov=this.isHoveredOrFocused();
            Cls c=CLASSES[Math.max(0,page)];
            float k=(float)this.width/lw;
            g.pose().pushPose();g.pose().translate(getX(),getY(),0);g.pose().scale(k,k,1);
            if(which==2){
                EldervaleV2.button(g,0,0,lw,lh,true,hov,true,false);
                EldervaleV2.heading(g,font,"Select "+c.name(),lw/2,(lh-9)/2,1.0F,EldervaleV2.IVORY);
            }else if(which==12){
                EldervaleV2.button(g,0,0,lw,lh,false,hov,true,false);
                EldervaleV2.outlinedC(g,"×",lw/2F,5,1F,EldervaleV2.IVORY,0);
            }else if(which>=3){
                int idx=which-3;
                EldervaleV2.button(g,0,0,lw,lh,idx==page,hov,true,false);
                EldervaleV2.texture(g,ICONS[idx],5,2,13,18,80,107);
                String label=CLASSES[idx].name();
                String name=label.substring(0,1)+label.substring(1).toLowerCase(Locale.ROOT);
                g.drawString(font,EldervaleV2.body(name),24,7,idx==page?EldervaleV2.IVORY:EldervaleV2.MUTED,false);
            }else{
                EldervaleV2.button(g,0,0,lw,lh,false,hov,true,false);
                arrowGlyph(g,lw/2,lh/2,which==0,hov?EldervaleV2.IVORY:EldervaleV2.GOLD);
            }
            g.pose().popPose();
        }
	}

	private void arrowGlyph(GuiGraphics g, int cx, int cy, boolean left, int col) {
		for (int dy = -3; dy <= 3; dy++) {
			int xo = Math.abs(dy);
			if (left)
				g.fill(cx - 2 + xo, cy + dy, cx + xo, cy + dy + 1, col);
			else
				g.fill(cx - xo, cy + dy, cx + 2 - xo, cy + dy + 1, col);
		}
	}

	// ---------------------------------------------------------------
	//  Rendering
	// ---------------------------------------------------------------
	private float panelScale() {
        float fit=Math.min((this.width-16F)/PW,(this.height-16F)/PH);
        return Math.max(0.1F,Math.min(3F,fit*0.96F));
    }

	private int readPage() {
		try {
			double v = Minecraft.getInstance().player.getData(EldervaleModVariables.PLAYER_VARIABLES).page;
			int i = (int) Math.round(v);
			return Math.max(0, Math.min(CLASSES.length - 1, i));
		} catch (Exception e) {
			return 0;
		}
	}

	private void syncPage() {
		int p = readPage();
		if (page < 0) {
			page = p;
			return;
		}
		if (p != page) {
			int d = p - page;
			if (d > 1)
				d = -1;
			else if (d < -1)
				d = 1;
			dir = d > 0 ? 1 : -1;
			anim = 0.0F;
			page = p;
			playUi(SoundEvents.BOOK_PAGE_TURN, dir > 0 ? 1.15F : 0.9F, 0.7F);
		}
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		double dt = lastNanos == 0L ? 0.016 : (now - lastNanos) / 1.0E9;
		lastNanos = now;
		dt = Math.max(0.0, Math.min(dt, 0.1));

		syncPage();
		anim = Math.min(1.0F, anim + (float) (dt * 4.0));

		double[] target = STATS[page];
		for (int i = 0; i < 7; i++) {
			double t = target[i] / MAX[i];
			if (!curInit)
				cur[i] = t;
			else
				cur[i] += (t - cur[i]) * (1.0 - Math.exp(-dt * 10.0));
		}
		curInit = true;

		// violet-tinted darkening behind the panel
		g.fillGradient(0, 0, this.width, this.height, 0x33091325, 0x55050916);

		float s = panelScale();
		float ox = (this.width - PW * s) / 2.0F;
		float oy = (this.height - PH * s) / 2.0F;

		g.pose().pushPose();
		g.pose().translate(ox, oy, 0.0F);
		g.pose().scale(s, s, 1.0F);

		drawPanel(g);
		drawLeft(g);
		drawStats(g);
		drawSkills(g,(mouseX-ox)/s,(mouseY-oy)/s);
		drawDots(g);

		g.pose().popPose();

		// widgets are drawn in screen space (they scale themselves)
		for (ClassButton b : buttons)
			b.render(g, mouseX, mouseY, partialTick);
		if(hoveredSkill!=null)g.renderTooltip(this.font,EldervaleV2.body(hoveredSkill.desc()),mouseX,mouseY);

		// soft chime when the mouse moves onto a button
		int hover = -1;
		for (int i = 0; i < buttons.size(); i++)
			if (buttons.get(i).isMouseOver(mouseX, mouseY))
				hover = i;
		if (hover != lastHover) {
			if (hover >= 0)
				playUi(SoundEvents.AMETHYST_BLOCK_CHIME, 1.8F, 0.25F);
			lastHover = hover;
		}
	}

	private void line(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
		g.fill(x1, y1, x2, y1 + 1, color);
		g.fill(x1, y2 - 1, x2, y2, color);
		g.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
		g.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
	}

	private void drawPanel(GuiGraphics g) {
        EldervaleV2.panel(g,0,0,PW,PH);
        EldervaleV2.heading(g,this.font,"Choose Your Class",PW/2,10,1.5F,EldervaleV2.IVORY);
        UiKit.divider(g,16,PW-16,29,EldervaleV2.GOLD);
        EldervaleV2.inset(g,148,38,172,226);
        EldervaleV2.inset(g,330,38,256,98);
        EldervaleV2.inset(g,330,143,256,121);
    }

	private void box(GuiGraphics g, int x1, int y1, int x2, int y2) {
		g.fillGradient(x1, y1, x2, y2, 0x302C4A70, 0x500B182E);
		line(g, x1, y1, x2, y2, argb(0x9664E6, 0x78));
		g.fill(x1, y1, x2, y1 + 1, 0x90C9A24A);
		g.fill(x1, y2 - 1, x2, y2, 0x50C9A24A);
	}

	private void drawLeft(GuiGraphics g) {
        Cls c=CLASSES[page];
        int cx=234,cy=143;
        UiKit.radialGlow(g,cx,cy,72,86,c.color(),0.14F,6);
        // Existing class illustration, in a large framed portrait. The illustration stays class-specific.
        EldervaleV2.outline(g,162,50,144,177,EldervaleV2.GOLD);
        EldervaleV2.texture(g,ICONS[page],174,59,120,160,80,107);
        EldervaleV2.heading(g,this.font,c.name(),cx,240,1.4F,0xff000000|c.color());
        String hint=(page+1)+" / "+CLASSES.length;
        EldervaleV2.outlinedC(g,hint,234,276,0.85F,EldervaleV2.MUTED,0);
    }

	private void drawStats(GuiGraphics g) {
        double[] st=STATS[page];
        g.drawString(this.font,UiKit.title("Base Stats"),339,43,EldervaleV2.GOLD,false);
        for(int i=0;i<7;i++){
            int col=i/4,row=i%4,x=339+col*127,y=56+row*18;
            EldervaleV2.plain(g,LABELS[i],x,y,0.76F,EldervaleV2.MUTED);
            EldervaleV2.outlinedR(g,fmt(i,st[i]),x+111,y,0.77F,EldervaleV2.IVORY,0);
            g.fill(x,y+12,x+111,y+13,0x68465c69);
        }
    }

	private void drawSkills(GuiGraphics g,float mx,float my) {
        hoveredSkill=null;
        g.drawString(this.font,UiKit.title("Abilities"),339,147,EldervaleV2.GOLD,false);
        ClassCatalog.Skill[] sk=SKILLS[page];
        if(sk==null)return;
        for(int i=0;i<sk.length;i++){
            ClassCatalog.Skill k=sk[i];
            int x=336,y=160+i*33,w=244;
            EldervaleV2.row(g,x,y,w,30,false);
            if(k.iconTexture()!=null)EldervaleV2.texture(g,k.iconTexture(),x+3,y+3,24,24,26,26);
            else EldervaleV2.texture(g,EldervaleV2.CREST,x+3,y+3,24,24,256,256);
            EldervaleV2.plain(g,k.name(),x+32,y+3,0.88F,EldervaleV2.IVORY);
            String meta=k.passive()?"Passive":k.mana()+" mana  /  "+k.cooldown()+"s CD";
            EldervaleV2.outlinedR(g,meta,x+w-5,y+4,0.65F,EldervaleV2.CYAN,0);
            float ds=0.70F;
            List<FormattedCharSequence> lines=this.font.split(EldervaleV2.body(k.desc()),(int)((w-38)/ds));
            for(int n=0;n<Math.min(2,lines.size());n++)plain(g,lines.get(n),x+32,y+13+n*8,ds,EldervaleV2.MUTED);
            if(mx>=x&&mx<x+w&&my>=y&&my<y+30)hoveredSkill=k;
        }
    }

	private float blockHeight(ClassCatalog.Skill k, int lineCount, float ds) {
		float head = k.passive() ? 10 : 17;
		return head + lineCount * 10 * ds + 8;
	}

	/** Page dots between the two arrows. */
	private void drawDots(GuiGraphics g) {
        // The nine visible selectable rows replace ambiguous page dots.
        EldervaleV2.outlinedC(g,"<  >",77,276,0.85F,EldervaleV2.MUTED,0);
    }

	private void bar(GuiGraphics g, int x, int y, int w, int h, double ratio, int top, int bottom) {
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, BLACK);
		g.fill(x, y, x + w, y + h, 0xFF120D26);
		int fw = (int) Math.round(Math.max(0.0, Math.min(1.0, ratio)) * w);
		if (fw > 0) {
			g.fillGradient(x, y, x + fw, y + h, top, bottom);
			g.fill(x, y, x + fw, y + 1, 0x66FFFFFF);
		}
	}

	// ---------------------------------------------------------------
	//  Utilities
	// ---------------------------------------------------------------
	private static String fmt(int stat, double v) {
		if (stat == 0 || stat == 1 || stat == 4)
			return String.valueOf((int) Math.round(v));
		if (stat == 2 || stat == 3)
			return String.format(Locale.ROOT, "%.1f", v);
		if (stat == 5)
			return (int) Math.round(v) + "/s";
		return String.format(Locale.ROOT, "%.2f", v);
	}

	private static int argb(int rgb, int a) {
		return (a << 24) | (rgb & 0xFFFFFF);
	}

	private static int shade(int rgb, float f) {
		int r = (int) (((rgb >> 16) & 255) * f);
		int gr = (int) (((rgb >> 8) & 255) * f);
		int b = (int) ((rgb & 255) * f);
		return (r << 16) | (gr << 8) | b;
	}

	private static void diamond(GuiGraphics g, int cx, int cy, int r, int color) {
		for (int i = -r; i <= r; i++) {
			int half = r - Math.abs(i);
			g.fill(cx - half, cy + i, cx + half + 1, cy + i + 1, color);
		}
	}

	private void outlined(GuiGraphics g, String text, float x, float y, float scale, int color, int outline) {
		if (text == null || text.isEmpty())
			return;
		outlined(g, Component.literal(text), x, y, scale, color, outline);
	}

	private void outlined(GuiGraphics g, Component text, float x, float y, float scale, int color, int outline) {
		float o = 1.0F / scale;
		g.pose().pushPose();
		g.pose().translate(x, y, 0.0F);
		g.pose().scale(scale, scale, 1.0F);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				if (dx == 0 && dy == 0)
					continue;
				g.pose().pushPose();
				g.pose().translate(dx * o, dy * o, 0.0F);
				g.drawString(this.font, text, 0, 0, outline, false);
				g.pose().popPose();
			}
		}
		g.drawString(this.font, text, 0, 0, color, false);
		g.pose().popPose();
	}

	private void outlinedC(GuiGraphics g, String text, float cx, float y, float scale, int color, int outline) {
		outlined(g, text, cx - this.font.width(text) * scale / 2.0F, y, scale, color, outline);
	}

	private void outlinedC(GuiGraphics g, Component text, float cx, float y, float scale, int color, int outline) {
		outlined(g, text, cx - this.font.width(text) * scale / 2.0F, y, scale, color, outline);
	}

	private void outlinedR(GuiGraphics g, String text, float rx, float y, float scale, int color, int outline) {
		outlined(g, text, rx - this.font.width(text) * scale, y, scale, color, outline);
	}

	private void plain(GuiGraphics g, String text, float x, float y, float scale, int color) {
		g.pose().pushPose();
		g.pose().translate(x, y, 0.0F);
		g.pose().scale(scale, scale, 1.0F);
		g.drawString(this.font, text, 0, 0, color, true);
		g.pose().popPose();
	}

	private void plain(GuiGraphics g, FormattedCharSequence text, float x, float y, float scale, int color) {
		g.pose().pushPose();
		g.pose().translate(x, y, 0.0F);
		g.pose().scale(scale, scale, 1.0F);
		g.drawString(this.font, text, 0, 0, color, true);
		g.pose().popPose();
	}
}
