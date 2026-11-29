package net.mcreator.eldervale.client.ui.menu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;

import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.GuiGraphics;

import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.mojang.blaze3d.platform.NativeImage;

import net.mcreator.eldervale.client.ui.kit.EldervaleButton;
import net.mcreator.eldervale.client.ui.kit.UiKit;

/**
 * Eldervale world selection (replaces the vanilla singleplayer screen).
 *
 * Saves are handled by vanilla: the list comes from LevelStorageSource, "Play" uses WorldOpenFlows (which keeps
 * the vanilla backup / experimental / upgrade checks), "Create New World" opens the vanilla CreateWorldScreen and
 * "Delete" removes the save through LevelStorageAccess after a confirmation screen. Worlds that cannot be opened
 * directly (locked, incompatible, symlink) are sent to the vanilla list through "Advanced", which also keeps
 * Edit and Re-Create available. Existing worlds are never modified.
 */
@EventBusSubscriber(value = Dist.CLIENT)
public class EldervaleWorldSelectScreen extends Screen {

	/** Set to false to get the vanilla world list back without removing any code. */
	private static final boolean ENABLED = true;

	private static final Logger LOGGER = LogUtils.getLogger();
	private static final AtomicInteger TEX_COUNTER = new AtomicInteger();
	private static final ResourceLocation UNKNOWN_ICON = ResourceLocation.withDefaultNamespace("textures/misc/unknown_server.png");
	private static final SimpleDateFormat DATE = new SimpleDateFormat("yyyy-MM-dd  HH:mm");

	/** True for the one SelectWorldScreen that Eldervale opens on purpose (the Advanced button). */
	private static boolean allowVanilla = false;

	@SubscribeEvent
	public static void onOpening(ScreenEvent.Opening event) {
		if (!(event.getNewScreen() instanceof SelectWorldScreen))
			return;
		if (allowVanilla) {
			allowVanilla = false;
			return;
		}
		if (ENABLED)
			event.setNewScreen(new EldervaleWorldSelectScreen(event.getCurrentScreen()));
	}

	// ---------------------------------------------------------------
	private static final int CARD_H = 44, GAP = 4;
	private static final int DIM = UiKit.TEXT_DIM;
	private static final int BAD = 0xFFC9605A;

	private final Screen parent;
	private final MenuBackground background = new MenuBackground();
	private final Map<String, ResourceLocation> icons = new HashMap<>();
	private final java.util.Set<String> noIcon = new java.util.HashSet<>(); // worlds without a usable icon.png (checked once)
	private volatile List<LevelSummary> worlds = null;
	private volatile boolean loadError = false;
	private String selectedId = null;
	private double scroll = 0.0;
	private String lastClickId = null;
	private long lastClickMs = 0L;

	private int px, py, pw, ph, lx, ly, lw, lh;
	private EldervaleButton playButton, createButton, deleteButton, advancedButton, backButton;

	public EldervaleWorldSelectScreen(Screen parent) {
		super(Component.translatable("selectWorld.title"));
		this.parent = parent;
	}

	// ---------------------------------------------------------------
	//  Setup
	// ---------------------------------------------------------------
	@Override
	protected void init() {
		pw = Math.min(this.width - 24, 400);
		ph = Math.min(this.height - 16, 300);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
		lx = px + 14;
		lw = pw - 28;
		ly = py + 38;
		lh = ph - 38 - 58;

		int row2 = py + ph - 14 - 20;
		int row1 = row2 - 24;
		int half = (lw - 4) / 2;
		int third = (lw - 8) / 3;
		playButton = new EldervaleButton(lx, row1, half, 20, UiKit.title("Play Selected World"), b -> play());
		createButton = new EldervaleButton(lx + half + 4, row1, half, 20, UiKit.title("Create New World"), b -> create());
		deleteButton = new EldervaleButton(lx, row2, third, 20, UiKit.title("Delete"), b -> askDelete());
		advancedButton = new EldervaleButton(lx + third + 4, row2, third, 20, UiKit.title("Advanced"), b -> openVanilla());
		backButton = new EldervaleButton(lx + 2 * (third + 4), row2, third, 20, UiKit.title("Back"), b -> onClose());
		addRenderableWidget(playButton);
		addRenderableWidget(createButton);
		addRenderableWidget(deleteButton);
		addRenderableWidget(advancedButton);
		addRenderableWidget(backButton);

		loadWorlds();
	}

