import java.awt.Color;
import java.awt.Graphics2D;

// Small pixel bitmaps for maths symbols used by shots, cards and the HUD
final class Glyphs {
    static final String[] PLUS = {
        "..#..",
        "..#..",
        "#####",
        "..#..",
        "..#.."};
    static final String[] TIMES = {
        "#...#",
        ".#.#.",
        "..#..",
        ".#.#.",
        "#...#"};
    static final String[] INTEGRAL = {
        "..##",
        ".#..",
        ".#..",
        ".#..",
        ".#..",
        ".#..",
        "..#.",
        "##.."};
    static final String[] PI = {
        "#######",
        ".#...#.",
        ".#...#.",
        ".#...#.",
        "#....#."};
    static final String[] EQUALS = {
        "#####",
        ".....",
        "#####"};
    static final String[] SIGMA = {
        "#####",
        "#....",
        ".#...",
        "..#..",
        ".#...",
        "#....",
        "#####"};

    private Glyphs() {}

    static int width(String[] glyph) {
        return glyph[0].length();
    }

    static void draw(Graphics2D g, String[] glyph, double cx, double cy, double px, int fill, int outline) {
        int w = glyph[0].length(), h = glyph.length;
        double left = cx - w * px / 2, top = cy - h * px / 2;
        if (outline >= 0) {
            g.setColor(new Color(outline));
            for (int r = 0; r < h; r++)
                for (int c = 0; c < w; c++)
                    if (glyph[r].charAt(c) == '#')
                        g.fillRect((int) Math.round(left + (c - 1) * px), (int) Math.round(top + (r - 1) * px),
                            (int) Math.ceil(px * 3), (int) Math.ceil(px * 3));
        }
        g.setColor(new Color(fill));
        for (int r = 0; r < h; r++)
            for (int c = 0; c < w; c++)
                if (glyph[r].charAt(c) == '#')
                    g.fillRect((int) Math.round(left + c * px), (int) Math.round(top + r * px),
                        (int) Math.ceil(px), (int) Math.ceil(px));
    }
}
