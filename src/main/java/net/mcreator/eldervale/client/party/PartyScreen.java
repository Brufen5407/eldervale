package net.mcreator.eldervale.client.party;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;

import com.mojang.blaze3d.systems.RenderSystem;

import net.mcreator.eldervale.client.ui.kit.UiKit;
import net.mcreator.eldervale.client.ui.kit.FantasyUi;
import net.mcreator.eldervale.client.ui.settings.RpgPreferences;
import net.mcreator.eldervale.client.ui.rpg.RpgMenuScreen;
import net.mcreator.eldervale.client.ui.kit.EldervaleV2;
import net.mcreator.eldervale.party.PartyStatePayload;
import net.mcreator.eldervale.party.PartyClientState;
import net.mcreator.eldervale.party.PartyActionPayload;

/**
 * The Party window. Pages are changed with the arrows (or the left / right keys):
 *   in a party:     MEMBERS - INVITE PLAYER - MANAGE - LEAVE
 *   without party:  CREATE PARTY - INVITES
 * Everything is drawn by hand (same look as FancyClassScreen) and every action is sent to the
 * server with PartyActionPayload; the server answers with the new state, so the window
 * always shows what the server knows. Client only.
 *
 * Phase 8 (restyle): only rendering changed (violet / gold window, pointed buttons in the colour of their role with a
 * glow, textured arrows, violet fields and rows, ornamental divider). Pages, rows, hit areas, text input, the
 * double-click confirmations and every PartyActionPayload are untouched.
 */
public class PartyScreen extends Screen {

	private static final int PW = 520;
	private static final int PH = 286;
	// content box
	private static final int CX = 12;
	private static final int CY = 52;
	private static final int CW = 496;
	private static final int CH = 204;

	private static final int STYLE_NORMAL = 0;
	private static final int STYLE_PRIMARY = 1;
	private static final int STYLE_DANGER = 2;
	private static final int STYLE_SUCCESS = 3;

	private record Hit(int x, int y, int w, int h, boolean enabled, Runnable action) {
	}

	/** Minimal text input, drawn by the screen. */
	private static final class Field {
		final String hint;
		final int max;
		final boolean allowSpace;
		String text = "";
		int x, y, w, h;

		Field(String hint, int max, boolean allowSpace) {
			this.hint = hint;
			this.max = max;
			this.allowSpace = allowSpace;
		}

		boolean type(char c) {
			if (text.length() >= max)
				return false;
			if (!(Character.isLetterOrDigit(c) || c == '_' || (allowSpace && c == ' ')))
				return false;
			text += c;
			return true;
		}

		void backspace() {
			if (!text.isEmpty())
				text = text.substring(0, text.length() - 1);
		}

		void paste(String s) {
			for (char c : s.toCharArray())
				type(c);
		}

		boolean contains(double px, double py) {
			return w > 0 && px >= x && py >= y && px < x + w && py < y + h;
		}
	}

	private final List<Hit> hits = new ArrayList<>();
	private final Field createField = new Field("Party name", 16, true);
	private final Field renameField = new Field("New party name", 16, true);
	private final Field searchField = new Field("Search player...", 16, false);
	private Field focus = null;

	private int page = 0;
    private int memberOffset=0, inviteOffset=0, manageOffset=0;
    private final Screen parent;
	private int dir = 1;
	private float anim = 1.0F;
	private boolean confirmLeave = false;
	private boolean confirmDisband = false;
	private boolean lastInParty;
	private final long openedAt = System.nanoTime();
	private long lastNanos = 0L;
	private int lastHover = -1;
	private double mpx, mpy; // mouse in panel coordinates
	private float curScale = 1.0F;

	public PartyScreen() { this(null); }

    public PartyScreen(Screen parent) {
		super(Component.literal("Party"));
        this.parent=parent;
		lastInParty = PartyClientState.inParty;
		if (!lastInParty && PartyClientState.hasInvite())
			page = 1; // open straight on the invite
	}

	@Override
	protected void init() {
		super.init();
		PartyClientState.listener = this::onState;
	}

	@Override
	public void removed() {
		PartyClientState.listener = null;
	}

	@Override public void onClose(){this.minecraft.setScreen(parent);}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private void onState() {
		confirmLeave = false;
		confirmDisband = false;
		if (PartyClientState.inParty != lastInParty) {
			lastInParty = PartyClientState.inParty;
			page = 0;
			anim = 0.0F;
			focus = null;
		}
		page = Math.min(page, pageCount() - 1);
	}

	private int pageCount() {
		return PartyClientState.inParty ? 4 : 2;
	}

