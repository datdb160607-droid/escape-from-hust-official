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

    // Running (or jumping) while shooting: the legs of a run frame under the upper body of a
    // shooting frame, joined at the waist. up = aiming up-forward.
    private final HeroFrame[][] runShoot = new HeroFrame[2][6];

    HeroFrame runShootFrame(int runColumn, boolean up) {
        int u = up ? 1 : 0;
        if (hero == null) return null;
        if (runShoot[u][runColumn] == null) runShoot[u][runColumn] = combine(hero[2][runColumn], hero[6][up ? 6 : 3]);
        return runShoot[u][runColumn];
    }

    private static boolean jacket(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255;
        return (argb >>> 24) != 0 && r > 110 && r > g + 50;
    }

    private static boolean skin(int argb) {
        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        return (argb >>> 24) != 0 && r > 180 && g > 120 && b > 80 && r > b + 40;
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
        BufferedImage out = new BufferedImage(HERO_CELL_WIDTH, HERO_CELL_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        for (int y = wl; y < HERO_CELL_HEIGHT; y++)
            for (int x = 0; x < HERO_CELL_WIDTH; x++) {
                int p = low.getRGB(x, y);
                if (y < wl + 14 && skin(p)) continue;          // the run frame's swinging hand at the hip
                out.setRGB(x, y, p);
            }
        for (int y = 0; y < wh; y++)
            for (int x = 0; x < HERO_CELL_WIDTH; x++) {
                int p = high.getRGB(x, y), tx = x + dx, ty = y + dy;
                if ((p >>> 24) == 0 || tx < 0 || tx >= HERO_CELL_WIDTH || ty < 0 || ty >= HERO_CELL_HEIGHT) continue;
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

    private static java.io.InputStream open(String file) throws IOException {
        java.io.InputStream in = GameAssets.class.getResourceAsStream("/assets/" + file);
        return in != null ? in : java.nio.file.Files.newInputStream(Path.of("assets").resolve(file));
    }

    static BufferedImage load(String file) {
        Path path = Path.of("assets").resolve(file);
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
        Path path = Path.of("assets").resolve(file);
        try (java.io.InputStream in = open(file)) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException | FontFormatException exception) {
            System.err.println("Could not load font " + path + " (" + exception.getMessage() + ")");
            return new Font(Font.SANS_SERIF, Font.BOLD, 12);
        }
    }
}
