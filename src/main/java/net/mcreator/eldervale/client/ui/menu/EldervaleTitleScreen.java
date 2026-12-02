package net.mcreator.eldervale.client.ui.menu;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;

import net.minecraft.util.Mth;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.SharedConstants;

import net.mcreator.eldervale.client.ui.kit.UiKit;
import net.mcreator.eldervale.client.ui.kit.EldervaleV2;
import net.mcreator.eldervale.client.ui.kit.EldervaleButton;

import com.mojang.blaze3d.systems.RenderSystem;

/**
 * Replaces the vanilla title screen.
 *
 * The buttons do NOT re-implement vanilla logic: a vanilla {@link TitleScreen} is initialised off-screen and
 * each Eldervale button forwards its click to the matching vanilla button. This keeps the multiplayer safety
 * warning, the disabled states, NeoForge's Mods button and anything other mods add working as usual.
 * Singleplayer and Multiplayer have a direct fallback to the vanilla screens if their vanilla button cannot be found.
 *
 * Phase 3 (restyle, revised after the concept image): only rendering changed (atmospheric background, ornate screen
 * frame, logo glow, gradient tagline, divider). Buttons, callbacks, vanilla forwarding and the ENABLED switch are untouched.
 */
@EventBusSubscriber(value = Dist.CLIENT)
public class EldervaleTitleScreen extends Screen {

	/** Set to false to get the vanilla title screen back without removing any code. */
	private static final boolean ENABLED = true;

	private static final net.minecraft.resources.ResourceLocation LOGO = EldervaleV2.BRAND;
	private static final int LOGO_W = 512, LOGO_H = 360;
	private static final int BTN_W = 156, BTN_H = 22, BTN_GAP = 5;
	private static final String TAGLINE = "YOUR DESTINY. YOUR CLASS. YOUR LEGEND.";

	/** The intro (fade-in, logo and buttons appearing) plays once per game session. */
	private static boolean introPlayed = false;

	@SubscribeEvent
	public static void onOpening(ScreenEvent.Opening event) {
		if (ENABLED && event.getNewScreen() instanceof TitleScreen) {
			event.setNewScreen(new EldervaleTitleScreen());
		}
	}

	// ---------------------------------------------------------------
	private final MenuBackground background = new MenuBackground();
	private final boolean playIntro;
	private final long introStart = System.nanoTime();

	private final List<EldervaleButton> mainButtons = new ArrayList<>();
	private final List<EldervaleButton> iconButtons = new ArrayList<>();
	private float logoScale = 2.0F;
	private int logoX, logoY, panelW;

