package pl.wynos.customizer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;

public class Customizer implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        KeyBinding key = KeyBindingHelper.registerKeyBinding(Platform.key());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.wasPressed()) mc.setScreen(new Menu());
        });
    }
}
