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
    private static final int STEP = 10;      // идти 0,5 секунды
    private static final int PAUSE = 5;      // пауза между шагами
    private static final int WALK = STEP * 2 + PAUSE;
    private static final int LOOK = 40;      // поворот головы 2 секунды
    private static final float ANGLE = 45f;  // угол поворота в градусах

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
            if (phase < WALK) {
                client.options.keyUp.setDown(phase < STEP);
                client.options.keyDown.setDown(phase >= STEP + PAUSE);
            } else {
                if (phase == WALK) client.options.keyDown.setDown(false);
                int t = phase - WALK;
                float delta = offset(t + 1) - offset(t);
                client.player.setYRot(client.player.getYRot() + delta);
            }
            if (++phase >= WALK + LOOK) {
                stop(client);
                wait = randomWait();
            }
        });
    }

    // смещение взгляда: вправо, влево и обратно в центр
    private float offset(int t) {
        return ANGLE * (float) Math.sin(2 * Math.PI * t / LOOK);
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
