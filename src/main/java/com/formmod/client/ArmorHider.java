package com.formmod.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Прячет рукав брони на трансформированной руке. */
public class ArmorHider implements IClientItemExtensions {
    @Override
    public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                                                  EquipmentSlot slot, HumanoidModel<?> original) {
        if (entity instanceof Player player && ClientState.active(player, 0) != null) {
            if (player.getMainArm() == HumanoidArm.RIGHT) original.rightArm.visible = false;
            else original.leftArm.visible = false;
        }
        return original;
    }
}
