import java.awt.Color;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Mini-boss "Ma trận 3×3": nine number tiles hovering between big brackets
final class MatrixBoss extends Entity {
    static final int[][] VALUES = {{2, 0, 1}, {3, 1, 4}, {1, 5, 9}};
    private static final double SPACING = 64;
    private static final double TILE_HEALTH = 26;

    private final double arenaLeft;
    private final double homeX;
    private final List<Tile> tiles = new ArrayList<>();
    private final Random random = new Random(7);
    private boolean started;
    private boolean finished;
    private double time;
    private double attackTimer = 1.6;
    private int attackIndex;
    private int drops;
    private double ringWindup;
    private double centerX, centerY;

    MatrixBoss(double arenaLeft) {
        super(arenaLeft + Screen.WIDTH / 2.0, 210, 0, 0);
        boss = true;
        this.arenaLeft = arenaLeft;
        this.homeX = arenaLeft + Screen.WIDTH / 2.0;
        centerX = homeX;
        centerY = 210;
    }

    @Override
    void update(double dt, World world) {
        if (finished) return;
        if (!started) {
            double hx = world.hero().x;
            if (hx < arenaLeft + 40 || hx > arenaLeft + Screen.WIDTH) return;
            started = true;
            world.lockCamera(arenaLeft);
            world.announce("Mini-boss: MA TRẬN 3×3!");
            world.playMusic(Audio.Song.BOSS);
            for (int r = 0; r < 3; r++)
                for (int c = 0; c < 3; c++) {
                    Tile t = new Tile(this, r, c);
                    tiles.add(t);
                    world.addEntity(t);
                }
        }
        time += dt;
        centerX = homeX + Math.sin(time * 0.5) * 170;
        centerY = 205 + Math.sin(time * 1.1) * 24;
        for (Tile t : tiles) {
            if (!t.dropping) {
                t.x = centerX + (t.col - 1) * SPACING;
                t.y = centerY + (t.row - 1) * SPACING;
            }
        }
        tiles.removeIf(t -> t.dead);
        if (tiles.isEmpty()) {
            finished = true;
            dead = true;
            world.unlockCamera();
            world.gainCards(2);
            world.playMusic(world.level().music);
            world.positivePoint(Math.max(arenaLeft + 80, Math.min(arenaLeft + Screen.WIDTH - 80, centerX)));
            world.effect(Effect.Kind.BIG_BOOM, centerX, centerY);
            return;
        }

        if (ringWindup > 0) {
            ringWindup -= dt;
            if (ringWindup <= 0) fireRing(world);
            return;
        }
        attackTimer -= dt;
        if (attackTimer <= 0) {
            int alive = (int) tiles.stream().filter(t -> !t.dropping).count();
            switch (attackIndex++ % 3) {
                case 0 -> rowFire(world);
                case 1 -> { if (drops < 3 && alive > 2) columnDrop(); else rowFire(world); }
                case 2 -> ringWindup = 0.6;
            }
            attackTimer = 1.3 + alive / 9.0 * 0.9;   // faster as tiles fall
        }
    }

    private void rowFire(World world) {
        int row = random.nextInt(3);
        List<Tile> shooters = new ArrayList<>();
        for (Tile t : tiles) if (t.row == row && !t.dropping) shooters.add(t);
        if (shooters.isEmpty()) for (Tile t : tiles) if (!t.dropping) { shooters.add(t); break; }
        int pink = random.nextInt(Math.max(1, shooters.size()));
        Hero h = world.hero();
        for (int i = 0; i < shooters.size(); i++) {
            Tile t = shooters.get(i);
            double a = Math.atan2(h.bodyCenterY() - t.y, h.x - t.x);
            world.addEntity(new NumberShot(t.x, t.y, Math.cos(a) * 260, Math.sin(a) * 260, t.value, i == pink));
            t.flash = 0.15;
        }
    }

    private void columnDrop() {
        Tile lowest = null;
        for (int tries = 0; tries < 3 && lowest == null; tries++) {
            int col = random.nextInt(3);
            for (Tile t : tiles)
                if (!t.dropping && t.col == col && (lowest == null || t.row > lowest.row)) lowest = t;
        }
        if (lowest == null) return;
        lowest.dropping = true;
        drops++;
    }

