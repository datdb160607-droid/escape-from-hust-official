import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;

// A comic: pages of panels drawn in the game's pixel style
final class ComicScreen implements Screen {
    // Paints a panel's picture at art resolution (w, h in art pixels)
    interface Painter {
        void paint(CampusArt.P p, int w, int h, double t);
    }

    // A speech bubble; x, y, tail are in units relative to the panel's top-left
    record Bubble(String text, double x, double y, double tailX, double tailY, boolean shout) {
        static Bubble say(String text, double x, double y, double tailX, double tailY) {
            return new Bubble(text, x, y, tailX, tailY, false);
        }

        static Bubble shout(String text, double x, double y, double tailX, double tailY) {
            return new Bubble(text, x, y, tailX, tailY, true);
        }
    }

    record Panel(int x, int y, int w, int h, Painter art, String caption, List<Bubble> bubbles) {}

    record Page(List<Panel> panels) {}

    private static final double PANEL_DELAY = 0.45;

    private final App app;
    private final List<Page> pages;
    private final Runnable onDone;
    private int page;
    private double clock;
    private double pageClock;
    private boolean done;

    ComicScreen(App app, List<Page> pages, Runnable onDone) {
        this.app = app;
        this.pages = pages;
        this.onDone = onDone;
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        pageClock += dt;
        if (done) return;
        if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            finish();
            return;
        }
        if (controls.confirm()) {
            double allShown = pages.get(page).panels().size() * PANEL_DELAY;
            if (pageClock < allShown) {
                pageClock = allShown;            // show the rest of the page now
            } else if (page + 1 < pages.size()) {
                page++;
                pageClock = 0;
                app.sound(Audio.Sfx.MENU_MOVE);
            } else {
                finish();
            }
        }
    }

    private void finish() {
        done = true;
        app.sound(Audio.Sfx.MENU_SELECT);
        onDone.run();
    }

    @Override
    public void render(Graphics2D g) {
        // Off-white page with a halftone of dots.
        g.setColor(new Color(0xF3EEDF));
        g.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
        g.setColor(new Color(0xE4DCC6));
        for (int y = 0; y < Screen.HEIGHT; y += 12)
            for (int x = (y / 12) % 2 * 6; x < Screen.WIDTH; x += 12) g.fillRect(x, y, 2, 2);
        List<Panel> panels = pages.get(page).panels();
        for (int i = 0; i < panels.size(); i++) {
            double t = pageClock - i * PANEL_DELAY;
            if (t < 0) break;
            drawPanel(g, panels.get(i), t);
        }
        // Page dots and the hint.
        for (int i = 0; i < pages.size(); i++) {
            g.setColor(new Color(i == page ? Ui.INK : 0xC9C0A8));
            g.fillRect(Screen.WIDTH / 2 - pages.size() * 9 + i * 18, Screen.HEIGHT - 20, 10, 10);
        }
        if ((int) (clock * 2) % 2 == 0) {
            Fonts.outlined(g, Controls.text("{JUMP}: tiếp   Esc: bỏ qua"), Fonts.f12, Screen.WIDTH - 90, Screen.HEIGHT - 14, 0x6A6558, 0xF3EEDF);
        }
    }

    private void drawPanel(Graphics2D g, Panel panel, double t) {
        double pop = Math.min(1, t / 0.18);
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float) pop));
        int x = panel.x(), y = panel.y() + (int) ((1 - pop) * 14), w = panel.w(), h = panel.h();
        // Black border with a slight drop shadow.
        g.setColor(new Color(0, 0, 0, 60));
        g.fillRect(x + 5, y + 5, w, h);
        g.setColor(new Color(Ui.INK));
        g.fillRect(x - 4, y - 4, w + 8, h + 8);
        BufferedImage art = new BufferedImage(w / CampusArt.PX, h / CampusArt.PX, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(art);
        p.rect(0, 0, art.getWidth(), art.getHeight(), 0xFFFFFF);
        panel.art().paint(p, art.getWidth(), art.getHeight(), clock);
        p.done();
        AffineTransform tr = new AffineTransform();
        tr.translate(x, y);
        tr.scale(CampusArt.PX, CampusArt.PX);
        g.drawImage(art, tr, null);
        if (panel.caption() != null) caption(g, panel.caption(), x, y, w);
        for (int i = 0; i < panel.bubbles().size(); i++) {
            if (t > 0.25 + i * 0.35) bubble(g, panel.bubbles().get(i), x, y);
        }
        g.setComposite(old);
    }

    private static void caption(Graphics2D g, String text, int x, int y, int w) {
        List<String> lines = Ui.wrap(g, text, Fonts.f12, w - 40);
        int width = 0;
        for (String l : lines) width = Math.max(width, g.getFontMetrics(Fonts.f12).stringWidth(l));
        int bw = width + 16, bh = lines.size() * 16 + 8;
        g.setColor(new Color(Ui.INK));
        g.fillRect(x - 2, y - 2, bw + 4, bh + 4);
        g.setColor(new Color(0xFFE27A));
        g.fillRect(x, y, bw, bh);
        for (int i = 0; i < lines.size(); i++) {
            g.setFont(Fonts.f12);
            g.setColor(new Color(0x2A2D33));
            g.drawString(lines.get(i), x + 8, y + 16 + i * 16);
        }
    }

    private static void bubble(Graphics2D g, Bubble b, int px, int py) {
        List<String> lines = Ui.wrap(g, b.text(), Fonts.f24, 300);
        int width = 0;
        for (String l : lines) width = Math.max(width, g.getFontMetrics(Fonts.f24).stringWidth(l));
        int bw = width + 26, bh = lines.size() * 26 + 14;
        int bx = (int) (px + b.x() - bw / 2.0), by = (int) (py + b.y() - bh / 2.0);
        int tx = (int) (px + b.tailX()), ty = (int) (py + b.tailY());
        int cx = bx + bw / 2;
        int[] tailX = {cx - 10, cx + 10, tx}, tailY = {by + bh / 2, by + bh / 2, ty};
        g.setColor(new Color(Ui.INK));
        if (b.shout()) {
            // Spiky outline for shouting.
            java.awt.Polygon burst = new java.awt.Polygon();
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                double rx = bw / 2.0 + (i % 2 == 0 ? 16 : 4), ry = bh / 2.0 + (i % 2 == 0 ? 14 : 4);
                burst.addPoint((int) (cx + Math.cos(a) * rx), (int) (by + bh / 2.0 + Math.sin(a) * ry));
            }
            g.fillPolygon(tailX, tailY, 3);
            g.fillPolygon(burst);
            g.setColor(Color.WHITE);
            java.awt.Polygon inner = new java.awt.Polygon();
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12;
                double rx = bw / 2.0 + (i % 2 == 0 ? 12 : 1), ry = bh / 2.0 + (i % 2 == 0 ? 10 : 1);
                inner.addPoint((int) (cx + Math.cos(a) * rx), (int) (by + bh / 2.0 + Math.sin(a) * ry));
            }
            g.fillPolygon(inner);
        } else {
            g.fillPolygon(tailX, tailY, 3);
            g.fillRoundRect(bx - 3, by - 3, bw + 6, bh + 6, 22, 22);
            g.setColor(Color.WHITE);
            g.fillRoundRect(bx, by, bw, bh, 18, 18);
            int[] innerX = {cx - 7, cx + 7, tx + (tx < cx ? 3 : -3)}, innerY = {by + bh - 4, by + bh - 4, ty - 4};
            if (ty > by + bh) g.fillPolygon(innerX, innerY, 3);
        }
        for (int i = 0; i < lines.size(); i++) {
            Fonts.outlined(g, lines.get(i), Fonts.f24, cx, by + 16 + i * 26, 0x1E2026, 0xFFFFFF);
        }
    }
}
