import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.Random;

// The normal ending after Màn 3: graduation day on the stage in front of the C2 hall
final class GraduationScreen implements Screen {
    private static final int W = Screen.WIDTH / CampusArt.PX, H = CampusArt.H;
    private static final double TITLE = 2.2, STAND = 2.4, TOSS = 2.6, END_AT = TITLE + STAND + TOSS;
    private static final int GRADS = 7;

    private final App app;
    private final Runnable onDone;
    private final Font font12;
    private final String degree;
    private final double average;
    private final BufferedImage frame = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    private final double[][] confetti = new double[90][5];      // x, y, vx, vy, colour
    private double clock;
    private boolean leaving;

    GraduationScreen(App app, Runnable onDone) {
        this.app = app;
        this.onDone = onDone;
        this.font12 = app.assets.pixelFont.deriveFont(12f);
        double sum = 0;
        int n = 0;
        for (int level = App.LEVEL_1; level <= App.LEVEL_3; level++) {
            Double best = app.save.bestGrade.get(level);
            if (best != null) { sum += best; n++; }
        }
        average = n == 0 ? 0 : sum / n;
        degree = ResultsScreen.label(average);
        Random r = new Random(7);
        int[] colours = {0xF3C309, 0xCD1628, 0xFFFFFF, 0x2F64C8, 0x5CCB7A, 0xFF5FA8};
        for (double[] c : confetti) {
            c[0] = r.nextInt(W);
            c[1] = -r.nextInt(300);
            c[2] = r.nextDouble() * 16 - 8;
            c[3] = 30 + r.nextDouble() * 40;
            c[4] = colours[r.nextInt(colours.length)];
        }
        app.audio.stopMusic();
        app.sound(Audio.Sfx.VICTORY);
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        if (clock > TITLE + STAND) {
            for (double[] c : confetti) {
                c[0] += c[2] * dt + Math.sin(clock * 3 + c[3]) * 0.3;
                c[1] += c[3] * dt;
                if (c[1] > H) c[1] -= H + 20;
            }
        }
        if (leaving) return;
        boolean skip = controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK);
        if (skip || (clock > END_AT && controls.confirm())) {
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
        AffineTransform tr = new AffineTransform();
        tr.scale(CampusArt.PX, CampusArt.PX);
        g.drawImage(frame, tr, null);
        if (t > 0.6 && t < STAND) GoatBoss.speechBubble(g, "1... 2... 3... TUNG MŨ!", 480, 120, 480, 190);
        if (clock > END_AT - 0.8) endCard(g, Math.min(1, (clock - (END_AT - 0.8)) / 0.6));
    }

    private void titleCard(Graphics2D g) {
        g.setColor(new Color(0x0E0C12));
        g.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
        double pop = Math.min(1, clock / 0.3);
        Graphics2D b = (Graphics2D) g.create();
        b.translate(Screen.WIDTH / 2.0, Screen.HEIGHT / 2.0);
        b.scale(0.6 + pop * 0.4, 0.6 + pop * 0.4);
        Ui.big(b, "QUA MÔN CUỐI!", 0, -20, 1.6, Ui.GOLD);
        b.dispose();
        if (clock > 0.6) Fonts.outlined(g, "Vài tháng sau...  Lễ tốt nghiệp", Fonts.f24, Screen.WIDTH / 2.0, Screen.HEIGHT / 2.0 + 60, 0xFFFFFF, 0x14161C);
    }

