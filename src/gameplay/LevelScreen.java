import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.awt.image.IndexColorModel;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

// A playable side-scrolling level
final class LevelScreen implements Screen, World {
    private static final double HERO_SCALE = RunAim.SCALE;
    private static final double HERO_FLOOR_Y = RunAim.FLOOR;
    private static final double HERO_BODY_CENTER_Y = 63.5;
    private static final double CAMERA_LEAD = 0.40;
    private static final double PARRY_REACH = 24;

    private final GameAssets assets;
    private final Level level;
    private final CampusArt.Layers art;
    private final Hero hero;
    private final Font hudFont;
    private final Font hudBigFont;
    private final Set<Level.Coin> collected = new HashSet<>();
    private final List<Entity> entities = new ArrayList<>();
    private final List<Entity> spawned = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    private final List<Effect> effects = new ArrayList<>();
    private final Supplier<Double> fps;
    private BufferedImage world;
    private double cameraX;
    private int checkpointsReached;
    private double toastTime;
    private String toast = "";
    private double weaponBanner;
    private double clock;
    private boolean debug;
    private Runnable onFinish = () -> { };
    private double lockLeft = Double.NaN;
    private int deaths;
    private boolean easy;
    // Bosses and mini-bosses run slower and take more damage on Thường.
    private static final double EASY_TEMPO = 0.85, EASY_DAMAGE = 1.2;
    private String bannerText = "";
    private double bannerTime;
    private double bannerLength = 1;
    private boolean walkingOut;
    private final List<Double> positivePoints = new ArrayList<>();
    private final Set<Double> claimedPoints = new HashSet<>();
    private static final double DEATH_SECONDS = 2.2;
    // Floating words over the hero ("TRÚNG TỦ!", "LỆCH TỦ!")
    private record FloatText(String text, int rgb, double x, double y, double[] age) {}
    private final List<FloatText> floatTexts = new ArrayList<>();
    private boolean farmShown;
    private int luckSeen;
    private boolean expelled;
    private int expelIndex;
    private double expelClock;
    private static final String[] EXPEL_ITEMS = {"Thi lại từ đầu", "Về menu"};
    private double dyingTime = -1;
    private double deathX, deathY;
    // In thầy GOAT's room there is no road to measure: how much of his health was taken off instead (-1 elsewhere).
    private double deathBossDone = -1;
    private final java.util.Map<BufferedImage, BufferedImage> ghosts = new java.util.HashMap<>();
    private boolean completed;
    private final Controls walkRight = new Controls();
    {
        walkRight.keyPressed(KeyEvent.VK_RIGHT);
    }
    private boolean finished;
    private LevelHooks hooks = LevelHooks.NONE;
    private final Set<Integer> takenBefore = new HashSet<>();
    private boolean musicStarted;
    private boolean shotSoundThisTick, hitSoundThisTick;
    private double elapsed;
    private int parries;
    private boolean paused;
    private int pauseIndex;
    private boolean pauseKeys;
    private static final String[] PAUSE_ITEMS = {"Tiếp tục", "Chơi lại", "Bảng phím", "Về menu"};
    private Controls keyNames = new Controls();

    LevelScreen(GameAssets assets, Level level, Supplier<Double> fps) {
        this(assets, level, Loadout.starter(), fps);
    }

    LevelScreen(GameAssets assets, Level level, Loadout loadout, Supplier<Double> fps) {
        this.assets = assets;
        this.level = level;
        this.fps = fps;
        this.art = switch (level.theme) {
            case LECTURE_HALL -> LectureHallArt.build(level, assets);
            case GOAT_OFFICE -> GoatRoom.art(level, assets);
            default -> CampusArt.build(level, assets);
        };
        this.hero = new Hero(level.startX, assets);
        hero.setLoadout(loadout);
        this.hudFont = assets.pixelFont.deriveFont(12f);
        this.hudBigFont = assets.pixelFont.deriveFont(24f);
        TutorialProps.font = hudFont;
        Fonts.init(assets);
        entities.addAll(level.spawner.apply(level.startX));
        cameraX = clampCamera(hero.x - Screen.WIDTH * CAMERA_LEAD);
    }

    void setOnFinish(Runnable onFinish) {
        this.onFinish = onFinish;
    }

    void setHooks(LevelHooks hooks, java.util.Collection<Integer> coinsAlreadyTaken, Controls keyNames) {
        this.hooks = hooks;
        this.takenBefore.addAll(coinsAlreadyTaken);
        this.keyNames = keyNames;
    }

    LevelHooks.Result result() {
        return new LevelHooks.Result(elapsed, hero.health(), hero.maxHealth(), parries, hero.cardsUsed(), deaths,
            easy, takenBefore.size() + collected.size(), level.coins.size());
    }

    boolean paused() {
        return paused;
    }

    @Override public Hero hero() { return hero; }
    @Override public List<Entity> entities() { return entities; }
    @Override public void addEntity(Entity entity) { spawned.add(entity); }
    @Override
    public void addShot(Shot shot) {
        shots.add(shot);
        if (!shotSoundThisTick && !shot.special) {
            shotSoundThisTick = true;
            hooks.sound(Audio.Sfx.SHOOT);
        }
    }

    @Override public void gainCards(double cards) { hero.gainCards(cards); }

    @Override
    public void effect(Effect.Kind kind, double x, double y) {
        effects.add(new Effect(kind, x, y));
        switch (kind) {
            case HIT -> { if (!hitSoundThisTick) { hitSoundThisTick = true; hooks.sound(Audio.Sfx.HIT); } }
            case BOOM, BIG_BOOM, SHATTER -> hooks.sound(Audio.Sfx.EXPLODE);
            default -> { }
        }
    }

    @Override public void playMusic(Audio.Song song) { hooks.music(song); }
    @Override public double clock() { return clock; }
    @Override public boolean tutorial() { return level.practice; }
    @Override public Level level() { return level; }
    @Override public double cameraX() { return cameraX; }
    @Override public void lockCamera(double left) { lockLeft = left; }
    @Override public void unlockCamera() { lockLeft = Double.NaN; }
    @Override public void announce(String text) { showToast(text); }
    @Override public void banner(String text, double seconds) { bannerText = text; bannerTime = seconds; bannerLength = seconds; }
    @Override public boolean easy() { return easy; }

    @Override
    public void bossDefeated() {
        lockLeft = Double.NaN;
        walkingOut = true;
        hooks.stopMusic();
        hooks.sound(Audio.Sfx.VICTORY);
        shots.clear();
        for (Entity e : entities) if (e.harmful) e.dead = true;
    }

    @Override
    public void finishLevel() {
        if (completed) return;
        completed = true;
        hooks.stopMusic();
        onFinish.run();
        hooks.finished(result());
    }

    @Override
    public void positivePoint(double x) {
        // The board appears (and becomes the respawn point) now; the heart comes only on touching it.
        positivePoints.add(x);
        showToast("Điểm tích cực! Chạm vào bảng để hồi 1 tim");
        effect(Effect.Kind.PARRY, x, Level.GROUND_Y - 120);
    }

    private void touchPositivePoints() {
        for (double px : positivePoints) {
            if (claimedPoints.contains(px) || Math.abs(hero.x - px) > 50 || hero.y < Level.GROUND_Y - 160) continue;
            claimedPoints.add(px);
            boolean healed = hero.health() < hero.maxHealth();
            hero.heal(1);
            showToast(healed ? "Điểm tích cực: +1 tim" : "Điểm tích cực (tim đã đầy)");
            hooks.sound(Audio.Sfx.CHECKPOINT);
            effect(Effect.Kind.PARRY, hero.x, hero.y - 100);
        }
    }

    private double bossTempo() {
        return easy ? EASY_TEMPO : 1;
    }

    private double bossDamage() {
        return easy ? EASY_DAMAGE : 1;
    }

    void setEasy(boolean easy) {
        this.easy = easy;
    }

