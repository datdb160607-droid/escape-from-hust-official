import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Random;

// The hidden ending as one continuous shot
final class CeremonyScreen implements Screen {
    private static final int W = Screen.WIDTH / CampusArt.PX, H = CampusArt.H;   // 480 x 270 art
    private static final int SCENE_H = 360;                                       // taller: the camera tilts
    private static final double TITLE = 2.4, TILT = 2.6, WALK = 2.2, SASH = 1.2, CHEER = 3.4;
    private static final double END = TITLE + TILT + WALK + SASH + CHEER;

    private final App app;
    private final Runnable onDone;
    private final Font font12, small;
    private final BufferedImage frame = new BufferedImage(W, SCENE_H, BufferedImage.TYPE_INT_ARGB);
    private final Random flashes = new Random(4);
    private final int[][] flashAt = new int[14][3];        // x, y, ticks left
    private double clock;
    private boolean leaving;

    CeremonyScreen(App app, Runnable onDone) {
        this.app = app;
        this.onDone = onDone;
        this.font12 = app.assets.pixelFont.deriveFont(12f);
        this.small = app.assets.smallPixelFont.deriveFont(8f);
        app.audio.stopMusic();
        app.sound(Audio.Sfx.VICTORY);
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        // Camera flashes pop around the crowd, more of them once the sash is on.
        double rate = clock > TITLE + TILT + WALK ? 0.55 : 0.25;
        for (int[] f : flashAt) {
            if (f[2] > 0) f[2]--;
            else if (clock > TITLE && flashes.nextDouble() < rate * dt * 6) {
                boolean reporter = flashes.nextInt(3) == 0;
                f[0] = 20 + flashes.nextInt(W - 40);
                f[1] = reporter ? 300 + flashes.nextInt(20) : 316 + flashes.nextInt(30);
                f[2] = 4 + flashes.nextInt(4);
            }
        }
        if (leaving) return;
        boolean skip = controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK);
        if (skip || (clock > END - 1.0 && controls.confirm())) {
            leaving = true;
            app.sound(Audio.Sfx.MENU_SELECT);
            onDone.run();
        }
    }

    @Override
    public void render(Graphics2D g) {
        if (clock < TITLE) {
            titleCard(g);
            return;
        }
        double t = clock - TITLE;
        CampusArt.P p = new CampusArt.P(frame);
        paintScene(p, t);
        p.done();
        // Tilt: from the banner at the top down to the stage and crowd.
        double k = Math.min(1, t / TILT);
        k = k * k * (3 - 2 * k);
        int top = (int) Math.round((SCENE_H - H) * k);
        AffineTransform tr = new AffineTransform();
        tr.scale(CampusArt.PX, CampusArt.PX);
        tr.translate(0, -top);
        g.drawImage(frame, tr, null);
        // Lines spoken on stage.
        double walkEnd = TILT + WALK;
        if (t > walkEnd && t < walkEnd + SASH + 1.4) {
            GoatBoss.speechBubble(g, "Chúc mừng em, thầy Hiệu phó!", 300, 168, 470, 200);
        }
        if (t > walkEnd + SASH + 1.2 && t < walkEnd + SASH + CHEER) {
            GoatBoss.speechBubble(g, "Em cảm ơn thầy ạ!", 760, 168, 615, 200);
        }
        if (clock > END - 1.6) endCard(g, Math.min(1, (clock - (END - 1.6)) / 0.5));
    }

    private void titleCard(Graphics2D g) {
        g.setColor(new Color(0x0E0C12));
        g.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
        double pop = Math.min(1, clock / 0.3);
        Graphics2D b = (Graphics2D) g.create();
        b.translate(Screen.WIDTH / 2.0, Screen.HEIGHT / 2.0);
        b.scale(0.6 + pop * 0.4, 0.6 + pop * 0.4);
        Ui.big(b, "MỞ KHÓA KẾT ẨN", 0, -20, 1.6, Ui.GOLD);
        b.dispose();
        if (clock > 0.6) Fonts.outlined(g, "Quan hệ hơn tiền tệ", Fonts.f24, Screen.WIDTH / 2.0, Screen.HEIGHT / 2.0 + 60, 0xFF4A4A, 0x14161C);
    }

    private void endCard(Graphics2D g, double a) {
        java.awt.Composite old = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) (0.75 * a)));
        g.setColor(Color.BLACK);
        g.fillRect(0, Screen.HEIGHT - 120, Screen.WIDTH, 120);
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) a));
        Fonts.outlined(g, "KẾT ẨN: Quan hệ hơn tiền tệ", Fonts.f36, Screen.WIDTH / 2.0, Screen.HEIGHT - 76, Ui.GOLD, 0x14161C);
        if ((int) (clock * 2) % 2 == 0) {
            Fonts.outlined(g, Controls.text("Nhấn {JUMP} để về menu"), Fonts.f24, Screen.WIDTH / 2.0, Screen.HEIGHT - 30, 0xFFFFFF, 0x14161C);
        }
        g.setComposite(old);
    }

    private void paintScene(CampusArt.P p, double t) {
        // Hall wall and spotlights.
        p.rect(0, 0, W, SCENE_H, 0x2A1E2A);
        for (int i = 0; i < 5; i++) {
            Polygon beam = new Polygon();
            int bx = 40 + i * 100;
            beam.addPoint(bx, 0);
            beam.addPoint(bx + 16, 0);
            beam.addPoint(bx + 60 - (i - 2) * 20, 300);
            beam.addPoint(bx - 44 - (i - 2) * 20, 300);
            p.g.setColor(new Color(255, 240, 200, 26));
            p.g.fillPolygon(beam);
        }
        // Red curtains and the banner.
        for (int x = 0; x < W; x += 8) p.rect(x, 0, 6, 250, x % 16 == 0 ? CampusArt.HUST_RED_DARK : CampusArt.HUST_RED);
        p.rect(0, 0, W, 16, 0x7A0A16);
        for (int x = 0; x < W; x += 24) p.blob(x + 12, 16, 12, 6, 0x9E0F1E);
        int bx = 50, by = 100, bw = W - 100, bh = 52;
        p.rect(bx - 3, by - 3, bw + 6, bh + 6, 0xC9A23A);
        p.rect(bx, by, bw, bh, 0xB01020);
        int tw = p.textWidth("LỄ NHẬM CHỨC HIỆU PHÓ", font12);
        drawScaledText(p, "LỄ NHẬM CHỨC HIỆU PHÓ", W / 2.0, by + 27, 2, CampusArt.HUST_YELLOW);
        tw = p.textWidth("ĐẠI HỌC BÁCH KHOA HÀ NỘI", font12);
        p.text("ĐẠI HỌC BÁCH KHOA HÀ NỘI", W / 2 - tw / 2, by + 47, font12, 0xFFFFFF);
        // Ropes the banner hangs from, and the HUST emblem below it.
        p.vline(bx + 20, 0, by, 0xC9A23A);
        p.vline(bx + bw - 20, 0, by, 0xC9A23A);

        // The stage floor and its front, with flower pots along the edge.
        int stage = 250;
        p.rect(0, stage, W, 10, 0x8A5A34);
        p.rect(0, stage, W, 2, 0xB98352);
        p.rect(0, stage + 10, W, 34, 0x5A3A24);
        for (int x = 0; x < W; x += 40) p.rect(x + 2, stage + 14, 36, 26, 0x6B4A32);
        Random r = new Random(9);
        int[] petals = {0xF2507A, 0xFFD24A, 0xFFFFFF, 0xF28A2A, 0xC45AE0};
        for (int x = 12; x < W; x += 28) {
            p.rect(x - 7, stage - 10, 14, 10, 0xC9A23A);
            p.shadedBlob(x, stage - 16, 11, 7, CampusArt.LEAF_DARK, CampusArt.LEAF, CampusArt.LEAF_LIGHT);
            for (int k = 0; k < 6; k++) p.blob(x - 8 + r.nextInt(17), stage - 24 + r.nextInt(10), 2.5, 2.5, petals[r.nextInt(petals.length)]);
        }
        // Podium with the emblem.
        p.rect(W / 2 - 22, stage - 46, 44, 46, 0x6B4A32);
        p.rect(W / 2 - 24, stage - 50, 48, 6, 0x8A6244);
        p.blob(W / 2.0, stage - 26, 8, 8, 0xC9A23A);
        p.blob(W / 2.0, stage - 26, 6, 6, 0xB01020);
        p.rect(W / 2 - 2, stage - 60, 3, 12, 0x3C4148);            // microphone
        p.blob(W / 2.0 - 1, stage - 62, 3, 3, 0x23252B);

        // Our hero, centre-right; thầy GOAT walks in from the left.
        double heroX = W / 2.0 + 60;
        ComicArt.heroSprite(p, app.assets, 1, 4 + (int) (clock * 6.5) % 4, heroX, stage, 1.35, -1);
        double walk = Math.max(0, Math.min(1, (t - TILT * 0.6) / WALK));
        double goatX = 40 + (heroX - 44 - 40) * walk;
        goatFigure(p, goatX, stage, t, walk < 1);
        double sashT = t - (TILT + WALK);
        if (sashT > 0) sash(p, heroX, stage, Math.min(1, sashT / SASH));
        // The crowd at the bottom: students with phones up, reporters with cameras.
        crowd(p, stage + 44, t);
        for (int[] f : flashAt) if (f[2] > 0) flash(p, f[0], f[1], f[2]);
    }

    private void goatFigure(CampusArt.P p, double x, double floor, double t, boolean walking) {
        double bob = walking ? Math.abs(Math.sin(t * 8)) * 1.5 : 0;
        double headY = floor - 62 - bob;
        // Legs.
        double stride = walking ? Math.sin(t * 8) * 4 : 0;
        p.rect((int) (x - 6 + stride), (int) (floor - 22), 5, 22, 0x23304A);
        p.rect((int) (x + 1 - stride), (int) (floor - 22), 5, 22, 0x23304A);
        // Body: red suit with "I ♥ HUST".
        p.rect((int) x - 11, (int) (floor - 48 - bob), 22, 28, ComicArt.JACKET);
        p.rect((int) x - 3, (int) (floor - 48 - bob), 6, 12, 0xF4F2EC);
        p.rect((int) x - 1, (int) (floor - 46 - bob), 2, 9, 0x23304A);
        ComicArt.heart(p, (int) x - 4, (int) (floor - 34 - bob), 0xFFFFFF);
        // Arms holding the folded sash (until it is given).
        p.rect((int) x + 10, (int) (floor - 44 - bob), 8, 4, ComicArt.JACKET_DARK);
        ComicArt.face(p, ComicArt.Who.GOAT, x, headY, 11, ComicArt.Face.HAPPY, t);
    }

    private void sash(CampusArt.P p, double heroX, double floor, double k) {
        // From the right shoulder down across the chest to the left hip.
        double x0 = heroX + 6, y0 = floor - 58, x1 = heroX - 9, y1 = floor - 30;
        int n = (int) (28 * k);
        for (int i = 0; i < n; i++) {
            double f = i / 28.0;
            int x = (int) Math.round(x0 + (x1 - x0) * f), y = (int) Math.round(y0 + (y1 - y0) * f);
            p.rect(x - 2, y, 5, 2, i % 6 < 3 ? CampusArt.HUST_RED : 0xE8413F);
        }
        if (k >= 1) p.rect((int) Math.round((x0 + x1) / 2) - 2, (int) Math.round((y0 + y1) / 2) - 1, 5, 4, CampusArt.HUST_YELLOW);
    }

    private void crowd(CampusArt.P p, int top, double t) {
        Random r = new Random(21);
        p.rect(0, top, W, SCENE_H - top, 0x15121C);
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 26; i++) {
                double x = i * 19 + (row % 2) * 9 + r.nextInt(6);
                double y = top + 18 + row * 18 + r.nextInt(4);
                int shade = 0x241E2E + row * 0x060508;
                p.blob(x, y, 7, 8, shade);
                p.blob(x, y + 14, 10, 8, shade);
                boolean phone = r.nextInt(3) == 0, reporter = row == 0 && r.nextInt(4) == 0;
                double lift = Math.sin(t * 2 + i) * 1.5;
                if (reporter) {
                    // A press camera with a big lens.
                    p.rect((int) x - 7, (int) (y - 14 + lift), 14, 9, 0x2A2A30);
                    p.blob(x, y - 10 + lift, 4, 4, 0x55607A);
                    p.rect((int) x - 4, (int) (y - 17 + lift), 6, 3, 0x2A2A30);
                } else if (phone) {
                    // A phone held up, screen glowing.
                    p.rect((int) x + 4, (int) (y - 16 + lift), 5, 9, 0x23252B);
                    p.rect((int) x + 5, (int) (y - 15 + lift), 3, 7, 0x8EC8F0);
                    p.rect((int) x + 5, (int) (y - 7 + lift), 2, 6, 0x3A2A2A);
                }
            }
        }
    }

    private static void flash(CampusArt.P p, int x, int y, int life) {
        double s = 4 + life * 1.6;
        p.blob(x, y, s, s, 0xFFFFF0);
        p.hline((int) (x - s * 2), y, (int) (s * 4), 0xFFFFFF);
        p.vline(x, (int) (y - s * 2), (int) (s * 4), 0xFFFFFF);
    }

    private void drawScaledText(CampusArt.P p, String text, double cx, double baseline, int scale, int rgb) {
        Font big = font12.deriveFont(12f * scale);
        int tw = p.textWidth(text, big);
        p.text(text, (int) (cx - tw / 2.0), (int) baseline, big, rgb);
    }
}
