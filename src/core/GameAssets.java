import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import javax.imageio.ImageIO;

// Images and fonts loaded once
final class GameAssets {
    // One cell of the hero sheet plus where its body sits inside the 64x128 cell
    record HeroFrame(BufferedImage image, int top, int bottom) {}
    record AimPose(HeroFrame frame, double tipX, double tipY, double anchorY) {}
    private final AimPose[][][] lowerAim = loadSideDownAim();

    static final int HERO_CELL_WIDTH = 64;
    static final int HERO_CELL_HEIGHT = 128;

    private final HeroFrame[][] hero = heroFrames(load("hero/hust-p1.png"));
    final Font pixelFont = loadFont("fonts/fusion-pixel-12px-proportional-latin.ttf");
    final Font smallPixelFont = loadFont("fonts/fusion-pixel-8px-proportional-latin.ttf");

    HeroFrame heroFrame(int row, int column) {
        if (hero == null || row >= hero.length || column >= hero[row].length) {
            return null;
        }
        return hero[row][column];
    }

    private final HeroFrame[][] raisedAim = heroFrames(load("hero/raised-aim.png"));
    private final HeroFrame[][] sideRun = heroFrames(load("hero/side-run.png"));
    // Airborne shooting combines the jumping legs with the aiming torso.
    private final java.util.Map<Integer, HeroFrame> shooting = new java.util.HashMap<>();

    HeroFrame sideRunFrame(int stride) {
        return sideRun == null ? heroFrame(2, stride) : sideRun[0][stride];
    }

    // Eight columns: planted, six strides, airborne. Each direction has three recoil rows.
    private static AimPose[][][] loadSideDownAim() {
        HeroFrame[][] frames = heroFrames(load("hero/side-down-aim.png"));
        AimPose[][][] poses = new AimPose[8][3][3];
        if (frames == null) return poses;
        for (int row = 0; row < 9; row++) {
            for (int stance = 0; stance < 8; stance++) {
                HeroFrame frame = frames[row][stance];
                poses[stance][row / 3][row % 3] = registerFingertip(frame,
                    stance == 7 ? 94.5 : RunAim.FLOOR);
            }
        }
        return poses;
    }

    private static AimPose registerFingertip(HeroFrame frame, double anchorY) {
        // This highlight in the sheet marks the exact pixel where the projectile starts.
        for (int y = frame.top(); y <= frame.bottom(); y++) {
            for (int x = 0; x < HERO_CELL_WIDTH; x++) {
                if (frame.image().getRGB(x, y) == 0xffffc6a4) return new AimPose(frame, x, y, anchorY);
            }
        }
        throw new IllegalStateException("Missing fingertip in side-down-aim.png");
    }

    AimPose lowerAimPose(int stance, int direction, int recoil) {
        return lowerAim[stance][direction][recoil];
    }

    HeroFrame raisedAimFrame(int column, boolean vertical, int recoil) {
        return raisedAim == null ? null : raisedAim[(vertical ? 3 : 0) + recoil][column];
    }

    HeroFrame shootingFrame(int legRow, int legColumn, int torsoRow, int torsoColumn) {
        if (hero == null) return null;
        int key = ((legRow * 16 + legColumn) * 16 + torsoRow) * 16 + torsoColumn;
        return shooting.computeIfAbsent(key, k -> combine(hero[legRow][legColumn], hero[torsoRow][torsoColumn]));
    }

    private static boolean jacket(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255;
        return (argb >>> 24) != 0 && r > 110 && r > g + 50;
    }

    private static boolean skin(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        return (argb >>> 24) != 0 && r > 180 && g > 120 && b > 80 && r > b + 40;
    }

