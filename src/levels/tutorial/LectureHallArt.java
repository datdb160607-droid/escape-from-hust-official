// Tutorial lecture hall background, in the same layer format as CampusArt
final class LectureHallArt {
    private LectureHallArt() {}

    static CampusArt.Layers build(Level level, GameAssets assets) {
        return CampusArt.layers("bg/huong-dan/");
    }
}