	private void loadWorlds() {
		releaseIcons();
		try {
			LevelStorageSource source = this.minecraft.getLevelSource();
			source.loadLevelSummaries(source.findLevelCandidates()).thenAcceptAsync(list -> {
				List<LevelSummary> sorted = new ArrayList<>(list);
				sorted.sort(Comparator.comparingLong(LevelSummary::getLastPlayed).reversed());
				this.loadError = false;
				this.worlds = sorted;
			}, this.minecraft).exceptionally(t -> {
				LOGGER.error("Could not load the world list", t);
				this.loadError = true;
				this.worlds = List.of();
				return null;
			});
		} catch (Exception e) {
			LOGGER.error("Could not load the world list", e);
			this.loadError = true;
			this.worlds = List.of();
		}
	}

	@Override
	public void onClose() {
		this.minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		releaseIcons();
	}

	private void releaseIcons() {
		if (this.minecraft != null) {
			for (ResourceLocation rl : icons.values())
				this.minecraft.getTextureManager().release(rl);
		}
		icons.clear();
		noIcon.clear();
	}

	// ---------------------------------------------------------------
	//  Actions
	// ---------------------------------------------------------------
	private LevelSummary selected() {
		List<LevelSummary> list = worlds;
		if (list == null || selectedId == null)
			return null;
		for (LevelSummary s : list)
			if (s.getLevelId().equals(selectedId))
				return s;
		return null;
	}

	private static boolean canPlayDirectly(LevelSummary s) {
		return s.primaryActionActive() && !s.isLocked() && !s.isDisabled();
	}

	private void play() {
		LevelSummary s = selected();
		if (s == null)
			return;
		if (canPlayDirectly(s)) {
			this.minecraft.createWorldOpenFlows().openWorld(s.getLevelId(), () -> this.minecraft.setScreen(this));
		} else {
			openVanilla();
		}
	}

	private void create() {
		CreateWorldScreen.openFresh(this.minecraft, this);
	}

	private void openVanilla() {
		allowVanilla = true;
		this.minecraft.setScreen(new SelectWorldScreen(this));
		allowVanilla = false;
	}

	private void askDelete() {
		LevelSummary s = selected();
		if (s == null || s.isLocked())
			return;
		final String id = s.getLevelId();
		this.minecraft.setScreen(new ConfirmScreen(confirmed -> {
			if (confirmed)
				delete(id);
			this.minecraft.setScreen(this);
		}, Component.translatable("selectWorld.deleteQuestion"), Component.translatable("selectWorld.deleteWarning", s.getLevelName()), Component.translatable("selectWorld.deleteButton"), CommonComponents.GUI_CANCEL));
	}

	private void delete(String levelId) {
		try (LevelStorageSource.LevelStorageAccess access = this.minecraft.getLevelSource().createAccess(levelId)) {
			access.deleteLevel();
		} catch (IOException e) {
			LOGGER.error("Failed to delete world {}", levelId, e);
		}
		if (levelId.equals(selectedId))
			selectedId = null;
	}

	// ---------------------------------------------------------------
	//  Input
	// ---------------------------------------------------------------
	private int cardCount() {
		return worlds == null ? 0 : worlds.size();
	}

