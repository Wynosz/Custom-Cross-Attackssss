package pl.wynos.customizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

public class Hud {
    /** Returns true when vanilla rendering should be cancelled. */
    public static boolean render(DrawContext c) {
        Settings s = Config.data.current;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!s.enabled || mc.player == null) return false;
        if (!mc.options.getPerspective().isFirstPerson() || mc.player.isSpectator()) return false;

        double scale = mc.getWindow().getScaleFactor();
        int cx = mc.getWindow().getFramebufferWidth() / 2, cy = mc.getWindow().getFramebufferHeight() / 2;
        boolean target = mc.targetedEntity instanceof LivingEntity e && e.isAlive();

        Platform.push(c, (float) (1 / scale)); // 1 unit = 1 screen pixel
        Art.crosshair(c, "hud", s, cx, cy, s.size, target);
        if (s.indicator) {
            float p = mc.player.getAttackCooldownProgress(0);
            // Charging: only the filled part. Full: only while aiming at a living entity.
            if (p < 1 || target) Art.indicator(c, "hud_ind", s, cx + s.x, cy + s.y, s.indSize, Math.min(p, 1), target && p >= 1);
        }
        Platform.pop(c);
        return true;
    }
}
