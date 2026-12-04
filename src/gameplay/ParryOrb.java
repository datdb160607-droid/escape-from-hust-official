import java.awt.Color;
import java.awt.Graphics2D;

// A pink "=" sphere floating in the air
final class ParryOrb extends Entity {
    private final double baseY;
    private double hidden;

    ParryOrb(double x, double y) {
        super(x, y, 18, 18);
        baseY = y;
        parryable = true;
    }

    @Override
    void update(double dt, World world) {
        super.update(dt, world);
        hidden = Math.max(0, hidden - dt);
        parryable = hidden == 0;
        y = baseY + Math.sin(world.clock() * 2.4 + x) * 6;
    }

    @Override
    void parried(World world) {
        hidden = 1.4;
    }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
        if (hidden > 0) {
            // A faint ring shows where it will come back.
            if (hidden < 0.6) {
                g.setColor(new Color(0xFF5FA8));
                int r = (int) (18 * (1 - hidden / 0.6));
                g.drawOval(cx - r, cy - r, r * 2, r * 2);
            }
            return;
        }
        g.setColor(new Color(0x8E1F55));
        g.fillOval(cx - 20, cy - 20, 40, 40);
        g.setColor(new Color(0xFF5FA8));
        g.fillOval(cx - 17, cy - 17, 34, 34);
        g.setColor(new Color(0xFFB3D6));
        g.fillOval(cx - 11, cy - 13, 10, 8);
        Glyphs.draw(g, Glyphs.EQUALS, cx, cy + 1, 3, 0xFFFFFF, -1);
    }
}
