package net.mcreator.eldervale.client.animation;

import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "eldervale", value = Dist.CLIENT)
public final class EldervaleAnimationClient {
    public static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath("eldervale", "player_motion");

    private EldervaleAnimationClient() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> PlayerAnimationFactory.ANIMATION_DATA_FACTORY
                .registerFactory(LAYER, 10, EldervaleMotionController::new));
    }
}
