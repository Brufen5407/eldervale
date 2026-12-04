package net.mcreator.eldervale.inventory;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Development/admin access. Not the future NPC purchase workflow. */
@EventBusSubscriber(modid = "eldervale")
public final class BackpackCommand {
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ebackpack").requires(s -> s.hasPermission(2))
                .then(Commands.literal("show").executes(ctx -> {
                    var p = ctx.getSource().getPlayerOrException();
                    var data = p.getData(BackpackRegistry.DATA);
                    ctx.getSource().sendSuccess(() -> Component.literal("Backpack tier " + data.tier() + ": " + data.capacity() + " slots + 9 hotbar"), false);
                    return 1;
                }))
                .then(Commands.literal("tier").then(Commands.argument("n", IntegerArgumentType.integer(0, BackpackData.MAX_TIER)).executes(ctx -> {
                    var p = ctx.getSource().getPlayerOrException();
                    var data = p.getData(BackpackRegistry.DATA);
                    int tier = IntegerArgumentType.getInteger(ctx, "n");
                    if (!data.trySetTier(tier)) {
                        ctx.getSource().sendFailure(Component.literal("Cannot downgrade: remove items from slots that would become locked."));
                        return 0;
                    }
                    if (p.containerMenu instanceof BackpackMenu) p.closeContainer();
                    ctx.getSource().sendSuccess(() -> Component.literal("Backpack tier " + data.tier() + ": " + data.capacity() + " slots"), true);
                    return 1;
                }))));
    }
}
