package pl.wynos.customizer;

public class Settings {
    public boolean enabled = true, adaptive = true, targetEnabled = true, adaptiveTarget = true;
    public boolean indicator = true, indAdaptive = false;
    public String color = "FFFFFF", targetColor = "FF3030", indColor = "55FFCC";
    public String shape = "Cross+Dot", indShape = "Circle";
    public int grid = 32, size = 48, thick = 2, length = 12, gap = 4;
    public int indGrid = 64, indSize = 64, indThick = 5, indLength = 28, indGap = 0;
    public int x = 0, y = 0, dir = 2;
    public String mask = "", indMask = "";

    public Settings copy() { return Config.GSON.fromJson(Config.GSON.toJson(this), Settings.class); }

    /** Clamps values from imported or hand-edited data. */
    public Settings fix() {
        Settings d = new Settings();
        if (color == null) color = d.color;
        if (targetColor == null) targetColor = d.targetColor;
        if (indColor == null) indColor = d.indColor;
        if (shape == null) shape = d.shape;
        if (indShape == null) indShape = d.indShape;
        grid = validGrid(grid); indGrid = validGrid(indGrid);
        size = clamp(size, 8, 512); indSize = clamp(indSize, 8, 512);
        thick = clamp(thick, 1, grid / 2); indThick = clamp(indThick, 1, indGrid / 2);
        length = clamp(length, 1, grid / 2); indLength = clamp(indLength, 1, indGrid / 2);
        gap = clamp(gap, 0, grid / 2); indGap = clamp(indGap, 0, indGrid / 2);
        x = clamp(x, -1000, 1000); y = clamp(y, -1000, 1000); dir = clamp(dir, 0, 3);
        if (mask == null || mask.isEmpty()) mask = Art.encode(Art.shape(shape, grid, thick, length, gap));
        if (indMask == null || indMask.isEmpty()) indMask = Art.encode(Art.shape(indShape, indGrid, indThick, indLength, indGap));
        return this;
    }

    static int clamp(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }
    static int validGrid(int g) { return g == 16 || g == 32 || g == 64 || g == 128 || g == 256 || g == 512 ? g : 32; }
    static int rgb(String hex) {
        try { return 0xFF000000 | Integer.parseInt(hex.replace("#", ""), 16); }
        catch (NumberFormatException e) { return 0xFFFFFFFF; }
    }
}
