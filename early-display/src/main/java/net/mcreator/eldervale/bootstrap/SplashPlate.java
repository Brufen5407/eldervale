package net.mcreator.eldervale.bootstrap;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;

/** The approved gold/blue Eldervale loading aesthetic, independent of Minecraft fonts. */
final class SplashPlate {
    private static final int W = 854, H = 480;
    private static final Color GOLD = new Color(155, 136, 98);
    private static final Color IVORY = new Color(230, 226, 215);
    private final Font body;
    private final BufferedImage background;
    private final BufferedImage frame;

    SplashPlate(int width, int height) throws IOException {
        try (var in = SplashPlate.class.getResourceAsStream("/eldervale-early/eldervale_body.ttf")) {
            if (in == null) throw new IOException("Missing embedded loading font");
            body = Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (java.awt.FontFormatException e) { throw new IOException(e); }
        background = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        frame = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = graphics(background);
        try {
            g.setPaint(new RadialGradientPaint(427, 168, 485,
                    new float[]{0f, .52f, 1f},
                    new Color[]{new Color(27, 48, 65), new Color(14, 30, 43), new Color(6, 15, 25)}));
            g.fillRect(0, 0, W, H);
            g.setColor(new Color(117, 153, 167, 22));
            g.setStroke(new BasicStroke(.9f));
            for (int r : new int[]{140, 180, 218}) {
                g.drawOval(427-r, 154-r, r*2, r*2);
                g.drawPolygon(new int[]{427,427+r,427,427-r}, new int[]{154-r,154,154+r,154}, 4);
            }
            g.setColor(new Color(135, 125, 99, 150));
            g.drawRect(11, 11, W-22, H-22);
            for (int i=0;i<4;i++) {
                int x = (i%2 == 0) ? 11 : W-11, y = (i<2) ? 11 : H-11;
                int dx = (i%2 == 0) ? 1 : -1, dy = (i<2) ? 1 : -1;
                g.setColor(GOLD);
                g.drawLine(x, y, x + dx*30, y);
                g.drawLine(x, y, x, y + dy*30);
                g.drawLine(x, y + dy*17, x + dx*17, y);
                g.setColor(new Color(211, 190, 149, 175));
                g.drawLine(x+dx*4, y+dy*21, x+dx*21, y+dy*4);
            }
            try (var stream = SplashPlate.class.getResourceAsStream("/eldervale-early/brand_v2.png")) {
                if (stream == null) throw new IOException("Missing Eldervale brand");
                BufferedImage brand = ImageIO.read(stream);
                if (brand == null) throw new IOException("Unreadable Eldervale brand");
                g.drawImage(brand, 207, 27, 440, 309, null);
            }
            g.setFont(body.deriveFont(25f));
            g.setColor(IVORY);
            centered(g, "Initializing engine", 343);
            Path2D track = track();
            g.setPaint(new GradientPaint(0,377,new Color(22, 38, 48),0,400,new Color(7, 17, 26)));
            g.fill(track);
            g.setColor(GOLD);
            g.setStroke(new BasicStroke(1.3f));
            g.draw(track);
            g.setColor(new Color(75, 110, 125));
            g.drawRect(212, 382, 430, 14);
        } finally {
            g.dispose();
        }
    }

    BufferedImage render(float progress, String stage, long now) {
        Graphics2D g = frame.createGraphics();
        try {
            g.drawImage(background, 0, 0, null);
        } finally {
            g.dispose();
        }
        g = graphics(frame);
        try {
            int left = 214, width = 427, y = 384, h = 11;
            g.setPaint(new GradientPaint(0,y,new Color(180, 238, 235),0,y+h,new Color(65, 143, 166)));
            if (Float.isFinite(progress) && progress >= 0f) {
                int fill = Math.round(width * Math.min(progress, 1f));
                if (fill > 0) g.fillRect(left,y,fill,h);
                g.setColor(IVORY);
                g.setFont(body.deriveFont(17f));
                g.drawString(Math.round(Math.min(progress, 1f)*100f)+"%", 659, 395);
            } else {
                // A moving segment means FML has not supplied a measurable step count.
                int span = 98;
                double t = (now % 1800L) / 1800.0;
                int x = left + (int)((width-span) * (0.5-0.5*Math.cos(t*2*Math.PI)));
                g.fillRect(x,y,span,h);
            }
            if (stage != null && !stage.isBlank()) {
                g.setFont(body.deriveFont(13f));
                g.setColor(new Color(157, 177, 190));
                String label = stage.replaceAll("[\\p{Cntrl}]", " ");
                if (body.canDisplayUpTo(label) != -1) label = "Loading game resources";
                FontMetrics metrics = g.getFontMetrics();
                while (label.length() > 1 && metrics.stringWidth(label) > 620) label = label.substring(0,label.length()-1);
                centered(g, label, 430);
            }
        } finally {
            g.dispose();
        }
        return frame;
    }

    private static Path2D track() {
        Path2D p = new Path2D.Float();
        p.moveTo(213, 378); p.lineTo(641,378); p.lineTo(649,389);
        p.lineTo(641,400); p.lineTo(213,400); p.lineTo(205,389); p.closePath();
        return p;
    }
    private static Graphics2D graphics(BufferedImage canvas) {
        Graphics2D g = canvas.createGraphics();
        g.scale(canvas.getWidth()/(double) W, canvas.getHeight()/(double) H);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        return g;
    }
    private static void centered(Graphics2D g, String text, int y) {
        g.drawString(text, (W - g.getFontMetrics().stringWidth(text))/2, y);
    }
}
