package net.mcreator.eldervale.client.animation;

/** Scope the vanilla first-person arm render independently of third-person model poses. */
public final class MotionRenderContext {
    private static final ThreadLocal<Boolean> VANILLA_HAND = new ThreadLocal<>();
    private MotionRenderContext() {}
    public static boolean isVanillaHand() { return Boolean.TRUE.equals(VANILLA_HAND.get()); }
    public static void enterVanillaHand() { VANILLA_HAND.set(true); }
    public static void exitVanillaHand() { VANILLA_HAND.remove(); }
}
