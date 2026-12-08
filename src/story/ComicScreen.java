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

    private final String name;

    ComicScreen(App app, List<Page> pages, Runnable onDone) {
        this.app = app;
        this.pages = pages;
        this.onDone = onDone;
        this.name = comicName(pages);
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

    // A name for this comic's pictures: from its first line of text.
    private static String comicName(List<Page> pages) {
        for (Page p : pages)
            for (Panel panel : p.panels()) {
                String text = panel.caption() != null ? panel.caption() : panel.bubbles().isEmpty() ? null : panel.bubbles().get(0).text();
                if (text != null) {
                    String slug = Art.slug(text);
                    return slug.length() > 40 ? slug.substring(0, 40) : slug;
                }
            }
        return "comic";
    }

    // A panel's picture at a time on the clock, put together from its layers (see Comics).
    private BufferedImage panelArt(Panel panel, double time) {
        int w = panel.w() / CampusArt.PX, h = panel.h() / CampusArt.PX;
        BufferedImage art = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        CampusArt.P p = new CampusArt.P(art);
        Art.fill(p.g, 0xFFFFFFFF, 0, 0, w, h);
        panel.art().paint(p, w, h, time);
        p.done();
        return art;
    }

    @Override
    public void render(Graphics2D g) {
        // Off-white page with a halftone of dots.
        Art.draw(g, "comic/page", 0, 0);
        List<Panel> panels = pages.get(page).panels();
        for (int i = 0; i < panels.size(); i++) {
            double t = pageClock - i * PANEL_DELAY;
            if (t < 0) break;
            drawPanel(g, page, i, panels.get(i), t);
        }
        // Page dots and the hint.
        for (int i = 0; i < pages.size(); i++) {
            Art.fill(g, i == page ? 0xFF000000 | Ui.INK : 0xFFC9C0A8, Screen.WIDTH / 2 - pages.size() * 9 + i * 18, Screen.HEIGHT - 20, 10, 10);
        }
        if ((int) (clock * 2) % 2 == 0) {
            Fonts.outlined(g, Controls.text("{JUMP}: tiếp   Esc: bỏ qua"), Fonts.f12, Screen.WIDTH - 90, Screen.HEIGHT - 14, 0x6A6558, 0xF3EEDF);
        }
    }

    private void drawPanel(Graphics2D g, int pageIndex, int panelIndex, Panel panel, double t) {
        double pop = Math.min(1, t / 0.18);
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive((float) pop));
        int x = panel.x(), y = panel.y() + (int) ((1 - pop) * 14), w = panel.w(), h = panel.h();
        // Black border with a slight drop shadow.
        Art.fill(g, 0x3C000000, x + 5, y + 5, w, h);
        Art.fill(g, 0xFF000000 | Ui.INK, x - 4, y - 4, w + 8, h + 8);
        AffineTransform tr = new AffineTransform();
        tr.translate(x, y);
        tr.scale(CampusArt.PX, CampusArt.PX);
        g.drawImage(panelArt(panel, clock), tr, null);
        String key = "comic/" + name + "/page" + (pageIndex + 1) + "-panel" + (panelIndex + 1);
        if (panel.caption() != null) {
            int lines = Ui.wrap(g, panel.caption(), Fonts.f12, w - 40).size();
            Art.draw(g, key + "-caption", x, y);
        }
        for (int i = 0; i < panel.bubbles().size(); i++) {
            if (t > 0.25 + i * 0.35) {
                Bubble b = panel.bubbles().get(i);
                // The bubble's box (with room for a shout's spikes) and its tail, relative to the panel corner.
                List<String> lines = Ui.wrap(g, b.text(), Fonts.f24, 300);
                int width = 0;
                for (String l : lines) width = Math.max(width, g.getFontMetrics(Fonts.f24).stringWidth(l));
                int bw = width + 26, bh = lines.size() * 26 + 14;
                int left = (int) Math.min(b.x() - bw / 2.0 - 20, b.tailX() - 6), top = (int) Math.min(b.y() - bh / 2.0 - 20, b.tailY() - 8);
                int right = (int) Math.max(b.x() + bw / 2.0 + 20, b.tailX() + 6), bottom = (int) Math.max(b.y() + bh / 2.0 + 20, b.tailY() + 6);
                Art.draw(g, key + "-bubble" + (i + 1), x, y);
            }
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
}
