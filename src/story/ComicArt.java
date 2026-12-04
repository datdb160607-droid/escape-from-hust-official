import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;

// Pixel-art characters for the comics
final class ComicArt {
    private ComicArt() {}

    enum Who { HERO, DAD, GOAT }

    enum Face { NORMAL, HAPPY, STARRY, EXCITED, SHOCK, CRY, SAD, DETERMINED, CALM, SMUG, ANGRY, TALK }

    // Palette.
    static final int SKIN = 0xF2C9A5, SKIN_SHADE = 0xDDA883, SKIN_LIGHT = 0xFADCC0, SKIN_DEEP = 0xC08B66;
    static final int DAD_SKIN = 0xD9A67C, DAD_SHADE = 0xBF8A60, DAD_LIGHT = 0xE8BC94;
    static final int HAIR = 0x3A2620, HAIR_DARK = 0x24170F, HAIR_LIGHT = 0x5B3C2E;
    static final int GOAT_HAIR = 0x1C1A1D, GOAT_HAIR_LIGHT = 0x3A363C;
    static final int EYE = 0x2A1A14, WHITE = 0xFFFFFF, MOUTH = 0x8E2630, TONGUE = 0xE0707A, BLUSH = 0xF39A9A;
    static final int TEAR = 0x7CC6F2, SWEAT = 0xA9DDF7;
    static final int JACKET = 0xCD1628, JACKET_DARK = 0x9E0F1E, JACKET_LIGHT = 0xE8413F;

    static void face(CampusArt.P p, Who who, double cx, double cy, double r, Face f, double t) {
        if (who != Who.GOAT) {
            actionFace(p, who, cx, cy, r, f, t);
            return;
        }
        cartoonFace(p, who, cx, cy, r, f, t);
    }

    private static final int A_SKIN = 0xE8B48E, A_LIGHT = 0xF6D2B2, A_SHADE = 0xC58A66, A_DEEP = 0x8E5A44, A_LINE = 0x2A1612;

    private static void actionFace(CampusArt.P p, Who who, double cx, double cy, double r, Face f, double t) {
        boolean dad = who == Who.DAD;
        int skin = dad ? 0xCF9A70 : A_SKIN, light = dad ? 0xE2B48A : A_LIGHT, shade = dad ? 0xA8714E : A_SHADE;
        if (!dad) heroSpikesBack(p, cx, cy, r, t);
        // Neck with a hard shadow under the jaw.
        p.rect((int) (cx - r * 0.32), (int) (cy + r * 0.6), (int) (r * 0.64), (int) (r * 0.7), skin);
        p.rect((int) (cx - r * 0.32), (int) (cy + r * 0.6), (int) (r * 0.64), (int) (r * 0.28), shade);
        p.rect((int) (cx + r * 0.1), (int) (cy + r * 0.6), (int) (r * 0.22), (int) (r * 0.7), shade);
        // Head: a long angular shape, cheekbones, a firm chin.
        Polygon head = new Polygon();
        head.addPoint((int) (cx - r * 0.78), (int) (cy - r * 0.55));
        head.addPoint((int) (cx - r * 0.5), (int) (cy - r * 0.95));
        head.addPoint((int) (cx + r * 0.5), (int) (cy - r * 0.95));
        head.addPoint((int) (cx + r * 0.78), (int) (cy - r * 0.55));
        head.addPoint((int) (cx + r * 0.8), (int) (cy + r * 0.1));
        head.addPoint((int) (cx + r * 0.62), (int) (cy + r * 0.55));
        head.addPoint((int) (cx + r * (dad ? 0.3 : 0.22)), (int) (cy + r * 0.88));
        head.addPoint((int) (cx - r * (dad ? 0.3 : 0.22)), (int) (cy + r * 0.88));
        head.addPoint((int) (cx - r * 0.62), (int) (cy + r * 0.55));
        head.addPoint((int) (cx - r * 0.8), (int) (cy + r * 0.1));
        fill(p, head, skin);
        // Shadow side (right): a hard-edged plane down the cheek and jaw.
        Polygon side = new Polygon();
        side.addPoint((int) (cx + r * 0.42), (int) (cy - r * 0.6));
        side.addPoint((int) (cx + r * 0.78), (int) (cy - r * 0.55));
        side.addPoint((int) (cx + r * 0.8), (int) (cy + r * 0.1));
        side.addPoint((int) (cx + r * 0.62), (int) (cy + r * 0.55));
        side.addPoint((int) (cx + r * (dad ? 0.3 : 0.22)), (int) (cy + r * 0.88));
        side.addPoint((int) (cx + r * 0.12), (int) (cy + r * 0.88));
        side.addPoint((int) (cx + r * 0.45), (int) (cy + r * 0.45));
        side.addPoint((int) (cx + r * 0.52), (int) (cy + r * 0.05));
        fill(p, side, shade);
        // Light on the forehead and left cheekbone.
        p.blob(cx - r * 0.45, cy + r * 0.18, r * 0.16, r * 0.08, light);
        p.rect((int) (cx - r * 0.5), (int) (cy - r * 0.45), (int) (r * 0.45), Math.max(1, (int) (r * 0.06)), light);
        // Ears.
        p.blob(cx - r * 0.84, cy + r * 0.05, r * 0.1, r * 0.17, shade);
        p.blob(cx + r * 0.84, cy + r * 0.05, r * 0.1, r * 0.17, A_DEEP);
        // Jaw outline on the shadow side.
        p.g.setColor(new Color(A_DEEP));
        p.g.drawLine((int) (cx + r * 0.62), (int) (cy + r * 0.55), (int) (cx + r * 0.22), (int) (cy + r * 0.88));

        double ey = cy + r * 0.02, ex = r * 0.36;
        actionEye(p, cx - ex, ey, r, f, t, -1, dad);
        actionEye(p, cx + ex, ey, r, f, t, 1, dad);
        actionBrows(p, cx, ey - r * 0.2, r, f, dad);
        // Nose: a bridge line on the shadow side and a shadow under it.
        p.vline((int) (cx + r * 0.06), (int) (cy + r * 0.02), (int) (r * 0.3), shade);
        p.rect((int) (cx - r * 0.08), (int) (cy + r * 0.34), (int) (r * 0.2), Math.max(1, (int) (r * 0.05)), A_DEEP);
        p.dot((int) (cx - r * 0.1), (int) (cy + r * 0.3), light);
        actionMouth(p, cx, cy + r * 0.58, r, f, t, dad);
        if (f == Face.CRY) {
            for (int side2 = -1; side2 <= 1; side2 += 2) {
                double tx = cx + side2 * ex;
                for (int i = 0; i < (int) (r * 0.5); i++) if (((i + (int) (t * 24)) / 2) % 3 != 0) p.dot((int) tx, (int) (ey + r * 0.12 + i), TEAR);
            }
        }
        if (f == Face.SHOCK || f == Face.SAD) {
            double sy = cy - r * 0.3 + (t * 16) % (r * 0.4);
            p.blob(cx + r * 0.7, sy, r * 0.05, r * 0.1, SWEAT);
        }
        if (dad) {
            dadHair(p, cx, cy, r);
            // Stubble on the jaw.
            for (int i = 0; i < 14; i++) p.dot((int) (cx - r * 0.45 + i * r * 0.065), (int) (cy + r * 0.7 + (i % 3)), 0x7A5440);
        } else {
            heroSpikesFront(p, cx, cy, r, t);
        }
    }

