package net.mcreator.eldervale.bootstrap;

import java.lang.instrument.Instrumentation;
import java.util.Map;
import java.util.Set;

/** Client-launch-only agent; no Minecraft or mod classes are used here. */
public final class EarlyDisplayAgent {
    private static Instrumentation instrumentation;

    private EarlyDisplayAgent() {}

    public static void premain(String arguments, Instrumentation inst) {
        if (Boolean.getBoolean("eldervale.earlyDisplay.disabled")) return;
        try {
            instrumentation = inst;
            // Java 21 already includes ASM. Export only the package we need, and only
            // to this agent's module: no extra dependency, no edits to NeoForge's JARs.
            inst.redefineModule(Object.class.getModule(), Set.of(),
                    Map.of("jdk.internal.org.objectweb.asm", Set.of(EarlyDisplayAgent.class.getModule())),
                    Map.of(), Set.of(), Map.of());
            inst.addTransformer(new EarlyWindowTransformer(), false);
            System.out.println("[Eldervale Early Display] Agent ready.");
        } catch (RuntimeException | LinkageError failure) {
            System.err.println("[Eldervale Early Display] Native startup retained: " + failure);
        }
    }

    static void allowReflection(Class<?> type) {
        Module owner = type.getModule();
        Module agent = EarlyDisplayAgent.class.getModule();
        if (owner.isNamed() && !owner.isOpen(type.getPackageName(), agent)) {
            instrumentation.redefineModule(owner, Set.of(), Map.of(),
                    Map.of(type.getPackageName(), Set.of(agent)), Set.of(), Map.of());
        }
    }
}
