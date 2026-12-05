import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

// Shared drawing for menus
final class Ui {
    static final int INK = 0x14161C;
    static final int PAPER = 0xF6F1E1, GRID = 0xC9DCEB, MARGIN = 0xE48B8B;
    static final int BOARD = 0x2F4F3A, BOARD_EDGE = 0x7A512F, CHALK = 0xEDEDE2;
    static final int GOLD = CampusArt.HUST_YELLOW, RED = CampusArt.HUST_RED;

    private Ui() {}

    static void notebook(Graphics2D g, double clock) {
        g.setColor(new Color(PAPER));
        g.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
        int off = (int) (clock * 6) % 24;
        g.setColor(new Color(GRID));
        for (int x = -off; x < Screen.WIDTH; x += 24) g.fillRect(x, 0, 2, Screen.HEIGHT);
        for (int y = -off; y < Screen.HEIGHT; y += 24) g.fillRect(0, y, Screen.WIDTH, 2);
        g.setColor(new Color(0xB2CBE0));
        for (int y = -off; y < Screen.HEIGHT; y += 96) g.fillRect(0, y, Screen.WIDTH, 2);
        g.setColor(new Color(MARGIN));
        g.fillRect(70, 0, 3, Screen.HEIGHT);
        // A few maths doodles in pencil.
        g.setColor(new Color(0xB9B4A6));
        g.setFont(Fonts.f24);
        g.drawString("Σ", 840, 470);
        g.drawString("π = 3,14...", 760, 90);
        g.drawString("x² + y² = r²", 96, 500);
        g.drawString("Δ = b² - 4ac", 600, 520);
    }