    private static void fill(CampusArt.P p, Polygon shape, int rgb) {
        p.g.setColor(new Color(rgb));
        p.g.fillPolygon(shape);
    }

    private static void actionEye(CampusArt.P p, double x, double y, double r, Face f, double t, int side, boolean dad) {
        double w = r * 0.19, h = r * (f == Face.SHOCK ? 0.13 : 0.08);
        boolean blink = f != Face.SHOCK && (t * 1000 % 3400) < 110;
        if (f == Face.CALM || blink) {
            p.rect((int) (x - w), (int) y, (int) (2 * w), Math.max(1, (int) (r * 0.04)), A_LINE);
            return;
        }
        // White, iris, pupil.
        Polygon white = new Polygon();
        white.addPoint((int) (x - w), (int) (y + (side < 0 ? 0 : -h * 0.3)));
        white.addPoint((int) (x - w * 0.2), (int) (y - h));
        white.addPoint((int) (x + w), (int) (y + (side < 0 ? -h * 0.3 : 0)));
        white.addPoint((int) (x + w * 0.3), (int) (y + h));
        fill(p, white, 0xF4F0EA);
        double iris = r * (f == Face.SHOCK ? 0.06 : 0.085);
        double look = f == Face.SAD || f == Face.CRY ? h * 0.3 : 0;
        p.blob(x + side * -r * 0.02, y + look, iris, Math.min(iris * 1.2, h + 1), dad ? 0x3A2A20 : 0x5A2A1E);
        p.blob(x + side * -r * 0.02, y + look, iris * 0.5, iris * 0.6, A_LINE);
        p.dot((int) (x - iris * 0.3), (int) (y + look - iris * 0.4), 0xFFFFFF);
        if (f == Face.STARRY || f == Face.EXCITED) p.dot((int) (x + iris * 0.4), (int) (y + look), 0xFFE27A);
        // Heavy upper lid, thicker at the outer corner, slanting down toward the nose.
        int thick = Math.max(2, (int) (r * 0.06));
        for (int i = (int) -w - 1; i <= w + 1; i++) {
            double k = (i + w) / (2 * w);                 // 0 at left end, 1 at right end
            double inner = side < 0 ? k : 1 - k;          // 1 at the inner (nose) corner
            int yy = (int) Math.round(y - h + inner * h * 0.5);
            int th = thick + (inner < 0.3 ? 1 : 0);
            p.rect((int) (x + i), yy - th + 1, 1, th, A_LINE);
        }
        // Lower lid line and a crease under the eye.
        p.hline((int) (x - w * 0.6), (int) (y + h), (int) (w * 1.3), 0x9A6A52);
    }

    private static void actionBrows(CampusArt.P p, double cx, double y, double r, Face f, boolean dad) {
        int thick = Math.max(2, (int) (r * (dad ? 0.09 : 0.065)));
        for (int side = -1; side <= 1; side += 2) {
            double bx = cx + side * r * 0.36;
            double tilt = switch (f) {
                case SAD, CRY, SHOCK -> -0.6;
                case HAPPY, CALM -> 0.15;
                default -> 0.75;                       // determined: inner ends pulled down hard
            };
            for (int i = (int) (-r * 0.24); i <= r * 0.24; i++) {
                double inner = -side * i / (r * 0.24);
                int yy = (int) Math.round(y + inner * tilt * r * 0.1);
                int th = inner > 0.3 ? thick + 1 : thick;
                p.rect((int) (bx + i), yy, 1, th, dad ? 0x1E1814 : A_LINE);
            }
        }
    }

