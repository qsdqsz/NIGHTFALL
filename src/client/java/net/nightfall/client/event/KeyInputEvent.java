package net.nightfall.client.event;

public class KeyInputEvent extends Event {
	private final int keyCode;
	private final int action;
	private final int modifiers;

	public KeyInputEvent(int keyCode, int action, int modifiers) {
		this.keyCode = keyCode;
		this.action = action;
		this.modifiers = modifiers;
	}

	public int getKeyCode() {
		return keyCode;
	}

	public int getAction() {
		return action;
	}

	public int getModifiers() {
		return modifiers;
	}
}
