package com.example.antiafk;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.ThreadLocalRandom;

public class AntiAfk implements ClientModInitializer {
    private static final int STEP = 10;  // идти 0,5 секунды
    private static final int PAUSE = 5;  // пауза между шагами

    private boolean enabled = false;
    private int wait = 0;   // тиков до следующего движения
    private int phase = -1; // -1 = персонаж стоит

    @Override
    public void onInitializeClient() {
        KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "Anti AFK (on/off)", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O,
                KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.consumeClick()) {
                enabled = !enabled;
                stop(client);
                wait = randomWait();
                if (client.player != null) {
                    client.player.displayClientMessage(
                            Component.literal("Anti AFK: " + (enabled ? "ВКЛ" : "ВЫКЛ")), true);
                }
            }
            if (!enabled || client.player == null) {
                if (phase >= 0) stop(client);
                return;
            }
            if (phase < 0) {
                if (--wait <= 0) phase = 0;
                return;
            }
            client.options.keyUp.setDown(phase < STEP);
            client.options.keyDown.setDown(phase >= STEP + PAUSE);
            if (++phase >= STEP * 2 + PAUSE) {
                stop(client);
                wait = randomWait();
            }
        });
    }

    private void stop(Minecraft client) {
        if (phase >= 0) {
            client.options.keyUp.setDown(false);
            client.options.keyDown.setDown(false);
        }
        phase = -1;
    }

    // 30-40 секунд (20 тиков = 1 секунда)
    private int randomWait() {
        return ThreadLocalRandom.current().nextInt(600, 801);
    }
}