    private static void actionMouth(CampusArt.P p, double cx, double y, double r, Face f, double t, boolean dad) {
        switch (f) {
            case HAPPY, STARRY -> {
                // A confident grin, one corner higher.
                for (int i = (int) (-r * 0.24); i <= r * 0.24; i++) {
                    double k = i / (r * 0.24);
                    int yy = (int) Math.round(y - (k + 1) * r * 0.05 + (1 - k * k) * r * 0.04);
                    p.dot((int) (cx + i), yy, A_LINE);
                    if (Math.abs(k) < 0.7) p.dot((int) (cx + i), yy + 1, 0xF4F0EA);
                }
            }
            case EXCITED, ANGRY -> {
                // Shouting: an angular open mouth with teeth.
                Polygon m = new Polygon();
                m.addPoint((int) (cx - r * 0.22), (int) y);
                m.addPoint((int) (cx + r * 0.22), (int) y);
                m.addPoint((int) (cx + r * 0.14), (int) (y + r * 0.2));
                m.addPoint((int) (cx - r * 0.14), (int) (y + r * 0.2));
                fill(p, m, 0x5A1418);
                p.rect((int) (cx - r * 0.2), (int) y, (int) (r * 0.4), Math.max(1, (int) (r * 0.05)), 0xF4F0EA);
                p.rect((int) (cx - r * 0.1), (int) (y + r * 0.14), (int) (r * 0.2), Math.max(1, (int) (r * 0.04)), 0xC0505A);
            }
            case SHOCK -> p.blob(cx, y + r * 0.06, r * 0.07, r * 0.1, 0x5A1418);
            case CRY -> {
                // Gritted teeth while crying.
                p.rect((int) (cx - r * 0.2), (int) y, (int) (r * 0.4), (int) (r * 0.1), 0x5A1418);
                p.rect((int) (cx - r * 0.18), (int) y + 1, (int) (r * 0.36), Math.max(1, (int) (r * 0.06)), 0xF4F0EA);
            }
            case SAD -> {
                for (int i = (int) (-r * 0.16); i <= r * 0.16; i++) {
                    double k = i / (r * 0.16);
                    p.dot((int) (cx + i), (int) Math.round(y + k * k * r * 0.07), A_LINE);       // corners down
                }
            }
            case TALK -> p.rect((int) (cx - r * 0.14), (int) y, (int) (r * 0.28),
                Math.max(1, (int) (r * (0.04 + 0.08 * Math.abs(Math.sin(t * 12))))), 0x5A1418);
            case SMUG -> {
                p.hline((int) (cx - r * 0.18), (int) y, (int) (r * 0.3), A_LINE);
                p.dot((int) (cx + r * 0.13), (int) y - 1, A_LINE);
                p.dot((int) (cx + r * 0.16), (int) y - 2, A_LINE);
            }
            default -> p.hline((int) (cx - r * 0.18), (int) y, (int) (r * 0.36), A_LINE);
        }
        if (dad) {
            // A thick moustache.
            Polygon m = new Polygon();
            m.addPoint((int) (cx - r * 0.3), (int) (y - r * 0.02));
            m.addPoint((int) (cx - r * 0.05), (int) (y - r * 0.14));
            m.addPoint((int) (cx + r * 0.05), (int) (y - r * 0.14));
            m.addPoint((int) (cx + r * 0.3), (int) (y - r * 0.02));
            m.addPoint((int) (cx + r * 0.1), (int) (y - r * 0.06));
            m.addPoint((int) (cx - r * 0.1), (int) (y - r * 0.06));
            fill(p, m, 0x1E1814);
        } else {
            // Lower lip shadow.
            p.hline((int) (cx - r * 0.08), (int) (y + r * 0.1), (int) (r * 0.16), A_SHADE);
        }
    }

    private static void heroSpikesBack(CampusArt.P p, double cx, double cy, double r, double t) {
        double sway = Math.sin(t * 2.2) * r * 0.05;
        for (int side = -1; side <= 1; side += 2) {
            double bx = cx + side * r * 0.85, by = cy - r * 0.55;
            for (int i = 0; i < 6; i++) {
                double a = side > 0 ? -0.95 + i * 0.32 : Math.PI + 0.95 - i * 0.32;
                double len = r * (1.05 - Math.abs(i - 2.5) * 0.12);
                Polygon spike = new Polygon();
                spike.addPoint((int) bx, (int) (by - r * 0.14));
                spike.addPoint((int) bx, (int) (by + r * 0.14));
                spike.addPoint((int) (bx + Math.cos(a) * len + sway * side), (int) (by + Math.sin(a) * len * 0.75));
                fill(p, spike, i % 2 == 0 ? HAIR_DARK : HAIR);
                // A highlight streak along the upper spikes.
                if (i < 3) p.g.setColor(new Color(HAIR_LIGHT));
                if (i < 3) p.g.drawLine((int) (bx + Math.cos(a) * len * 0.3), (int) (by + Math.sin(a) * len * 0.22),
                    (int) (bx + Math.cos(a) * len * 0.7), (int) (by + Math.sin(a) * len * 0.52));
            }
            // Hair tie.
            p.rect((int) (bx - r * 0.06), (int) (by - r * 0.13), Math.max(2, (int) (r * 0.12)), (int) (r * 0.26), JACKET);
        }
        // Long locks down the back.
        for (int side = -1; side <= 1; side += 2) {
            Polygon fall = new Polygon();
            fall.addPoint((int) (cx + side * r * 0.6), (int) (cy - r * 0.5));
            fall.addPoint((int) (cx + side * r * 0.95), (int) (cy - r * 0.3));
            fall.addPoint((int) (cx + side * r * 1.0), (int) (cy + r * 1.25));
            fall.addPoint((int) (cx + side * r * 0.78), (int) (cy + r * 0.95));
            fill(p, fall, HAIR_DARK);
        }
    }

    private static void heroSpikesFront(CampusArt.P p, double cx, double cy, double r, double t) {
        // Crown.
        Polygon crown = new Polygon();
        crown.addPoint((int) (cx - r * 0.86), (int) (cy - r * 0.35));
        crown.addPoint((int) (cx - r * 0.7), (int) (cy - r * 1.0));
        crown.addPoint((int) (cx - r * 0.2), (int) (cy - r * 1.18));
        crown.addPoint((int) (cx + r * 0.4), (int) (cy - r * 1.12));
        crown.addPoint((int) (cx + r * 0.85), (int) (cy - r * 0.85));
        crown.addPoint((int) (cx + r * 0.88), (int) (cy - r * 0.35));
        fill(p, crown, HAIR);
        // Fringe: long sharp strands sweeping to one side over the brow.
        double[][] strands = {{-0.86, -0.2, 0.22}, {-0.6, -0.12, 0.2}, {-0.32, -0.05, 0.18}, {-0.05, -0.18, 0.2},
            {0.22, -0.08, 0.18}, {0.5, -0.22, 0.2}, {0.76, -0.1, 0.16}};
        for (int i = 0; i < strands.length; i++) {
            double sx = cx + strands[i][0] * r, tipY = cy + strands[i][1] * r, w = strands[i][2] * r;
            Polygon s = new Polygon();
            s.addPoint((int) (sx - w), (int) (cy - r * 0.55));
            s.addPoint((int) (sx + w), (int) (cy - r * 0.55));
            s.addPoint((int) (sx + w * 0.6 + r * 0.08), (int) tipY);
            fill(p, s, i % 2 == 0 ? HAIR : HAIR_DARK);
        }
        // Highlight streaks.
        p.g.setColor(new Color(HAIR_LIGHT));
        for (int i = 0; i < 3; i++) {
            double x = cx - r * 0.5 + i * r * 0.3;
            p.g.drawLine((int) x, (int) (cy - r * 1.0 + i * 2), (int) (x + r * 0.22), (int) (cy - r * 0.78));
        }
        // Red headband across the forehead, its knot tails flying out behind.
        int bandY = (int) (cy - r * 0.5), bandH = Math.max(2, (int) (r * 0.12));
        p.rect((int) (cx - r * 0.84), bandY, (int) (r * 1.7), bandH, JACKET);
        p.rect((int) (cx - r * 0.84), bandY, (int) (r * 1.7), Math.max(1, bandH / 3), JACKET_LIGHT);
        p.rect((int) (cx + r * 0.3), bandY, (int) (r * 0.56), bandH, JACKET_DARK);
        double flap = Math.sin(t * 9) * r * 0.08;
        for (int i = 0; i < 2; i++) {
            Polygon tail = new Polygon();
            double y0 = bandY + bandH / 2.0;
            tail.addPoint((int) (cx - r * 0.84), (int) (y0 - 1));
            tail.addPoint((int) (cx - r * 0.84), (int) (y0 + 2));
            tail.addPoint((int) (cx - r * (1.45 + i * 0.12)), (int) (y0 + r * (0.15 + i * 0.25) + flap * (i == 0 ? 1 : -1)));
            fill(p, tail, i == 0 ? JACKET : JACKET_DARK);
        }
    }

