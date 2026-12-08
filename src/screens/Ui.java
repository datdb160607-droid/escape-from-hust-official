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

    // Squared paper drifting diagonally, a red margin and pencil doodles.
    static void notebook(Graphics2D g, double clock) {
        int off = (int) (clock * 6) % 24;
        // The grid repeats every 24 units, so one sheet a little larger than the screen slides up and left and starts again.
        int w = Screen.WIDTH + 24, h = Screen.HEIGHT + 24;
        Art.draw(g, "ui/notebook-grid", -off, -off);
        Art.draw(g, "ui/notebook-margin", 0, 0);
    }

    static void board(Graphics2D g, int x, int y, int w, int h) {
        Art.draw(g, "ui/board-" + w + "x" + h, x - 10, y - 10);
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

    static boolean blink(double clock) {
        return (int) (clock * 2.5) % 2 == 0;
    }

    static void card(Graphics2D g, int x, int y, int w, int h, int fill, boolean highlighted) {
        Art.draw(g, String.format("ui/card-%dx%d-%06x%s", w, h, fill & 0xFFFFFF, highlighted ? "-on" : ""), x, y);
    }

    static void menu(Graphics2D g, String[] items, int selected, int cx, int top, int spacing, double clock) {
        boolean lit = blink(clock);
        for (int i = 0; i < items.length; i++) {
            int y = top + i * spacing;
            boolean on = i == selected;
            if (on) {
                // Long items push the highlight and the pointer outwards.
                int half = Math.max(170, g.getFontMetrics(Fonts.f24).stringWidth(items[i]) / 2 + 40);
                if (lit) Art.fill(g, 0x1EFFFFFF, cx - half, y - 22, half * 2, 36);
                int bob = (int) (Math.sin(clock * 8) * 3);
                pointer(g, cx - half + 20 + bob, y - 4, GOLD);
            }
            Fonts.outlined(g, items[i], Fonts.f24, cx, y - 6, on && lit ? GOLD : CHALK, INK);
        }
    }

    static void pointer(Graphics2D g, int x, int y, int rgb) {
        Art.draw(g, String.format("ui/pointer-%06x", rgb & 0xFFFFFF), x, y);
    }

    static int keycap(Graphics2D g, String label, int x, int y) {
        g.setFont(Fonts.f12);
        int w = Math.max(26, g.getFontMetrics().stringWidth(label) + 14);
        Art.draw(g, "ui/keycap-" + w, x, y);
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
        Art.fill(g, 0xBE000000, x, y, w, 44);
        Art.fill(g, 0xFF000000 | GOLD, x, y + 42, (int) (w * Math.min(1, clock * 1.5)), 2);
        Fonts.outlined(g, text, Fonts.f24, Screen.WIDTH / 2.0, y + 20, 0xFFFFFF, INK);
    }

    static void dim(Graphics2D g, float alpha) {
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        Art.fill(g, 0xFF000000, 0, 0, Screen.WIDTH, Screen.HEIGHT);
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
}
