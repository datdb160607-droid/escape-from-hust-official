import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

// HUST campus backgrounds: six parallax layers per level
final class CampusArt {
    static final int PX = 2;                       // logical units per art pixel
    static final int H = Screen.HEIGHT / PX;       // 270 art pixels tall
    static final int GROUND = (int) (Level.GROUND_Y / PX); // 235

    static final double CLOUD_FACTOR = 0.08;
    static final double FAR_FACTOR = 0.22;
    static final double MID_FACTOR = 0.5;
    static final double FOREGROUND_FACTOR = 1.3;

    // The finished layers
    record Layers(BufferedImage sky, BufferedImage clouds, BufferedImage far, BufferedImage mid,
                  BufferedImage near, BufferedImage foreground) {}

    static final int HUST_RED = 0xCD1628, HUST_YELLOW = 0xF3C309;

    static Layers build(Level level, GameAssets assets) {
        return layers("bg/" + Art.slug(level.name) + "/");
    }

    static Layers layers(String dir) {
        return new Layers(gpu(Art.get(dir + "sky")), gpu(Art.get(dir + "clouds")), gpu(Art.get(dir + "far")),
            gpu(Art.get(dir + "mid")), gpu(Art.get(dir + "near")), gpu(Art.get(dir + "foreground")));
    }

    static BufferedImage gpu(BufferedImage source) {
        if (java.awt.GraphicsEnvironment.isHeadless()) return source;
        BufferedImage copy = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice()
            .getDefaultConfiguration().createCompatibleImage(source.getWidth(), source.getHeight(),
                java.awt.Transparency.TRANSLUCENT);
        Graphics2D g = copy.createGraphics();
        g.setComposite(java.awt.AlphaComposite.Src);
        g.drawImage(source, 0, 0, null);
        g.dispose();
        return copy;
    }

    // Canvas for a layered scene on whole pixels
    static final class P {
        final BufferedImage img;
        final Graphics2D g;

        P(BufferedImage img) {
            this.img = img;
            this.g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        }

        void done() { g.dispose(); }
    }
}