    private static void cartoonFace(CampusArt.P p, Who who, double cx, double cy, double r, Face f, double t) {
        int skin = who == Who.DAD ? DAD_SKIN : SKIN, shade = who == Who.DAD ? DAD_SHADE : SKIN_SHADE,
            light = who == Who.DAD ? DAD_LIGHT : SKIN_LIGHT;
        boolean flushed = who == Who.GOAT && f == Face.ANGRY;
        if (flushed) { skin = 0xE86A5A; shade = 0xC94B40; light = 0xF4897A; }

        if (who == Who.HERO) heroHairBack(p, cx, cy, r, t);
        if (who == Who.GOAT) goatHair(p, cx, cy, r, t, false);
        // Ears, neck, head.
        p.blob(cx - r * 0.95, cy + r * 0.1, r * 0.16, r * 0.22, shade);
        p.blob(cx + r * 0.95, cy + r * 0.1, r * 0.16, r * 0.22, shade);
        p.rect((int) (cx - r * 0.3), (int) (cy + r * 0.7), (int) (r * 0.6), (int) (r * 0.5), shade);
        p.shadedBlob(cx, cy, r * 0.95, r * 1.05, shade, skin, light);
        // Jaw: a little narrower at the bottom.
        p.blob(cx, cy + r * 0.55, r * 0.7, r * 0.5, skin);

        double ey = cy + r * 0.05, ex = r * 0.38;
        eyes(p, who, cx - ex, ey, r, f, t, -1);
        eyes(p, who, cx + ex, ey, r, f, t, 1);
        brows(p, who, cx, ey - r * 0.3, r, f);
        // Nose: a soft shadow and a nostril dot.
        p.rect((int) (cx + r * 0.02), (int) (cy + r * 0.28), Math.max(1, (int) (r * 0.06)), Math.max(1, (int) (r * 0.12)), shade);
        p.dot((int) (cx - r * 0.04), (int) (cy + r * 0.4), SKIN_DEEP);
        mouth(p, cx, cy + r * 0.62, r, f, t, who);
        if (who != Who.GOAT && (f == Face.HAPPY || f == Face.STARRY || f == Face.EXCITED || f == Face.CRY)) {
            p.blob(cx - r * 0.55, cy + r * 0.42, r * 0.15, r * 0.08, BLUSH);
            p.blob(cx + r * 0.55, cy + r * 0.42, r * 0.15, r * 0.08, BLUSH);
        }
        if (f == Face.SHOCK || f == Face.SAD) {
            // A drop of sweat on the temple.
            double sy = cy - r * 0.4 + (t * 18) % (r * 0.5);
            p.blob(cx + r * 0.8, sy, r * 0.07, r * 0.12, SWEAT);
        }
        if (f == Face.CRY) {
            // Tears running down from both eyes.
            for (int side = -1; side <= 1; side += 2) {
                double tx = cx + side * (ex + r * 0.05);
                for (int i = 0; i < (int) (r * 0.7); i++) {
                    if (((i + (int) (t * 20)) / 3) % 2 == 0) p.dot((int) (tx + side * i * 0.12), (int) (ey + r * 0.2 + i), TEAR);
                    p.dot((int) (tx + side * i * 0.12) + 1, (int) (ey + r * 0.2 + i), TEAR);
                }
            }
        }
        if (who == Who.HERO) heroHairFront(p, cx, cy, r);
        if (who == Who.DAD) dadHair(p, cx, cy, r);
        if (who == Who.GOAT) {
            goatHair(p, cx, cy, r, t, true);
            goatGlasses(p, cx, ey, r, t);
        }
        if (flushed) {
            // Steam puffs from the head.
            for (int i = 0; i < 3; i++) {
                double k = (t * 1.3 + i / 3.0) % 1;
                p.blob(cx - r * 0.6 + i * r * 0.6, cy - r * 1.3 - k * r * 0.5, r * 0.12 * (1 - k * 0.5), r * 0.1, 0xF2F2F2);
            }
        }
    }

    private static void eyes(CampusArt.P p, Who who, double x, double y, double r, Face f, double t, int side) {
        double w = r * 0.17, h = r * 0.2;
        boolean blink = f != Face.SHOCK && (t * 1000 % 3200) < 120;
        if (f == Face.HAPPY || f == Face.CALM || blink) {
            // Closed: an upward arc ^ (happy) or a flat line.
            for (int i = (int) -w; i <= w; i++) {
                double k = i / w;
                int yy = (int) (y - (f == Face.HAPPY ? (1 - k * k) * h * 0.6 : 0));
                p.rect((int) (x + i), yy, 1, Math.max(1, (int) (r * 0.05)), EYE);
            }
            return;
        }
        if (f == Face.STARRY) {
            star(p, x, y, r * 0.2, (t * 6) % 2 < 1 ? 0xFFD84A : 0xFFF2A0);
            return;
        }
        if (who == Who.GOAT) h = r * 0.15;
        p.blob(x, y, w, h, WHITE);
        double iris = f == Face.SHOCK ? w * 0.4 : w * 0.7;
        double look = f == Face.SAD || f == Face.CRY ? h * 0.25 : 0;
        p.blob(x, y + look, iris, iris * 1.15, who == Who.GOAT ? 0x2C2420 : 0x4A2E22);
        p.blob(x, y + look, iris * 0.55, iris * 0.6, EYE);
        p.dot((int) (x - iris * 0.4), (int) (y + look - iris * 0.4), WHITE);
        p.dot((int) (x - iris * 0.4) + 1, (int) (y + look - iris * 0.4), WHITE);
        p.dot((int) (x + iris * 0.3), (int) (y + look + iris * 0.3), WHITE);
        // Upper lash line, thicker at the outer corner.
        for (int i = (int) -w - 1; i <= w + 1; i++) {
            double k = i / (w + 1);
            int yy = (int) (y - h * Math.sqrt(Math.max(0, 1 - k * k)));
            p.dot((int) (x + i), yy, EYE);
            if (who == Who.HERO && i * side > w * 0.4) p.dot((int) (x + i), yy - 1, EYE);
        }
    }

