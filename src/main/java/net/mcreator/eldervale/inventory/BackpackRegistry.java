package net.mcreator.eldervale.inventory;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = "eldervale")
public final class BackpackRegistry {
    private BackpackRegistry() {}
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("eldervale", "backpack");
    public static final AttachmentType<BackpackData> DATA =
            AttachmentType.serializable(BackpackData::new).copyOnDeath().build();
    public static final MenuType<BackpackMenu> MENU =
            new MenuType<>(BackpackMenu::new, FeatureFlags.DEFAULT_FLAGS);

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ID, () -> DATA);
        event.register(Registries.MENU, ID, () -> MENU);
    }
}