	private double maxScroll() {
		return Math.max(0.0, cardCount() * (double) (CARD_H + GAP) - GAP - lh);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		scroll = Math.max(0.0, Math.min(maxScroll(), scroll - scrollY * 18.0));
		return true;
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (super.mouseClicked(mx, my, button))
			return true;
		List<LevelSummary> list = worlds;
		if (button == 0 && list != null && mx >= lx && mx < lx + lw - 6 && my >= ly && my < ly + lh) {
			double rel = my - ly + scroll;
			int idx = (int) Math.floor(rel / (CARD_H + GAP));
			if (idx >= 0 && idx < list.size() && rel - idx * (CARD_H + GAP) < CARD_H) {
				String id = list.get(idx).getLevelId();
				long now = System.currentTimeMillis();
				boolean second = id.equals(lastClickId) && now - lastClickMs < 400L;
				selectedId = id;
				lastClickId = id;
				lastClickMs = now;
				if (second)
					play();
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean keyPressed(int key, int scancode, int mods) {
		List<LevelSummary> list = worlds;
		if (list != null && !list.isEmpty()) {
			int cur = -1;
			for (int i = 0; i < list.size(); i++)
				if (list.get(i).getLevelId().equals(selectedId))
					cur = i;
			if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_UP) {
				int next = Math.max(0, Math.min(list.size() - 1, cur + (key == GLFW.GLFW_KEY_DOWN ? 1 : -1)));
				selectedId = list.get(next).getLevelId();
				double top = next * (double) (CARD_H + GAP), bottom = top + CARD_H;
				if (top < scroll)
					scroll = top;
				else if (bottom > scroll + lh)
					scroll = Math.min(maxScroll(), bottom - lh);
				return true;
			}
			if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && cur >= 0) {
				play();
				return true;
			}
			if (key == GLFW.GLFW_KEY_DELETE && cur >= 0) {
				askDelete();
				return true;
			}
		}
		return super.keyPressed(key, scancode, mods);
	}

	// ---------------------------------------------------------------
	//  Rendering
	// ---------------------------------------------------------------
	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		// drawn in render(); keeps the vanilla dirt / blur background away
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		background.render(g, this.width, this.height, mouseX);
		g.fill(0, 0, this.width, this.height, 0x990A0810);

		UiKit.nineSlice(g, UiKit.PANEL, px, py, pw, ph, 0, 0, 32, 32, 32, 32, 8);
		Component title = UiKit.title("Select your world");
		g.drawString(this.font, title, px + (pw - this.font.width(title)) / 2, py + 13, UiKit.TEXT, true);
		g.fill(lx, py + 28, lx + lw, py + 29, 0xFF4A3E2A);

		LevelSummary sel = selected();
		playButton.active = sel != null;
		deleteButton.active = sel != null && !sel.isLocked();

		List<LevelSummary> list = worlds;
		if (list == null) {
			centered(g, "Loading worlds...", DIM);
		} else if (loadError) {
			centered(g, "The world list could not be loaded.", BAD);
		} else if (list.isEmpty()) {
			centered(g, "No worlds yet. Create your first adventure.", DIM);
		} else {
			scroll = Math.max(0.0, Math.min(maxScroll(), scroll));
			g.enableScissor(lx, ly, lx + lw, ly + lh);
			for (int i = 0; i < list.size(); i++) {
				int cy = ly + (int) Math.round(i * (double) (CARD_H + GAP) - scroll);
				if (cy + CARD_H < ly || cy > ly + lh)
					continue;
				drawCard(g, list.get(i), cy, mouseX, mouseY);
			}
			g.disableScissor();
			drawScrollbar(g);
		}

		super.render(g, mouseX, mouseY, partialTick);
	}

	private void centered(GuiGraphics g, String text, int color) {
		g.drawString(this.font, text, lx + (lw - this.font.width(text)) / 2, ly + lh / 2 - 4, color, false);
	}

