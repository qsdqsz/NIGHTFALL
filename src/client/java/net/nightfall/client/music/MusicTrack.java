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
	int artSecondaryColor
) {
	public String formattedDuration() {
		int mins = durationSeconds / 60;
		int secs = durationSeconds % 60;
		return String.format("%d:%02d", mins, secs);
	}
}
