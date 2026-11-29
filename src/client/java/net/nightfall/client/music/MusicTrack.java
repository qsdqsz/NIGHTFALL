package net.nightfall.client.music;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

import java.util.List;

public record MusicTrack(
	String id,
	String title,
	String artist,
	String album,
	List<String> categories,
	int durationSeconds,
	Holder<SoundEvent> soundEvent,
	boolean exactTrackPlayback,
	String sourceNote,
	int artPrimaryColor,
	int artSecondaryColor,
	String streamUrl,
	String providerLabel
) {
	public MusicTrack(
		String id,
		String title,
		String artist,
		String album,
		List<String> categories,
		int durationSeconds,
		Holder<SoundEvent> soundEvent,
		boolean exactTrackPlayback,
		String sourceNote,
		int artPrimaryColor,
		int artSecondaryColor
	) {
		this(
			id,
			title,
			artist,
			album,
			categories,
			durationSeconds,
			soundEvent,
			exactTrackPlayback,
			sourceNote,
			artPrimaryColor,
			artSecondaryColor,
			null,
			exactTrackPlayback ? "Exact Local Track" : "Vanilla SoundEvent Pool"
		);
	}

	public boolean isOnline() {
		return streamUrl != null && !streamUrl.isBlank();
	}

	public String formattedDuration() {
		int mins = durationSeconds / 60;
		int secs = durationSeconds % 60;
		return String.format("%d:%02d", mins, secs);
	}
}
