package net.nightfall.client.module;

public enum ModuleStatus {
	IMPLEMENTED("Implemented", "Fully functional client-side implementation"),
	SERVER_DEPENDENT("Server-Dependent", "Works in singleplayer or permissive servers; subject to server checks"),
	PARTIAL("Partial", "Core client logic implemented; advanced protocol/external hooks limited"),
	UNAVAILABLE("Unavailable", "Requires external native library, online API, or server-side mod");

	private final String label;
	private final String detail;

	ModuleStatus(String label, String detail) {
		this.label = label;
		this.detail = detail;
	}

	public String getLabel() {
		return label;
	}

	public String getDetail() {
		return detail;
	}
}