    @Override
    public void update(double dt, Controls controls) {
        clock += dt;
        toastTime = Math.max(0, toastTime - dt);
        weaponBanner = Math.max(0, weaponBanner - dt);
        bannerTime = Math.max(0, bannerTime - dt);
        shotSoundThisTick = false;
        hitSoundThisTick = false;
        if (!musicStarted) {
            musicStarted = true;
            hooks.music(level.music);
        }
        if (completed) {
            return;
        }
        if (paused) {
            clock -= dt;          // the world stands still
            updatePause(controls);
            return;
        }
        if (expelled) {
            updateExpelled(dt, controls);
            return;
        }
        if (controls.pressed(Controls.Action.PAUSE) && dyingTime < 0 && !walkingOut) {
            controls.consume(Controls.Action.PAUSE);
            paused = true;
            pauseIndex = 0;
            pauseKeys = false;
            hooks.sound(Audio.Sfx.MENU_SELECT);
            return;
        }
        elapsed += dt;
        if (dyingTime >= 0) {
            // The world keeps moving while the ghost rises; the hero takes no input or hits.
            dyingTime += dt;
            for (Entity e : entities) e.update(e.boss ? dt * bossTempo() : dt, this);
            entities.addAll(spawned);
            spawned.clear();
            for (Entity e : entities) if (e.dead) e.removed(this);
            entities.removeIf(e -> e.dead);
            for (Effect fx : effects) fx.age += dt;
            effects.removeIf(fx -> fx.done());
            if (dyingTime >= DEATH_SECONDS) {
                if (deaths > respawns() && hero.loadout().passive() == Passive.QUAN_HE && level.connectionsRoute
                        && hooks.callDad()) {
                    completed = true;          // the app takes over: phone call, then thầy GOAT
                    return;
                }
                if (deaths > respawns()) {
                    expelled = true;           // stays on the death scene behind the decree
                    expelIndex = 0;
                    expelClock = 0;
                } else {
                    dyingTime = -1;
                    restartFromCheckpoint();
                }
            }
            return;
        }
        if (walkingOut) {
            // After the boss: the hero strolls out to the exit on her own.
            controls = walkRight;
            if (hero.x >= level.exitX) {
                completed = true;
                onFinish.run();
                hooks.finished(result());
                return;
            }
        }

        double[] bounds = heroBounds();
        double cardsBefore = hero.cards();
        hero.update(dt, controls, level, bounds[0], bounds[1], this);
        if (hero.swappedThisTick()) weaponBanner = 1.2;
        if (hero.doubleJumpedThisTick()) effect(Effect.Kind.SPARK_OFF, hero.x, hero.y);
        if (hero.jumpedThisTick() || hero.doubleJumpedThisTick()) hooks.sound(Audio.Sfx.JUMP);
        if (hero.dashedThisTick()) hooks.sound(Audio.Sfx.DASH);
        if (hero.specialThisTick()) hooks.sound(Audio.Sfx.SPECIAL);
        if (hero.fellThisTick()) {
            hero.hurt(!level.practice);
        }
        // Wind on the roof (Màn 3) pushes the hero, less when her feet are planted.
        double wind = level.windAt(hero.x);
        if (wind != 0 && hero.dashing() == false) hero.nudge(wind * dt * (hero.grounded() ? 0.45 : 1));

        for (Entity e : entities) e.update(e.boss ? dt * bossTempo() : dt, this);
        entities.addAll(spawned);
        spawned.clear();
        for (Shot s : shots) s.update(dt, this);
        resolveShots();
        resolveHeroContacts();
        if (hero.parriedThisTick()) {
            parries++;
            hooks.sound(Audio.Sfx.PARRY);
        }
        if (hero.hurtThisTick()) hooks.sound(Audio.Sfx.HURT);
        if (hero.luckSerial() != luckSeen) {
            luckSeen = hero.luckSerial();
            Hero.Luck luck = hero.luck();
            String text = luck == Hero.Luck.TRUNG_TU ? "TRÚNG TỦ!" : luck == Hero.Luck.LECH_TU ? "LỆCH TỦ!" : "NGỦ QUÊN! x2";
            floatTexts.add(new FloatText(text, luck == Hero.Luck.TRUNG_TU ? 0x7CFF8A : 0xFF5A5A, hero.x, hero.y - 110, new double[1]));
            if (luck == Hero.Luck.TRUNG_TU) hooks.sound(Audio.Sfx.PARRY);
        }
        for (FloatText ft : floatTexts) ft.age()[0] += dt;
        floatTexts.removeIf(ft -> ft.age()[0] > 1.1);
        if (hero.cards() > cardsBefore + 0.99) effect(Effect.Kind.CARD, hero.x, hero.y - 110);
        for (Entity e : entities) if (e.dead) e.removed(this);
        entities.removeIf(e -> e.dead);
        shots.removeIf(s -> s.dead);
        effects.removeIf(fx -> fx.done());
        for (Effect fx : effects) fx.age += dt;

        if (hero.health() == 0 && dyingTime < 0) {
            // Out of hearts: kneel, burst, a ghost floats up, then back to the last checkpoint.
            dyingTime = 0;
            deathX = hero.x;
            deathBossDone = -1;
            if (!level.connectionsRoute) for (Entity e : entities) if (e instanceof GoatBoss boss) deathBossDone = boss.damageDone();
            deathY = hero.y;
            effect(Effect.Kind.SHATTER, hero.x, hero.bodyCenterY());
            deaths++;
            banner(deathTitle(deaths), DEATH_SECONDS);
            // A warning is one ring of the school bell; expulsion gets the sad jingle.
            hooks.sound(deaths > respawns() ? Audio.Sfx.DEATH : Audio.Sfx.BELL);
        }
        updateCamera(dt);
        updateWeather(dt);
        if (hero.health() > 0) touchPositivePoints();
        for (int i = checkpointsReached; i < level.checkpoints.size(); i++) {
            if (hero.x >= level.checkpoints.get(i).x()) {
                checkpointsReached = i + 1;
                boolean healed = hero.health() < hero.maxHealth();
                hero.heal(1);
                if (healed) effect(Effect.Kind.PARRY, hero.x, hero.y - 100);
                showToast("Đã điểm danh! (" + checkpointsReached + "/" + level.checkpoints.size() + ")"
                    + (healed ? "  +1 tim" : ""));
                hooks.sound(Audio.Sfx.CHECKPOINT);
            }
        }
        for (int i = 0; i < level.coins.size(); i++) {
            Level.Coin coin = level.coins.get(i);
            if (!coinVisible(i)) continue;
            if (Math.abs(coin.x() - hero.x) < 26 && Math.abs(coin.y() - hero.bodyCenterY()) < hero.height() / 2 + 12) {
                collected.add(coin);
                hooks.coinTaken(i);
                hooks.sound(Audio.Sfx.COIN);
                showToast("+1 Điểm cộng (" + coinsTotal() + "/" + level.coins.size() + ")");
            }
        }
        debugKeys(controls);
    }

    private boolean coinVisible(int index) {
        return !takenBefore.contains(index) && !collected.contains(level.coins.get(index));
    }

    private int coinsTotal() {
        return takenBefore.size() + collected.size();
    }

