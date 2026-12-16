package com.formmod.client;

import com.formmod.FormItem;
import com.formmod.FormMod;
import com.formmod.net.Network;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FormMod.MODID, value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) return;
        ClientState.ticks++;
        for (int i = 0; i < ClientSetup.KEYS.length; i++) {
            while (ClientSetup.KEYS[i].consumeClick()) {
                if (mc.player != null && mc.screen == null && FormItem.isWearing(mc.player)) {
                    Network.CHANNEL.sendToServer(new Network.Request(i));
                }
            }
        }
    }

    /** От первого лица: заменяем основную руку. */
    @SubscribeEvent
    public static void firstPerson(RenderHandEvent event) {
        AbstractClientPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getHand() != InteractionHand.MAIN_HAND) return;
        ClientState.Active form = ClientState.active(player, event.getPartialTick());
        if (form == null) return;
        event.setCanceled(true);
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(side * 0.5F, -0.45F, -0.55F);
        pose.mulPose(Axis.YP.rotationDegrees(side * 10));
        pose.mulPose(Axis.XP.rotationDegrees(-78));
        pose.scale(0.7F, 0.7F, 0.7F);
        HandShapes.render(pose, event.getMultiBufferSource(), event.getPackedLight(), form);
        pose.popPose();
    }

    /** От третьего лица: прячем обычную руку (игра сама вернёт её в следующем кадре). */
    @SubscribeEvent
    public static void thirdPerson(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)
                || ClientState.active(player, event.getPartialTick()) == null) return;
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        if (player.getMainArm() == HumanoidArm.RIGHT) {
            model.rightArm.visible = false;
            model.rightSleeve.visible = false;
        } else {
            model.leftArm.visible = false;
            model.leftSleeve.visible = false;
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientState.reset();
    }
}
