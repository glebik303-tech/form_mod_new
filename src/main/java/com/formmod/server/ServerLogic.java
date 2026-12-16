package com.formmod.server;

import com.formmod.Ability;
import com.formmod.FormItem;
import com.formmod.FormMod;
import com.formmod.net.Network;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/** Сервер сам проверяет надетый FORM, перезарядку и выданную мини-игру. */
@Mod.EventBusSubscriber(modid = FormMod.MODID)
public class ServerLogic {
    private record Pending(Ability ability, int token, long start) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, long[]> COOLDOWNS = new HashMap<>();
    private static final Random RANDOM = new Random();

    private static long now(ServerPlayer p) { return p.server.overworld().getGameTime(); }

    public static void request(ServerPlayer player, int index) {
        Ability ability = Ability.byIndex(index);
        if (player == null || ability == null || !player.isAlive() || player.isSpectator()
                || !FormItem.isWearing(player)) return;
        long left = COOLDOWNS.computeIfAbsent(player.getUUID(), u -> new long[Ability.values().length])[index] - now(player);
        if (left > 0) {
            player.displayClientMessage(Component.translatable("message.formmod.cooldown", (left + 19) / 20), true);
            return;
        }
        int token = RANDOM.nextInt();
        PENDING.put(player.getUUID(), new Pending(ability, token, now(player)));
        Network.toPlayer(player, new Network.OpenGame(token, RANDOM.nextInt(3), index));
    }

    public static void result(ServerPlayer player, int token, boolean success) {
        if (player == null) return;
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null || pending.token() != token) return;
        PENDING.remove(player.getUUID());
        if (!player.isAlive() || !FormItem.isWearing(player)) return;

        long time = now(player) - pending.start();
        boolean ok = success && time >= 10 && time <= 800;
        Ability ability = pending.ability();
        int cooldown = ok ? ability.cooldown : 60; // за провал 3 секунды штрафа

        COOLDOWNS.computeIfAbsent(player.getUUID(), u -> new long[Ability.values().length])
                [ability.ordinal()] = now(player) + cooldown;
        Network.toPlayer(player, new Network.Cooldown(ability.ordinal(), cooldown));

        if (ok) {
            Network.toAllSeeing(player, new Network.Transform(player.getId(), ability.ordinal(), ability.duration));
            Abilities.use(player, ability);
        } else {
            player.displayClientMessage(Component.translatable("message.formmod.fail"), true);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) Abilities.tickVoids();
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        PENDING.clear();
        COOLDOWNS.clear();
        Abilities.clear();
    }
}