    private void updatePause(Controls controls) {
        if (pauseKeys) {
            if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.JUMP)
                    || controls.pressed(Controls.Action.CONFIRM) || controls.pressed(Controls.Action.BACK)) {
                pauseKeys = false;
                hooks.sound(Audio.Sfx.MENU_MOVE);
            }
            return;
        }
        if (controls.pressed(Controls.Action.PAUSE) || controls.pressed(Controls.Action.BACK)) {
            paused = false;
            return;
        }
        if (controls.pressed(Controls.Action.UP)) { pauseIndex = (pauseIndex + 3) % 4; hooks.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.DOWN)) { pauseIndex = (pauseIndex + 1) % 4; hooks.sound(Audio.Sfx.MENU_MOVE); }
        if (controls.pressed(Controls.Action.JUMP) || controls.pressed(Controls.Action.CONFIRM)) {
            hooks.sound(Audio.Sfx.MENU_SELECT);
            switch (pauseIndex) {
                case 0 -> paused = false;
                case 1 -> hooks.restart();
                case 2 -> pauseKeys = true;
                default -> hooks.quitToMenu();
            }
        }
    }

    private double[] heroBounds() {
        double min = cameraX, max = cameraX + Screen.WIDTH;
        for (Entity e : entities) {
            if (!e.solid || e.dead) continue;
            // Only things at the hero's height block her (an elevator wall on another tier does not).
            if (Math.abs(hero.bodyCenterY() - e.y) >= e.halfHeight + hero.height() / 2) continue;
            if (e.x > hero.x) max = Math.min(max, e.x - e.halfWidth);
            else min = Math.max(min, e.x + e.halfWidth);
        }
        return new double[]{min, max};
    }

    private void resolveShots() {
        for (Shot s : shots) {
            if (s.dead) continue;
            for (Entity e : entities) {
                if (s.dead) break;
                if (!e.shootable || e.dead || !e.overlapsCircle(s.x, s.y, s.radius)) continue;
                if (!s.canHit(e, clock)) continue;
                s.markHit(e, clock);
                if (e.specialOnly && !s.special) {
                    effect(Effect.Kind.SPARK_OFF, s.x, s.y);
                    s.dead = true;
                    continue;
                }
                double damage = s.contactDamage();
                e.damage(e.bossPart ? damage * bossDamage() : damage, this);
                if (!s.special) hero.gainCards(damage / Shot.DAMAGE_PER_CARD);
                effect(Effect.Kind.HIT, s.x, s.y);
                s.onHit(this, e);
            }
        }
    }

    private void resolveHeroContacts() {
        double cy = hero.bodyCenterY(), hh = hero.height() / 2;
        // Parries first, over every entity: a parry this tick means no damage this tick,
        // whatever order the things touching the hero are listed in.
        boolean parried = false;
        for (Entity e : entities) {
            if (e.dead || !hero.canParry()) continue;
            boolean pink = e.parryable || hero.parriesBullets() && e.erasable && e.harmful;
            // Parrying is forgiving: a box well larger than the body.
            if (pink && e.overlaps(hero.x, cy, Hero.HALF_WIDTH + PARRY_REACH, hh + PARRY_REACH)) {
                hero.parrySucceeded();
                effect(Effect.Kind.PARRY, e.x, e.y);
                e.parried(this);
                parried = true;
                break;
            }
        }
        for (Entity e : entities) {
            if (e.dead || parried) continue;
            if (!e.overlaps(hero.x, cy, Hero.HALF_WIDTH, hh)) continue;
            if (e.harmful && hero.vulnerable()) {
                hero.hurt(!level.practice);
                effect(Effect.Kind.HIT, hero.x, cy);
            }
        }
        if (level.practice) {
            for (Entity e : entities) {
                if (e instanceof TutorialProps.ExitDoor door && !finished
                        && Math.abs(hero.x - door.x) < door.halfWidth && hero.grounded()) {
                    finished = true;
                    onFinish.run();
                }
            }
        }
    }

    private void updateExpelled(double dt, Controls controls) {
        expelClock += dt;
        dyingTime = Math.min(DEATH_SECONDS - 0.01, dyingTime + dt);
        for (Effect fx : effects) fx.age += dt;
        effects.removeIf(fx -> fx.done());
        if (expelClock < 0.8) return;          // let the decree land before taking input
        if ((controls.pressed(Controls.Action.UP) || controls.pressed(Controls.Action.DOWN)) && (!withdrawal() || farmShown)) {
            expelIndex = 1 - expelIndex;
            hooks.sound(Audio.Sfx.MENU_MOVE);
        }
        if (controls.pressed(Controls.Action.JUMP) || controls.pressed(Controls.Action.CONFIRM)) {
            hooks.sound(Audio.Sfx.MENU_SELECT);
            if (withdrawal() && !farmShown) {
                // The letter is signed; the trip home comes before the menu.
                farmShown = true;
                hooks.farmComic();
                return;
            }
            if (expelIndex == 0) hooks.restart();
            else hooks.quitToMenu();
        }
    }

    private boolean withdrawal() {
        return hero.loadout().passive() == Passive.HS_NGHEO && level.connectionsRoute;
    }

    int respawns() {
        return level.respawnsOverride >= 0 ? level.respawnsOverride : hero.loadout().passive().respawns();
    }

    private String deathTitle(int n) {
        if (n > respawns()) return withdrawal() ? "THÔI HỌC..." : "ĐUỔI HỌC!";
        return switch (hero.loadout().passive()) {
            case NAM_DAU -> n == 1 ? "TRƯỢT 7 TÍN" : "CẢNH CÁO MỨC " + (n - 1);
            case HS_NGHEO -> "CẢNH CÁO";
            default -> "CẢNH CÁO MỨC " + n;
        };
    }

    private void restartFromCheckpoint() {
        hero.respawn(respawnX());
        lockLeft = Double.NaN;
        cameraX = clampCamera(hero.x - Screen.WIDTH * CAMERA_LEAD);
        shots.clear();
        for (Entity e : entities) e.removed(this);
        entities.clear();
        spawned.clear();
        level.platforms.removeIf(p -> p.kind() == Level.PlatformKind.TEMPORARY);
        entities.addAll(level.spawner.apply(respawnX()));
        String title = deathTitle(deaths);
        showToast(title.charAt(0) + title.substring(1).toLowerCase() + " · hồi sinh tại "
            + (checkpointsReached == 0 ? "đầu màn" : "Điểm danh " + checkpointsReached));
    }

    private double respawnX() {
        double x = checkpointsReached == 0 ? level.startX : level.checkpoints.get(checkpointsReached - 1).x() + 40;
        for (double p : positivePoints) x = Math.max(x, p);
        return x;
    }

    private void updateCamera(double dt) {
        if (!Double.isNaN(lockLeft)) {
            // Glide onto the arena, then hold still.
            cameraX += (lockLeft - cameraX) * Math.min(1, dt * 6);
            if (Math.abs(lockLeft - cameraX) < 0.5) cameraX = lockLeft;
            return;
        }
        double target = clampCamera(hero.x - Screen.WIDTH * CAMERA_LEAD + hero.facing() * 40);
        cameraX += (target - cameraX) * Math.min(1, dt * 5);
        cameraX = clampCamera(cameraX);
        // Never let the hero leave the screen while the camera catches up.
        cameraX = Math.max(cameraX, hero.x + Hero.HALF_WIDTH - Screen.WIDTH + 80);
        cameraX = Math.min(cameraX, hero.x - Hero.HALF_WIDTH - 80);
        cameraX = clampCamera(cameraX);
    }

    private double clampCamera(double x) {
        return Math.max(0, Math.min(level.width - Screen.WIDTH, x));
    }

    private void showToast(String text) {
        toast = text;
        toastTime = 2.4;
    }

    private void debugKeys(Controls controls) {
        for (int i = 0; i < level.zones.size() && i < 9; i++) {
            if (controls.pressedKey(KeyEvent.VK_1 + i)) {
                teleport(level.zones.get(i).left() + 120);
                showToast(level.zones.get(i).name());
            }
        }
        if (controls.pressedKey(KeyEvent.VK_F3)) debug = !debug;
    }

    @Override
    public void render(Graphics2D g) {
        drawWorld(g);
        if (level.night) drawLampGlow(g);
        drawCheckpoints(g);
        drawPositivePoints(g);
        drawCoins(g);
        for (Entity e : entities) {
            if (e.x + e.halfWidth + 80 > cameraX && e.x - e.halfWidth - 80 < cameraX + Screen.WIDTH) {
                e.render(g, cameraX, clock);
            }
        }
        drawParryHints(g);
        drawHero(g);
        for (Shot s : shots) s.render(g, cameraX);
        for (Effect fx : effects) fx.render(g, cameraX);
        drawForeground(g);
        drawDarkness(g);
        if (level.rain) drawRain(g);
        drawHud(g);
    }

    private double darkness;
    private double darkLightX, darkLightY;

    @Override
    public void setDarkness(double amount, double lightX, double lightY) {
        darkness = amount;
        darkLightX = lightX;
        darkLightY = lightY;
    }

    private static final int DARK = 0x05060C, HERO_LIGHT = 200, SPOT_LIGHT = 100;

    private static final int DARK_CELL = 2;
    private static final int[][] BAYER = {{0, 8, 2, 10}, {12, 4, 14, 6}, {3, 11, 1, 9}, {15, 7, 13, 5}};
    private java.awt.image.BufferedImage darkMask;
    private byte[] darkPixels;
    private final double[] darkRadiusSquared = new double[16];

    // Dark everywhere except a pool of light round the hero and one round the light source.
    // Each 2x2 cell is either solid dark or clear, dithered at the edges of the light: blending a
    // see-through layer over the whole screen is slow when Java draws without the GPU.
    private void drawDarkness(Graphics2D g) {
        if (darkness <= 0) return;
        double amount = darkness >= 0.85 ? 1 : darkness;
        double hx = hero.x - cameraX, hy = hero.bodyCenterY(), lx = darkLightX - cameraX, ly = darkLightY;
        int w = Screen.WIDTH / DARK_CELL, h = Screen.HEIGHT / DARK_CELL;
        if (darkMask == null) {
            int[] palette = {0, 0xFF000000 | DARK};
            IndexColorModel colors = new IndexColorModel(8, palette.length, palette, 0, true, 0,
                java.awt.image.DataBuffer.TYPE_BYTE);
            darkMask = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_INDEXED, colors);
            darkPixels = ((DataBufferByte) darkMask.getRaster().getDataBuffer()).getData();
        }
        // Solve each dither threshold for the light radius once per frame.
        for (int i = 0; i < darkRadiusSquared.length; i++) {
            double level = (i + 0.5) / (16 * amount);
            double radius = HERO_LIGHT * (0.6 + 0.4 * level);
            darkRadiusSquared[i] = level < 1 ? radius * radius : Double.POSITIVE_INFINITY;
        }
        double spotToHeroArea = (double) HERO_LIGHT * HERO_LIGHT / (SPOT_LIGHT * SPOT_LIGHT);
        for (int y = 0; y < h; y++) {
            double py = y * DARK_CELL + DARK_CELL / 2.0;
            double dyHero = py - hy, dySpot = py - ly;
            double dyHeroSquared = dyHero * dyHero, dySpotSquared = dySpot * dySpot;
            int[] thresholds = BAYER[y & 3];
            for (int x = 0; x < w; x++) {
                double px = x * DARK_CELL + DARK_CELL / 2.0;
                double dxHero = px - hx, dxSpot = px - lx;
                double threshold = darkRadiusSquared[thresholds[x & 3]];
                boolean shadow = dxHero * dxHero + dyHeroSquared > threshold
                    && (dxSpot * dxSpot + dySpotSquared) * spotToHeroArea > threshold;
                darkPixels[y * w + x] = shadow ? (byte) 1 : 0;
            }
        }
        g.drawImage(darkMask, 0, 0, Screen.WIDTH, Screen.HEIGHT, null);
    }

    private double lightning = -1;          // time since the last strike, -1 when none
    private double nextStrike = 6;
    private final java.util.Random weather = new java.util.Random(5);

    private void updateWeather(double dt) {
        if (!level.rain) return;
        nextStrike -= dt;
        if (lightning >= 0) lightning += dt;
        if (lightning > 1.2) lightning = -1;
        if (nextStrike <= 0) {
            lightning = 0;
            nextStrike = 8 + weather.nextDouble() * 8;
            hooks.sound(Audio.Sfx.THUNDER);
        }
    }

    private void drawLampGlow(Graphics2D g) {
        for (Level.Prop prop : level.props) {
            double hx, hy, r;
            if (prop.kind() == Level.PropKind.LAMP) { hx = prop.x(); hy = (CampusArt.GROUND - 96) * CampusArt.PX; r = 70; }
            else if (prop.kind() == Level.PropKind.FLOODLIGHT) { hx = prop.x(); hy = Level.HIGH_Y - 82; r = 150; }
            else continue;
            double sx = hx - cameraX;
            if (sx < -r || sx > Screen.WIDTH + r) continue;
            java.awt.RadialGradientPaint glow = new java.awt.RadialGradientPaint((float) sx, (float) hy, (float) r,
                new float[]{0f, 1f}, new Color[]{new Color(255, 226, 150, 90), new Color(255, 226, 150, 0)});
            java.awt.Paint old = g.getPaint();
            g.setPaint(glow);
            g.fillOval((int) (sx - r), (int) (hy - r), (int) (2 * r), (int) (2 * r));
            g.setPaint(old);
        }
    }

    private void drawRain(Graphics2D g) {
        g.setColor(new Color(170, 195, 235, 110));
        for (int i = 0; i < 150; i++) {
            double speed = 620 + (i * 37 % 200);
            double x0 = (i * 97.31 + clock * 140 - cameraX * 0.3) % (Screen.WIDTH + 80);
            if (x0 < 0) x0 += Screen.WIDTH + 80;
            double y0 = (i * 53.7 + clock * speed) % (Screen.HEIGHT + 40) - 20;
            g.drawLine((int) x0 - 40, (int) y0, (int) x0 - 44, (int) y0 + 14);
        }
        g.setColor(new Color(200, 220, 250, 150));
        for (int i = 0; i < 24; i++) {
            double life = (clock * 3 + i * 0.37) % 1;
            if (life > 0.25) continue;
            int x = (int) ((i * 151.3 + Math.floor(clock * 3 + i * 0.37) * 211) % Screen.WIDTH);
            int y = (int) Level.GROUND_Y + 2;
            int s = (int) (2 + life * 16);
            g.fillRect(x - s, y - (int) (life * 8), 2, 2);
            g.fillRect(x + s, y - (int) (life * 8), 2, 2);
        }
        if (lightning >= 0) {
            double a = lightning < 0.08 ? 0.75 : lightning < 0.16 ? 0.1 : lightning < 0.26 ? 0.55 : Math.max(0, 0.55 - (lightning - 0.26) * 0.6);
            if (a > 0) {
                g.setColor(new Color(235, 240, 255, (int) (a * 255 * 0.6)));
                g.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
            }
        }
    }

    private void drawWorld(Graphics2D g) {
        if (world == null) {
            world = new BufferedImage(Screen.WIDTH / CampusArt.PX + 2, CampusArt.H, BufferedImage.TYPE_INT_RGB);
        }
        double nearArt = cameraX / CampusArt.PX;
        int nearBase = (int) Math.floor(nearArt);
        Graphics2D w = world.createGraphics();
        w.drawImage(art.sky(), 0, 0, null);
        w.drawImage(art.sky(), art.sky().getWidth(), 0, null);
        // Clouds drift slowly and wrap around their strip.
        double cloudSpan = art.clouds().getWidth() - world.getWidth();
        blit(w, art.clouds(), ((cameraX * CampusArt.CLOUD_FACTOR + clock * 4) / CampusArt.PX) % cloudSpan);
        double farFactor = level.theme == Level.Theme.LECTURE_HALL ? CampusArt.FAR_FACTOR + 0.13 : CampusArt.FAR_FACTOR;
        double midFactor = level.theme == Level.Theme.LECTURE_HALL ? CampusArt.MID_FACTOR + 0.2 : CampusArt.MID_FACTOR;
        blit(w, art.far(), cameraX * farFactor / CampusArt.PX);
        blit(w, art.mid(), cameraX * midFactor / CampusArt.PX);
        w.drawImage(art.near(), -nearBase, 0, null);
        w.dispose();
        AffineTransform t = new AffineTransform();
        double renderScale = g.getTransform().getScaleX();
        t.translate(-Math.round((nearArt - nearBase) * CampusArt.PX * renderScale) / renderScale, 0);
        t.scale(CampusArt.PX, CampusArt.PX);
        g.drawImage(world, t, null);
    }

    private static void blit(Graphics2D w, BufferedImage layer, double artOffset) {
        w.drawImage(layer, -(int) Math.round(artOffset), 0, null);
    }

    private void drawForeground(Graphics2D g) {
        double left = cameraX * CampusArt.FOREGROUND_FACTOR / CampusArt.PX;
        BufferedImage fg = art.foreground();
        boolean visible = false;
        for (Level.Prop bush : level.foreground) {
            double bx = ((bush.x() - Screen.WIDTH / 2.0) * CampusArt.FOREGROUND_FACTOR + Screen.WIDTH / 2.0) / CampusArt.PX;
            if (bx > left - 120 && bx < left + Screen.WIDTH / CampusArt.PX + 120) visible = true;
        }
        if (!visible) return;
        int x0 = Math.max(0, (int) Math.floor(left));
        int x1 = Math.min(fg.getWidth(), x0 + Screen.WIDTH / CampusArt.PX + 2);
        int top = CampusArt.H - 90;
        BufferedImage strip = fg.getSubimage(x0, top, x1 - x0, CampusArt.H - top);
        AffineTransform t = new AffineTransform();
        t.translate(-Math.round((left - x0) * CampusArt.PX * 2) / 2.0, top * CampusArt.PX);
        t.scale(CampusArt.PX, CampusArt.PX);
        g.drawImage(strip, t, null);
    }

    private void drawParryHints(Graphics2D g) {
        if (!level.practice) return;
        boolean blink = (int) (clock * 5) % 2 == 0;
        for (Entity e : entities) {
            if (!e.parryable || e.dead || Math.abs(e.x - hero.x) > 170) continue;
            int cx = (int) Math.round(e.x - cameraX), top = (int) Math.round(e.y) - 58;
            String key = Controls.key(Controls.Action.JUMP);
            g.setFont(hudBigFont);
            int half = Math.max(15, g.getFontMetrics().stringWidth(key) / 2 + 6);
            g.setColor(new Color(0x14161C));
            g.fillRect(cx - half, top - 1, half * 2, 30);
            g.setColor(new Color(blink ? 0xFFFFFF : 0xFFB3D6));
            g.fillRect(cx - half + 2, top + 1, half * 2 - 4, 26);
            g.setColor(new Color(0x8E1F55));
            drawCentered(g, key, cx, top + 23);
            g.setFont(hudFont);
        }
    }

    private double sx(double worldX) {
        return worldX - cameraX;
    }

    private void drawCheckpoints(Graphics2D g) {
        g.setFont(hudFont);
        for (int i = 0; i < level.checkpoints.size(); i++) {
            Level.Checkpoint cp = level.checkpoints.get(i);
            double x = sx(cp.x());
            if (x < -80 || x > Screen.WIDTH + 80) continue;
            boolean on = i < checkpointsReached;
            int bx = (int) Math.round(x) / 2 * 2, top = (int) Level.GROUND_Y - 96;
            g.setColor(new Color(0x2F4A3C));
            g.fillRect(bx - 30, top + 30, 4, 66);
            g.fillRect(bx + 26, top + 30, 4, 66);
            g.setColor(new Color(on ? 0x2E6B3C : 0x3A3F45));
            g.fillRect(bx - 36, top, 72, 40);
            g.setColor(new Color(on ? 0x4FB060 : 0x5C636C));
            g.fillRect(bx - 32, top + 4, 64, 32);
            g.setColor(new Color(0xF4F1E6));
            drawCentered(g, "ĐIỂM", bx, top + 18);
            drawCentered(g, "DANH " + (i + 1), bx, top + 32);
            g.setColor(new Color(on ? 0x9CFF8A : 0xD9413A));
            g.fillRect(bx - 4, top - 8, 8, 8);
        }
    }

    private void drawPositivePoints(Graphics2D g) {
        g.setFont(hudFont);
        for (double px : positivePoints) {
            double x = sx(px);
            if (x < -90 || x > Screen.WIDTH + 90) continue;
            int bx = (int) Math.round(x) / 2 * 2, top = (int) Level.GROUND_Y - 104;
            g.setColor(new Color(0x7A512F));
            g.fillRect(bx - 38, top + 34, 5, 70);
            g.fillRect(bx + 33, top + 34, 5, 70);
            g.setColor(new Color(0x9E7A0A));
            g.fillRect(bx - 50, top, 100, 44);
            g.setColor(new Color(CampusArt.HUST_YELLOW));
            g.fillRect(bx - 46, top + 4, 92, 36);
            g.setColor(new Color(CampusArt.HUST_RED));
            drawCentered(g, "ĐIỂM", bx, top + 19);
            drawCentered(g, "TÍCH CỰC", bx, top + 34);
            int sy = top - 14 + (int) Math.round(Math.sin(clock * 3) * 3);
            if (!claimedPoints.contains(px)) {
                // Unclaimed: a bobbing heart says "touch me for +1".
                heart(g, bx - 13, sy - 22, (int) (clock * 3) % 2 == 0 ? CampusArt.HUST_RED : 0xFF7A86);
            } else {
                // Claimed: a little star.
                g.fillRect(bx - 2, sy - 6, 4, 12);
                g.fillRect(bx - 6, sy - 2, 12, 4);
            }
        }
    }

    private void drawCoins(Graphics2D g) {
        for (int i = 0; i < level.coins.size(); i++) {
            Level.Coin coin = level.coins.get(i);
            if (!coinVisible(i)) continue;
            double x = sx(coin.x());
            if (x < -30 || x > Screen.WIDTH + 30) continue;
            double y = coin.y() + Math.sin(clock * 3 + coin.x()) * 4;
            double spin = Math.abs(Math.cos(clock * 2.5 + coin.x() * 0.01));
            int rx = (int) Math.max(2, Math.round(12 * spin)) / 2 * 2, r = 12;
            g.setColor(new Color(0x9E7A0A));
            g.fillOval((int) x - rx - 2, (int) y - r - 2, rx * 2 + 4, r * 2 + 4);
            g.setColor(new Color(CampusArt.HUST_YELLOW));
            g.fillOval((int) x - rx, (int) y - r, rx * 2, r * 2);
            if (spin > 0.45) {
                g.setColor(new Color(CampusArt.HUST_RED));
                g.fillRect((int) x - 2, (int) y - 7, 4, 14);
                g.fillRect((int) x - 7, (int) y - 2, 14, 4);
            }
        }
    }

    private void drawDeath(Graphics2D g) {
        double t = dyingTime;
        Composite old = g.getComposite();
        GameAssets.HeroFrame body = assets.heroFrame(0, 7);
        if (body != null && t < 0.7 && (int) (t * 14) % 2 == 0) {
            g.setComposite(AlphaComposite.SrcOver.derive((float) (1 - t / 0.7)));
            drawFrame(g, body.image(), deathX, deathY, HERO_FLOOR_Y, hero.facing());
        }
        GameAssets.HeroFrame pose = assets.heroFrame(1, 4);
        if (pose != null && t > 0.2) {
            double rise = (t - 0.2) * 120;
            double gx = deathX + Math.sin((t - 0.2) * 4) * 16;
            double gy = deathY - rise;
            float alpha = (float) (Math.min(0.85, (t - 0.2) * 3) * Math.min(1, (DEATH_SECONDS - t) * 1.5));
            g.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, alpha)));
            drawFrame(g, ghost(pose.image()), gx, gy, HERO_FLOOR_Y, hero.facing());
            // Halo.
            int hx = (int) Math.round(gx - cameraX), hy = (int) Math.round(gy - 104);
            g.setColor(new Color(CampusArt.HUST_YELLOW));
            g.drawOval(hx - 16, hy - 5, 32, 10);
            g.drawOval(hx - 15, hy - 4, 30, 8);
        }
        g.setComposite(old);
    }

    private void drawFrame(Graphics2D g, BufferedImage image, double x, double feetY, double anchorY, int facing) {
        AffineTransform t = new AffineTransform();
        t.translate(Math.round(sx(x) * 2) / 2.0, Math.round(feetY * 2) / 2.0);
        t.scale(facing * HERO_SCALE, HERO_SCALE);
        t.translate(-GameAssets.HERO_CELL_WIDTH / 2.0, -anchorY);
        g.drawImage(image, t, null);
    }

    private BufferedImage ghost(BufferedImage frame) {
        return ghosts.computeIfAbsent(frame, f -> {
            BufferedImage out = new BufferedImage(f.getWidth(), f.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < f.getHeight(); y++)
                for (int x = 0; x < f.getWidth(); x++) {
                    int argb = f.getRGB(x, y);
                    if ((argb >>> 24) == 0) continue;
                    int lum = (((argb >> 16) & 255) * 3 + ((argb >> 8) & 255) * 6 + (argb & 255)) / 10;
                    int v = 170 + lum / 3;
                    out.setRGB(x, y, 0xFF000000 | (Math.min(255, v - 20) << 16) | (Math.min(255, v) << 8) | 255);
                }
            return out;
        });
    }

    private void drawHero(Graphics2D g) {
        if (dyingTime >= 0) {
            drawDeath(g);
            return;
        }
        if (hero.invulnerable() && !hero.usingSpecial() && ((int) (hero.invulnerableTime() * 12)) % 2 == 0) return;
        int[] cell = heroCell();
        boolean airborne = !hero.grounded() && cell[0] == 8;
        boolean movingShot = hero.shootingPose() && !hero.dashing() && !hero.usingSpecial() && !hero.ducking()
            && (hero.running() || airborne);
        GameAssets.HeroFrame frame;
        boolean raisedAim = hero.aimsAboveGround() && (hero.shootingPose() || hero.locked());
        GameAssets.AimPose lowerAim = hero.lowerAimPose();
        if (lowerAim != null) {
            frame = lowerAim.frame();
        } else if (raisedAim) {
            frame = assets.raisedAimFrame(hero.raisedAimColumn(), hero.aimX() == 0, hero.recoilCel());
        } else if (movingShot && hero.running()) {
            frame = assets.sideRunFrame(cell[1]);
        } else if (movingShot) {
            int[] torso = aimTorso();
            frame = assets.shootingFrame(8, 2, torso[0], torso[1]);
        } else {
            frame = assets.heroFrame(cell[0], cell[1]);
        }
        if (frame == null) return;
        double anchorY = hero.grounded() || hero.dashing() || hero.usingSpecial()
            ? HERO_FLOOR_Y
            : (frame.top() + frame.bottom()) / 2.0 + (HERO_FLOOR_Y - HERO_BODY_CENTER_Y);
        AffineTransform t = new AffineTransform();
        if (lowerAim != null) anchorY = lowerAim.anchorY();
        t.translate(Math.round(sx(hero.x) * 2) / 2.0, Math.round(hero.y * 2) / 2.0);
        t.scale(hero.facing() * HERO_SCALE, HERO_SCALE * hero.gravity());      // upside down on a ceiling
        t.translate(-GameAssets.HERO_CELL_WIDTH / 2.0, -anchorY);
        Composite old = g.getComposite();
        g.drawImage(frame.image(), t, null);
        g.setComposite(old);
        if (movingShot || raisedAim || lowerAim != null) {
            drawMuzzleFlash(g);
        }
        if (hero.locked()) {
            // Aim marker while standing locked.
            double ax = hero.muzzleX() + hero.aimX() * 46 - cameraX, ay = hero.muzzleY() + hero.aimY() * 46;
            g.setColor(new Color(0xF3C309));
            g.fillRect((int) ax - 3, (int) ay - 3, 6, 6);
        }
    }

    private void drawMuzzleFlash(Graphics2D g) {
        if (hero.shootPoseTime() <= 0.18) return;
        double mx = sx(hero.muzzleX()), my = hero.muzzleY();
        Graphics2D flash = (Graphics2D) g.create();
        flash.translate(mx, my);
        flash.rotate(Math.atan2(hero.aimY(), hero.aimX()));
        double size = hero.recoilCel() == 0 ? 1 : 0.65;
        flash.scale(size, size);
        flash.setColor(new Color(0xFFD16A));
        flash.fillPolygon(new int[]{1, 5, 4, 9, 17, 10, 12, 6},
            new int[]{0, -2, -7, -3, -4, 1, 5, 3}, 8);
        flash.setColor(Color.WHITE);
        flash.fillPolygon(new int[]{2, 6, 11, 7}, new int[]{0, -2, -1, 2}, 4);
        flash.dispose();
    }

    // The shooting pose whose arm points the way the hero aims.
    private int[] aimTorso() {
        double up = hero.aimY() * hero.gravity();      // the sprite is flipped upside down too
        if (up < 0) return hero.aimX() == 0 ? new int[]{3, 1} : new int[]{6, 6};
        if (up > 0) return new int[]{7, 1};
        return new int[]{6, 3};
    }

    private int[] heroCell() {
        if (hero.usingSpecial()) return new int[]{6, 3};
        if (hero.dashing()) return new int[]{4, 1 + Math.min(3, (int) (hero.dashProgress() * 4))};
        double rise = hero.verticalSpeed() * hero.gravity();      // negative while moving away from the floor
        if (hero.parrying() || (hero.doubleJumpUsed() && !hero.grounded() && rise < -250)) {
            return new int[]{3, 2};   // tuck and spin
        }
        if (!hero.grounded()) return rise < -200 ? new int[]{8, 2} : new int[]{8, 3};
        if (hero.ducking()) return new int[]{0, 6};
        if (hero.running()) return new int[]{2, hero.runCel()};
        if (hero.shootingPose() || hero.locked()) {
            double up = hero.aimY() * hero.gravity();
            if (hero.aimX() == 0 && up < 0) return new int[]{3, 1};
            if (up < 0) return new int[]{6, 6};
            return new int[]{6, 3};
        }
        return new int[]{1, 4 + (int) (clock * 6.5) % 4};
    }

    private void drawHud(Graphics2D g) {
        // Bottom-left: hearts, the five "Định lý" cards and the weapon in hand.
        int baseY = Screen.HEIGHT - 52;
        g.setColor(new Color(0x14161C));
        // Many hearts (dev setting): one heart and a count instead of a row.
        boolean many = hero.maxHealth() > 8;
        int heartSlots = many ? 3 : hero.maxHealth();
        g.fillRect(14, baseY - 8, 12 + heartSlots * 30 + 6 + hero.maxCards() * 22 + 52, 50);
        if (many) {
            heart(g, 22, baseY + 2, CampusArt.HUST_RED);
            Fonts.outlined(g, hero.health() + "/" + hero.maxHealth(), Fonts.f12, 82, baseY + 14, 0xFFFFFF, 0x14161C);
        } else {
            for (int i = 0; i < hero.maxHealth(); i++) {
                heart(g, 22 + i * 30, baseY + 2, i < hero.health() ? CampusArt.HUST_RED : 0x4A3A3E);
            }
        }
        int cardsX = 28 + heartSlots * 30;
        double cards = hero.cards();
        for (int i = 0; i < hero.maxCards(); i++) {
            double fill = Math.max(0, Math.min(1, cards - i));
            int cx = cardsX + i * 22;
            g.setColor(new Color(0x3A3F45));
            g.fillRect(cx, baseY - 2, 18, 34);
            int h = (int) Math.round(30 * fill);
            g.setColor(new Color(fill >= 1 ? CampusArt.HUST_YELLOW : 0xB09130));
            g.fillRect(cx + 2, baseY + 30 - h, 14, h);
            if (fill >= 1) {
                g.setColor(new Color(CampusArt.HUST_RED));
                g.fillRect(cx + 7, baseY + 6, 4, 18);
                g.fillRect(cx + 4, baseY + 13, 10, 4);
            }
        }
        if (cards >= hero.poweredCost() && (int) (clock * 4) % 2 == 0) {
            g.setColor(Color.WHITE);
            g.drawRect(cardsX - 2, baseY - 4, hero.poweredCost() * 22, 37);
        }
        int wx = cardsX + hero.maxCards() * 22 + 6;
        g.setColor(new Color(0x2A2E36));
        g.fillRect(wx, baseY - 2, 40, 34);
        Glyphs.draw(g, hero.weapon().glyph, wx + 20, baseY + 15, 4, hero.weapon().core, hero.weapon().glow);

        // Top-left: bonus points.
        if (!level.coins.isEmpty()) {
            g.setColor(new Color(CampusArt.HUST_YELLOW));
            g.fillOval(20, 20, 18, 18);
            g.setColor(new Color(CampusArt.HUST_RED));
            g.fillRect(27, 23, 4, 12);
            g.fillRect(23, 27, 12, 4);
            g.setFont(hudBigFont);
            outlined(g, coinsTotal() + "/" + level.coins.size(), 46, 38);
        }
        if (!level.practice && respawns() > 0) drawWarnings(g, 20, 52);
        // Top-right: zone name.
        g.setFont(hudBigFont);
        Level.Zone zone = level.zoneAt(hero.x);
        if (zone != null) {
            String text = zone.name();
            outlined(g, text, Screen.WIDTH - 20 - g.getFontMetrics().stringWidth(text), 38);
        }
        if (weaponBanner > 0) {
            String text = hero.weapon().displayName + " · chiêu: " + hero.weapon().specialName;
            outlined(g, text, wx + 50, baseY + 24);
        }
        if (toastTime > 0) {
            float alpha = (float) Math.min(1, toastTime * 2);
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.SrcOver.derive(alpha));
            int w = g.getFontMetrics().stringWidth(toast) + 40;
            g.setColor(new Color(0x1B2230));
            g.fillRect(Screen.WIDTH / 2 - w / 2, 64, w, 42);
            g.setColor(new Color(CampusArt.HUST_YELLOW));
            g.fillRect(Screen.WIDTH / 2 - w / 2, 104, w, 2);
            g.setColor(Color.WHITE);
            drawCentered(g, toast, Screen.WIDTH / 2, 94);
            g.setComposite(old);
        }
        drawFloatTexts(g);
        if (expelled) {
            drawExpelled(g);
        } else {
            if (bannerTime > 0) drawBanner(g);
            if (dyingTime >= 0) drawDeathProgress(g);
        }
        if (paused) drawPause(g);
        if (completed) {
            g.setColor(new Color(0, 0, 0, 150));
            g.fillRect(0, 0, Screen.WIDTH, Screen.HEIGHT);
            Fonts.outlined(g, "HOÀN THÀNH MÀN 1!", Fonts.f36, Screen.WIDTH / 2.0, 230, CampusArt.HUST_YELLOW, 0x14161C);
            Fonts.outlined(g, "Đã ra tới cổng Parabol. Bảng điểm sẽ có ở chặng 5.", Fonts.f24,
                Screen.WIDTH / 2.0, 290, 0xFFFFFF, 0x14161C);
        }
        g.setFont(hudFont);
        String fpsText = Math.round(fps.get()) + " FPS";
        outlined(g, fpsText, Screen.WIDTH - 20 - g.getFontMetrics().stringWidth(fpsText), 54);
        if (debug) {
            outlined(g, String.format("x=%.0f  cam=%.0f  shots=%d  ents=%d",
                hero.x, cameraX, shots.size(), entities.size()), 20, 70);
        }
    }

    private void drawDeathProgress(Graphics2D g) {
        int w = 560, x = Screen.WIDTH / 2 - w / 2, y = 290;
        if (deathBossDone >= 0) {
            drawBossProgress(g, x, y, w);
            return;
        }
        double end = level.exitX > 0 ? level.arenaRight : level.width;
        double done = Math.max(0, Math.min(1, deathX / end));
        g.setColor(new Color(0x14161C));
        g.fillRect(x - 6, y - 6, w + 12, 30);
        g.setColor(new Color(0x3A3F45));
        g.fillRect(x, y, w, 18);
        g.setColor(new Color(CampusArt.HUST_RED));
        g.fillRect(x, y, (int) (w * Math.min(done, dyingTime / 0.8 * done)), 18);
        g.setColor(new Color(0xF4F1E6));
        for (Level.Checkpoint cp : level.checkpoints) {
            int cx = x + (int) (w * Math.min(1, cp.x() / end));
            g.fillRect(cx - 2, y - 4, 4, 26);
        }
        // Boss at the end of the bar.
        g.setColor(new Color(0x8B5A2B));
        g.fillRect(x + w - 10, y - 14, 30, 24);
        g.setColor(new Color(0x0E2A1E));
        g.fillRect(x + w - 6, y - 10, 22, 16);
        int hx = x + (int) (w * done);
        g.setColor(new Color(CampusArt.HUST_YELLOW));
        g.fillOval(hx - 8, y - 2, 16, 22);
        Fonts.outlined(g, (int) Math.round(done * 100) + "% chặng đường", Fonts.f24, Screen.WIDTH / 2.0, y + 44, 0xFFFFFF, 0x14161C);
        if (level.practice || deaths > respawns()) return;
        int left = respawns() - deaths;
        String note = left == 0 ? (withdrawal() ? "Thua lần nữa là phải THÔI HỌC!" : "Bị cảnh cáo lần nữa là ĐUỔI HỌC!")
            : "Còn " + left + " lần hồi sinh";
        Fonts.outlined(g, note, Fonts.f24, Screen.WIDTH / 2.0, y + 80, left == 0 ? 0xFF6A6A : CampusArt.HUST_YELLOW, 0x14161C);
    }

    // The GOAT fight: the bar fills with how much of thầy GOAT's health was taken off.
    private void drawBossProgress(Graphics2D g, int x, int y, int w) {
        double done = deathBossDone;
        g.setColor(new Color(0x14161C));
        g.fillRect(x - 6, y - 6, w + 12, 30);
        g.setColor(new Color(0x3A3F45));
        g.fillRect(x, y, w, 18);
        g.setColor(new Color(CampusArt.HUST_RED));
        g.fillRect(x, y, (int) (w * Math.min(done, dyingTime / 0.8 * done)), 18);
        g.setColor(new Color(0xF4F1E6));
        g.fillRect(x + w / 2 - 2, y - 4, 4, 26);           // half health: he tears off the suit
        Fonts.outlined(g, (int) Math.round(done * 100) + "% chặng đường", Fonts.f24, Screen.WIDTH / 2.0, y + 44, 0xFFFFFF, 0x14161C);
    }

    private void drawFloatTexts(Graphics2D g) {
        for (FloatText ft : floatTexts) {
            double age = ft.age()[0];
            Composite old = g.getComposite();
            g.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, (1.1 - age) * 3))));
            double pop = age < 0.12 ? 0.6 + age / 0.12 * 0.4 : 1;
            Graphics2D b = (Graphics2D) g.create();
            b.translate(ft.x() - cameraX, ft.y() - age * 40);
            b.scale(pop, pop);
            Fonts.outlined(b, ft.text(), Fonts.f24, 0, 0, ft.rgb(), 0x14161C);
            b.dispose();
            g.setComposite(old);
        }
    }

    private void drawWarnings(Graphics2D g, int x, int y) {
        Fonts.outlined(g, "Cảnh cáo", Fonts.f12, x + 34, y + 10, 0xFFFFFF, 0x14161C);
        for (int i = 0; i < respawns(); i++) {
            int sx = x + 76 + i * 24;
            boolean got = i < deaths;
            g.setColor(new Color(0x14161C));
            g.fillRect(sx - 2, y - 2, 22, 26);
            boolean credits = i == 0 && hero.loadout().passive() == Passive.NAM_DAU;
            g.setColor(new Color(got ? (credits ? 0xE08A1E : CampusArt.HUST_RED) : 0xF4F1E6));
            g.fillRect(sx, y, 18, 22);
            if (credits) {
                // "Năm đầu": the first slip is just 7 failed credits.
                Fonts.outlined(g, "7", Fonts.f12, sx + 9, y + 10, got ? 0xFFFFFF : 0xE08A1E, 0x14161C);
            } else if (got) {
                g.setColor(Color.WHITE);
                g.fillRect(sx + 7, y + 4, 4, 9);
                g.fillRect(sx + 7, y + 15, 4, 3);
            } else {
                g.setColor(new Color(0xB8B2A0));
                g.fillRect(sx + 3, y + 6, 12, 2);
                g.fillRect(sx + 3, y + 11, 12, 2);
                g.fillRect(sx + 3, y + 16, 8, 2);
            }
        }
    }

    private void drawExpelled(Graphics2D g) {
        double t = Math.min(1, expelClock / 0.4);
        Ui.dim(g, (float) (0.6 * t));
        Graphics2D p = (Graphics2D) g.create();
        p.translate(Screen.WIDTH / 2.0, 250 + (1 - t) * 300);
        p.rotate(-0.02);
        p.setColor(new Color(0x14161C));
        p.fillRect(-224, -194, 448, 368);
        p.setColor(new Color(0xFBF8EE));
        p.fillRect(-220, -190, 440, 360);
        boolean letter = withdrawal();
        Fonts.outlined(p, letter ? "CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM" : "ĐẠI HỌC BÁCH KHOA HÀ NỘI", Fonts.f12, 0, -168, 0x2A2D33, 0xFBF8EE);
        p.setColor(new Color(0x2A2D33));
        p.fillRect(-60, -156, 120, 2);
        if (letter) {
            // Signed by the student, no red stamp.
            Fonts.outlined(p, "ĐƠN XIN THÔI HỌC", Fonts.f24, 0, -130, 0x2A2D33, 0xFBF8EE);
            Fonts.outlined(p, "Kính gửi: Ban Giám hiệu Đại học Bách khoa Hà Nội", Fonts.f12, 0, -100, 0x2A2D33, 0xFBF8EE);
            Fonts.outlined(p, "Vì hoàn cảnh gia đình khó khăn, em xin được", Fonts.f12, 0, -74, 0x2A2D33, 0xFBF8EE);
            Fonts.outlined(p, "thôi học để về quê phụ giúp bố mẹ.", Fonts.f12, 0, -54, 0x2A2D33, 0xFBF8EE);
        } else {
            Fonts.outlined(p, "QUYẾT ĐỊNH", Fonts.f24, 0, -130, CampusArt.HUST_RED, 0xFBF8EE);
            Fonts.outlined(p, "Về việc buộc thôi học", Fonts.f12, 0, -104, 0x2A2D33, 0xFBF8EE);
            Fonts.outlined(p, level.connectionsRoute ? "Sinh viên đã nhận đủ " + respawns() + " lần cảnh cáo,"
                : "Sinh viên đã không qua được buổi gặp thầy GOAT,", Fonts.f12, 0, -74, 0x2A2D33, 0xFBF8EE);
            Fonts.outlined(p, "nay bị buộc thôi học khỏi Đại học Bách khoa Hà Nội.", Fonts.f12, 0, -54, 0x2A2D33, 0xFBF8EE);
        }
        double end = level.exitX > 0 ? level.arenaRight : level.width;
        int done = (int) Math.round(Math.max(0, Math.min(1, deathX / end)) * 100);
        String progress = deathBossDone >= 0 ? "Đã đi được " + (int) Math.round(deathBossDone * 100) + "% chặng đường."
            : "Đã đi được " + done + "% chặng đường.";
        Fonts.outlined(p, progress, Fonts.f12, 0, -34, 0x2A2D33, 0xFBF8EE);
        // Stamp lands a moment after the paper.
        double s = Math.max(0, Math.min(1, (expelClock - 0.4) / 0.2));
        if (letter && s > 0) {
            // The student's signature, scribbled in.
            p.setColor(new Color(0x23408E));
            p.setStroke(new java.awt.BasicStroke(2));
            int n = (int) (s * 12);
            for (int i = 0; i < n; i++) p.drawLine(40 + i * 9, 40 + (i % 2) * 10, 49 + i * 9, 40 + ((i + 1) % 2) * 10);
            Fonts.outlined(p, "Người làm đơn", Fonts.f12, 95, 14, 0x2A2D33, 0xFBF8EE);
        }
        if (!letter && s > 0) {
            Graphics2D st = (Graphics2D) p.create();
            st.translate(95, 22);
            st.rotate(-0.25);
            double k = 1 + (1 - s) * 1.2;
            st.scale(k, k);
            st.setColor(new Color(205, 22, 40, (int) (220 * s)));
            st.setStroke(new java.awt.BasicStroke(4));
            st.drawRect(-96, -30, 192, 60);
            st.setStroke(new java.awt.BasicStroke(2));
            st.drawRect(-88, -22, 176, 44);
            Fonts.outlined(st, "ĐUỔI HỌC", Fonts.f36, 0, 0, CampusArt.HUST_RED, 0xFBF8EE);
            st.dispose();
        }
        p.dispose();
        if (expelClock >= 0.8) {
            if (withdrawal() && !farmShown) {
                Ui.menu(g, new String[]{"Ký đơn, về quê..."}, 0, Screen.WIDTH / 2, 364, 38, clock);
            } else {
                Ui.menu(g, EXPEL_ITEMS, expelIndex, Screen.WIDTH / 2, 364, 38, clock);
            }
        }
    }

    private void drawPause(Graphics2D g) {
        Ui.dim(g, 0.55f);
        if (pauseKeys) {
            Ui.board(g, 230, 80, 500, 380);
            Fonts.outlined(g, "BẢNG PHÍM", Fonts.f24, Screen.WIDTH / 2.0, 108, Ui.GOLD, Ui.INK);
            Controls.Action[] actions = {Controls.Action.LEFT, Controls.Action.RIGHT, Controls.Action.UP, Controls.Action.DOWN,
                Controls.Action.JUMP, Controls.Action.SHOOT, Controls.Action.DASH, Controls.Action.LOCK,
                Controls.Action.SPECIAL, Controls.Action.SWAP, Controls.Action.AIM_HIGH, Controls.Action.PAUSE};
            String[] names = {"Sang trái", "Sang phải", "Ngắm lên", "Cúi / ngắm xuống", "Nhảy · nhảy đôi · parry",
                "Bắn", "Lướt", "Đứng khóa hướng", "Chiêu đặc biệt", "Đổi vũ khí", "Ngắm thẳng lên", "Tạm dừng"};
            for (int i = 0; i < actions.length; i++) {
                int y = 140 + i * 26;
                Ui.keycap(g, Ui.keyName(keyNames.keyFor(actions[i])), 280, y - 4);
                g.setFont(Fonts.f24);
                g.setColor(new Color(Ui.CHALK));
                g.drawString(names[i], 400, y + 18);
            }
            return;
        }
        Ui.board(g, 330, 130, 300, 260);
        Fonts.outlined(g, "TẠM DỪNG", Fonts.f24, Screen.WIDTH / 2.0, 160, Ui.GOLD, Ui.INK);
        Ui.menu(g, PAUSE_ITEMS, pauseIndex, Screen.WIDTH / 2, 230, 44, clock + System.nanoTime() / 1e9);
    }

    private void drawBanner(Graphics2D g) {
        double t = 1 - bannerTime / bannerLength;          // 0 → 1 over its life
        double scale = t < 0.12 ? 0.6 + t / 0.12 * 0.4 : 1;
        float alpha = (float) Math.min(1, bannerTime * 3);
        Composite old = g.getComposite();
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        Graphics2D b = (Graphics2D) g.create();
        b.translate(Screen.WIDTH / 2.0, 200);
        b.scale(scale * 2, scale * 2);
        Fonts.outlined(b, bannerText, Fonts.f36, 0, 0, CampusArt.HUST_YELLOW, 0x14161C);
        b.dispose();
        g.setComposite(old);
    }

    private void heart(Graphics2D g, int x, int y, int rgb) {
        int[][] shape = {
            {0, 1, 1, 0, 0, 0, 1, 1, 0}, {1, 1, 1, 1, 0, 1, 1, 1, 1}, {1, 1, 1, 1, 1, 1, 1, 1, 1},
            {1, 1, 1, 1, 1, 1, 1, 1, 1}, {0, 1, 1, 1, 1, 1, 1, 1, 0}, {0, 0, 1, 1, 1, 1, 1, 0, 0},
            {0, 0, 0, 1, 1, 1, 0, 0, 0}, {0, 0, 0, 0, 1, 0, 0, 0, 0}};
        g.setColor(new Color(rgb));
        for (int r = 0; r < shape.length; r++)
            for (int c = 0; c < shape[r].length; c++)
                if (shape[r][c] == 1) g.fillRect(x + c * 3, y + r * 3, 3, 3);
    }

    private void outlined(Graphics2D g, String text, int x, int y) {
        int step = Math.max(1, g.getFont().getSize() / 12);
        g.setColor(new Color(0x14161C));
        for (int dx = -step; dx <= step; dx += step)
            for (int dy = -step; dy <= step; dy += step)
                if (dx != 0 || dy != 0) g.drawString(text, x + dx, y + dy);
        g.setColor(Color.WHITE);
        g.drawString(text, x, y);
    }

    private void drawCentered(Graphics2D g, String text, int cx, int baseline) {
        g.drawString(text, cx - g.getFontMetrics().stringWidth(text) / 2, baseline);
    }

    void teleport(double x) {
        hero.respawn(x);
        lockLeft = Double.NaN;
        cameraX = clampCamera(hero.x - Screen.WIDTH * CAMERA_LEAD + hero.facing() * 40);
    }

    int deaths() { return deaths; }
    boolean expelledNow() { return expelled; }
    boolean completed() { return completed; }
    boolean walkingOut() { return walkingOut; }
    boolean cameraLocked() { return !Double.isNaN(lockLeft); }
}
