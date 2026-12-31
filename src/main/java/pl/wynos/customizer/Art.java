package pl.wynos.customizer;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import java.util.*;

public class Art {
    public static final String[] SHAPES = {"Cross", "Cross+Dot", "Dot", "Circle", "Square", "X", "Arrow", "Bar"};
    private static final Map<String, String> KEYS = new HashMap<>();

    public static boolean[] shape(String name, int n, int t, int l, int g) {
        boolean[] m = new boolean[n * n];
        double c = n / 2.0, h = t / 2.0;
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            double dx = x + .5 - c, dy = y + .5 - c, ax = Math.abs(dx), ay = Math.abs(dy), r = Math.hypot(dx, dy);
            double u = Math.abs(dx + dy) / Math.sqrt(2), v = Math.abs(dx - dy) / Math.sqrt(2);
            boolean cross = (ax <= h && ay >= g && ay <= g + l) || (ay <= h && ax >= g && ax <= g + l);
            m[y * n + x] = switch (name) {
                case "Cross" -> cross;
                case "Cross+Dot" -> cross || (ax <= h && ay <= h);
                case "Dot" -> r <= Math.max(1, h);
                case "Circle" -> r <= l && r >= l - t;
                case "Square" -> Math.max(ax, ay) <= l && Math.max(ax, ay) >= l - t;
                case "X" -> (u <= h && v >= g && v <= g + l) || (v <= h && u >= g && u <= g + l);
                case "Arrow" -> ax <= l && Math.abs(dy - ax + l / 2.0) <= h;
                default -> ax <= l && ay <= h;
            };
        }
        return m;
    }

    public static String encode(boolean[] m) {
        byte[] b = new byte[(m.length + 7) / 8];
        for (int i = 0; i < m.length; i++) if (m[i]) b[i / 8] |= (byte) (1 << (i % 8));
        return Config.pack(b);
    }

    public static boolean[] decode(String s, int n) {
        boolean[] m = new boolean[n * n];
        try {
            byte[] b = Config.unpack(s);
            for (int i = 0; i < m.length && i / 8 < b.length; i++) m[i] = (b[i / 8] & (1 << (i % 8))) != 0;
        } catch (Exception ignored) { }
        return m;
    }

    /** Uploads the texture only when something changed. progress 1 = whole shape. */
    public static Identifier texture(String slot, String mask, int n, int argb, float progress, int dir, boolean ring) {
        Identifier id = Identifier.of("customizer", "dynamic/" + slot);
        int step = Math.round(progress * 64);
        String key = n + ":" + argb + ":" + step + ":" + dir + ":" + ring + ":" + mask;
        if (key.equals(KEYS.get(slot))) return id;
        KEYS.put(slot, key);
        boolean[] m = decode(mask, n);
        int x0 = n, y0 = n, x1 = 0, y1 = 0;
        for (int i = 0; i < m.length; i++) if (m[i]) {
            x0 = Math.min(x0, i % n); x1 = Math.max(x1, i % n + 1);
            y0 = Math.min(y0, i / n); y1 = Math.max(y1, i / n + 1);
        }
        double p = step / 64.0;
        // Ring runs clockwise from the chosen side: left, top, right, bottom.
        double start = new double[]{Math.PI, Math.PI * 1.5, 0, Math.PI * .5}[dir];
        int[] px = new int[n * n];
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            if (!m[y * n + x]) continue;
            boolean show = step >= 64;
            if (!show && ring) {
                double a = Math.atan2(y + .5 - n / 2.0, x + .5 - n / 2.0) - start;
                show = ((a % (Math.PI * 2)) + Math.PI * 2) % (Math.PI * 2) <= p * Math.PI * 2;
            } else if (!show) {
                double f = switch (dir) {
                    case 0 -> (x + .5 - x0) / (x1 - x0);
                    case 1 -> (y + .5 - y0) / (y1 - y0);
                    case 2 -> (x1 - x - .5) / (x1 - x0);
                    default -> (y1 - y - .5) / (y1 - y0);
                };
                show = f <= p;
            }
            if (show) px[y * n + x] = argb;
        }
        Platform.upload(id, n, px);
        return id;
    }

    /** Draws a design centred at (cx, cy). Adaptive = vanilla inverting blend. */
    public static void draw(DrawContext c, String slot, String mask, int n, int cx, int cy, int size,
                            String hex, boolean adaptive, boolean tint, float progress, int dir, boolean ring) {
        int x = cx - size / 2, y = cy - size / 2;
        if (adaptive) {
            Identifier white = texture(slot + "_w", mask, n, 0xFFFFFFFF, progress, dir, ring);
            Platform.draw(c, white, x, y, size, size, 0, 0, n, n, n, true);
            if (!tint) return;
        }
        // Over the inverted pass a translucent colour gets darker on light and lighter on dark backgrounds.
        int argb = Settings.rgb(hex) & (adaptive ? 0xA8FFFFFF : 0xFFFFFFFF);
        Identifier col = texture(slot + "_c", mask, n, argb, progress, dir, ring);
        Platform.draw(c, col, x, y, size, size, 0, 0, n, n, n, false);
    }

    public static void crosshair(DrawContext c, String slot, Settings s, int cx, int cy, int size, boolean target) {
        boolean t = target && s.targetEnabled;
        boolean adaptive = t ? s.adaptiveTarget : s.adaptive;
        draw(c, slot, s.mask, s.grid, cx, cy, size, t ? s.targetColor : s.color, adaptive, t, 1, 0, false);
    }

    public static void indicator(DrawContext c, String slot, Settings s, int cx, int cy, int size, float progress, boolean target) {
        boolean t = target && s.targetEnabled;
        boolean adaptive = t ? s.adaptiveTarget : s.indAdaptive;
        draw(c, slot, s.indMask, s.indGrid, cx, cy, size, t ? s.targetColor : s.indColor, adaptive, t,
                progress, s.dir, s.indShape.equals("Circle"));
    }
}
