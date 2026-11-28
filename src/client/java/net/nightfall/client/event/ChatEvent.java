package net.nightfall.client.event;

public class ChatEvent extends Event {
	private String message;

	public ChatEvent(String message) {
		this.message = message;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}
}
