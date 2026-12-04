import java.awt.event.KeyEvent;

// A rough run-and-gun player for Màn 3 (up to the boss arena), through the real controls.
public class CombatBot3 {
    public static void main(String[] a) {
        Level level = Level3.build();
        LevelScreen s = new LevelScreen(new GameAssets(), level, () -> 60.0);
        Controls c = new Controls();
        Hero h = s.hero();
        int ticks = 0, hits = 0, kills = 0, lastHealth = h.health();
        double matrixStart = -1, matrixEnd = -1;
        boolean wasLocked = false;
        int[] all = {KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_C, KeyEvent.VK_X};
        int enemiesBefore = count(s);
        while (h.x < level.arenaLeft && ticks < 60 * 600) {
            for (int k : all) c.keyReleased(k);
            c.keyPressed(KeyEvent.VK_X);
            boolean locked = s.cameraLocked();
            Entity target = nearestEnemy(s, locked ? 2000 : 520);
            boolean jump = false;
            if (locked) {
                if (matrixStart < 0) matrixStart = ticks / 60.0;
                boolean onStep = h.grounded();
                boolean pink = false;
                for (Entity e : s.entities()) if (e.parryable && !e.dead && e instanceof NewtonCradle.Ball) pink = true;
                if (!onStep && !pink) {
                } else {
                    // Stay under the middle of the carriage (clear of the end balls) and away from loose balls.
                    double sum = 0; int n = 0; Entity loose = null;
                    for (Entity e : s.entities()) if (e instanceof NewtonCradle.Ball b) {
                        if (!b.free) { sum += e.x; n++; }
                        else if (b.harmful && (loose == null || Math.abs(e.x - h.x) < Math.abs(loose.x - h.x))) loose = e;
                    }
                    double goal = n > 0 ? sum / n : h.x;
                    if (loose != null && Math.abs(loose.x - h.x) < 200) {
                        NewtonCradle.Ball lb = (NewtonCradle.Ball) loose;
                        boolean high = loose.y < Level.GROUND_Y - 150;
                        // Run under a ball while it is high up, back off while it is low.
                        goal = high && lb.vy < 200 ? loose.x + (loose.x < h.x ? -140 : 140) : h.x + (loose.x < h.x ? 150 : -150);
                    }
                    if (Math.abs(goal - h.x) > 20) c.keyPressed(goal < h.x ? KeyEvent.VK_LEFT : KeyEvent.VK_RIGHT);
                    else { c.keyPressed(KeyEvent.VK_C); c.keyPressed(KeyEvent.VK_UP); }
                }
            } else {
                c.keyPressed(KeyEvent.VK_RIGHT);
                if (target != null && target.y < h.bodyCenterY() - 70 && target.x > h.x) c.keyPressed(KeyEvent.VK_UP);
            }
            // Jump over boxes, pits and anything dangerous close by.
            for (Level.Platform p : level.platforms)
                if (p.kind().box && h.y > p.y() + 1 && p.left() - h.x > 0 && p.left() - h.x < 50) jump = true;
            for (Level.Span pit : level.pits()) if (h.x > pit.left() - 90 && h.x < pit.left() - 5) jump = true;
            for (Entity e : s.entities()) {
                if (!e.harmful || e.dead || e instanceof NewtonCradle.Ball b && !b.free) continue;
                double dx = e.x - h.x, dy = e.y - h.bodyCenterY();
                if (Math.abs(dx) < 110 && Math.abs(dy) < 70) jump = true;
            }
            if (h.gravity() < 0 && h.grounded() && h.x > Level3.FLIP_LEFT + 390 && h.x < Level3.FLIP_LEFT + 445) jump = true;
            // Over the lake: keep hopping from ledge to ledge.
            if (h.grounded() && h.standingOn() != null && h.standingOn().kind() == Level.PlatformKind.TEMPORARY && !locked) jump = true;
            // The snake's last, pink head: jump into it and tap Z.
            boolean pinkNear = false;
            for (Entity e : s.entities()) if (e.parryable && !e.dead && Math.abs(e.x - h.x) < 140 && Math.abs(e.y - h.bodyCenterY()) < 200) pinkNear = true;
            if (pinkNear && h.grounded()) jump = true;
            if (pinkNear && !h.grounded() && ticks % 4 == 0) { c.keyReleased(KeyEvent.VK_Z); c.keyPressed(KeyEvent.VK_Z); }
            
            if (jump && h.grounded()) {
                if (locked) c.keyReleased(KeyEvent.VK_C);
                c.keyReleased(KeyEvent.VK_Z); c.keyPressed(KeyEvent.VK_Z);
            } else if (!h.grounded() && !h.doubleJumpUsed() && h.verticalSpeed() > -60) {
                boolean overPit = false;
                for (Level.Span pit : level.pits()) if (h.x > pit.left() - 20 && h.x < pit.right()) overPit = true;
                if (overPit || jump) { c.keyReleased(KeyEvent.VK_Z); c.keyPressed(KeyEvent.VK_Z); }
            }
            if (h.cards() >= 1 && target != null && Math.abs(target.x - h.x) < 400) {
                c.keyReleased(KeyEvent.VK_V); c.keyPressed(KeyEvent.VK_V);
            } else c.keyReleased(KeyEvent.VK_V);

            s.update(1 / 60.0, c);
            c.endTick();
            ticks++;
            if (h.health() < lastHealth) {
                hits++;
                String near = "";
                for (Entity e : s.entities()) if (e.harmful && !e.dead && Math.hypot(e.x - h.x, e.y - h.bodyCenterY()) < 110) near += e.getClass().getSimpleName() + "@" + (int) e.y + " ";
                int segs = 0; for (Entity e : s.entities()) if (e instanceof NewtonCradle.Ball && !e.dead) segs++;
                System.out.printf("    hit t=%.1f x=%.0f y=%.0f g=%d grounded=%s by %s%n", ticks / 60.0, h.x, h.y, h.gravity(), h.grounded(), near); if (hits > 400) { for (Entity e : s.entities()) if (e.harmful && !e.dead && Math.abs(e.x-h.x) < 400) System.out.println("      " + e.getClass().getSimpleName() + " " + (int)e.x + "," + (int)e.y); }
            }
            lastHealth = h.health();
            if (wasLocked && !s.cameraLocked() && matrixEnd < 0) matrixEnd = ticks / 60.0;
            wasLocked = s.cameraLocked();
            if (ticks % 600 == 0) System.out.printf("  t=%3.0fs x=%5.0f hp=%d deaths=%d cards=%.1f%n", ticks / 60.0, h.x, h.health(), s.deaths(), h.cards());
        }
        System.out.printf("reached arena=%s in %.1f s, hits taken=%d, deaths=%d, matrix %s%n",
            h.x >= level.arenaLeft, ticks / 60.0, hits, s.deaths(),
            matrixEnd > 0 ? String.format("killed in %.1f s", matrixEnd - matrixStart) : "not killed");
    }

