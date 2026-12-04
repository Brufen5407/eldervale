package net.mcreator.eldervale.client.ui.kit;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Companion artwork to UiKit.RPG_ICONS: six 16px gold glyphs, normal/hover. */
public final class MenuGlyphs {
    public enum Glyph { GRAPHICS, AUDIO, CONTROLS, INTERFACE, ACCESSIBILITY, PARTY }
    private static final ResourceLocation ATLAS = UiKit.tex("rpg_extra_icons");
    private static final int ATLAS_WIDTH = 96, ATLAS_HEIGHT = 32;

    private MenuGlyphs() {}

    /** Exact same frame and logical 16px icon scale as the original section tabs. */
    public static void drawBadge(GuiGraphics g, Glyph glyph, int x, int y, int size, boolean hover) {
        if (size <= 0) return;
        g.pose().pushPose();
        try {
            g.pose().translate(x, y, 0);
            float scale = size / 24F;
            g.pose().scale(scale, scale, 1F);
            if (hover) UiKit.glowRect(g, 0, 0, 24, 24, UiKit.CYAN, 0.30F, 2);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
            g.blit(UiKit.TAB, 0, 0, 0F, hover ? 24F : 0F, 24, 24, 24, 72);
            g.blit(ATLAS, 4, 4, glyph.ordinal() * 16F, hover ? 16F : 0F,
                    16, 16, ATLAS_WIDTH, ATLAS_HEIGHT);
        } finally {
            g.pose().popPose();
        }
    }
}