    private static void brows(CampusArt.P p, Who who, double cx, double y, double r, Face f) {
        int colour = who == Who.GOAT ? GOAT_HAIR : who == Who.DAD ? 0x2A2420 : HAIR_DARK;
        int thick = Math.max(1, (int) (r * (who == Who.DAD ? 0.08 : 0.05)));
        for (int side = -1; side <= 1; side += 2) {
            double bx = cx + side * r * 0.38;
            double tilt = switch (f) {
                case ANGRY, DETERMINED -> 0.35;     // inner ends down
                case SAD, CRY, SHOCK -> -0.35;      // inner ends up
                case SMUG -> side < 0 ? 0.0 : -0.3;
                default -> 0;
            };
            double lift = f == Face.SHOCK || f == Face.EXCITED || f == Face.STARRY ? -r * 0.08 : 0;
            for (int i = (int) (-r * 0.17); i <= r * 0.17; i++) {
                double inner = -side * i / (r * 0.17);    // +1 at the inner end
                int yy = (int) (y + lift + inner * tilt * r * 0.12 - (1 - inner * inner) * r * 0.03);
                p.rect((int) (bx + i), yy, 1, thick, colour);
            }
        }
    }

    private static void mouth(CampusArt.P p, double cx, double y, double r, Face f, double t, Who who) {
        switch (f) {
            case HAPPY, STARRY, EXCITED -> {
                // Open "D" smile with teeth and tongue.
                double w = r * (f == Face.EXCITED ? 0.32 : 0.28), h = r * 0.2;
                for (int i = (int) -w; i <= w; i++) {
                    double k = i / w;
                    int depth = (int) (h * Math.sqrt(Math.max(0, 1 - k * k)));
                    p.rect((int) (cx + i), (int) y, 1, depth + 1, MOUTH);
                    if (Math.abs(k) < 0.85) p.dot((int) (cx + i), (int) y, WHITE);
                }
                p.blob(cx, y + h * 0.7, w * 0.45, h * 0.3, TONGUE);
            }
            case SHOCK -> p.blob(cx, y + r * 0.04, r * 0.09, r * 0.12, MOUTH);
            case CRY -> {
                // Wobbly open mouth.
                for (int i = (int) (-r * 0.2); i <= r * 0.2; i++) {
                    int yy = (int) (y + Math.sin(i * 0.9 + t * 10) * 1.2);
                    p.rect((int) (cx + i), yy, 1, (int) (r * 0.12), MOUTH);
                }
            }
            case SAD -> arc(p, cx, y + r * 0.08, r * 0.16, -r * 0.06, MOUTH);
            case DETERMINED, SMUG -> {
                arc(p, cx + (f == Face.SMUG ? r * 0.05 : 0), y, r * 0.18, r * 0.05, MOUTH);
                if (f == Face.SMUG) p.dot((int) (cx + r * 0.24), (int) (y - 1), MOUTH);
            }
            case ANGRY -> {
                // Gritted teeth.
                p.rect((int) (cx - r * 0.22), (int) y, (int) (r * 0.44), (int) (r * 0.14), MOUTH);
                p.rect((int) (cx - r * 0.2), (int) y + 1, (int) (r * 0.4), Math.max(1, (int) (r * 0.1)), WHITE);
                for (int i = 0; i < 4; i++) p.dot((int) (cx - r * 0.2 + i * r * 0.11), (int) y + 1, 0xB0B0B0);
            }
            case TALK -> p.blob(cx, y + r * 0.03, r * 0.13, r * (0.05 + 0.06 * Math.abs(Math.sin(t * 12))), MOUTH);
            case CALM, NORMAL -> arc(p, cx, y, r * 0.15, r * 0.04, MOUTH);
        }
        if (who == Who.DAD) {
            // Moustache over the mouth.
            p.blob(cx - r * 0.13, y - r * 0.08, r * 0.17, r * 0.07, 0x2A2420);
            p.blob(cx + r * 0.13, y - r * 0.08, r * 0.17, r * 0.07, 0x2A2420);
        }
    }

    private static void arc(CampusArt.P p, double cx, double y, double w, double bend, int rgb) {
        for (int i = (int) -w; i <= w; i++) {
            double k = i / w;
            p.dot((int) (cx + i), (int) Math.round(y + (1 - k * k) * bend), rgb);
        }
    }

