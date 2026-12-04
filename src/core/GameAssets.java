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
