package net.mcreator.eldervale.client.ui.kit;

import net.mcreator.eldervale.client.ui.settings.RpgPreferences;

import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.Minecraft;

import com.mojang.blaze3d.systems.RenderSystem;

/**
 * Eldervale button: texture plate (normal / hover / disabled), Cinzel label, a short eased hover transition,
 * a soft cyan glow and a light sheen that sweeps across the plate while hovered.
 * Still a real {@link Button}: keyboard focus, narration, click sound and tooltips work as in vanilla.
 * Public API unchanged since Phase 1 (constructor, icon(...), alpha handling).
 */
public class EldervaleButton extends Button {

	private static final int TEXT_Y_OFFSET = 0; // tweak if the Cinzel baseline looks off by a pixel

	private boolean reviewSkin = false, reviewPrimary = false;
	private int leadingIcon = -1; // optional decorative icon on a text button
	private final int iconIndex; // -1 = text button
	private int accentRgb = UiKit.LAVENDER & 0xFFFFFF; // colour of the hover glow (Phase 4: lets a screen tint a button, e.g. red for Quit / Delete)
	private float hoverT = 0.0F;
	private long lastNanos = 0L;

	public EldervaleButton(int x, int y, int w, int h, Component message, OnPress onPress) {
		super(x, y, w, h, message, onPress, DEFAULT_NARRATION);
		this.iconIndex = -1;
	}

	private EldervaleButton(int x, int y, int size, Component message, int iconIndex, OnPress onPress) {
		super(x, y, size, size, message, onPress, DEFAULT_NARRATION);
		this.iconIndex = iconIndex;
	}

	@Override public void playDownSound(net.minecraft.client.sounds.SoundManager manager){
		if(RpgPreferences.uiVolume()==1F)super.playDownSound(manager);
		else if(RpgPreferences.uiVolume()>0F)net.mcreator.eldervale.client.party.PartyGfx.playUi(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1F,0.25F);
	}

	/** Square icon button. iconIndex: 0 language, 1 accessibility, 2 mods. The message is used for narration and the tooltip. */
	public static EldervaleButton icon(int x, int y, int size, Component message, int iconIndex, OnPress onPress) {
		EldervaleButton b = new EldervaleButton(x, y, size, message, iconIndex, onPress);
		b.setTooltip(Tooltip.create(message));
		return b;
	}

	/** Tints the hover glow (rendering only). Returns this, so it can be chained after the constructor. */
	public EldervaleButton accent(int rgb) {
		this.accentRgb = rgb & 0xFFFFFF;
		return this;
	}

	/** Visual only: the four leading title-menu icons, independent of the button action. */
	public EldervaleButton leadingIcon(int index) {
		this.leadingIcon = index >= 0 && index < 4 ? index : -1;
		return this;
	}

    /** New skin is explicitly enabled only for screens approved in the second review. */
    public EldervaleButton reviewStyle(boolean primary){this.reviewSkin=true;this.reviewPrimary=primary;return this;}
    private void renderReview(GuiGraphics g) {
        boolean hover=this.active&&this.isHoveredOrFocused();
        EldervaleV2.button(g,getX(),getY(),this.width,this.height,reviewPrimary,hover,this.active,false,this.alpha);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1F,1F,1F,this.active?this.alpha:this.alpha*0.5F);
        if(iconIndex>=0)g.blit(UiKit.ICONS,getX()+(this.width-16)/2,getY()+(this.height-16)/2,iconIndex*16F,hover?16F:0F,16,16,48,32);
        else if(leadingIcon>=0)g.blit(UiKit.MAIN_ICONS,getX()+8,getY()+(this.height-16)/2,leadingIcon*16F,0F,16,16,64,16);
        RenderSystem.setShaderColor(1F,1F,1F,1F);
        if(iconIndex<0){
            Font f=Minecraft.getInstance().font;
            Component label=getMessage();
            int left=leadingIcon>=0?26:0;
            int x=getX()+left+(this.width-left-f.width(label))/2;
            g.drawString(f,label,x,getY()+(this.height-9)/2,UiKit.withAlpha(this.active?EldervaleV2.IVORY:EldervaleV2.MUTED,this.alpha),false);
        }
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		if(reviewSkin){renderReview(g);return;}
		long now = System.nanoTime();
		float dt = lastNanos == 0L ? 0.016F : Math.min(0.1F, (now - lastNanos) / 1.0E9F);
		lastNanos = now;
		float target = (this.active && this.isHoveredOrFocused()) ? 1.0F : 0.0F;
		if(RpgPreferences.animations()) hoverT += (target - hoverT) * (1.0F - (float) Math.exp(-dt * 14.0F));
		else hoverT=target;

		int state = !this.active ? 2 : (hoverT > 0.5F ? 1 : 0);

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();

		// soft glow behind the plate (fades in with the hover, follows the button alpha)
		if (hoverT > 0.02F)
			UiKit.glowRect(g, getX(), getY(), this.width, this.height, accentRgb, (0.10F + 0.26F * hoverT) * this.alpha, 3);

		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, this.alpha);
		UiKit.nineSlice(g, UiKit.BUTTON, getX(), getY(), this.width, this.height, 0, state * 20, 48, 20, 48, 60, 6);

		// sheen sweeping left to right while hovered (clipped inside the plate border)
		if (RpgPreferences.animations() && hoverT > 0.5F && this.alpha > 0.05F) {
			float cycle = (now / 1.0E9F * 0.55F) % 1.6F; // 0..1.6, the band is idle for the last part
			int inner = this.width - 4;
			int bx = getX() + 2 + (int) ((cycle - 0.3F) * inner);
			int bw = Math.max(4, this.width / 8);
			int x0 = Math.max(getX() + 2, bx);
			int x1 = Math.min(getX() + this.width - 2, bx + bw);
			if (x1 > x0)
				g.fill(x0, getY() + 3, x1, getY() + this.height - 3, UiKit.argb(0xFFFFFF, (int) (34 * hoverT * this.alpha)));
		}

		if (iconIndex >= 0) {
			int row = (this.active && hoverT > 0.5F) ? 16 : 0;
			float a = this.active ? this.alpha : this.alpha * 0.45F;
			RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, a);
			g.blit(UiKit.ICONS, getX() + (this.width - 16) / 2, getY() + (this.height - 16) / 2, (float) (iconIndex * 16), (float) row, 16, 16, 48, 32);
		}
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

		if (iconIndex < 0) {
			Font font = Minecraft.getInstance().font;
			int rgb = this.active ? UiKit.lerpColor(UiKit.TEXT & 0xFFFFFF, UiKit.TEXT_BRIGHT & 0xFFFFFF, hoverT) : (UiKit.TEXT_DISABLED & 0xFFFFFF);
			int color = UiKit.withAlpha(rgb, this.alpha);
			Component label = this.getMessage();
			int reserve = this.leadingIcon >= 0 ? 20 : 0;
			int tx = getX() + reserve + (this.width - reserve - font.width(label)) / 2;
			if (leadingIcon >= 0) {
				RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, this.active ? this.alpha : this.alpha * 0.45F);
				g.blit(UiKit.MAIN_ICONS, getX() + 10, getY() + (this.height - 16) / 2,
						(float) (leadingIcon * 16), 0.0F, 16, 16, 64, 16);
				RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
			}
			int ty = getY() + (this.height - 8) / 2 + TEXT_Y_OFFSET;
			g.drawString(font, label, tx, ty, color, true);
		}
	}
}

