package org.lwjgl.opengl;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
/** CPU fixture for the exact LWJGL calls, not a graphics driver. */
public final class GL11C {
    public static final Map<Integer,Integer> STATE = new HashMap<>(Map.of(
            0x8069,17,0x0CF5,8,0x0CF2,20,0x0CF3,2,0x0CF4,3,0x88EF,0));
    public static int uploads;
    public static boolean fail;
    public static int glGetInteger(int key) { return STATE.getOrDefault(key,0); }
    public static void glBindTexture(int target,int texture) { STATE.put(0x8069,texture); }
    public static void glPixelStorei(int key,int value) { STATE.put(key,value); }
    public static void glTexSubImage2D(int target,int level,int x,int y,int w,int h,int format,int type,ByteBuffer data) throws Exception {
        if(fail) throw new IllegalStateException("Simulated GL upload failure");
        if(target!=0x0DE1 || level!=0 || x!=0 || y!=0 || w!=854 || h!=480 || format!=0x80E1 || type!=0x1401
                || !data.isDirect() || data.remaining()!=w*h*4 || STATE.get(0x8069)!=42)
            throw new AssertionError("Wrong upload parameters");
        if(STATE.get(0x0CF5)!=4 || STATE.get(0x0CF2)!=0 || STATE.get(0x0CF3)!=0 || STATE.get(0x0CF4)!=0)
            throw new AssertionError("Wrong pixel unpack state");
        uploads++;
        String preview=System.getProperty("eldervale.earlyPreview");
        if(preview!=null && uploads==1) {
            var image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
            for(int j=0;j<h;j++) for(int i=0;i<w;i++) {
                int p=(j*w+i)*4;
                int color=(data.get(p+3)&255)<<24 | (data.get(p+2)&255)<<16 | (data.get(p+1)&255)<<8 | data.get(p)&255;
                image.setRGB(i,j,color);
            }
            ImageIO.write(image,"PNG",new File(preview));
        }
    }
}
