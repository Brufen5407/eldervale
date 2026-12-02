package net.neoforged.fml.earlydisplay;
import java.util.Map;
import org.lwjgl.opengl.GL11C;
/** Exact FML draw/context signatures, isolated in a named test module. */
public final class DisplayWindow {
    private int nativeCalls;
    public int getFramebufferTextureId() { return 42; }
    public RenderElement.DisplayContext context() { return new RenderElement.DisplayContext(854,480); }
    void paintFramebuffer() { nativeCalls++; }
    public static void main(String[] args) throws Exception {
        var window=new DisplayWindow();
        Map<Integer,Integer> original=Map.copyOf(GL11C.STATE);
        window.paintFramebuffer();
        if(Boolean.getBoolean("eldervale.earlyDisplay.disabled")) {
            check(window.nativeCalls==1 && GL11C.uploads==0,"Opt-out must leave FML unchanged");
            System.out.println("PASS: explicit opt-out");
            return;
        }
        check(window.nativeCalls==0 && GL11C.uploads==1,"Custom startup did not draw");
        check(GL11C.STATE.equals(original),"GL state not restored after success");
        RenderElement.globalAlpha=100;
        window.paintFramebuffer();
        check(window.nativeCalls==1 && GL11C.uploads==1,"Native fade was suppressed");
        RenderElement.globalAlpha=255;
        GL11C.STATE.put(0x88EF,1);
        window.paintFramebuffer();
        check(window.nativeCalls==2 && GL11C.uploads==1,"Unsafe pixel unpack buffer was not skipped");
        GL11C.STATE.put(0x88EF,0);
        GL11C.fail=true;
        window.paintFramebuffer();
        check(window.nativeCalls==3 && GL11C.STATE.equals(original),"Native fallback/GL restoration failed");
        GL11C.fail=false;
        window.paintFramebuffer();
        check(window.nativeCalls==4 && GL11C.uploads==1,"Failed renderer should remain disabled");
        System.out.println("PASS: agent transform, raster upload, module isolation, fade, GL restoration, native fallback");
    }
    private static void check(boolean test,String message) {
        if(!test) throw new AssertionError(message);
    }
}