	private String pageTitle() {
		if (PartyClientState.inParty)
			return switch (page) {
				case 0 -> "MEMBERS";
				case 1 -> "INVITE PLAYER";
				case 2 -> "MANAGE";
				default -> "LEAVE";
			};
		return page == 0 ? "CREATE PARTY" : "INVITES";
	}

	private void goPage(int d) {
		int n = pageCount();
		page = (page + d + n) % n;
		dir = d;
		anim = 0.0F;
		confirmLeave = false;
		confirmDisband = false;
		focus = null;
		PartyGfx.playUi(SoundEvents.BOOK_PAGE_TURN, d > 0 ? 1.15F : 0.9F, 0.7F);
	}

	private void send(int action, String arg) {
		PacketDistributor.sendToServer(new PartyActionPayload(action, arg));
	}

	// ---------------------------------------------------------------
	//  Scale and mouse
	// ---------------------------------------------------------------
	private void updateScale() {
		float fit = Math.min((this.width - 16.0F) / PW, (this.height - 16.0F) / PH);
		float base=Math.max(0.1F,Math.min(3F,fit*0.96F));
		double open = RpgPreferences.animations()?Math.min(1.0, (System.nanoTime() - openedAt) / 1.0E9 / 0.2):1.0;
		float ease = (float) (1.0 - Math.pow(1.0 - open, 3.0));
		curScale = base * (0.92F + 0.08F * ease);
	}

	private double toPx(double mx) {
		return (mx - this.width / 2.0) / curScale + PW / 2.0;
	}

	private double toPy(double my) {
		return (my - this.height / 2.0) / curScale + PH / 2.0;
	}

	private static boolean in(double px, double py, int x, int y, int w, int h) {
		return px >= x && py >= y && px < x + w && py < y + h;
	}