    // The arm's pixels below the waist: arm-coloured pixels joined to the arm at the waist line.
    private static boolean[][] armBelowWaist(BufferedImage cell, int waist) {
        boolean[][] seen = new boolean[HERO_CELL_HEIGHT][HERO_CELL_WIDTH];
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        for (int x = 0; x < HERO_CELL_WIDTH && waist > 0; x++)
            if (arm(cell.getRGB(x, waist - 1)) && waist < HERO_CELL_HEIGHT && arm(cell.getRGB(x, waist))) { seen[waist][x] = true; queue.add(new int[]{x, waist}); }
        while (!queue.isEmpty()) {
            int[] q = queue.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int nx = q[0] + d[0], ny = q[1] + d[1];
                if (nx < 0 || ny < waist || nx >= HERO_CELL_WIDTH || ny >= HERO_CELL_HEIGHT || seen[ny][nx]) continue;
                if (!arm(cell.getRGB(nx, ny))) continue;
                seen[ny][nx] = true;
                queue.add(new int[]{nx, ny});
            }
        }
        return seen;
    }

    // Sleeve, its dark red outline, or the hand.
    private static boolean arm(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        return jacket(argb) || skin(argb) || (argb >>> 24) != 0 && r > g + 20 && r > b && r <= 110;
    }

    private static boolean trousers(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        // Bluish black; the hair is a brownish black (more red than blue).
        return (argb >>> 24) != 0 && r < 50 && g < 50 && b < 60 && b >= r;
    }

    // First row, below the shoulders, where the black trousers outnumber the red jacket.
    private static int waist(BufferedImage cell) {
        int start = -1;
        for (int y = 0; y < HERO_CELL_HEIGHT && start < 0; y++)
            for (int x = 0; x < HERO_CELL_WIDTH; x++) if (jacket(cell.getRGB(x, y))) { start = y + 8; break; }
        for (int y = Math.max(0, start); y < HERO_CELL_HEIGHT; y++) {
            int red = 0, black = 0;
            for (int x = 0; x < HERO_CELL_WIDTH; x++) {
                int p = cell.getRGB(x, y);
                if (jacket(p)) red++;
                else if (trousers(p)) black++;
            }
            if (black >= 6 && black > red) return y;
        }
        return HERO_CELL_HEIGHT / 2;
    }

    // Middle of the trousers' top rows: where the hips are.
    private static double hips(BufferedImage cell, int waist) {
        double sum = 0;
        int n = 0;
        for (int y = waist; y < Math.min(HERO_CELL_HEIGHT, waist + 4); y++)
            for (int x = 0; x < HERO_CELL_WIDTH; x++) if (trousers(cell.getRGB(x, y))) { sum += x; n++; }
        return n == 0 ? HERO_CELL_WIDTH / 2.0 : sum / n;
    }

    private static HeroFrame combine(HeroFrame legs, HeroFrame torso) {
        BufferedImage low = legs.image(), high = torso.image();
        int wl = waist(low), wh = waist(high);
        int dx = (int) Math.round(hips(low, wl) - hips(high, wh)), dy = wl - wh;
        boolean[][] reach = armBelowWaist(high, wh);
        BufferedImage out = new BufferedImage(HERO_CELL_WIDTH, HERO_CELL_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        for (int y = wl; y < HERO_CELL_HEIGHT; y++)
            for (int x = 0; x < HERO_CELL_WIDTH; x++) {
                int p = low.getRGB(x, y);
                if (y < wl + 32 && arm(p)) continue;            // the leg frame's own arm hanging by the hips
                out.setRGB(x, y, p);
            }
        for (int y = 0; y < HERO_CELL_HEIGHT; y++)
            for (int x = 0; x < HERO_CELL_WIDTH; x++) {
                int p = high.getRGB(x, y), tx = x + dx, ty = y + dy;
                if ((p >>> 24) == 0 || tx < 0 || tx >= HERO_CELL_WIDTH || ty < 0 || ty >= HERO_CELL_HEIGHT) continue;
                if (y >= wh && !reach[y][x]) continue;           // below the waist only the arm comes along
                out.setRGB(tx, ty, p);
            }
        int top = HERO_CELL_HEIGHT, bottom = -1;
        for (int y = 0; y < HERO_CELL_HEIGHT; y++)
            for (int x = 0; x < HERO_CELL_WIDTH; x++)
                if ((out.getRGB(x, y) >>> 24) != 0) { top = Math.min(top, y); bottom = Math.max(bottom, y); }
        return new HeroFrame(out, top, bottom);
    }

    private static HeroFrame[][] heroFrames(BufferedImage sheet) {
        if (sheet == null) {
            return null;
        }
        int rows = sheet.getHeight() / HERO_CELL_HEIGHT;
        int columns = sheet.getWidth() / HERO_CELL_WIDTH;
        HeroFrame[][] frames = new HeroFrame[rows][columns];
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                BufferedImage cell = sheet.getSubimage(column * HERO_CELL_WIDTH, row * HERO_CELL_HEIGHT,
                    HERO_CELL_WIDTH, HERO_CELL_HEIGHT);
                int top = HERO_CELL_HEIGHT, bottom = -1;
                for (int y = 0; y < HERO_CELL_HEIGHT; y++) {
                    for (int x = 0; x < HERO_CELL_WIDTH; x++) {
                        if ((cell.getRGB(x, y) >>> 24) != 0) {
                            top = Math.min(top, y);
                            bottom = Math.max(bottom, y);
                        }
                    }
                }
                frames[row][column] = new HeroFrame(cell, top, bottom);
            }
        }
        return frames;
    }

    // The assets folder: next to where the game was started, or else above the compiled classes
    // (an IDE may start it from another folder).
    private static final Path ASSETS = findAssets();

    private static Path findAssets() {
        if (java.nio.file.Files.isDirectory(Path.of("assets"))) return Path.of("assets");
        try {
            Path dir = Path.of(GameAssets.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            for (; dir != null; dir = dir.getParent()) {
                if (java.nio.file.Files.isDirectory(dir.resolve("assets"))) return dir.resolve("assets");
            }
        } catch (Exception ignored) {
            // fall back to the working folder
        }
        return Path.of("assets");
    }

    private static java.io.InputStream open(String file) throws IOException {
        java.io.InputStream in = GameAssets.class.getResourceAsStream("/assets/" + file);
        return in != null ? in : java.nio.file.Files.newInputStream(ASSETS.resolve(file));
    }

    static BufferedImage load(String file) {
        Path path = ASSETS.resolve(file);
        try (java.io.InputStream in = open(file)) {
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                throw new IOException("Unsupported image format");
            }
            return image;
        } catch (IOException exception) {
            System.err.println("Could not load image " + path + " (" + exception.getMessage() + ")");
            return null;
        }
    }

    static Font loadFont(String file) {
        Path path = ASSETS.resolve(file);
        try (java.io.InputStream in = open(file)) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException | FontFormatException exception) {
            System.err.println("Could not load font " + path + " (" + exception.getMessage() + ")");
            return new Font(Font.SANS_SERIF, Font.BOLD, 12);
        }
    }
}
