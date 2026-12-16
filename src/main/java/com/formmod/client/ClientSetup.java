package com.formmod.client;

import com.formmod.Ability;
import com.formmod.FormItem;
import com.formmod.FormMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = FormMod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientSetup {
    /** Порядок совпадает с Ability. */
    public static final KeyMapping[] KEYS = {
            key(Ability.BLADE, GLFW.GLFW_KEY_R),
            key(Ability.GOLEM, GLFW.GLFW_KEY_G),
            key(Ability.CANNON, GLFW.GLFW_KEY_V),
            key(Ability.VINE, GLFW.GLFW_KEY_B),
            key(Ability.VOID, GLFW.GLFW_KEY_Z)
    };

    private static KeyMapping key(Ability ability, int code) {
        return new KeyMapping("key.formmod." + ability.id, InputConstants.Type.KEYSYM, code,
                "key.categories.formmod");
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : KEYS) event.register(key);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            LivingEntityRenderer<?, ?> renderer = event.getSkin(skin);
            if (renderer instanceof PlayerRenderer player) player.addLayer(new HandLayer(player));
        }
    }

    /** Панель способностей слева. */
    @SubscribeEvent
    public static void hud(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("form_hud", (gui, g, partialTick, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || !FormItem.isWearing(mc.player)) return;
            int y = height / 2 - 55;
            for (Ability a : Ability.values()) {
                int left = ClientState.cooldownLeft(a);
                g.fill(4, y, 150, y + 20, 0x90000000);
                g.fill(4, y, 7, y + 20, a.color);
                Component text = Component.literal("[")
                        .append(KEYS[a.ordinal()].getTranslatedKeyMessage())
                        .append("] ")
                        .append(Component.translatable("ability.formmod." + a.id));
                g.drawString(mc.font, text, 11, y + 3, left > 0 ? 0xFF888888 : 0xFFFFFFFF);
                int bar = 135 - 135 * left / a.cooldown;
                g.fill(11, y + 15, 11 + bar, y + 17, left > 0 ? 0xFF777777 : a.color);
                y += 22;
            }
        });
    }
}