	// ---------------------------------------------------------------
	//  Input
	// ---------------------------------------------------------------
	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0)
			return super.mouseClicked(mx, my, button);
		updateScale();
		double px = toPx(mx);
		double py = toPy(my);

		Field clicked = null;
		for (Field f : new Field[]{createField, renameField, searchField})
			if (f.contains(px, py))
				clicked = f;
		if (clicked != null) {
			focus = clicked;
			PartyGfx.playUi(SoundEvents.UI_BUTTON_CLICK, 1.4F, 0.4F);
			return true;
		}
		focus = null;

		for (Hit h : hits) {
			if (h.enabled() && in(px, py, h.x(), h.y(), h.w(), h.h())) {
				PartyGfx.playUi(SoundEvents.UI_BUTTON_CLICK, 1.0F, 0.8F);
				h.action().run();
				return true;
			}
		}
		return super.mouseClicked(mx, my, button);
	}

	@Override
	public boolean charTyped(char c, int mods) {
		if (focus != null) {
			if(focus==searchField)inviteOffset=0;
			if (focus.type(c))
				PartyGfx.playUi(SoundEvents.UI_BUTTON_CLICK, 1.6F, 0.15F);
			return true;
		}
		return super.charTyped(c, mods);
	}

	@Override
	public boolean keyPressed(int key, int scancode, int mods) {
		if (focus != null) {
			if (key == 256) { // ESC: leave the field first
				focus = null;
				return true;
			}
			if (key == 259) { // backspace
				focus.backspace();
                if(focus==searchField)inviteOffset=0;
				return true;
			}
			if (key == 257 || key == 335) { // enter
				submit(focus);
				return true;
			}
			if (Screen.hasControlDown() && key == 86) { // ctrl + V
				focus.paste(PartyGfx.mc().keyboardHandler.getClipboard());
                if(focus==searchField)inviteOffset=0;
				return true;
			}
			return true; // keep other keys (arrows...) inside the field
		}
		if (key == 263) {
			goPage(-1);
			return true;
		}
		if (key == 262) {
			goPage(1);
			return true;
		}
		return super.keyPressed(key, scancode, mods);
	}

	private void submit(Field f) {
		if (f == createField)
			createParty();
		else if (f == renameField)
			renameParty();
		else if (f == searchField) {
			List<PlayerInfo> list = candidates();
			if (list.size() == 1 && PartyClientState.isLeader(PartyGfx.mc().player.getUUID()))
				send(PartyActionPayload.INVITE, list.get(0).getProfile().getName());
		}
	}

	private void createParty() {
		String n = createField.text.trim();
		if (n.length() >= 3) {
			send(PartyActionPayload.CREATE, n);
			createField.text = "";
		}
	}

	private void renameParty() {
		String n = renameField.text.trim();
		if (n.length() >= 3) {
			send(PartyActionPayload.RENAME, n);
			renameField.text = "";
		}
	}

	// ---------------------------------------------------------------
	//  Render
	// ---------------------------------------------------------------
	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		double dt = lastNanos == 0L ? 0.016 : Math.min(0.1, (now - lastNanos) / 1.0E9);
		lastNanos = now;
		anim = Math.min(1.0F, anim + (float) (dt * 4.5));

		updateScale();
		mpx = toPx(mouseX);
		mpy = toPy(mouseY);
		hits.clear();
		createField.w = 0;
		renameField.w = 0;
		searchField.w = 0;

		g.fillGradient(0, 0, this.width, this.height, 0x33091325, 0x55050916);

		g.pose().pushPose();
		g.pose().translate(this.width / 2.0F, this.height / 2.0F, 0.0F);
		g.pose().scale(curScale, curScale, 1.0F);
		g.pose().translate(-PW / 2.0F, -PH / 2.0F, 0.0F);

		FantasyUi.panel(g,0,0,PW,PH,FantasyUi.VIOLET);
		drawHeader(g);
		drawTabs(g);
		FantasyUi.inset(g,CX,CY,CW,CH);
		drawPage(g);

		// soft cross-fade when the page changes
		float f = 1.0F - (1.0F - (float) Math.pow(1.0F - anim, 3.0));
		if (RpgPreferences.animations() && f > 0.02F)
			g.fill(CX + 1, CY + 1, CX + CW - 1, CY + CH - 1, PartyGfx.fade(0xFF0D1C28, f * 0.75F));

		drawFooter(g);
		g.pose().popPose();

		PartyToasts.render(g, this.width);

		// soft chime when the mouse moves onto a button
		int hover = -1;
		for (int i = 0; i < hits.size(); i++) {
			Hit h = hits.get(i);
			if (h.enabled() && in(mpx, mpy, h.x(), h.y(), h.w(), h.h()))
				hover = i;
		}
		if (hover != lastHover) {
			if (hover >= 0)
				PartyGfx.playUi(SoundEvents.AMETHYST_BLOCK_CHIME, 1.8F, 0.2F);
			lastHover = hover;
		}
	}

	private void drawHeader(GuiGraphics g) {
        button(g,12,5,50,18,"Home",STYLE_NORMAL,true,()->minecraft.setScreen(parent!=null?parent:new RpgMenuScreen(null,null)));
        EldervaleV2.heading(g,this.font,"Party",PW/2,8,1.3F,EldervaleV2.IVORY);
        if(PartyClientState.inParty){
            String count=PartyClientState.members.size()+"/"+PartyClientState.maxMembers;
            EldervaleV2.outlinedR(g,count,PW-35,10,0.9F,EldervaleV2.GOLD,0);
            String name=EldervaleV2.ellipsize(PartyClientState.partyName,100F,0.85F);
            EldervaleV2.plain(g,name,69,10,0.85F,EldervaleV2.MUTED);
        }
        boolean close=in(mpx,mpy,PW-27,5,18,18);
        EldervaleV2.button(g,PW-27,5,18,18,false,close,true,false);
        EldervaleV2.outlinedC(g,"×",PW-18,9,1F,EldervaleV2.IVORY,0);
        hits.add(new Hit(PW-27,5,18,18,true,this::onClose));
        UiKit.divider(g,24,PW-24,26,EldervaleV2.GOLD);
    }
    private void drawTabs(GuiGraphics g){
        String[] labels=PartyClientState.inParty?new String[]{"Members","Invite Player","Manage","Leave"}:new String[]{"Create Party","Invites"};
        int gap=4,w=(CW-gap*(labels.length-1))/labels.length;
        for(int i=0;i<labels.length;i++){
            int x=CX+i*(w+gap), y=30, target=i;
            boolean hot=in(mpx,mpy,x,y,w,18);
            FantasyUi.card(g,x,y,w,18,FantasyUi.CYAN,i==page||hot);
            EldervaleV2.outlinedC(g,labels[i],x+w/2F,y+5,0.9F,EldervaleV2.IVORY,0);
            hits.add(new Hit(x,y,w,18,true,()->{if(target!=page)goPage(target-page);}));
        }
    }

	private void drawFooter(GuiGraphics g) {
        String esc="ESC to close";
        EldervaleV2.plain(g,"< > change page",14,PH-15,0.8F,EldervaleV2.MUTED);
        EldervaleV2.outlinedR(g,esc,PW-14,PH-15,0.8F,EldervaleV2.MUTED,0);
    }

	/** Page arrow: the shared button texture (normal / hover) with a lavender glow and the arrow glyph. */
	private void arrow(GuiGraphics g, int x, int y, boolean left) {
		int w = 22;
		int h = 18;
		hits.add(new Hit(x, y, w, h, true, () -> goPage(left ? -1 : 1)));
		boolean hov = in(mpx, mpy, x, y, w, h);
		if (hov)
			UiKit.glowRect(g, x, y, w, h, UiKit.LAVENDER & 0xFFFFFF, 0.32F, 2);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		UiKit.nineSlice(g, UiKit.BUTTON, x, y, w, h, 0, hov ? 20 : 0, 48, 20, 48, 60, 6);
		int cx = x + w / 2;
		int cy = y + h / 2;
		int col = hov ? PartyGfx.WHITE : PartyGfx.GOLD_LIGHT;
		for (int dy = -3; dy <= 3; dy++) {
			int xo = Math.abs(dy);
			if (left)
				g.fill(cx - 2 + xo, cy + dy, cx + xo, cy + dy + 1, col);
			else
				g.fill(cx - xo, cy + dy, cx + 2 - xo, cy + dy + 1, col);
		}
	}

	// ---------------------------------------------------------------
	//  Widgets
	// ---------------------------------------------------------------
	/** Pointed button in the colour of its role (primary violet, danger red, success green, normal blue-violet). */
	private void button(GuiGraphics g,int x,int y,int w,int h,String label,int style,boolean enabled,Runnable action) {
        hits.add(new Hit(x,y,w,h,enabled,action));
        boolean hov=enabled&&in(mpx,mpy,x,y,w,h);
        FantasyUi.card(g,x,y,w,h,style==STYLE_DANGER?FantasyUi.RED:style==STYLE_SUCCESS?FantasyUi.GREEN:FantasyUi.CYAN,enabled&&(style==STYLE_PRIMARY||style==STYLE_SUCCESS||hov));
        EldervaleV2.outlinedC(g,label,x+w/2F,y+(h-9*0.9F)/2F,0.9F,enabled?EldervaleV2.IVORY:EldervaleV2.MUTED,0);
    }

	private void drawField(GuiGraphics g, Field f, int x, int y, int w, int h) {
		f.x = x;
		f.y = y;
		f.w = w;
		f.h = h;
		boolean foc = focus == f;
		g.fill(x - 1, y - 1, x + w + 1, y + h + 1, PartyGfx.FRAME_DARK);
		g.fill(x, y, x + w, y + h, foc ? EldervaleV2.CYAN : EldervaleV2.LINE);
		g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xD01C3040, 0xE0081520);
		float ty = y + (h - 9 * 0.9F) / 2.0F + 0.5F;
		if (f.text.isEmpty() && !foc) {
			EldervaleV2.plain(g, f.hint, x + 6, ty, 0.9F, PartyGfx.MUTED);
		} else {
			boolean caret = foc && (System.currentTimeMillis() / 450L) % 2L == 0L;
			EldervaleV2.plain(g, f.text + (caret ? "_" : ""), x + 6, ty, 0.9F, PartyGfx.WHITE);
		}
	}

	private void rowBg(GuiGraphics g, int x, int y, int w, int h, int accent, boolean highlight) {
		EldervaleV2.row(g,x,y,w,h,highlight);
		g.fill(x + 1, y + 3, x + 3, y + h - 3, accent);
	}

	private void centerNote(GuiGraphics g, String text, int y) {
		EldervaleV2.outlinedC(g, text, PW / 2.0F, y, 0.9F, PartyGfx.MUTED, PartyGfx.BLACK);
	}

	// ---------------------------------------------------------------
	//  Pages
	// ---------------------------------------------------------------
	private void drawPage(GuiGraphics g) {
		if (PartyClientState.inParty) {
			switch (page) {
				case 0 -> memberPage(g);
				case 1 -> invitePage(g);
				case 2 -> managePage(g);
				default -> leavePage(g);
			}
		} else if (page == 0) {
			createPage(g);
		} else {
			invitesPage(g);
		}
	}

	// ---- MEMBERS ----
    private void memberPage(GuiGraphics g){
        List<PartyStatePayload.MemberInfo> list=PartyClientState.members;
        UUID me=PartyGfx.mc().player.getUUID();
        PartyStatePayload.MemberInfo leader=null;
        List<PartyStatePayload.MemberInfo> others=new ArrayList<>();
        for(var member:list){if(member.id().equals(PartyClientState.leader))leader=member;else others.add(member);}
        int cx=PW/2;
        FantasyUi.gem(g,cx,CY+100,47,FantasyUi.VIOLET);
        if(leader!=null)shrineCard(g,leader,me,cx-62,CY+31,124,145,true);
        else FantasyUi.center(g,font,"Waiting for server",cx,CY+91,0.85F,FantasyUi.MUTED);
        int slots=Math.max(0,PartyClientState.maxMembers-1);
        memberOffset=Math.max(0,Math.min(memberOffset,Math.max(0,slots-4)));
        for(int i=0;i<Math.min(4,slots-memberOffset);i++){
            int index=memberOffset+i,x=i%2==0?CX+8:CX+CW-143,y=CY+8+(i/2)*93;
            if(index<others.size())shrineCard(g,others.get(index),me,x,y,135,86,false);
            else {FantasyUi.card(g,x,y,135,86,FantasyUi.VIOLET,false);FantasyUi.gem(g,x+67,y+33,12,0xFF68628D);FantasyUi.center(g,font,"Free slot",x+67,y+57,0.9F,FantasyUi.MUTED);}
        }
        if(slots>4){
            button(g,cx-60,CY+181,55,18,"Previous",STYLE_NORMAL,memberOffset>0,()->memberOffset=Math.max(0,memberOffset-4));
            button(g,cx+5,CY+181,55,18,"Next",STYLE_NORMAL,memberOffset+4<slots,()->memberOffset+=4);
        }
    }
    private void shrineCard(GuiGraphics g,PartyStatePayload.MemberInfo m,UUID me,int x,int y,int w,int h,boolean leader){
        int col=m.online()?PartyGfx.classColor(m.playerClass()):0xFF777390;
        FantasyUi.card(g,x,y,w,h,col,leader||m.id().equals(me));
        int size=leader?45:24,mid=x+w/2;
        PartyGfx.head(g,m.id(),mid-size/2,y+5,size,!m.online());
        if(leader)PartyGfx.icon(g,PartyGfx.ICON_CROWN,mid-9,y+size+7,2,FantasyUi.GOLD);
        int ty=y+size+(leader?24:8);
        FantasyUi.center(g,font,FantasyUi.fit(font,m.name(),w-8),mid,ty,0.95F,FantasyUi.IVORY);
        FantasyUi.center(g,font,PartyGfx.classLabel(m.playerClass())+" Lv "+m.level(),mid,ty+11,0.78F,col);
        if(m.online()){
            int barY=ty+25,barW=w-16;
            FantasyUi.bar(g,x+8,barY,barW,5,m.hpMax()<=0?0:m.hp()/m.hpMax(),0xFFE95265);
            FantasyUi.bar(g,x+8,barY+9,barW,4,m.manaMax()<=0?0:m.mana()/m.manaMax(),0xFF45BFFF);
        }
        String info=!m.online()?"OFFLINE":m.id().equals(me)?"YOU":m.distance()>=0?(int)m.distance()+" m":"ONLINE";
        FantasyUi.center(g,font,leader?"LEADER • "+info:info,mid,y+h-12,0.72F,leader?FantasyUi.GOLD:FantasyUi.MUTED);
    }

	private void memberRow(GuiGraphics g, PartyStatePayload.MemberInfo m, UUID me, int x, int y, int w, int h) {
		boolean on = m.online();
		boolean leader = m.id().equals(PartyClientState.leader);
		boolean self = m.id().equals(me);
		int cc = PartyGfx.classColor(m.playerClass());

		rowBg(g, x, y, w, h, on ? cc : 0xFF4A4452, self);
		PartyGfx.head(g, m.id(), x + 7, y + 3, 20, !on);

		float nx = x + 34;
		String name = EldervaleV2.ellipsize(m.name(), 150.0F, 0.95F);
		EldervaleV2.outlined(g, name, nx, y + 3, 0.95F, on ? PartyGfx.WHITE : PartyGfx.MUTED, PartyGfx.BLACK);
		float after = nx + EldervaleV2.width(name, 0.95F) + 5.0F;
		if (leader) {
			PartyGfx.icon(g, PartyGfx.ICON_CROWN, (int) after, y + 4, 1, PartyGfx.GOLD_LIGHT);
			after += 14.0F;
		}
		if (self)
			EldervaleV2.plain(g, "YOU", after, y + 4.5F, 0.6F, PartyGfx.PURPLE);

		EldervaleV2.plain(g, PartyGfx.classLabel(m.playerClass()), nx, y + 15.5F, 0.65F, on ? cc : PartyGfx.MUTED);
		float lvX = nx + EldervaleV2.width(PartyGfx.classLabel(m.playerClass()), 0.65F) + 6.0F;
		EldervaleV2.plain(g, "Lv " + m.level(), lvX, y + 15.5F, 0.65F, PartyGfx.MUTED);

		// role tag
		String role = leader ? "LEADER" : "MEMBER";
		EldervaleV2.outlinedR(g, role, x + w - 8, y + 3, 0.7F, leader ? PartyGfx.GOLD_LIGHT : 0xFF7FC8FF, PartyGfx.BLACK);

		if (!on) {
			EldervaleV2.plain(g, "OFFLINE", x + w - 8 - EldervaleV2.width("OFFLINE", 0.65F), y + 15.5F, 0.65F, PartyGfx.MUTED);
			return;
		}
		// distance, hp bar, mana bar
		int barW = 84;
		int bx = x + w - 8 - barW;
		if (m.distance() >= 0.0F && !self) {
			String d = (int) m.distance() + " m";
			EldervaleV2.plain(g, d, bx - 6 - EldervaleV2.width(d, 0.6F), y + 14.0F, 0.6F, PartyGfx.MUTED);
		}
		float hp = m.hpMax() <= 0 ? 0 : Math.max(0.0F, Math.min(1.0F, m.hp() / m.hpMax()));
		float mana = m.manaMax() <= 0 ? 0 : Math.max(0.0F, Math.min(1.0F, m.mana() / m.manaMax()));
		PartyGfx.bar(g, bx, y + 14, barW, 5, hp, 0xFFE04848, 0xFF8A1F1F);
		PartyGfx.bar(g, bx, y + 20, barW, 3, mana, 0xFF4AA3FF, 0xFF1F4F8A);
	}

	private void emptySlot(GuiGraphics g, int x, int y, int w, int h) {
		int c = 0x80516a79;
		g.fill(x, y, x + w, y + 1, c);
		g.fill(x, y + h - 1, x + w, y + h, c);
		g.fill(x, y, x + 1, y + h, c);
		g.fill(x + w - 1, y, x + w, y + h, c);
		PartyGfx.icon(g, PartyGfx.ICON_PLUS, x + 12, y + 9, 1, 0xff81949e);
		EldervaleV2.plain(g, "Free slot", x + 34, y + 9, 0.8F, 0xff81949e);
	}

	// ---- INVITE PLAYER ----
	private List<PlayerInfo> candidates() {
		List<PlayerInfo> list = new ArrayList<>();
		ClientPacketListener conn = PartyGfx.mc().getConnection();
		if (conn == null || PartyGfx.mc().player == null)
			return list;
		UUID me = PartyGfx.mc().player.getUUID();
		String filter = searchField.text.toLowerCase(Locale.ROOT);
		for (PlayerInfo info : conn.getOnlinePlayers()) {
			UUID id = info.getProfile().getId();
			if (id.equals(me))
				continue;
			boolean inParty = false;
			for (PartyStatePayload.MemberInfo m : PartyClientState.members)
				if (m.id().equals(id))
					inParty = true;
			if (inParty)
				continue;
			if (!filter.isEmpty() && !info.getProfile().getName().toLowerCase(Locale.ROOT).contains(filter))
				continue;
			list.add(info);
		}
		list.sort(Comparator.comparing((PlayerInfo p) -> p.getProfile().getName().toLowerCase(Locale.ROOT)));
		return list;
	}

	private void invitePage(GuiGraphics g) {
		UUID me = PartyGfx.mc().player.getUUID();
		if (!PartyClientState.isLeader(me)) {
			centerNote(g, "Only the leader can invite players.", CY + 66);
			return;
		}
		boolean full = PartyClientState.members.size() >= PartyClientState.maxMembers;
		drawField(g, searchField, CX + 8, CY + 8, 250, 20);

		List<PlayerInfo> list = candidates();
		String count = list.size() + " online";
		EldervaleV2.plain(g, count, CX + CW - 10 - EldervaleV2.width(count, 0.75F), CY + 14, 0.75F, PartyGfx.MUTED);
		if (full)
			EldervaleV2.plain(g, "The party is full.", CX + 10, CY + 32, 0.7F, PartyGfx.RED);

		if (list.isEmpty()) {
			centerNote(g, "No players found.", CY + 80);
			return;
		}
		inviteOffset=Math.max(0,Math.min(inviteOffset,Math.max(0,list.size()-5)));
        int rows = Math.min(5, list.size()-inviteOffset);
		for (int i = 0; i < rows; i++) {
			PlayerInfo info = list.get(i+inviteOffset);
			String name = info.getProfile().getName();
			int x = CX + 4;
			int y = CY + 42 + i * 27;
			int w = CW - 8;
			rowBg(g, x, y, w, 24, PartyGfx.GREEN, false);
			PartyGfx.head(g, info.getProfile().getId(), x + 7, y + 3, 18, false);
			EldervaleV2.outlined(g, EldervaleV2.ellipsize(name, 170.0F, 0.95F), x + 32, y + 3, 0.95F, PartyGfx.WHITE, PartyGfx.BLACK);
			EldervaleV2.plain(g, "ONLINE", x + 32, y + 14.5F, 0.6F, PartyGfx.GREEN);
			button(g, x + w - 70, y + 3, 62, 18, full ? "Full" : "Invite", STYLE_PRIMARY, !full, () -> send(PartyActionPayload.INVITE, name));
		}
		if(list.size()>5){button(g,CX+8,CY+CH-23,60,18,"Previous",STYLE_NORMAL,inviteOffset>0,()->inviteOffset=Math.max(0,inviteOffset-5));button(g,CX+72,CY+CH-23,60,18,"Next",STYLE_NORMAL,inviteOffset+5<list.size(),()->inviteOffset+=5);}
	}

	// ---- MANAGE ----
	private void managePage(GuiGraphics g) {
		UUID me = PartyGfx.mc().player.getUUID();
		if (!PartyClientState.isLeader(me)) {
			String leaderName = "?";
			for (PartyStatePayload.MemberInfo m : PartyClientState.members)
				if (m.id().equals(PartyClientState.leader))
					leaderName = m.name();
			PartyGfx.icon(g, PartyGfx.ICON_CROWN, PW / 2 - 18, CY + 26, 4, PartyGfx.GOLD_LIGHT);
			EldervaleV2.outlinedC(g, PartyClientState.partyName, PW / 2.0F, CY + 58, 1.3F, PartyGfx.WHITE, PartyGfx.BLACK);
			EldervaleV2.outlinedC(g, "Leader: " + leaderName, PW / 2.0F, CY + 76, 0.9F, PartyGfx.GOLD_LIGHT, PartyGfx.BLACK);
			centerNote(g, "Only the leader can manage the party.", CY + 100);
			return;
		}

		drawField(g, renameField, CX + 8, CY + 8, 250, 20);
		String newName = renameField.text.trim();
		button(g, CX + 266, CY + 9, 98, 18, "Rename", STYLE_PRIMARY, newName.length() >= 3, this::renameParty);

		int row = 0;
        var managed=PartyClientState.members.stream().filter(m->!m.id().equals(me)).toList();
        manageOffset=Math.max(0,Math.min(manageOffset,Math.max(0,managed.size()-5)));
        for (PartyStatePayload.MemberInfo m : managed.subList(manageOffset,managed.size())) {
			int x = CX + 4;
			int y = CY + 36 + row * 28;
			int w = CW - 8;
			if (row >= 5)
				break;
			rowBg(g, x, y, w, 25, m.online() ? PartyGfx.classColor(m.playerClass()) : 0xFF4A4452, false);
			PartyGfx.head(g, m.id(), x + 7, y + 3, 19, !m.online());
			EldervaleV2.outlined(g, EldervaleV2.ellipsize(m.name(), 140.0F, 0.95F), x + 33, y + 3, 0.95F, m.online() ? PartyGfx.WHITE : PartyGfx.MUTED, PartyGfx.BLACK);
			EldervaleV2.plain(g, PartyGfx.classLabel(m.playerClass()) + "  Lv " + m.level(), x + 33, y + 15, 0.6F, PartyGfx.MUTED);
			String name = m.name();
			button(g, x + w - 140, y + 3, 70, 19, "Leader", STYLE_NORMAL, true, () -> send(PartyActionPayload.LEADER, name));
			button(g, x + w - 66, y + 3, 58, 19, "Remove", STYLE_DANGER, true, () -> send(PartyActionPayload.KICK, name));
			row++;
		}
		if (row == 0) centerNote(g, "No other members yet. Invite players from the previous page.", CY + 80);
        if(managed.size()>5){button(g,CX+8,CY+CH-23,60,18,"Previous",STYLE_NORMAL,manageOffset>0,()->manageOffset=Math.max(0,manageOffset-5));button(g,CX+72,CY+CH-23,60,18,"Next",STYLE_NORMAL,manageOffset+5<managed.size(),()->manageOffset+=5);}
	}

	// ---- LEAVE ----
	private void leavePage(GuiGraphics g) {
		UUID me = PartyGfx.mc().player.getUUID();
		boolean leader = PartyClientState.isLeader(me);
		PartyGfx.icon(g, PartyGfx.ICON_CROSS, PW / 2 - 14, CY + 14, 4, PartyGfx.shade(PartyGfx.RED, 0.8F));
		EldervaleV2.outlinedC(g, "Leave the party?", PW / 2.0F, CY + 50, 1.2F, PartyGfx.GOLD_LIGHT, PartyGfx.BLACK);

		String note = "You can be invited again by the leader.";
		if (leader && PartyClientState.members.size() > 1) {
			String next = "?";
			for (PartyStatePayload.MemberInfo m : PartyClientState.members)
				if (!m.id().equals(me)) {
					next = m.name();
					break;
				}
			note = "You are the leader: leadership will pass to " + next + ".";
		} else if (leader) {
			note = "You are alone: the party will be disbanded.";
		}
		EldervaleV2.plain(g, note, PW / 2.0F - EldervaleV2.width(note, 0.75F) / 2.0F, CY + 68, 0.75F, PartyGfx.TEXT);

		button(g, PW / 2 - 80, CY + 86, 160, 22, confirmLeave ? "Click again to confirm" : "Leave party", STYLE_DANGER, true, () -> {
			if (!confirmLeave)
				confirmLeave = true;
			else
				send(PartyActionPayload.LEAVE, "");
		});
		if (leader && PartyClientState.members.size() > 1)
			button(g, PW / 2 - 80, CY + 114, 160, 22, confirmDisband ? "Click again to confirm" : "Disband party", STYLE_NORMAL, true, () -> {
				if (!confirmDisband)
					confirmDisband = true;
				else
					send(PartyActionPayload.DISBAND, "");
			});
	}

	// ---- CREATE PARTY (no party) ----
	private void createPage(GuiGraphics g) {
		PartyGfx.icon(g, PartyGfx.ICON_SHIELD, PW / 2 - 17, CY + 8, 5, PartyGfx.PURPLE);
		EldervaleV2.outlinedC(g, "Create your party", PW / 2.0F, CY + 54, 1.2F, PartyGfx.GOLD_LIGHT, PartyGfx.BLACK);
		String sub = "Up to " + PartyClientState.maxMembers + " players. Only the leader can invite.";
		EldervaleV2.plain(g, sub, PW / 2.0F - EldervaleV2.width(sub, 0.75F) / 2.0F, CY + 70, 0.75F, PartyGfx.TEXT);

		drawField(g, createField, PW / 2 - 100, CY + 86, 200, 22);
		button(g, PW / 2 - 50, CY + 114, 100, 22, "Create", STYLE_SUCCESS, createField.text.trim().length() >= 3, this::createParty);

		String hint = "3 to 16 characters: letters, numbers, spaces.";
		EldervaleV2.plain(g, hint, PW / 2.0F - EldervaleV2.width(hint, 0.6F) / 2.0F, CY + 142, 0.6F, PartyGfx.MUTED);
	}

	// ---- INVITES (no party) ----
	private void invitesPage(GuiGraphics g) {
		if (!PartyClientState.hasInvite()) {
			PartyGfx.icon(g, PartyGfx.ICON_MAIL, PW / 2 - 18, CY + 30, 4, 0xff81949e);
			centerNote(g, "No pending invites.", CY + 66);
			String hint = "When a leader invites you, a notification appears here.";
			EldervaleV2.plain(g, hint, PW / 2.0F - EldervaleV2.width(hint, 0.65F) / 2.0F, CY + 82, 0.65F, PartyGfx.MUTED);
			return;
		}
		PartyGfx.inset(g, PW / 2 - 130, CY + 8, 260, 134);
		PartyGfx.icon(g, PartyGfx.ICON_MAIL, PW / 2 - 13, CY + 16, 3, PartyGfx.GOLD_LIGHT);
		EldervaleV2.outlinedC(g, PartyClientState.inviteFrom + " invited you to", PW / 2.0F, CY + 46, 0.85F, PartyGfx.TEXT, PartyGfx.BLACK);
		EldervaleV2.outlinedC(g, EldervaleV2.ellipsize(PartyClientState.inviteParty, 230.0F, 1.2F), PW / 2.0F, CY + 60, 1.2F, PartyGfx.GOLD_LIGHT, PartyGfx.BLACK);

		long leftMs = Math.max(0L, PartyClientState.inviteDeadlineMs - System.currentTimeMillis());
		PartyGfx.bar(g, PW / 2 - 100, CY + 84, 200, 5, leftMs / 60000.0, PartyGfx.PURPLE, PartyGfx.shade(PartyGfx.PURPLE, 0.5F));
		String left = "Expires in " + (leftMs / 1000L + 1L) + "s";
		EldervaleV2.plain(g, left, PW / 2.0F - EldervaleV2.width(left, 0.65F) / 2.0F, CY + 94, 0.65F, PartyGfx.MUTED);

		button(g, PW / 2 - 106, CY + 110, 100, 22, "Accept", STYLE_SUCCESS, true, () -> send(PartyActionPayload.ACCEPT, ""));
		button(g, PW / 2 + 6, CY + 110, 100, 22, "Decline", STYLE_DANGER, true, () -> send(PartyActionPayload.DECLINE, ""));
	}
}