    private void fireRing(World world) {
        int n = 10, pink = random.nextInt(n);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + time;
            world.addEntity(new NumberShot(centerX, centerY, Math.cos(a) * 200, Math.sin(a) * 200,
                VALUES[i % 3][(i / 3) % 3], i == pink));
        }
        for (Tile t : tiles) t.flash = 0.2;
    }

    boolean started() {
        return started;
    }

    @Override
    void render(Graphics2D g, double cameraX, double clock) {
        if (!started || finished || tiles.isEmpty()) return;
        // Big square brackets around the matrix.
        int l = (int) Math.round(centerX - SPACING * 1.5 - 22 - cameraX), r = (int) Math.round(centerX + SPACING * 1.5 + 22 - cameraX);
        int t = (int) Math.round(centerY - SPACING * 1.5 - 8), b = (int) Math.round(centerY + SPACING * 1.5 + 8);
        int c = ringWindup > 0 && (int) (ringWindup * 20) % 2 == 0 ? 0xFFFFFF : 0xF3C309;
        for (int side = 0; side < 2; side++) {
            int x = side == 0 ? l : r - 10;
            g.setColor(new Color(Enemies.OUTLINE));
            g.fillRect(x - 2, t - 2, 14, b - t + 4);
            g.setColor(new Color(c));
            g.fillRect(x, t, 10, b - t);
            int lip = side == 0 ? x : x - 18;
            g.setColor(new Color(Enemies.OUTLINE));
            g.fillRect(lip - 2, t - 2, 32, 14);
            g.fillRect(lip - 2, b - 12, 32, 14);
            g.setColor(new Color(c));
            g.fillRect(lip, t, 28, 10);
            g.fillRect(lip, b - 10, 28, 10);
        }
    }

    // One number of the matrix
    static final class Tile extends Entity {
        final MatrixBoss owner;
        final int row, col, value;
        boolean dropping;
        double vy;
        double flash;

        Tile(MatrixBoss owner, int row, int col) {
            super(owner.centerX, owner.centerY, 26, 26);
            bossPart = true;
            this.owner = owner;
            this.row = row;
            this.col = col;
            this.value = VALUES[row][col];
            shootable = true;
            harmful = true;
            health = TILE_HEALTH;
        }

        @Override
        void update(double dt, World world) {
            super.update(dt, world);
            flash = Math.max(0, flash - dt);
            if (dropping) {
                vy = Math.min(1200, vy + 2200 * dt);
                y += vy * dt;
                if (y + halfHeight >= Level.GROUND_Y) {
                    // Lands, cracks open, and a zero rolls out.
                    dead = true;
                    world.effect(Effect.Kind.BOOM, x, Level.GROUND_Y - 20);
                    Enemies.ZeroRoller zero = new Enemies.ZeroRoller(x, Level.GROUND_Y);
                    world.addEntity(zero);
                }
            }
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(Enemies.OUTLINE));
            g.fillRect(cx - 28, cy - 28, 56, 56);
            int face = flashing() || flash > 0 ? 0xFFFFFF : (dropping ? 0xF2B8A0 : 0xF4EBD0);
            g.setColor(new Color(face));
            g.fillRect(cx - 25, cy - 25, 50, 50);
            g.setColor(new Color(0xD8CBA6));
            g.fillRect(cx - 25, cy + 19, 50, 6);
            // Cracks as it loses health.
            double hurt = 1 - health / TILE_HEALTH;
            g.setColor(new Color(0x8C7B5A));
            if (hurt > 0.33) g.fillRect(cx - 18, cy - 20, 3, 14);
            if (hurt > 0.66) g.fillRect(cx + 10, cy + 4, 12, 3);
            Fonts.outlined(g, String.valueOf(value), Fonts.f36, cx, cy - 4, 0xCD1628, Enemies.OUTLINE);
        }
    }

    // A digit fired by the matrix
    static final class NumberShot extends Entity {
        private final double vx, vy;
        private final int value;
        private double life = 5;

        NumberShot(double x, double y, double vx, double vy, int value, boolean pink) {
            super(x, y, 11, 13);
            this.vx = vx;
            this.vy = vy;
            this.value = value;
            harmful = true;
            erasable = true;
            parryable = pink;
        }

        @Override
        void update(double dt, World world) {
            x += vx * dt;
            y += vy * dt;
            life -= dt;
            if (life <= 0 || y > Screen.HEIGHT + 40 || y < -60) dead = true;
        }

        @Override
        void render(Graphics2D g, double cameraX, double clock) {
            int cx = (int) Math.round(x - cameraX), cy = (int) Math.round(y);
            g.setColor(new Color(parryable ? 0xFF5FA8 : 0xF3C309));
            g.fillOval(cx - 15, cy - 15, 30, 30);
            Fonts.outlined(g, String.valueOf(value), Fonts.f24, cx, cy - 2,
                parryable ? 0xFFFFFF : 0xCD1628, Enemies.OUTLINE);
        }
    }
}
