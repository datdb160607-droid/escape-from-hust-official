import java.awt.Graphics2D;

// Comic character state and hero sprite
final class ComicArt {
    private ComicArt() {}

    enum Face { NORMAL, HAPPY, STARRY, EXCITED, SHOCK, CRY, SAD, DETERMINED, CALM, SMUG, ANGRY, TALK }

    enum GoatOutfit { RED_SUIT, FACEBOOK_TEE, TORN }

    static void heroSprite(CampusArt.P p, GameAssets assets, int row, int col, double x, double feetY, double scale, int facing) {
        Graphics2D g = p.g;
        java.awt.geom.AffineTransform old = g.getTransform();
        Ui.hero(g, assets, row, col, x, feetY, scale, facing);
        g.setTransform(old);
    }
}