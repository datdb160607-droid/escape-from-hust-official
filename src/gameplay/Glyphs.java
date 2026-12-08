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

    private static String name(String[] glyph) {
        if (glyph == PLUS) return "plus";
        if (glyph == TIMES) return "times";
        if (glyph == INTEGRAL) return "integral";
        if (glyph == PI) return "pi";
        if (glyph == EQUALS) return "equals";
        if (glyph == SIGMA) return "sigma";
        return "glyph" + java.util.Arrays.hashCode(glyph);
    }

    // The glyph as a sprite, its top-left at the rounded left and top edges.
    static void draw(Graphics2D g, String[] glyph, double cx, double cy, double px, int fill, int outline) {
        int w = glyph[0].length(), h = glyph.length;
        double left = cx - w * px / 2, top = cy - h * px / 2;
        int lx = (int) Math.round(left), ty = (int) Math.round(top);
        int margin = (int) Math.ceil(px * 2);
        String key = String.format("glyph/%s-%s-%06x-%s", name(glyph), px == Math.rint(px) ? String.valueOf((int) px) : String.valueOf(px),
            fill & 0xFFFFFF, outline < 0 ? "none" : String.format("%06x", outline & 0xFFFFFF));
        Art.draw(g, key, lx, ty);
    }

    private static void paint(Graphics2D g, String[] glyph, double left, double top, double px, int fill, int outline) {
        int w = glyph[0].length(), h = glyph.length;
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
