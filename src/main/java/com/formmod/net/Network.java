package com.formmod.net;

import com.formmod.FormMod;
import com.formmod.client.ClientState;
import com.formmod.server.ServerLogic;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class Network {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(FormMod.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Request(int ability) {}
    public record Result(int token, boolean success) {}
    public record OpenGame(int token, int game, int ability) {}
    public record Transform(int entityId, int ability, int duration) {}
    public record Cooldown(int ability, int ticks) {}

    public static void register() {
        CHANNEL.messageBuilder(Request.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> b.writeVarInt(m.ability()))
                .decoder(b -> new Request(b.readVarInt()))
                .consumerMainThread((m, ctx) -> ServerLogic.request(ctx.get().getSender(), m.ability()))
                .add();
        CHANNEL.messageBuilder(Result.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> { b.writeInt(m.token()); b.writeBoolean(m.success()); })
                .decoder(b -> new Result(b.readInt(), b.readBoolean()))
                .consumerMainThread((m, ctx) -> ServerLogic.result(ctx.get().getSender(), m.token(), m.success()))
                .add();
        CHANNEL.messageBuilder(OpenGame.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> { b.writeInt(m.token()); b.writeVarInt(m.game()); b.writeVarInt(m.ability()); })
                .decoder(b -> new OpenGame(b.readInt(), b.readVarInt(), b.readVarInt()))
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ClientState.openGame(m.token(), m.game(), m.ability())))
                .add();
        CHANNEL.messageBuilder(Transform.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> { b.writeInt(m.entityId()); b.writeVarInt(m.ability()); b.writeVarInt(m.duration()); })
                .decoder(b -> new Transform(b.readInt(), b.readVarInt(), b.readVarInt()))
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ClientState.transform(m.entityId(), m.ability(), m.duration())))
                .add();
        CHANNEL.messageBuilder(Cooldown.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> { b.writeVarInt(m.ability()); b.writeVarInt(m.ticks()); })
                .decoder(b -> new Cooldown(b.readVarInt(), b.readVarInt()))
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ClientState.cooldown(m.ability(), m.ticks())))
                .add();
    }

    public static void toPlayer(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void toAllSeeing(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), message);
    }
}
