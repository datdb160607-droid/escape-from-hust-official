import java.awt.Color;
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
                g.setColor(new Color(0xFFF6C8));
                for (int i = 0; i < 4; i++) {
                    double a = i * Math.PI / 2 + Math.PI / 4;
                    g.fillRect(cx + (int) (Math.cos(a) * r) - 2, cy + (int) (Math.sin(a) * r) - 2, 4, 4);
                }
                g.fillRect(cx - 3, cy - 3, 6, 6);
            }
            case SPARK_OFF -> {
                g.setColor(new Color(0xB8C4D0));
                int r = (int) (4 + t * 10);
                g.fillRect(cx - r, cy - 1, 2, 2);
                g.fillRect(cx + r, cy - 1, 2, 2);
                g.fillRect(cx - 1, cy - r, 2, 2);
            }
            case BOOM, BIG_BOOM -> {
                int max = kind == Kind.BOOM ? 70 : 120;
                int r = (int) (max * (0.3 + 0.7 * t));
                g.setColor(new Color(t < 0.4 ? 0xFFF1B0 : 0xF08A24));
                g.fillOval(cx - r / 2, cy - r / 2, r, r);
                g.setColor(new Color(0xFFFFFF));
                int ring = (int) (r * 1.2);
                g.drawOval(cx - ring / 2, cy - ring / 2, ring, ring);
            }
            case PARRY -> {
                int r = (int) (10 + t * 40);
                g.setColor(new Color(0xFF5FA8));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    g.fillRect(cx + (int) (Math.cos(a) * r) - 3, cy + (int) (Math.sin(a) * r) - 3, 6, 6);
                }
                g.setColor(Color.WHITE);
                g.fillRect(cx - 4, cy - 4, 8, 8);
            }
            case SHATTER -> {
                // Shards fly out and fall, with a quick flash at the start.
                if (t < 0.25) {
                    g.setColor(new Color(0xFFF6C8));
                    int r = (int) (10 + t * 60);
                    g.fillOval(cx - r, cy - r, r * 2, r * 2);
                }
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI * 2 / 10 + i * 0.37;
                    double speed = 160 + (i * 53) % 120;
                    double sxp = cx + Math.cos(a) * speed * age;
                    double syp = cy + Math.sin(a) * speed * age + 900 * age * age;
                    int size = i % 3 == 0 ? 8 : 6;
                    g.setColor(new Color(i % 2 == 0 ? 0xF4EBD0 : 0x6F5BD6));
                    g.fillRect((int) sxp - size / 2, (int) syp - size / 2, size, size);
                }
            }
            case CARD -> {
                int dy = (int) (t * 30);
                g.setColor(new Color(0xF3C309));
                g.fillRect(cx - 8, cy - 12 - dy, 16, 22);
                g.setColor(new Color(0xCD1628));
                g.fillRect(cx - 5, cy - 9 - dy, 10, 16);
            }
        }
    }
}