	public EldervaleTitleScreen() {
		super(Component.translatable("narrator.screen.title"));
		this.playIntro = !introPlayed;
		introPlayed = true;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	// ---------------------------------------------------------------
	//  Setup
	// ---------------------------------------------------------------
	@Override
	protected void init() {
		mainButtons.clear();
		iconButtons.clear();

		TitleScreen vanilla = new TitleScreen();
		vanilla.init(this.minecraft, this.width, this.height);

		Button sp = find(vanilla, "menu.singleplayer");
		Button mp = find(vanilla, "menu.multiplayer");
		Button opt = find(vanilla, "menu.options");
		Button quit = find(vanilla, "menu.quit");
		Button lang = find(vanilla, "narrator.button.language");
		Button acc = find(vanilla, "narrator.button.accessibility");
		Button mods = find(vanilla, "fml.menu.mods");

		mainButtons.add(main("menu.singleplayer", sp, () -> this.minecraft.setScreen(new SelectWorldScreen(this))));
		mainButtons.add(main("menu.multiplayer", mp, () -> this.minecraft.setScreen(new JoinMultiplayerScreen(this))));
		mainButtons.add(main("menu.options", opt, null));
		mainButtons.add(main("menu.quit", quit, () -> this.minecraft.stop()));
		for (int i = 0; i < mainButtons.size(); i++)
			mainButtons.get(i).leadingIcon(i).reviewStyle(i == 0);

		iconButtons.add(icon(lang, "options.language", 0));
		iconButtons.add(icon(acc, "options.accessibility.title", 1));
		iconButtons.add(icon(mods, "fml.menu.mods", 2));

		layout();
		mainButtons.forEach(this::addRenderableWidget);
		iconButtons.forEach(this::addRenderableWidget);
	}

	private static Button find(TitleScreen vanilla, String key) {
		for (GuiEventListener l : vanilla.children()) {
			if (l instanceof Button b && b.getMessage().getContents() instanceof TranslatableContents tc && key.equals(tc.getKey()))
				return b;
		}
		return null;
	}

	private EldervaleButton main(String key, Button target, Runnable fallback) {
		Component msg = target != null ? target.getMessage() : Component.translatable(key);
		EldervaleButton b = new EldervaleButton(0, 0, BTN_W, BTN_H, UiKit.title(msg), btn -> {
			if (target != null)
				target.onPress();
			else if (fallback != null)
				fallback.run();
		});
		b.active = target != null ? target.active : fallback != null;
		return b;
	}

	/** Icon buttons exist only when the matching vanilla / NeoForge button was found (Mods is absent without NeoForge's button). */
	private EldervaleButton icon(Button target, String messageKey, int iconIndex) {
		if (target == null)
			return null;
		EldervaleButton b = EldervaleButton.icon(0, 0, 20, target.getMessage(), iconIndex, btn -> target.onPress());
		b.active = target.active;
		b.reviewStyle(false);
		return b;
	}

	private void layout() {
        iconButtons.removeIf(java.util.Objects::isNull);
        int stack=mainButtons.size()*BTN_H+Math.max(0,mainButtons.size()-1)*BTN_GAP;
        panelW=Math.min(this.width-8, Math.max(BTN_W+32, Math.round(this.width*0.34F)));
        logoScale=Math.max(0.06F, Math.min((panelW-20F)/LOGO_W,(this.height-stack-62F)/LOGO_H));
        int logoH=Math.round(LOGO_H*logoScale);
        int block=logoH+8+stack;
        logoY=Math.max(7,(this.height-28-block)/2);
        logoX=Math.round((panelW-LOGO_W*logoScale)/2F);
        int bx=(panelW-BTN_W)/2;
        for(int i=0;i<mainButtons.size();i++) mainButtons.get(i).setPosition(bx,logoY+logoH+8+i*(BTN_H+BTN_GAP));
        int ix=(panelW-(iconButtons.size()*20+Math.max(0,iconButtons.size()-1)*5))/2;
        for(EldervaleButton b:iconButtons){b.setPosition(ix,this.height-27);ix+=25;}
    }

	// ---------------------------------------------------------------
	//  Rendering
	// ---------------------------------------------------------------
	private static float ease(float x) {
		x = Mth.clamp(x, 0.0F, 1.0F);
		float k = 1.0F - x;
		return 1.0F - k * k * k;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// the scene is drawn in render(); nothing to do here (prevents the vanilla dirt/blur background)
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float t=playIntro?(System.nanoTime()-introStart)/1.0E9F:99F;
        background.render(g,this.width,this.height,mouseX,false);
        // Full-height left glass plate; the village and skyline remain visible on the right.
        g.fillGradient(0,0,panelW,this.height,0xf0172938,0xf4081521);
        EldervaleV2.outline(g,5,5,panelW-10,this.height-10,0x997d6b4d);
        UiKit.gradientH(g,panelW,0,Math.min(18,this.width-panelW),this.height,0x60101b22,0x00000000);
        for(int i=0;i<mainButtons.size();i++)mainButtons.get(i).setAlpha(ease((t-0.4F-i*0.08F)/0.38F));
        for(EldervaleButton b:iconButtons)b.setAlpha(ease((t-0.8F)/0.5F));
        super.render(g,mouseX,mouseY,partialTick);
        float a=ease((t-0.12F)/0.6F);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1F,1F,1F,a);
        EldervaleV2.texture(g,LOGO,logoX,logoY,Math.round(LOGO_W*logoScale),Math.round(LOGO_H*logoScale),LOGO_W,LOGO_H);
        RenderSystem.setShaderColor(1F,1F,1F,1F);
        String version="Eldervale  |  "+SharedConstants.getCurrentVersion().getName();
        int col=UiKit.withAlpha(EldervaleV2.MUTED,ease((t-0.9F)/0.4F));
        g.drawString(this.font,EldervaleV2.body(version),this.width-this.font.width(EldervaleV2.body(version))-7,this.height-13,col,true);
        if(playIntro){float fade=1F-ease(t/0.55F);if(fade>0.004F)g.fill(0,0,this.width,this.height,((int)(fade*255F)<<24));}
    }
}
