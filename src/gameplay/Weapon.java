// The maths weapons
enum Weapon {
    PLUS("Phép cộng", "Cộng khổng lồ", Glyphs.PLUS, 0xFFF4C8, 0xE8A21C, 0.11, 0.0),
    TIMES("Phép nhân", "Bom nhân ba", Glyphs.TIMES, 0xFFD6A8, 0xE0532A, 0.14, 0.0),
    INTEGRAL("Tích phân", "Miền tích phân", Glyphs.INTEGRAL, 0xC9F4FF, 0x2C9AC4, 0.10, 4.0),
    PI("Số Pi", "Vòng tròn π", Glyphs.PI, 0xF1D6FF, 0x8E4FC8, 0.30, 4.0),
    SIGMA("Tổng Σ", "Tổng vô hạn", Glyphs.SIGMA, 0xD8FFD0, 0x3E9C5A, 0.13, 4.0);

    final String displayName;
    final String specialName;
    final String[] glyph;
    final int core;
    final int glow;
    final double interval;
    final double price;

    Weapon(String displayName, String specialName, String[] glyph, int core, int glow, double interval, double price) {
        this.displayName = displayName;
        this.specialName = specialName;
        this.glyph = glyph;
        this.core = core;
        this.glow = glow;
        this.interval = interval;
        this.price = price;
    }
}
