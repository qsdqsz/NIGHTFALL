package net.nightfall.client.music;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import net.nightfall.NightfallMod;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class OnlineAudioPlayer {
	private static final HttpClient HTTP = HttpClient.newBuilder()
		.connectTimeout(Duration.ofSeconds(8))
		.followRedirects(HttpClient.Redirect.NORMAL)
		.build();

	private final AtomicInteger sessionCounter = new AtomicInteger(0);
	private final AtomicBoolean paused = new AtomicBoolean(false);
	private final AtomicBoolean active = new AtomicBoolean(false);
	private volatile float volume = 0.72f;
	private volatile long decodedFramesMs = 0L;
	private volatile String lastError = null;
	private volatile Thread workerThread;

	public void playAsync(String streamUrl, float initialVolume, Runnable onFinished) {
		stop();
		if (streamUrl == null || streamUrl.isBlank()) return;

		int session = sessionCounter.incrementAndGet();
		this.volume = Math.max(0f, Math.min(1f, initialVolume));
		this.paused.set(false);
		this.active.set(true);
		this.decodedFramesMs = 0L;
		this.lastError = null;

		Thread t = new Thread(() -> runStream(session, streamUrl, onFinished), "NIGHTFALL-OnlineAudio-" + session);
		t.setDaemon(true);
		this.workerThread = t;
		t.start();
	}

	private void runStream(int session, String streamUrl, Runnable onFinished) {
		SourceDataLine line = null;
		InputStream rawStream = null;
		Bitstream bitstream = null;
		boolean completedNormally = false;

		try {
			HttpRequest req = HttpRequest.newBuilder()
				.uri(URI.create(streamUrl))
				.timeout(Duration.ofSeconds(15))
				.header("User-Agent", "NIGHTFALL-Client/1.0")
				.GET()
				.build();

			HttpResponse<InputStream> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
			if (session != sessionCounter.get()) return;
			if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
				lastError = "Stream HTTP " + resp.statusCode();
				return;
			}

			rawStream = new BufferedInputStream(resp.body(), 65536);
			bitstream = new Bitstream(rawStream);
			Decoder decoder = new Decoder();

			byte[] pcmBuf = new byte[8192];
			while (session == sessionCounter.get() && active.get()) {
				if (paused.get()) {
					if (line != null && line.isRunning()) {
						line.stop();
					}
					Thread.sleep(25);
					continue;
				} else if (line != null && !line.isRunning()) {
					line.start();
				}

				Header frameHeader = bitstream.readFrame();
				if (frameHeader == null) {
					completedNormally = true;
					break;
				}

				SampleBuffer output = (SampleBuffer) decoder.decodeFrame(frameHeader, bitstream);
				if (output != null) {
					if (line == null) {
						AudioFormat fmt = new AudioFormat(
							output.getSampleFrequency(),
							16,
							output.getChannelCount(),
							true,
							false
						);
						DataLine.Info info = new DataLine.Info(SourceDataLine.class, fmt);
						line = (SourceDataLine) AudioSystem.getLine(info);
						line.open(fmt, 16384);
						line.start();
					}

					short[] samples = output.getBuffer();
					int sampleCount = output.getBufferLength();
					int byteLen = sampleCount * 2;
					if (pcmBuf.length < byteLen) {
						pcmBuf = new byte[byteLen];
					}

					float gain = volume * volume; // perceptual curve
					for (int i = 0; i < sampleCount; i++) {
						int scaled = Math.round(samples[i] * gain);
						if (scaled > 32767) scaled = 32767;
						else if (scaled < -32768) scaled = -32768;
						pcmBuf[i * 2] = (byte) (scaled & 0xFF);
						pcmBuf[i * 2 + 1] = (byte) ((scaled >> 8) & 0xFF);
					}

					line.write(pcmBuf, 0, byteLen);
					decodedFramesMs += Math.round(frameHeader.ms_per_frame());
				}
				bitstream.closeFrame();
			}

			if (completedNormally && line != null && session == sessionCounter.get()) {
				line.drain();
			}
		} catch (InterruptedException ignored) {
			Thread.currentThread().interrupt();
		} catch (Exception e) {
			lastError = e.getMessage();
			NightfallMod.LOGGER.warn("Online audio playback error: {}", e.getMessage());
		} finally {
			if (bitstream != null) {
				try { bitstream.close(); } catch (Exception ignored) {}
			}
			if (rawStream != null) {
				try { rawStream.close(); } catch (Exception ignored) {}
			}
			if (line != null) {
				try {
					line.stop();
					line.flush();
					line.close();
				} catch (Exception ignored) {}
			}
			if (session == sessionCounter.get()) {
				active.set(false);
				if (completedNormally && onFinished != null) {
					onFinished.run();
				}
			}
		}
	}

	public void pause() {
		paused.set(true);
	}

	public void resume() {
		paused.set(false);
	}

	public void stop() {
		sessionCounter.incrementAndGet();
		active.set(false);
		paused.set(false);
		decodedFramesMs = 0L;
		Thread t = workerThread;
		if (t != null) {
			t.interrupt();
			workerThread = null;
		}
	}

	public void setVolume(float vol) {
		this.volume = Math.max(0f, Math.min(1f, vol));
	}

	public boolean isPlaying() {
		return active.get() && !paused.get();
	}

	public boolean isPaused() {
		return active.get() && paused.get();
	}

	public long getElapsedMs() {
		return decodedFramesMs;
	}

	public String getLastError() {
		return lastError;
	}
}