    static void star(CampusArt.P p, double cx, double cy, double r, int rgb) {
        Polygon s = new Polygon();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5, rr = i % 2 == 0 ? r : r * 0.45;
            s.addPoint((int) Math.round(cx + Math.cos(a) * rr), (int) Math.round(cy + Math.sin(a) * rr));
        }
        p.g.setColor(new Color(rgb));
        p.g.fillPolygon(s);
    }

    private static void heroHairBack(CampusArt.P p, double cx, double cy, double r, double t) {
        double sway = Math.sin(t * 2) * r * 0.04;
        for (int side = -1; side <= 1; side += 2) {
            double bx = cx + side * r * 1.05, by = cy - r * 0.45;
            p.g.setColor(new Color(HAIR_DARK));
            for (int i = 0; i < 5; i++) {
                double a = (-0.9 + i * 0.35) * side + (side > 0 ? 0 : Math.PI);
                double len = r * (0.9 - Math.abs(i - 2) * 0.12);
                Polygon spike = new Polygon();
                spike.addPoint((int) bx, (int) (by - r * 0.15));
                spike.addPoint((int) bx, (int) (by + r * 0.15));
                spike.addPoint((int) (bx + Math.cos(a) * len + sway), (int) (by + Math.sin(a) * len * 0.8));
                p.g.fillPolygon(spike);
            }
            p.blob(bx, by, r * 0.28, r * 0.24, HAIR);
            p.blob(bx - side * r * 0.06, by - r * 0.06, r * 0.12, r * 0.08, HAIR_LIGHT);
            // Red hair tie.
            p.rect((int) (bx - side * r * 0.22) - 1, (int) (by - r * 0.1), Math.max(2, (int) (r * 0.1)), (int) (r * 0.2), JACKET);
        }
        // Long hair behind the head and down both sides to the shoulders.
        p.blob(cx, cy - r * 0.1, r * 1.08, r * 1.0, HAIR_DARK);
        for (int side = -1; side <= 1; side += 2) {
            Polygon fall = new Polygon();
            fall.addPoint((int) (cx + side * r * 0.75), (int) (cy - r * 0.2));
            fall.addPoint((int) (cx + side * r * 1.1), (int) (cy - r * 0.1));
            fall.addPoint((int) (cx + side * r * 1.15), (int) (cy + r * 1.35));
            fall.addPoint((int) (cx + side * r * 0.8), (int) (cy + r * 1.25));
            p.g.setColor(new Color(HAIR_DARK));
            p.g.fillPolygon(fall);
        }
    }

    private static void heroHairFront(CampusArt.P p, double cx, double cy, double r) {
        // Crown.
        p.g.setColor(new Color(HAIR));
        p.blob(cx, cy - r * 0.6, r * 1.0, r * 0.52, HAIR);
        for (int i = 0; i < 5; i++) p.hline((int) (cx - r * 0.55 + i * r * 0.08), (int) (cy - r * (0.98 - i * 0.03)), (int) (r * 0.35), HAIR_LIGHT);
        // Bangs: jagged strands over the forehead.
        int strands = 7;
        for (int i = 0; i < strands; i++) {
            double x0 = cx - r * 0.95 + i * (r * 1.9 / strands);
            double tip = cy - r * 0.42 + (i % 2 == 0 ? r * 0.12 : 0) + (i == 3 ? r * 0.08 : 0);
            Polygon strand = new Polygon();
            strand.addPoint((int) x0, (int) (cy - r * 0.55));
            strand.addPoint((int) (x0 + r * 1.9 / strands + 1), (int) (cy - r * 0.55));
            strand.addPoint((int) (x0 + r * 0.12), (int) tip);
            p.g.setColor(new Color(i % 3 == 0 ? HAIR_DARK : HAIR));
            p.g.fillPolygon(strand);
        }
        // Side locks framing the face.
        for (int side = -1; side <= 1; side += 2) {
            Polygon lock = new Polygon();
            lock.addPoint((int) (cx + side * r * 0.98), (int) (cy - r * 0.5));
            lock.addPoint((int) (cx + side * r * 0.7), (int) (cy - r * 0.4));
            lock.addPoint((int) (cx + side * r * 0.9), (int) (cy + r * 0.55));
            p.g.setColor(new Color(HAIR));
            p.g.fillPolygon(lock);
        }
    }

    private static void dadHair(CampusArt.P p, double cx, double cy, double r) {
        Polygon hair = new Polygon();
        hair.addPoint((int) (cx - r * 0.8), (int) (cy - r * 0.38));
        hair.addPoint((int) (cx - r * 0.82), (int) (cy - r * 0.85));
        hair.addPoint((int) (cx - r * 0.55), (int) (cy - r * 1.12));
        hair.addPoint((int) (cx + r * 0.55), (int) (cy - r * 1.14));
        hair.addPoint((int) (cx + r * 0.84), (int) (cy - r * 0.88));
        hair.addPoint((int) (cx + r * 0.8), (int) (cy - r * 0.38));
        hair.addPoint((int) (cx + r * 0.7), (int) (cy - r * 0.62));
        hair.addPoint((int) (cx + r * 0.1), (int) (cy - r * 0.7));
        hair.addPoint((int) (cx - r * 0.6), (int) (cy - r * 0.66));
        hair.addPoint((int) (cx - r * 0.72), (int) (cy - r * 0.55));
        p.g.setColor(new Color(0x1E1A18));
        p.g.fillPolygon(hair);
        // Short-cut texture and a light band on top.
        for (int i = 0; i < 9; i++) p.vline((int) (cx - r * 0.6 + i * r * 0.15), (int) (cy - r * 1.08), (int) (r * 0.12), 0x3A3430);
        p.hline((int) (cx - r * 0.4), (int) (cy - r * 1.06), (int) (r * 0.6), 0x4A4440);
        // Grey temples.
        p.rect((int) (cx - r * 0.82), (int) (cy - r * 0.62), (int) (r * 0.1), (int) (r * 0.22), 0x8A8580);
        p.rect((int) (cx + r * 0.72), (int) (cy - r * 0.62), (int) (r * 0.1), (int) (r * 0.22), 0x8A8580);
    }
    private static void goatHair(CampusArt.P p, double cx, double cy, double r, double t, boolean front) {
        java.util.Random rnd = new java.util.Random(7);
        if (!front) {
            // A solid mass first, so nothing behind shows through between the curls.
            p.blob(cx, cy - r * 0.45, r * 1.38, r * 1.05, GOAT_HAIR);
            p.blob(cx - r * 1.05, cy + r * 0.25, r * 0.38, r * 0.75, GOAT_HAIR);
            p.blob(cx + r * 1.05, cy + r * 0.25, r * 0.38, r * 0.75, GOAT_HAIR);
            for (int i = 0; i < 70; i++) {
                double a = Math.PI * (0.92 + rnd.nextDouble() * 1.16);       // the upper half and sides
                double d = r * (0.95 + rnd.nextDouble() * 0.55);
                double x = cx + Math.cos(a) * d * 1.15, y = cy + Math.sin(a) * d * 0.95 - r * 0.15;
                double rr = r * (0.2 + rnd.nextDouble() * 0.12);
                curl(p, x, y, rr);
            }
            // Curls falling to the jaw on both sides.
            for (int side = -1; side <= 1; side += 2)
                for (int i = 0; i < 5; i++) curl(p, cx + side * r * (1.08 + (i % 2) * 0.12), cy + r * (-0.1 + i * 0.22), r * 0.19);
        } else {
            // A full cap of curls over the crown, so no scalp shows on top.
            p.blob(cx, cy - r * 0.72, r * 1.0, r * 0.5, GOAT_HAIR);
            java.util.Random top = new java.util.Random(3);
            for (int row = 0; row < 3; row++) {
                int n = 7 - row;
                for (int i = 0; i < n; i++) {
                    double x = cx - r * (0.78 - row * 0.12) + i * r * (1.56 - row * 0.24) / Math.max(1, n - 1);
                    double y = cy - r * (0.86 + row * 0.16) + top.nextDouble() * r * 0.06;
                    curl(p, x, y, r * (0.2 - row * 0.02));
                }
            }
            for (int i = 0; i < 9; i++) {
                double x = cx - r * 0.85 + i * r * 0.21;
                double y = cy - r * 0.7 + (i % 2) * r * 0.1 + Math.sin(i * 1.7) * r * 0.05;
                curl(p, x, y, r * 0.16);
            }
        }
    }

    private static void curl(CampusArt.P p, double x, double y, double rr) {
        p.blob(x, y, rr, rr, GOAT_HAIR);
        for (int i = 0; i < 18; i++) {
            double a = Math.PI * (0.9 + i / 17.0 * 1.0);
            p.dot((int) Math.round(x + Math.cos(a) * rr * 0.62), (int) Math.round(y + Math.sin(a) * rr * 0.62), GOAT_HAIR_LIGHT);
        }
        p.dot((int) Math.round(x - rr * 0.35), (int) Math.round(y - rr * 0.45), 0x6A6570);
    }

    static void torso(CampusArt.P p, double cx, double sy, double r, double bottom, int base, int light, int dark) {
        Polygon body = new Polygon();
        body.addPoint((int) (cx - r * 0.42), (int) sy);
        body.addPoint((int) (cx + r * 0.42), (int) sy);
        body.addPoint((int) (cx + r * 1.2), (int) (sy + r * 0.22));
        body.addPoint((int) (cx + r * 1.5), (int) (sy + r * 0.6));
        body.addPoint((int) (cx + r * 1.62), (int) bottom);
        body.addPoint((int) (cx - r * 1.62), (int) bottom);
        body.addPoint((int) (cx - r * 1.5), (int) (sy + r * 0.6));
        body.addPoint((int) (cx - r * 1.2), (int) (sy + r * 0.22));
        p.g.setColor(new Color(base));
        p.g.fillPolygon(body);
        p.blob(cx - r * 1.28, sy + r * 0.45, r * 0.3, r * 0.26, base);
        p.blob(cx + r * 1.28, sy + r * 0.45, r * 0.3, r * 0.26, base);
        p.blob(cx - r * 1.2, sy + r * 0.4, r * 0.18, r * 0.12, light);
        p.rect((int) (cx - r * 1.45), (int) (sy + r * 0.7), (int) (r * 0.25), (int) (bottom - sy - r * 0.7), light);
        // Arms hanging at the sides.
        p.vline((int) (cx - r * 1.05), (int) (sy + r * 0.75), (int) (bottom - sy - r * 0.75), dark);
        p.vline((int) (cx + r * 1.05), (int) (sy + r * 0.75), (int) (bottom - sy - r * 0.75), dark);
        p.rect((int) (cx + r * 1.08), (int) (sy + r * 0.75), (int) (r * 0.45), (int) (bottom - sy - r * 0.75), dark);
    }

    private static void goatGlasses(CampusArt.P p, double cx, double ey, double r, double t) {
        for (int side = -1; side <= 1; side += 2) {
            double gx = cx + side * r * 0.4;
            double rr = r * 0.27;
            p.blob(gx, ey, rr, rr, 0xE8F2F6);
            // Swirl: a spiral of dots.
            for (int i = 0; i < 60; i++) {
                double a = i * 0.42 + t * 3 * side;
                double d = rr * i / 62.0;
                p.dot((int) Math.round(gx + Math.cos(a) * d), (int) Math.round(ey + Math.sin(a) * d), 0x6A7C8A);
            }
            // Rim.
            for (int i = 0; i < 64; i++) {
                double a = i * Math.PI / 32;
                p.dot((int) Math.round(gx + Math.cos(a) * rr), (int) Math.round(ey + Math.sin(a) * rr), 0x8C7A4A);
            }
            p.dot((int) (gx - rr * 0.5), (int) (ey - rr * 0.5), WHITE);
        }
        p.hline((int) (cx - r * 0.13), (int) (ey - r * 0.05), (int) (r * 0.26), 0x8C7A4A);
    }

    enum GoatOutfit { RED_SUIT, FACEBOOK_TEE, TORN }

    static void bust(CampusArt.P p, Who who, double cx, double cy, double r, Face f, double t, Font small) {
        double sy = cy + r * 1.15;
        switch (who) {
            case HERO -> {
                // Red HUST jacket with a white zip and the badge on the near arm.
                torso(p, cx, sy, r, p.img.getHeight(), JACKET, JACKET_LIGHT, JACKET_DARK);
                p.rect((int) (cx - 1), (int) sy, 2, p.img.getHeight() - (int) sy, 0xF2F2F2);
                p.rect((int) (cx - 6), (int) (sy + r * 0.7), 3, 2, 0xD8D8D8);
                p.blob(cx + r * 1.05, sy + r * 0.6, r * 0.18, r * 0.18, CampusArt.HUST_YELLOW);
                p.dot((int) (cx + r * 1.05), (int) (sy + r * 0.6), CampusArt.HUST_RED);
                // Popped collar on both sides of the neck.
                for (int side = -1; side <= 1; side += 2) {
                    Polygon collar = new Polygon();
                    collar.addPoint((int) (cx + side * r * 0.12), (int) (sy + r * 0.35));
                    collar.addPoint((int) (cx + side * r * 0.36), (int) (sy - r * 0.32));
                    collar.addPoint((int) (cx + side * r * 0.62), (int) (sy - r * 0.05));
                    collar.addPoint((int) (cx + side * r * 0.5), (int) (sy + r * 0.25));
                    p.g.setColor(new Color(side < 0 ? JACKET_LIGHT : JACKET_DARK));
                    p.g.fillPolygon(collar);
                }
            }
            case DAD -> {
                // Blue polo shirt with a collar.
                torso(p, cx, sy, r, p.img.getHeight(), 0x3E6FA8, 0x5584BC, 0x2F5788);
                p.g.setColor(new Color(0xF2F2F2));
                p.g.fillPolygon(new int[]{(int) (cx - r * 0.45), (int) cx, (int) (cx - r * 0.1)},
                    new int[]{(int) sy, (int) (sy + r * 0.35), (int) sy}, 3);
                p.g.fillPolygon(new int[]{(int) (cx + r * 0.45), (int) cx, (int) (cx + r * 0.1)},
                    new int[]{(int) sy, (int) (sy + r * 0.35), (int) sy}, 3);
            }
            case GOAT -> goatClothes(p, cx, sy, r, GoatOutfit.RED_SUIT, t, small);
        }
        face(p, who, cx, cy, r, f, t);
    }

    static void goatClothes(CampusArt.P p, double cx, double sy, double r, GoatOutfit outfit, double t, Font small) {
        if (outfit == GoatOutfit.FACEBOOK_TEE || outfit == GoatOutfit.TORN) {
            // Short-sleeved blue tee with "FACEBOOK" across the chest.
            torso(p, cx, sy, r, p.img.getHeight(), 0x2F64C8, 0x4A7EDC, 0x234E9E);
            p.blob(cx, sy + r * 0.02, r * 0.34, r * 0.12, SKIN_SHADE);
            if (small != null) {
                int w = p.textWidth("FACEBOOK", small);
                p.text("FACEBOOK", (int) (cx - w / 2.0), (int) (sy + r * 0.95), small, 0xFFFFFF);
            }
            if (outfit == GoatOutfit.TORN) {
                // Shreds of the red suit hanging off the shoulders.
                for (int side = -1; side <= 1; side += 2)
                    for (int i = 0; i < 3; i++) {
                        Polygon rag = new Polygon();
                        double x = cx + side * r * (1.1 + i * 0.15);
                        rag.addPoint((int) x, (int) (sy + r * 0.2));
                        rag.addPoint((int) (x + side * r * 0.2), (int) (sy + r * 0.3));
                        rag.addPoint((int) (x + side * r * 0.05), (int) (sy + r * (0.9 + i * 0.2)));
                        p.g.setColor(new Color(i % 2 == 0 ? JACKET : JACKET_DARK));
                        p.g.fillPolygon(rag);
                    }
            }
            return;
        }
        // Red suit with lapels, a white shirt, and "I ♥ HUST" on the chest.
        torso(p, cx, sy, r, p.img.getHeight(), JACKET, JACKET_LIGHT, JACKET_DARK);
        p.g.setColor(new Color(0xF4F2EC));
        p.g.fillPolygon(new int[]{(int) (cx - r * 0.42), (int) (cx + r * 0.42), (int) cx},
            new int[]{(int) sy, (int) sy, (int) (sy + r * 0.9)}, 3);
        p.g.setColor(new Color(JACKET_DARK));
        p.g.fillPolygon(new int[]{(int) (cx - r * 0.42), (int) (cx - r * 0.1), (int) (cx - r * 0.25)},
            new int[]{(int) sy, (int) (sy + r * 0.95), (int) (sy + r * 0.2)}, 3);
        p.g.fillPolygon(new int[]{(int) (cx + r * 0.42), (int) (cx + r * 0.1), (int) (cx + r * 0.25)},
            new int[]{(int) sy, (int) (sy + r * 0.95), (int) (sy + r * 0.2)}, 3);
        // Tie.
        p.rect((int) (cx - 1), (int) (sy + r * 0.1), 3, (int) (r * 0.7), 0x23304A);
        if (small != null) {
            // "I ♥ HUST" printed across the front.
            double ty = sy + r * 1.35;
            int wi = p.textWidth("I", small), wh = p.textWidth("HUST", small);
            int heartW = 9, total = wi + 3 + heartW + 3 + wh;
            int x0 = (int) (cx - total / 2.0);
            // Bold white letters straight on the red (drawn twice, one pixel apart), with a dark shadow.
            int hx = x0 + wi + 4, ux = x0 + wi + 4 + heartW + 4;
            for (int pass = 0; pass < 2; pass++) {
                int dy = pass == 0 ? 1 : 0, colour = pass == 0 ? JACKET_DARK : 0xFFFFFF;
                for (int bold = 0; bold <= 1; bold++) {
                    p.text("I", x0 + bold, (int) ty + dy, small, colour);
                    p.text("HUST", ux + bold, (int) ty + dy, small, colour);
                }
                heart(p, hx, (int) ty - 7 + dy, colour);
                heart(p, hx + 1, (int) ty - 7 + dy, colour);
            }
        }
    }

    static void heart(CampusArt.P p, int x, int y, int rgb) {
        int[] rows = {0b011000110, 0b111101111, 0b111111111, 0b111111111, 0b011111110, 0b001111100, 0b000111000, 0b000010000};
        for (int r = 0; r < rows.length; r++)
            for (int c = 0; c < 9; c++)
                if ((rows[r] >> (8 - c) & 1) == 1) p.dot(x + c, y + r, rgb);
    }

    static void hand(CampusArt.P p, double cx, double cy, double r, boolean fist) {
        p.shadedBlob(cx, cy, r, r * 0.85, SKIN_SHADE, SKIN, SKIN_LIGHT);
        if (fist) {
            for (int i = 0; i < 4; i++) p.hline((int) (cx - r * 0.7), (int) (cy - r * 0.3 + i * r * 0.25), (int) (r * 1.4), SKIN_DEEP);
            return;
        }
        for (int i = 0; i < 4; i++) {
            double fx = cx - r * 0.6 + i * r * 0.4;
            p.shadedBlob(fx, cy - r * 0.95, r * 0.18, r * 0.42, SKIN_SHADE, SKIN, SKIN_LIGHT);
        }
        p.shadedBlob(cx + r * 1.0, cy - r * 0.1, r * 0.4, r * 0.18, SKIN_SHADE, SKIN, SKIN_LIGHT);
    }

    static void heroSprite(CampusArt.P p, GameAssets assets, int row, int col, double x, double feetY, double scale, int facing) {
        Graphics2D g = p.g;
        java.awt.geom.AffineTransform old = g.getTransform();
        Ui.hero(g, assets, row, col, x, feetY, scale, facing);
        g.setTransform(old);
    }
}
