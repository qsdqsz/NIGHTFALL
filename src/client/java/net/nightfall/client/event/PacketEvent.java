package net.nightfall.client.event;

import net.minecraft.network.protocol.Packet;

public class PacketEvent extends Event {
	public enum Direction { SEND, RECEIVE }

	private final Direction direction;
	private final Packet<?> packet;

	public PacketEvent(Direction direction, Packet<?> packet) {
		this.direction = direction;
		this.packet = packet;
	}

	public Direction getDirection() {
		return direction;
	}

	public Packet<?> getPacket() {
		return packet;
	}
}
