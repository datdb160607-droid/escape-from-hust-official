import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

// Shared pixel fonts for in-world text (enemy numerals, signs)
final class Fonts {
    static Font f12 = new Font(Font.MONOSPACED, Font.BOLD, 12);
    static Font f24 = new Font(Font.MONOSPACED, Font.BOLD, 24);
    static Font f36 = new Font(Font.MONOSPACED, Font.BOLD, 36);

    private Fonts() {}

    static void init(GameAssets assets) {
        f12 = assets.pixelFont.deriveFont(12f);
        f24 = assets.pixelFont.deriveFont(24f);
        f36 = assets.pixelFont.deriveFont(36f);
    }

    static void outlined(Graphics2D g, String text, Font font, double cx, double cy, int fill, int outline) {
        g.setFont(font);
        int w = g.getFontMetrics().stringWidth(text);
        int x = (int) Math.round(cx - w / 2.0), y = (int) Math.round(cy + font.getSize() * 0.35);
        int step = Math.max(1, font.getSize() / 12);
        g.setColor(new Color(outline));
        for (int dx = -step; dx <= step; dx += step)
            for (int dy = -step; dy <= step; dy += step)
                if (dx != 0 || dy != 0) g.drawString(text, x + dx, y + dy);
        g.setColor(new Color(fill));
        g.drawString(text, x, y);
    }
}
