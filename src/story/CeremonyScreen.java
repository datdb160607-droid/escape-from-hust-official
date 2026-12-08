import java.awt.Font;
import java.awt.Graphics2D;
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
        Art.fill(g, 0xFF0E0C12, 0, 0, Screen.WIDTH, Screen.HEIGHT);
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
        Art.fill(g, 0xFF000000, 0, Screen.HEIGHT - 120, Screen.WIDTH, 120);
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) a));
        Fonts.outlined(g, "KẾT ẨN: Quan hệ hơn tiền tệ", Fonts.f36, Screen.WIDTH / 2.0, Screen.HEIGHT - 76, Ui.GOLD, 0x14161C);
        if ((int) (clock * 2) % 2 == 0) {
            Fonts.outlined(g, Controls.text("Nhấn {JUMP} để về menu"), Fonts.f24, Screen.WIDTH / 2.0, Screen.HEIGHT - 30, 0xFFFFFF, 0x14161C);
        }
        g.setComposite(old);
    }

    // A small picture, its anchor placed at (x, y) on whole pixels.
    private static void piece(CampusArt.P p, String name, double x, double y) {
        Art.draw(p.g, "ending/" + name, Math.floor(x), Math.floor(y));
    }

    // The scene in layers: the hall is one picture, the crowd's heads another; thầy GOAT, the sash, the phones,
    // cameras and flashes are small pictures (one per pose) put where the code says.
    private void paintScene(CampusArt.P p, double t) {
        int stage = 250;
        p.g.drawImage(Art.get("ending/ceremony-hall"), 0, 0, null);
        // Our hero, centre-right; thầy GOAT walks in from the left.
        double heroX = W / 2.0 + 60;
        ComicArt.heroSprite(p, app.assets, 1, 4 + (int) (clock * 6.5) % 4, heroX, stage, 1.35, -1);
        double walk = Math.max(0, Math.min(1, (t - TILT * 0.6) / WALK));
        double goatX = 40 + (heroX - 44 - 40) * walk;
        goatFigure(p, goatX, stage, t, walk < 1);
        double sashT = t - (TILT + WALK);
        if (sashT > 0) {
            double k = Math.min(1, sashT / SASH);
            int n = (int) (28 * k);
            piece(p, "sash-" + n + (k >= 1 ? "-done" : ""), heroX, stage);
        }
        // The crowd at the bottom: students with phones up, reporters with cameras.
        crowd(p, stage + 44, t);
        for (int[] f : flashAt) if (f[2] > 0) {
            int life = f[2];
            piece(p, "flash-" + life, f[0], f[1]);
        }
    }

    // Thầy GOAT walking: his body one picture per step and bob, his face an animation on the clock over it.
    private void goatFigure(CampusArt.P p, double x, double floor, double t, boolean walking) {
        int bob = walking ? (int) Math.round(Math.abs(Math.sin(t * 8)) * 1.5) : 0;
        int stride = walking ? (int) Math.round(Math.sin(t * 8) * 4) : 0;
        piece(p, "goat-walk-" + stride + "-" + bob, x, floor);
        for (Art.Sprite layer : GoatBoss.face("ending/goat-face", t)) {
            Art.draw(p.g, layer, Math.floor(x) - 20, Math.floor(floor - 62 - bob) - 20);
        }
    }

    private void crowd(CampusArt.P p, int top, double t) {
        // The heads and shoulders, one picture; what they hold up bobs on whole pixels.
        p.g.drawImage(Art.get("ending/ceremony-crowd"), 0, 0, null);
        Random r = new Random(21);
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 26; i++) {
                double x = i * 19 + (row % 2) * 9 + r.nextInt(6);
                double y = top + 18 + row * 18 + r.nextInt(4);
                boolean phone = r.nextInt(3) == 0, reporter = row == 0 && r.nextInt(4) == 0;
                double lift = Math.sin(t * 2 + i) * 1.5;
                if (reporter) {
                    // A press camera with a big lens.
                    piece(p, "press-camera", x, y + lift);
                } else if (phone) {
                    // A phone held up, screen glowing.
                    piece(p, "phone", x, y + lift);
                }
            }
        }
    }
}
