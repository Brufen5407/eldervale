package net.mcreator.eldervale.client.ui.settings;

import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Restricts the official client UI, not an anti-cheat or a server permission system. */
@EventBusSubscriber(value=Dist.CLIENT)
public final class EldervaleSettingsEvents {
    public static final boolean ENABLED=true;
    /** Change these constants as the game designer. The base FOV remains a player preference. */
    public static final double DYNAMIC_FOV_SCALE=0.0D;
    public static final ParticleStatus PARTICLES=ParticleStatus.ALL;
    private static final Set<String> INITIAL=Set.of("OptionsScreen","VideoSettingsScreen","SoundOptionsScreen","ControlsScreen","KeyBindsScreen","MouseSettingsScreen","LanguageSelectScreen","AccessibilityOptionsScreen","ChatOptionsScreen");
    @SubscribeEvent public static void onOpening(ScreenEvent.Opening event){
        Screen screen=event.getNewScreen();
        if(!ENABLED||screen==null||screen instanceof EldervaleSettingsScreen||!screen.getClass().getName().startsWith("net.minecraft.client.gui.screens."))return;
        String name=screen.getClass().getSimpleName();
        if(!INITIAL.contains(name))return;
        var category=switch(name){
            case "VideoSettingsScreen"->EldervaleSettingsScreen.Category.GRAPHICS;
            case "SoundOptionsScreen"->EldervaleSettingsScreen.Category.AUDIO;
            case "ControlsScreen","KeyBindsScreen","MouseSettingsScreen"->EldervaleSettingsScreen.Category.CONTROLS;
            case "LanguageSelectScreen","ChatOptionsScreen"->EldervaleSettingsScreen.Category.INTERFACE;
            case "AccessibilityOptionsScreen"->EldervaleSettingsScreen.Category.ACCESSIBILITY;
            default->null;
        };
        event.setNewScreen(new EldervaleSettingsScreen(event.getCurrentScreen(),category));
    }
    @SubscribeEvent public static void onTick(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        if(!ENABLED)return;
        if(mc.options.fovEffectScale().get()!=DYNAMIC_FOV_SCALE)mc.options.fovEffectScale().set(DYNAMIC_FOV_SCALE);
        if(mc.options.particles().get()!=PARTICLES)mc.options.particles().set(PARTICLES);
        if(mc.player!=null)mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
    }
    private EldervaleSettingsEvents(){}
}
