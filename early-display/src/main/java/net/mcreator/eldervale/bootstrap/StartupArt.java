package net.mcreator.eldervale.bootstrap;

import java.awt.image.DataBufferInt;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.List;

/**
 * Called on FML's own GL thread while its existing framebuffer is active.
 * Upload an opaque raster to that framebuffer's existing colour texture.
 * No GL context, window, shader, texture or thread is created by this code.
 */
public final class StartupArt {
    private static final int TEXTURE_2D=0x0DE1, TEXTURE_BINDING_2D=0x8069;
    private static final int PIXEL_UNPACK_BUFFER_BINDING=0x88EF;
    private static final int BGRA=0x80E1, UNSIGNED_BYTE=0x1401;
    private static final int[] UNPACK={0x0CF5,0x0CF2,0x0CF3,0x0CF4}; // alignment, row length, skipped rows, skipped pixels
    private static boolean disabled, announced;
    private static Access access;
    private static SplashPlate plate;
    private static ByteBuffer pixels;
    private static IntBuffer ints;
    private static int width, height, texture;
    private static long lastFrame;

    private StartupArt() {}

    public static boolean paint(Object window) {
        if (disabled) return false;
        try {
            if (access == null) access = new Access(window);
            // Do not suppress NeoForge's native fade-out or error lifecycle.
            if (access.alpha.getInt(null) != 255) {
                lastFrame = 0;
                return false;
            }
            Object context = access.context.invoke(window);
            if (context == null) return false;
            int w = (Integer) access.width.invoke(context);
            int h = (Integer) access.height.invoke(context);
            int id = (Integer) access.texture.invoke(window);
            if (w < 1 || h < 1 || id <= 0 || (long) w*h > 8_388_608) return false;
            long time = System.nanoTime();
            if (w != width || h != height || plate == null) {
                plate = new SplashPlate(w,h);
                pixels = ByteBuffer.allocateDirect(w*h*4).order(ByteOrder.LITTLE_ENDIAN);
                ints = pixels.asIntBuffer();
                width=w; height=h; lastFrame=0;
            }
            // Native FML ticks at 20 FPS; keep the previous uploaded frame if it
            // calls the painter sooner (e.g. on the main render loop).
            if (id == texture && lastFrame != 0 && time-lastFrame < 50_000_000L) return true;
            if ((Integer) access.getInteger.invoke(null, PIXEL_UNPACK_BUFFER_BINDING) != 0) {
                lastFrame=0;
                return false;
            }

            Progress progress = access.progress();
            var image = plate.render(progress.value(), progress.label(), System.currentTimeMillis());
            int[] argb=((DataBufferInt)image.getRaster().getDataBuffer()).getData();
            ints.clear();
            ints.put(argb);
            pixels.clear();

            int oldBinding = (Integer) access.getInteger.invoke(null, TEXTURE_BINDING_2D);
            int[] oldUnpack = new int[UNPACK.length];
            for(int i=0;i<UNPACK.length;i++) oldUnpack[i]=(Integer)access.getInteger.invoke(null, UNPACK[i]);
            try {
                access.bind.invoke(null,TEXTURE_2D,id);
                for(int i=0;i<UNPACK.length;i++) access.pixelStore.invoke(null,UNPACK[i], i==0?4:0);
                // FML's framebuffer blit flips Y. A top-first BGRA upload is
                // therefore displayed upright. The texture already exists.
                access.upload.invoke(null,TEXTURE_2D,0,0,0,w,h,BGRA,UNSIGNED_BYTE,pixels);
            } finally {
                for(int i=0;i<UNPACK.length;i++) access.pixelStore.invoke(null,UNPACK[i],oldUnpack[i]);
                access.bind.invoke(null,TEXTURE_2D,oldBinding);
            }
            lastFrame = time;
            texture = id;
            if (!announced) {
                announced=true;
                System.out.println("[Eldervale Early Display] Custom startup frame rendered.");
            }
            return true;
        } catch (Exception | LinkageError failure) {
            disabled=true;
            System.err.println("[Eldervale Early Display] Native drawing restored: " + failure);
            return false;
        }
    }

    private record Progress(float value, String label) {}
    private static final class Access {
        final Method context, texture, width, height, getInteger, bind, pixelStore, upload;
        final Field alpha;
        final Method meters, steps, fraction, label, labelText;

        Access(Object window) throws ReflectiveOperationException {
            Class<?> type = window.getClass();
            ClassLoader loader = type.getClassLoader();
            EarlyDisplayAgent.allowReflection(type);
            texture=type.getMethod("getFramebufferTextureId");
            context=type.getMethod("context");
            Class<?> ctxType=context.getReturnType();
            EarlyDisplayAgent.allowReflection(ctxType);
            width=ctxType.getMethod("scaledWidth");
            height=ctxType.getMethod("scaledHeight");
            Class<?> element=Class.forName("net.neoforged.fml.earlydisplay.RenderElement", false, loader);
            EarlyDisplayAgent.allowReflection(element);
            alpha=element.getDeclaredField("globalAlpha");
            if (!alpha.trySetAccessible()) throw new IllegalAccessException("FML fade state unavailable");

            Class<?> gl=Class.forName("org.lwjgl.opengl.GL11C",false,loader);
            getInteger=gl.getMethod("glGetInteger",int.class);
            bind=gl.getMethod("glBindTexture",int.class,int.class);
            pixelStore=gl.getMethod("glPixelStorei",int.class,int.class);
            upload=gl.getMethod("glTexSubImage2D",int.class,int.class,int.class,int.class,int.class,int.class,int.class,int.class,ByteBuffer.class);

            String prefix="net.neoforged.fml.loading.progress.";
            Class<?> manager=Class.forName(prefix+"StartupNotificationManager",false,loader);
            Class<?> meter=Class.forName(prefix+"ProgressMeter",false,loader);
            Class<?> message=Class.forName(prefix+"Message",false,loader);
            EarlyDisplayAgent.allowReflection(manager);
            EarlyDisplayAgent.allowReflection(meter);
            EarlyDisplayAgent.allowReflection(message);
            meters=manager.getMethod("getCurrentProgress");
            steps=meter.getMethod("steps");
            fraction=meter.getMethod("progress");
            label=meter.getMethod("label");
            labelText=message.getMethod("getText");
        }

        Progress progress() throws ReflectiveOperationException {
            List<?> list=(List<?>)meters.invoke(null);
            Object choice=null;
            for(Object meter:list) {
                if(choice==null) choice=meter;
                if((Integer)steps.invoke(meter)>0) { choice=meter; break; }
            }
            if(choice==null) return new Progress(-1f,"");
            int count=(Integer)steps.invoke(choice);
            float value=count>0?((Number)fraction.invoke(choice)).floatValue():-1f;
            Object message=label.invoke(choice);
            String text=message==null?"":String.valueOf(labelText.invoke(message));
            return new Progress(Float.isFinite(value)?value:-1f,text);
        }
    }
}