	private void drawCard(GuiGraphics g, LevelSummary s, int cy, int mouseX, int mouseY) {
		int cw = lw - 6;
		boolean sel = s.getLevelId().equals(selectedId);
		boolean hov = mouseX >= lx && mouseX < lx + cw && mouseY >= Math.max(cy, ly) && mouseY < Math.min(cy + CARD_H, ly + lh);
		UiKit.nineSlice(g, UiKit.CARD, lx, cy, cw, CARD_H, 0, sel ? 32 : 0, 32, 32, 32, 64, 4);
		if (hov && !sel)
			g.fill(lx + 2, cy + 2, lx + cw - 2, cy + CARD_H - 2, 0x14FFFFFF);

		// preview (the save's icon.png, or the vanilla "unknown" picture)
		g.blit(icon(s), lx + 6, cy + 6, 32, 32, 0.0F, 0.0F, 64, 64, 64, 64);

		int tx = lx + 46, tw = cw - 46 - 8;
		boolean locked = s.isLocked();
		boolean incompatible = !locked && s.isDisabled();
		String tag = locked ? "IN USE" : incompatible ? "INCOMPATIBLE" : "";
		int tagW = tag.isEmpty() ? 0 : this.font.width(tag) + 8;

		g.drawString(this.font, fit(s.getLevelName(), tw - tagW), tx, cy + 7, sel ? UiKit.TEXT_HOVER : UiKit.TEXT, true);
		if (!tag.isEmpty())
			g.drawString(this.font, tag, lx + cw - 8 - this.font.width(tag), cy + 8, BAD, false);

		g.drawString(this.font, this.font.plainSubstrByWidth(s.getInfo().getString(), tw), tx, cy + 20, 0xFFC9C2B4, false);
		long last = s.getLastPlayed();
		String played = last > 0 ? "Last played  " + DATE.format(new Date(last)) : "Never played";
		g.drawString(this.font, played, tx, cy + 31, DIM, false);
	}

	private void drawScrollbar(GuiGraphics g) {
		double max = maxScroll();
		if (max <= 0.0)
			return;
		int x = lx + lw - 3;
		double content = cardCount() * (double) (CARD_H + GAP) - GAP;
		int barH = Math.max(14, (int) (lh * (lh / content)));
		int barY = ly + (int) ((lh - barH) * (scroll / max));
		g.fill(x, ly, x + 2, ly + lh, 0xFF15141B);
		g.fill(x, barY, x + 2, barY + barH, UiKit.GOLD);
	}

	/** Truncates a title so it fits the width (measured with the Cinzel font) and adds "..." when cut. */
	private String fit(String text, int maxWidth) {
		if (this.font.width(UiKit.title(text)) <= maxWidth)
			return text;
		String t = text;
		while (t.length() > 1 && this.font.width(UiKit.title(t + "...")) > maxWidth)
			t = t.substring(0, t.length() - 1);
		return t + "...";
	}

	private ResourceLocation icon(LevelSummary s) {
		String id = s.getLevelId();
		ResourceLocation cached = icons.get(id);
		if (cached != null)
			return cached;
		if (noIcon.contains(id))
			return UNKNOWN_ICON;
		ResourceLocation result = UNKNOWN_ICON;
		Path file = this.minecraft.getLevelSource().getBaseDir().resolve(id).resolve("icon.png");
		if (Files.isRegularFile(file)) {
			try (InputStream in = Files.newInputStream(file)) {
				NativeImage image = NativeImage.read(in);
				if (image.getWidth() == 64 && image.getHeight() == 64) {
					ResourceLocation loc = ResourceLocation.fromNamespaceAndPath("eldervale", "world_icon/" + TEX_COUNTER.incrementAndGet());
					this.minecraft.getTextureManager().register(loc, new DynamicTexture(image));
					result = loc;
				} else {
					image.close();
				}
			} catch (Exception e) {
				LOGGER.warn("Could not read the icon of world {}", id, e);
			}
		}
		// the "unknown" picture is a vanilla resource and is never released, so only owned textures go in `icons`
		if (result == UNKNOWN_ICON)
			noIcon.add(id);
		else
			icons.put(id, result);
		return result;
	}
}