    static Entity nearestEnemy(LevelScreen s, double range) {
        Entity best = null;
        double bd = range;
        Hero h = s.hero();
        for (Entity e : s.entities()) {
            if (!e.shootable || e.dead) continue;
            if (e.x < s.cameraX() || e.x > s.cameraX() + Screen.WIDTH) continue;
            double d = Math.hypot(e.x - h.x, e.y - h.bodyCenterY());
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    static void aim(Controls c, Hero h, Entity t, boolean eightWay) {
        double dx = t.x - h.x, dy = t.y - h.muzzleY();
        double ang = Math.atan2(dy, dx);
        int oct = (int) Math.round(ang / (Math.PI / 4));
        int hx = (int) Math.round(Math.cos(oct * Math.PI / 4)), vy = (int) Math.round(Math.sin(oct * Math.PI / 4));
        if (hx > 0) c.keyPressed(KeyEvent.VK_RIGHT);
        if (hx < 0) c.keyPressed(KeyEvent.VK_LEFT);
        if (vy < 0) c.keyPressed(KeyEvent.VK_UP);
        if (vy > 0) c.keyPressed(KeyEvent.VK_DOWN);
    }

    static int count(LevelScreen s) {
        int n = 0;
        for (Entity e : s.entities()) if (e.shootable) n++;
        return n;
    }
}
