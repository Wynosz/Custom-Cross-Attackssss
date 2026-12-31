package pl.wynos.customizer;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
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
        return new KeyBinding("key.customizer.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.category.customizer");
    }

    static long window(MinecraftClient mc) { return mc.getWindow().getHandle(); }

    static void upload(Identifier id, int n, int[] argb) {
        NativeImage img = new NativeImage(n, n, false);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int v = argb[y * n + x];
            img.setColor(x, y, (v & 0xFF00FF00) | ((v >> 16) & 0xFF) | ((v & 0xFF) << 16));
        }
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
    }

    static void draw(DrawContext c, Identifier id, int x, int y, int w, int h, int u, int v, int rw, int rh, int n, boolean adaptive) {
        c.draw();
        RenderSystem.enableBlend();
        if (adaptive) RenderSystem.blendFuncSeparate(GlStateManager.SrcFactor.ONE_MINUS_DST_COLOR, GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR,
                GlStateManager.SrcFactor.ONE, GlStateManager.DstFactor.ZERO);
        else RenderSystem.defaultBlendFunc();
        c.drawTexture(id, x, y, w, h, (float) u, (float) v, rw, rh, n, n);
        RenderSystem.defaultBlendFunc();
    }

    static void push(DrawContext c, float s) { c.getMatrices().push(); c.getMatrices().scale(s, s, 1); }

    static void pop(DrawContext c) { c.getMatrices().pop(); }
}
