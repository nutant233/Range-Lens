package io.github.nutant.rangelens.network;

import io.github.nutant.rangelens.Lens;
import io.github.nutant.rangelens.client.Client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.BiConsumer;

public final class LensNetwork {

    private static final String VERSION = "4";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Lens.ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private LensNetwork() {}

    public static void register(BiConsumer<ServerPlayer, Request> submit) {
        CHANNEL.messageBuilder(Request.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Request::write).decoder(Request::read)
                .consumer((packet, context) -> {
                    var ctx = context.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer player = ctx.getSender();
                        if (player == null) return;
                        if (packet.valid(player)) submit.accept(player, packet);
                        else reply(player, Result.empty(packet));
                    });
                    ctx.setPacketHandled(true);
                }).add();
        CHANNEL.messageBuilder(Result.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Result::write).decoder(Result::read)
                .consumer((packet, context) -> {
                    var ctx = context.get();
                    ctx.enqueueWork(() -> Client.receive(packet));
                    ctx.setPacketHandled(true);
                }).add();
    }

    public static void send(Request request) {
        CHANNEL.sendToServer(request);
    }

    public static void reply(ServerPlayer player, Result result) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), result);
    }
}
