import java.awt.Graphics2D;

// Short-lived visual feedback: hit sparks, explosions, parry flashes
final class Effect {
    enum Kind { HIT, SPARK_OFF, BOOM, BIG_BOOM, PARRY, CARD, SHATTER }

    final Kind kind;
    final double x;
    final double y;
    double age;

    Effect(Kind kind, double x, double y) {
        this.kind = kind;
        this.x = x;
        this.y = y;
    }

    double life() {
        return switch (kind) {
            case HIT, SPARK_OFF -> 0.16;
            case BOOM -> 0.35;
            case BIG_BOOM -> 0.5;
            case PARRY -> 0.4;
            case CARD -> 0.8;
            case SHATTER -> 0.6;
        };
    }

    boolean done() {
        return age >= life();
    }

    void render(Graphics2D g, double cameraX) {
        double t = age / life();
        int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
        switch (kind) {
            case HIT -> {
                int r = (int) (6 + t * 12);
                for (int i = 0; i < 4; i++) {
                    double a = i * Math.PI / 2 + Math.PI / 4;
                    Art.fill(g, 0xFFFFF6C8, cx + (int) (Math.cos(a) * r) - 2, cy + (int) (Math.sin(a) * r) - 2, 4, 4);
                }
                Art.fill(g, 0xFFFFF6C8, cx - 3, cy - 3, 6, 6);
            }
            case SPARK_OFF -> {
                int r = (int) (4 + t * 10);
                Art.fill(g, 0xFFB8C4D0, cx - r, cy - 1, 2, 2);
                Art.fill(g, 0xFFB8C4D0, cx + r, cy - 1, 2, 2);
                Art.fill(g, 0xFFB8C4D0, cx - 1, cy - r, 2, 2);
            }
            case BOOM, BIG_BOOM -> {
                // Twenty pictures from the first flash to the last.
                int frame = Math.min(20, (int) (t * 20));
                double k = frame / 20.0;
                int max = kind == Kind.BOOM ? 70 : 120;
                int r = (int) (max * (0.3 + 0.7 * k));
                int ring = (int) (r * 1.2);
                int box = ring + 4;
                Art.draw(g, "effect/" + (kind == Kind.BOOM ? "boom-" : "big-boom-") + frame, cx, cy);
            }
            case PARRY -> {
                int r = (int) (10 + t * 40);
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    Art.fill(g, 0xFFFF5FA8, cx + (int) (Math.cos(a) * r) - 3, cy + (int) (Math.sin(a) * r) - 3, 6, 6);
                }
                Art.fill(g, 0xFFFFFFFF, cx - 4, cy - 4, 8, 8);
            }
            case SHATTER -> {
                // Shards fly out and fall, with a quick flash at the start.
                if (t < 0.25) {
                    int r = (int) (10 + t * 60);
                    Art.draw(g, "effect/shatter-flash-" + r, cx, cy);
                }
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI * 2 / 10 + i * 0.37;
                    double speed = 160 + (i * 53) % 120;
                    double sxp = cx + Math.cos(a) * speed * age;
                    double syp = cy + Math.sin(a) * speed * age + 900 * age * age;
                    int size = i % 3 == 0 ? 8 : 6;
                    Art.fill(g, i % 2 == 0 ? 0xFFF4EBD0 : 0xFF6F5BD6, (int) sxp - size / 2, (int) syp - size / 2, size, size);
                }
            }
            case CARD -> {
                int dy = (int) (t * 30);
                Art.draw(g, "effect/card", cx, cy - dy);
            }
        }
    }
}
