package io.github.nutant.rangelens.network;

import io.github.nutant.rangelens.client.Client;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.function.BiConsumer;

public final class LensNetwork {

    private LensNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event, BiConsumer<ServerPlayer, Request> submit) {
        var registrar = event.registrar("5");
        registrar.playToServer(Request.TYPE, StreamCodec.ofMember(Request::write, Request::read), (packet, context) -> {
            ServerPlayer player = (ServerPlayer) context.player();
            if (packet.valid(player)) submit.accept(player, packet);
            else reply(player, Result.empty(packet));
        });
        registrar.playToClient(Result.TYPE, StreamCodec.ofMember(Result::write, Result::read), (packet, context) -> Client.receive(packet));
    }

    public static void send(Request request) {
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(request);
    }

    public static void reply(ServerPlayer player, Result result) {
        PacketDistributor.sendToPlayer(player, result);
    }
}
