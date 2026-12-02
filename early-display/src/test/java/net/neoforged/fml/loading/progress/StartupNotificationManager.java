package net.neoforged.fml.loading.progress;
import java.util.List;
public final class StartupNotificationManager {
    public static List<ProgressMeter> getCurrentProgress() {
        return List.of(new ProgressMeter(0,0,new Message("Bootstrapping Minecraft")),
                       new ProgressMeter(100,.28f,new Message("Loading game files")));
    }
}