    private void endCard(Graphics2D g, double a) {
        java.awt.Composite old = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) (0.78 * a)));
        g.setColor(Color.BLACK);
        g.fillRect(0, Screen.HEIGHT - 170, Screen.WIDTH, 170);
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) a));
        Ui.big(g, "ESCAPED FROM HUST", Screen.WIDTH / 2.0, Screen.HEIGHT - 128, 1.3, Ui.GOLD);
        String line = average > 0 ? "Tốt nghiệp loại " + degree + "  (điểm trung bình " + ResultsScreen.format(average).split(" ")[0] + ")"
            : "Tốt nghiệp!";
        Fonts.outlined(g, line, Fonts.f24, Screen.WIDTH / 2.0, Screen.HEIGHT - 72, average >= 9 ? 0xFFE066 : 0xFFFFFF, 0x14161C);
        if ((int) (clock * 2) % 2 == 0) {
            Fonts.outlined(g, Controls.text("Cảm ơn bạn đã chơi!  Nhấn {JUMP} để về menu"), Fonts.f24, Screen.WIDTH / 2.0, Screen.HEIGHT - 30, 0xFFFFFF, 0x14161C);
        }
        g.setComposite(old);
    }

    private void paintScene(CampusArt.P p, double t) {
        // Morning sky and the C2 hall behind the stage.
        for (int y = 0; y < H; y++) p.hline(0, y, W, CampusArt.lerp(0x7FC4F0, 0xD8F0FF, Math.min(1, y / 180.0)));
        p.blob(W - 70, 40, 20, 20, 0xFFF2B0);
        p.rect(30, 60, W - 60, 140, 0xE8D8C0);
        p.rect(30, 60, W - 60, 6, 0xC9B8A0);
        for (int row = 0; row < 3; row++)
            for (int x = 44; x < W - 50; x += 22) p.rect(x, 78 + row * 38, 14, 22, 0x6E8AA8);
        // Banner.
        int bx = 70, by = 20, bw = W - 140, bh = 44;
        p.rect(bx - 3, by - 3, bw + 6, bh + 6, 0xC9A23A);
        p.rect(bx, by, bw, bh, 0xB01020);
        drawScaledText(p, "LỄ TỐT NGHIỆP", W / 2.0, by + 24, 2, CampusArt.HUST_YELLOW);
        int tw = p.textWidth("ĐẠI HỌC BÁCH KHOA HÀ NỘI", font12);
        p.text("ĐẠI HỌC BÁCH KHOA HÀ NỘI", W / 2 - tw / 2, by + 40, font12, 0xFFFFFF);
        // Stage.
        int stage = 222;
        p.rect(0, stage, W, 8, 0x8A5A34);
        p.rect(0, stage, W, 2, 0xB98352);
        p.rect(0, stage + 8, W, H - stage - 8, 0x5A3A24);
        Random r = new Random(9);
        int[] petals = {0xF2507A, 0xFFD24A, 0xFFFFFF, 0xF28A2A, 0xC45AE0};
        for (int x = 10; x < W; x += 30) {
            p.shadedBlob(x, stage + 2, 10, 6, CampusArt.LEAF_DARK, CampusArt.LEAF, CampusArt.LEAF_LIGHT);
            for (int k = 0; k < 5; k++) p.blob(x - 7 + r.nextInt(15), stage - 4 + r.nextInt(8), 2, 2, petals[r.nextInt(petals.length)]);
        }
        // The class in gowns; the hero in the middle.
        double toss = t - STAND;
        int mid = GRADS / 2;
        for (int i = 0; i < GRADS; i++) {
            double x = 70 + i * (W - 140) / (GRADS - 1.0);
            double bob = Math.abs(Math.sin(t * 5 + i)) * (toss > 0 ? 3 : 1);
            if (i == mid) {
                ComicArt.heroSprite(p, app.assets, 1, 4 + (int) (clock * 6.5) % 4, x, stage, 1.35, 1);
                cap(p, x, stage - 80 - bob, toss, i);
            } else {
                classmate(p, x, stage, bob, i, toss > 0);
                cap(p, x, stage - 50 - bob, toss, i);
            }
        }
        if (toss > 0) for (double[] c : confetti) p.rect((int) c[0], (int) c[1], 2, 2, (int) c[4]);
    }

    private static void classmate(CampusArt.P p, double x, int floor, double bob, int i, boolean cheering) {
        int cx = (int) x, top = (int) (floor - 44 - bob);
        p.rect(cx - 9, top + 10, 18, floor - top - 10, 0x1E1B24);
        p.rect(cx - 2, top + 10, 4, 18, 0xF3C309);
        int skin = i % 3 == 0 ? 0xE8B48A : i % 3 == 1 ? 0xF2C9A5 : 0xD9A67C;
        int hair = i % 2 == 0 ? 0x24170F : 0x3A2620;
        p.blob(cx, top + 2, 8, 7, hair);
        p.blob(cx, top + 5, 6, 6, skin);
        p.rect(cx - 6, top - 1, 12, 3, hair);
        if (i % 3 == 1) { p.rect(cx - 8, top + 2, 3, 9, hair); p.rect(cx + 5, top + 2, 3, 9, hair); }
        p.dot(cx - 3, top + 4, 0x1E1B24);
        p.dot(cx + 2, top + 4, 0x1E1B24);
        if (cheering) {
            p.rect(cx - 12, top - 4, 3, 16, 0x1E1B24);
            p.rect(cx + 9, top - 4, 3, 16, 0x1E1B24);
            p.rect(cx - 2, top + 7, 4, 2, 0x8A2A2A);
        } else {
            p.rect(cx - 12, top + 12, 3, 16, 0x1E1B24);
            p.rect(cx + 9, top + 12, 3, 16, 0x1E1B24);
        }
    }

    private static void cap(CampusArt.P p, double x, double headTop, double toss, int i) {
        double cx = x, cy = headTop;
        double spin = 0;
        if (toss > 0) {
            double vy = 260 + (i % 3) * 30, g = 260;
            double u = Math.min(toss, 2.4);
            cy = headTop - vy * u + g * u * u / 2 * 1.0;
            cy = Math.min(headTop, cy);
            cx = x + Math.sin(i * 1.7) * 30 * u;
            spin = u * (4 + i);
        }
        int w = (int) Math.round(8 * Math.abs(Math.cos(spin))) + 2;
        p.rect((int) cx - 4, (int) cy + 1, 8, 4, 0x14161C);
        p.rect((int) cx - w, (int) cy - 1, 2 * w, 2, 0x23252B);
        p.dot((int) cx, (int) cy - 2, 0xF3C309);
        p.vline((int) cx + w - 1, (int) cy, 6, 0xF3C309);
    }

    private void drawScaledText(CampusArt.P p, String text, double cx, double baseline, int scale, int rgb) {
        Font big = font12.deriveFont(12f * scale);
        int tw = p.textWidth(text, big);
        p.text(text, (int) (cx - tw / 2.0), (int) baseline, big, rgb);
    }
}
