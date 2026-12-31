package pl.wynos.customizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Version-specific calls. */
public class Platform {
    static KeyBinding key() {
        return new KeyBinding("key.customizer.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyBinding.Category.create(Identifier.of("customizer", "main")));
    }

    static long window(MinecraftClient mc) { return mc.getWindow().getHandle(); }

    static void upload(Identifier id, int n, int[] argb) {
        NativeImage img = new NativeImage(n, n, false);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int v = argb[y * n + x];
            img.setColorArgb(x, y, v);
        }
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(id::toString, img));
    }

    static void draw(DrawContext c, Identifier id, int x, int y, int w, int h, int u, int v, int rw, int rh, int n, boolean adaptive) {
        c.drawTexture(adaptive ? RenderPipelines.CROSSHAIR : RenderPipelines.GUI_TEXTURED,
                id, x, y, (float) u, (float) v, w, h, rw, rh, n, n);
    }

    static void push(DrawContext c, float s) { c.getMatrices().pushMatrix(); c.getMatrices().scale(s, s); }

    static void pop(DrawContext c) { c.getMatrices().popMatrix(); }
}
