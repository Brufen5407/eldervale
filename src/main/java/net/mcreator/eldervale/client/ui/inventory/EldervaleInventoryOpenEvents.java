package net.mcreator.eldervale.client.ui.inventory;

import net.mcreator.eldervale.inventory.BackpackOpenPayload;
import net.mcreator.eldervale.inventory.BackpackRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = "eldervale", value = Dist.CLIENT)
public final class EldervaleInventoryOpenEvents {
    public static final boolean ENABLED = true;
    private static Screen returnScreen;

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(BackpackRegistry.MENU, EldervaleInventoryScreen::new);
    }

    private static boolean canRequest() {
        Minecraft mc = Minecraft.getInstance();
        return ENABLED && mc.player != null && mc.player.isAlive()
                && mc.gameMode != null && !mc.gameMode.hasInfiniteItems()
                && !mc.player.isSpectator() && mc.getConnection() != null
                && mc.player.containerMenu == mc.player.inventoryMenu;
    }

    public static void request(Screen parent) {
        if (!canRequest()) return;
        returnScreen = parent;
        PacketDistributor.sendToServer(new BackpackOpenPayload());
    }

    static Screen takeReturnScreen() {
        Screen parent = returnScreen;
        returnScreen = null;
        return parent;
    }

    @SubscribeEvent public static void onOpening(ScreenEvent.Opening event) {
        if (!(event.getNewScreen() instanceof InventoryScreen) || !canRequest()) return;
        // A real server menu must be opened by the server, not by setScreen().
        event.setCanceled(true);
        request(null);
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        returnScreen = null;
    }
}