    static void board(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(INK));
        g.fillRect(x - 10, y - 10, w + 20, h + 20);
        g.setColor(new Color(BOARD_EDGE));
        g.fillRect(x - 8, y - 8, w + 16, h + 16);
        g.setColor(new Color(0x9B6A3F));
        g.fillRect(x - 8, y - 8, w + 16, 4);
        g.setColor(new Color(BOARD));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(0x2A4634));
        for (int i = 0; i < w / 18; i++) g.fillRect(x + (i * 53) % (w - 30), y + (i * 31) % (h - 4), 22, 2);
    }

    static java.util.List<String> wrap(Graphics2D g, String text, Font font, int maxWidth) {
        java.awt.FontMetrics m = g.getFontMetrics(font);
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (m.stringWidth(next) > maxWidth && !line.isEmpty()) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(next);
            }
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }

    static void card(Graphics2D g, int x, int y, int w, int h, int fill, boolean highlighted) {
        g.setColor(new Color(highlighted ? GOLD : INK));
        g.fillRect(x - 4, y - 4, w + 8, h + 8);
        g.setColor(new Color(INK));
        g.fillRect(x - 1, y - 1, w + 2, h + 2);
        g.setColor(new Color(fill));
        g.fillRect(x, y, w, h);
        g.setColor(new Color(0, 0, 0, 40));
        g.fillRect(x + 6, y + h + 4, w, 6);
    }

    static void menu(Graphics2D g, String[] items, int selected, int cx, int top, int spacing, double clock) {
        for (int i = 0; i < items.length; i++) {
            int y = top + i * spacing;
            boolean on = i == selected;
            if (on) {
                // Long items push the highlight and the pointer outwards.
                int half = Math.max(170, g.getFontMetrics(Fonts.f24).stringWidth(items[i]) / 2 + 40);
                g.setColor(new Color(255, 255, 255, 30));
                g.fillRect(cx - half, y - 22, half * 2, 36);
                int bob = (int) (Math.sin(clock * 8) * 3);
                pointer(g, cx - half + 20 + bob, y - 4, GOLD);
            }
            Fonts.outlined(g, items[i], Fonts.f24, cx, y - 6, on ? GOLD : CHALK, INK);
        }
    }

    static void pointer(Graphics2D g, int x, int y, int rgb) {
        g.setColor(new Color(INK));
        g.fillPolygon(new int[]{x - 2, x + 16, x - 2}, new int[]{y - 12, y, y + 12}, 3);
        g.setColor(new Color(rgb));
        g.fillPolygon(new int[]{x, x + 12, x}, new int[]{y - 8, y, y + 8}, 3);
    }

    static void arrowDown(Graphics2D g, int x, int y, double clock) {
        int bob = (int) (Math.sin(clock * 7) * 6);
        g.setColor(new Color(INK));
        g.fillPolygon(new int[]{x - 22, x + 22, x}, new int[]{y + bob - 4, y + bob - 4, y + bob + 24}, 3);
        g.setColor(new Color(GOLD));
        g.fillPolygon(new int[]{x - 16, x + 16, x}, new int[]{y + bob, y + bob, y + bob + 17}, 3);
        g.fillRect(x - 6, y + bob - 26, 12, 24);
    }

    static int keycap(Graphics2D g, String label, int x, int y) {
        g.setFont(Fonts.f12);
        int w = Math.max(26, g.getFontMetrics().stringWidth(label) + 14);
        g.setColor(new Color(INK));
        g.fillRect(x, y, w, 26);
        g.setColor(new Color(0xE9E6DC));
        g.fillRect(x + 2, y + 2, w - 4, 20);
        g.setColor(new Color(0xB9B4A6));
        g.fillRect(x + 2, y + 20, w - 4, 4);
        g.setColor(new Color(INK));
        g.drawString(label, x + 7, y + 16);
        return w;
    }

    static String keyName(int code) {
        return switch (code) {
            case KeyEvent.VK_LEFT -> "←";
            case KeyEvent.VK_RIGHT -> "→";
            case KeyEvent.VK_UP -> "↑";
            case KeyEvent.VK_DOWN -> "↓";
            case KeyEvent.VK_SHIFT -> "Shift";
            case KeyEvent.VK_ESCAPE -> "Esc";
            case KeyEvent.VK_ENTER -> "Enter";
            case KeyEvent.VK_TAB -> "Tab";
            case KeyEvent.VK_SPACE -> "Space";
            case KeyEvent.VK_CONTROL -> "Ctrl";
            case KeyEvent.VK_ALT -> "Alt";
            case KeyEvent.VK_BACK_SPACE -> "Backspace";
            default -> KeyEvent.getKeyText(code);
        };
    }

    static void big(Graphics2D g, String text, double cx, double cy, double scale, int fill) {
        Graphics2D b = (Graphics2D) g.create();
        b.translate(cx, cy);
        b.scale(scale, scale);
        Fonts.outlined(b, text, Fonts.f36, 0, 0, fill, INK);
        b.dispose();
    }

    static void subtitle(Graphics2D g, String text, double clock) {
        g.setFont(Fonts.f24);
        int w = g.getFontMetrics().stringWidth(text) + 48;
        int x = Screen.WIDTH / 2 - w / 2, y = Screen.HEIGHT - 70;
        g.setColor(new Color(0, 0, 0, 190));
        g.fillRect(x, y, w, 44);
        g.setColor(new Color(GOLD));
        g.fillRect(x, y + 42, (int) (w * Math.min(1, clock * 1.5)), 2);
        Fonts.outlined(g, text, Fonts.f24, Screen.WIDTH / 2.0, y + 20, 0xFFFFFF, INK);
    }

    static void dim(Graphics2D g, float alpha) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
        g.setComposite(old);
    }

    private static BufferedImage panorama;

    static void campus(Graphics2D g, CampusArt.Layers art, double cameraX, double clock) {
        if (panorama == null) panorama = new BufferedImage(Screen.WIDTH / CampusArt.PX + 2, CampusArt.H, BufferedImage.TYPE_INT_RGB);
        Graphics2D w = panorama.createGraphics();
        w.drawImage(art.sky(), 0, 0, null);
        w.drawImage(art.sky(), art.sky().getWidth(), 0, null);
        double cloudSpan = art.clouds().getWidth() - panorama.getWidth();
        w.drawImage(art.clouds(), -(int) Math.round(((cameraX * CampusArt.CLOUD_FACTOR + clock * 4) / CampusArt.PX) % cloudSpan), 0, null);
        w.drawImage(art.far(), -(int) Math.round(cameraX * CampusArt.FAR_FACTOR / CampusArt.PX), 0, null);
        w.drawImage(art.mid(), -(int) Math.round(cameraX * CampusArt.MID_FACTOR / CampusArt.PX), 0, null);
        double nearArt = cameraX / CampusArt.PX;
        int base = (int) Math.floor(nearArt);
        w.drawImage(art.near(), -base, 0, null);
        w.dispose();
        AffineTransform t = new AffineTransform();
        t.translate(-Math.round((nearArt - base) * CampusArt.PX * 2) / 2.0, 0);
        t.scale(CampusArt.PX, CampusArt.PX);
        g.drawImage(panorama, t, null);
    }

    static void hero(Graphics2D g, GameAssets assets, int row, int col, double x, double feetY, double scale, int facing) {
        GameAssets.HeroFrame f = assets.heroFrame(row, col);
        if (f == null) return;
        AffineTransform t = new AffineTransform();
        t.translate(x, feetY);
        t.scale(facing * scale, scale);
        t.translate(-GameAssets.HERO_CELL_WIDTH / 2.0, -95.5);
        g.drawImage(f.image(), t, null);
    }

    static Font font(int size) {
        return size >= 36 ? Fonts.f36 : size >= 24 ? Fonts.f24 : Fonts.f12;
    }
}
