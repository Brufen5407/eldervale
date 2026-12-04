package net.mcreator.eldervale.inventory;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record BackpackOpenPayload() implements CustomPacketPayload {
    public static final Type<BackpackOpenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("eldervale", "open_backpack"));
    public static final StreamCodec<FriendlyByteBuf, BackpackOpenPayload> CODEC =
            StreamCodec.of((buf, msg) -> {}, buf -> new BackpackOpenPayload());

    @Override public Type<BackpackOpenPayload> type() { return TYPE; }

    public static void handle(BackpackOpenPayload ignored, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer p) || !p.isAlive()
                    || p.isCreative() || p.isSpectator() || p.containerMenu != p.inventoryMenu) return;
            p.openMenu(new SimpleMenuProvider(
                    (id, inv, player) -> new BackpackMenu(id, inv, p.getData(BackpackRegistry.DATA)),
                    Component.literal("Inventory")));
        });
    }

    @EventBusSubscriber(modid = "eldervale")
    public static class Registration {
        @SubscribeEvent public static void register(RegisterPayloadHandlersEvent event) {
            event.registrar("1").playToServer(TYPE, CODEC, BackpackOpenPayload::handle);
        }
    }
}
