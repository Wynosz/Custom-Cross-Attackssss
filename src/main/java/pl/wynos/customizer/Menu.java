package pl.wynos.customizer;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import java.util.*;
import java.util.function.*;

public class Menu extends Screen {
    private static final String[] TABS = {"Crosshair", "Colors", "Attack", "Editor", "Profiles", "Share"};
    private static final String[] SIDES = {"Left", "Top", "Right", "Bottom"};
    private static final String[] PALETTE = {"FFFFFF", "000000", "FF3030", "FF8800", "FFEE00", "33FF55", "55FFCC", "33AAFF", "4455FF", "AA44FF", "FF55CC", "888888"};
    private static int tab;
    private static boolean editIndicator;

    private boolean wasDown = true;
    private int colorSlot, lastX = -1, lastY = -1, panX, panY;
    private double zoom = 1, viewX, viewY;
    private boolean[] pixels;
    private TextFieldWidget field;
    private Settings imported;
    private String message = "", typed = "";

    public Menu() { super(Text.literal("Customizer")); }

    private Settings s() { return Config.data.current; }

    private void button(int x, int y, int w, String label, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run()).dimensions(x, y, w, 16).build());
    }

    private void toggle(int y, String label, boolean value, Runnable flip) {
        button(8, y, 150, label + ": " + (value ? "ON" : "OFF"), () -> { flip.run(); clearAndInit(); });
    }

    private void stepper(int y, String label, IntSupplier get, IntConsumer set, int step) {
        button(8, y, 20, "-", () -> { set.accept(get.getAsInt() - (hasShift() ? step * 8 : step)); s().fix(); clearAndInit(); });
        button(30, y, 106, label + ": " + get.getAsInt(), () -> { });
        button(138, y, 20, "+", () -> { set.accept(get.getAsInt() + (hasShift() ? step * 8 : step)); s().fix(); clearAndInit(); });
    }

    private boolean hasShift() {
        return GLFW.glfwGetKey(Platform.window(client), GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private void regenerate(boolean ind) {
        Settings s = s();
        s.fix();
        if (ind) s.indMask = Art.encode(Art.shape(s.indShape, s.indGrid, s.indThick, s.indLength, s.indGap));
        else s.mask = Art.encode(Art.shape(s.shape, s.grid, s.thick, s.length, s.gap));
        pixels = null;
    }

    private static String next(String current) {
        return Art.SHAPES[(Arrays.asList(Art.SHAPES).indexOf(current) + 1) % Art.SHAPES.length];
    }

    private void shapeControls(boolean ind, int y) {
        Settings s = s();
        button(8, y, 150, "Shape: " + (ind ? s.indShape : s.shape), () -> {
            if (ind) s.indShape = next(s.indShape); else s.shape = next(s.shape);
            regenerate(ind); clearAndInit();
        });
        int n = ind ? s.indGrid : s.grid;
        button(8, y + 18, 150, "Canvas: " + n + "x" + n, () -> {
            int m = n == 512 ? 16 : n * 2;
            if (ind) {
                s.indGrid = m; s.indThick = Math.max(1, s.indThick * m / n);
                s.indLength = s.indLength * m / n; s.indGap = s.indGap * m / n;
            } else {
                s.grid = m; s.thick = Math.max(1, s.thick * m / n);
                s.length = s.length * m / n; s.gap = s.gap * m / n;
            }
            regenerate(ind); zoom = 1; viewX = viewY = 0; clearAndInit();
        });
        stepper(y + 36, "Thickness", () -> ind ? s.indThick : s.thick, v -> { if (ind) s.indThick = v; else s.thick = v; regenerate(ind); }, 1);
        stepper(y + 54, "Length", () -> ind ? s.indLength : s.length, v -> { if (ind) s.indLength = v; else s.length = v; regenerate(ind); }, 1);
        stepper(y + 72, "Gap", () -> ind ? s.indGap : s.gap, v -> { if (ind) s.indGap = v; else s.gap = v; regenerate(ind); }, 1);
    }

    @Override
    protected void init() {
        Settings s = s();
        int w = width / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            button(i * w, 4, w - 2, (tab == i ? "> " : "") + TABS[i], () -> { tab = t; message = ""; imported = null; pixels = null; clearAndInit(); });
        }
        int y = 28;
        if (tab == 0) {
            toggle(y, "Mod", s.enabled, () -> s.enabled = !s.enabled);
            shapeControls(false, y + 18);
            stepper(y + 108, "Screen size", () -> s.size, v -> s.size = v, 2);
        } else if (tab == 1) {
            String[] names = {"Crosshair", "On target", "Attack"};
            button(8, y, 150, "Editing: " + names[colorSlot], () -> { colorSlot = (colorSlot + 1) % 3; clearAndInit(); });
            field = new TextFieldWidget(textRenderer, 8, y + 18, 150, 16, Text.literal("HEX"));
            field.setMaxLength(7);
            field.setText(colorSlot == 0 ? s.color : colorSlot == 1 ? s.targetColor : s.indColor);
            field.setChangedListener(v -> { String h = v.replace("#", ""); if (h.matches("[0-9a-fA-F]{6}")) setColor(h); });
            addDrawableChild(field);
            toggle(y + 76, "Adaptive color", s.adaptive, () -> s.adaptive = !s.adaptive);
            toggle(y + 94, "On-target color", s.targetEnabled, () -> s.targetEnabled = !s.targetEnabled);
            toggle(y + 112, "Adaptive target", s.adaptiveTarget, () -> s.adaptiveTarget = !s.adaptiveTarget);
            toggle(y + 130, "Adaptive attack", s.indAdaptive, () -> s.indAdaptive = !s.indAdaptive);
        } else if (tab == 2) {
            toggle(y, "Indicator", s.indicator, () -> s.indicator = !s.indicator);
            shapeControls(true, y + 18);
            stepper(y + 108, "Size", () -> s.indSize, v -> s.indSize = v, 4);
            stepper(y + 126, "Position X", () -> s.x, v -> s.x = v, 2);
            stepper(y + 144, "Position Y", () -> s.y, v -> s.y = v, 2);
            button(8, y + 162, 150, "Load from: " + SIDES[s.dir], () -> { s.dir = (s.dir + 1) % 4; clearAndInit(); });
        } else if (tab == 3) {
            button(8, y, 150, "Draw: " + (editIndicator ? "Attack" : "Crosshair"), () -> { editIndicator = !editIndicator; pixels = null; zoom = 1; viewX = viewY = 0; clearAndInit(); });
            button(8, y + 18, 150, "Clear canvas", () -> setMask(new boolean[canvas() * canvas()]));
            button(8, y + 36, 150, "Reset to shape", () -> regenerate(editIndicator));
        } else if (tab == 4) {
            field = new TextFieldWidget(textRenderer, 8, y, 150, 16, Text.literal("Profile name"));
            field.setMaxLength(14);
            field.setText(typed);
            field.setChangedListener(v -> typed = v);
            addDrawableChild(field);
            button(162, y, 60, "Save", () -> {
                String name = typed.trim().isEmpty() ? "Profile " + (Config.data.profiles.size() + 1) : typed.trim();
                if (!Config.data.profiles.containsKey(name) && Config.data.profiles.size() >= Config.MAX_PROFILES) message = "Limit of 30 reached";
                else { Config.data.profiles.put(name, s.copy()); typed = ""; Config.save(); }
                clearAndInit();
            });
            int i = 0, col = (width - 16) / 3;
            for (String name : new ArrayList<>(Config.data.profiles.keySet())) {
                int px = 8 + (i % 3) * col, py = y + 20 + (i / 3) * 18;
                button(px, py, col - 22, name, () -> { Config.data.current = Config.data.profiles.get(name).copy(); Config.save(); message = "Loaded " + name; });
                button(px + col - 20, py, 16, "X", () -> { Config.data.profiles.remove(name); Config.save(); clearAndInit(); });
                i++;
            }
        } else {
            button(8, y, 150, "Export (copy code)", () -> { client.keyboard.setClipboard(Config.export(s())); message = "Code copied to clipboard"; });
            button(8, y + 24, 150, "Import from clipboard", () -> {
                imported = Config.importCode(client.keyboard.getClipboard());
                message = imported == null ? "Invalid code" : "Preview:";
                clearAndInit();
            });
            if (imported != null) {
                button(8, y + 48, 73, "Cancel", () -> { imported = null; message = ""; clearAndInit(); });
                button(85, y + 48, 73, "Apply", () -> { Config.data.current = imported; imported = null; message = "Applied"; Config.save(); clearAndInit(); });
            }
        }
    }

    private void setColor(String hex) {
        if (colorSlot == 0) s().color = hex; else if (colorSlot == 1) s().targetColor = hex; else s().indColor = hex;
    }

    private int canvas() { return editIndicator ? s().indGrid : s().grid; }

    private void setMask(boolean[] m) {
        pixels = m;
        if (editIndicator) s().indMask = Art.encode(m); else s().mask = Art.encode(m);
    }

    private int side() { return Math.max(64, Math.min(width - 174, height - 44)); }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (tab != 3 || vertical == 0) return super.mouseScrolled(mx, my, horizontal, vertical);
        int n = canvas(), p = side();
        double fx = Math.max(0, Math.min(1, (mx - 166) / p)), fy = Math.max(0, Math.min(1, (my - 28) / p));
        double before = n / zoom;
        zoom = Math.max(1, Math.min(n / 8.0, zoom * (vertical > 0 ? 1.5 : 1 / 1.5)));
        viewX += fx * (before - n / zoom);
        viewY += fy * (before - n / zoom);
        return true;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        super.render(c, mx, my, delta);
        long win = Platform.window(client);
        boolean left = GLFW.glfwGetMouseButton(win, 0) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(win, 1) == GLFW.GLFW_PRESS;
        boolean middle = GLFW.glfwGetMouseButton(win, 2) == GLFW.GLFW_PRESS;
        Settings s = s();

        if (tab == 1) {
            for (int i = 0; i < PALETTE.length; i++) {
                int x = 8 + (i % 6) * 25, y = 66 + (i / 6) * 18;
                c.fill(x, y, x + 23, y + 16, Settings.rgb(PALETTE[i]));
                if (left && !wasDown && mx >= x && mx < x + 23 && my >= y && my < y + 16) {
                    setColor(PALETTE[i]);
                    field.setText(PALETTE[i]);
                }
            }
        }
        if (tab <= 2 || (tab == 5 && imported != null)) {
            Settings show = tab == 5 ? imported : s;
            int x = 170, y = 30, w = Math.max(80, width - 178), h = Math.max(80, height - 60);
            // Light and dark halves show how adaptive colour behaves.
            c.fill(x, y, x + w / 2, y + h, 0xFFE8E8E8);
            c.fill(x + w / 2, y, x + w, y + h, 0xFF202020);
            int size = Math.min(64, w / 3);
            boolean target = System.currentTimeMillis() / 2000 % 2 == 1;
            Art.crosshair(c, "prev", show, x + w / 2, y + h / 3, size, target);
            float p = (System.currentTimeMillis() % 2000) / 2000f;
            Art.indicator(c, "prev_ind", show, x + w / 2, y + h * 3 / 4, size, p, false);
            c.drawTextWithShadow(textRenderer, target ? "On target" : "Normal", x + 4, y + 4, 0xFFFFFFFF);
        }
        if (tab == 3) editor(c, mx, my, left, right, middle);
        else if (!left) lastX = -1;
        if (!message.isEmpty()) c.drawTextWithShadow(textRenderer, message, 8, height - 12, 0xFFFFFF55);
        wasDown = left;
    }

    private void editor(DrawContext c, int mx, int my, boolean left, boolean right, boolean middle) {
        int n = canvas(), p = side(), x = 166, y = 28;
        if (pixels == null || pixels.length != n * n) pixels = Art.decode(editIndicator ? s().indMask : s().mask, n);
        int view = Math.max(1, (int) Math.round(n / zoom));
        viewX = Math.max(0, Math.min(n - view, viewX));
        viewY = Math.max(0, Math.min(n - view, viewY));
        boolean inside = mx >= x && my >= y && mx < x + p && my < y + p;
        if (middle) {
            viewX -= (mx - panX) * (double) view / p;
            viewY -= (my - panY) * (double) view / p;
            viewX = Math.max(0, Math.min(n - view, viewX));
            viewY = Math.max(0, Math.min(n - view, viewY));
        }
        panX = mx; panY = my;
        int vx = (int) viewX, vy = (int) viewY;

        if (inside && (left || right) && !(left && wasDown && lastX < 0)) {
            int gx = vx + (mx - x) * view / p, gy = vy + (my - y) * view / p;
            int sx = lastX < 0 ? gx : lastX, sy = lastY < 0 || lastX < 0 ? gy : lastY;
            int steps = Math.max(1, Math.max(Math.abs(gx - sx), Math.abs(gy - sy)));
            boolean changed = false;
            for (int i = 0; i <= steps; i++) {
                int a = sx + (gx - sx) * i / steps, b = sy + (gy - sy) * i / steps;
                if (a >= 0 && b >= 0 && a < n && b < n && pixels[b * n + a] != left) { pixels[b * n + a] = left; changed = true; }
            }
            if (changed) setMask(pixels);
            lastX = gx; lastY = gy;
        } else lastX = -1;

        c.fill(x, y, x + p, y + p, 0xFF303038);
        String hex = editIndicator ? s().indColor : s().color;
        var id = Art.texture("editor", editIndicator ? s().indMask : s().mask, n, Settings.rgb(hex), 1, 0, false);
        Platform.draw(c, id, x, y, p, p, vx, vy, view, view, n, false);
        if (p / view >= 4) for (int i = 0; i <= view; i++) {
            int o = i * p / view;
            c.fill(x + o, y, x + o + 1, y + p, 0x40FFFFFF);
            c.fill(x, y + o, x + p, y + o + 1, 0x40FFFFFF);
        }
        String[] help = {"LMB: draw", "RMB: erase", "Scroll: zoom", "Middle drag: move"};
        for (int i = 0; i < help.length; i++) c.drawTextWithShadow(textRenderer, help[i], 8, 90 + i * 12, 0xFFAAAAAA);
    }

    @Override
    public void removed() { Config.save(); }
}
