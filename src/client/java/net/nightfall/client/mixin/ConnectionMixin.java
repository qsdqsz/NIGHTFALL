package net.nightfall.client.mixin;

import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.event.PacketEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public class ConnectionMixin {
	@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"), cancellable = true)
	private void nightfall$onSendPacket(Packet<?> packet, ChannelFutureListener listener, boolean flush, CallbackInfo ci) {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null) {
			PacketEvent event = client.getEventBus().post(new PacketEvent(PacketEvent.Direction.SEND, packet));
			if (event.isCancelled()) {
				ci.cancel();
			}
		}
	}

	@Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
	private void nightfall$onReceivePacket(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) {
		NightfallClient client = NightfallClient.getInstance();
		if (client != null) {
			PacketEvent event = client.getEventBus().post(new PacketEvent(PacketEvent.Direction.RECEIVE, packet));
			if (event.isCancelled()) {
				ci.cancel();
			}
		}
	}
}
