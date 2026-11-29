package net.nightfall.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.music.MusicManager;
import net.nightfall.client.music.MusicTrack;
import net.nightfall.client.theme.ThemeManager;
import net.nightfall.client.util.RenderUtils;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.List;

public class NightfallMusicScreen extends Screen {
	private static final String[] QUICK_CATS = {
		"All", "Online Search", "Favorites", "C418", "Minecraft Volume Alpha", "Minecraft Volume Beta", "Minecraft music discs", "Lena Raine"
	};

	private String searchQuery = "";
	private boolean searchFocused = false;
	private String selectedCategory = "All";
	private String selectedPlaylist = null;
	private int scrollOffset = 0;
	private boolean draggingVolume = false;
	private int volBarX, volBarW;

	public NightfallMusicScreen() {
		super(Component.literal("NIGHTFALL Music Player"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private int px() { return Math.max(16, (this.width - pw()) / 2); }
	private int py() { return Math.max(16, (this.height - ph()) / 2); }
	private int pw() { return Math.min(620, this.width - 32); }
	private int ph() { return Math.min(350, this.height - 32); }

	private List<MusicTrack> getVisibleTracks(MusicManager mm) {
		if (selectedPlaylist != null) {
			List<MusicTrack> list = mm.getPlaylistTracks(selectedPlaylist);
			if (searchQuery.isBlank()) return list;
			String q = searchQuery.toLowerCase();
			return list.stream().filter(t -> t.title().toLowerCase().contains(q) || t.artist().toLowerCase().contains(q)).toList();
		}
		return mm.search(searchQuery, selectedCategory);
	}

	private void triggerOnlineSearch(MusicManager mm, String queryOverride) {
		String q = (queryOverride != null ? queryOverride : searchQuery).trim();
		if (q.isEmpty()) q = "undress rehearsal phonk";
		searchQuery = q;
		selectedCategory = "Online Search";
		selectedPlaylist = null;
		scrollOffset = 0;
		mm.searchOnlineAsync(q);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		g.fill(0, 0, this.width, this.height, 0x88040308);
		NightfallClient client = NightfallClient.getInstance();
		MusicManager mm = client.getMusicManager();
		ThemeManager.ThemePreset theme = client.getThemeManager().getActiveTheme();
		int cornerR = Math.max(0, Math.min(14, client.getSettingsState().cornerRadius));

		int x = px();
		int y = py();
		int w = pw();
		int h = ph();

		RenderUtils.drawGlowPanel(g, x, y, w, h, cornerR, theme.background(), theme.accent(), theme.accentGlow(), client.getSettingsState().purpleGlow);

		// Header
		RenderUtils.drawRoundedRect(g, x + 1, y + 1, w - 2, 34, Math.max(0, cornerR - 1), theme.panel());
		g.horizontalLine(x + 8, x + w - 9, y + 35, RenderUtils.withAlpha(theme.border(), 170));
		g.text(this.font, client.getSettingsState().watermarkText + " Music Player", x + 14, y + 13, theme.textPrimary(), false);

		// Visualizer bars
		int vx = x + w - 62;
		for (int i = 0; i < 4; i++) {
			int barH = mm.isPlaying() ? 4 + (int) (Math.abs(Math.sin(System.currentTimeMillis() / 180.0 + i * 1.1)) * 11) : 4;
			g.fill(vx + i * 5, y + 23 - barH, vx + i * 5 + 3, y + 23, i % 2 == 0 ? theme.accent() : theme.cyanAccent());
		}

		RenderUtils.drawRoundedRect(g, x + w - 28, y + 8, 18, 18, 5, theme.panelAlt());
		g.centeredText(this.font, "X", x + w - 19, y + 13, theme.textPrimary());

		// Search bar + Online Search button
		int sx = x + 10;
		int sy = y + 41;
		int searchBtnW = 86;
		int sw = w - 24 - searchBtnW;
		RenderUtils.drawRoundedRect(g, sx, sy, sw, 20, 5, 0xFF0A0812);
		RenderUtils.drawRoundedOutline(g, sx, sy, sw, 20, 5, searchFocused ? theme.cyanAccent() : theme.border());
		String disp = searchQuery.isEmpty() && !searchFocused
			? "Search songs online (e.g. undress rehearsal phonk) or Minecraft OST..."
			: searchQuery + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
		if (this.font.width(disp) > sw - 14) disp = this.font.plainSubstrByWidth(disp, sw - 16);
		g.text(this.font, disp, sx + 8, sy + 6, searchQuery.isEmpty() && !searchFocused ? theme.textMuted() : theme.textPrimary(), false);

		int sbX = sx + sw + 4;
		boolean sbHov = RenderUtils.isHovered(mouseX, mouseY, sbX, sy, searchBtnW, 20);
		RenderUtils.drawRoundedRect(g, sbX, sy, searchBtnW, 20, 5, sbHov || mm.isOnlineSearching() ? theme.accent() : theme.panelAlt());
		RenderUtils.drawRoundedOutline(g, sbX, sy, searchBtnW, 20, 5, theme.accent());
		g.centeredText(this.font, mm.isOnlineSearching() ? "Searching..." : "Search Online", sbX + searchBtnW / 2, sy + 6, 0xFFFFFFFF);

		// Category / Playlist bar
		int catY = sy + 24;
		int cx = x + 10;
		for (String cat : QUICK_CATS) {
			String label = cat.replace("Minecraft ", "");
			int bw = this.font.width(label) + 10;
			if (cx + bw > x + w - 10) break;
			boolean active = selectedPlaylist == null && cat.equals(selectedCategory);
			RenderUtils.drawRoundedRect(g, cx, catY, bw, 15, 4, active ? theme.accent() : theme.panelAlt());
			g.centeredText(this.font, label, cx + bw / 2, catY + 4, active ? 0xFFFFFFFF : theme.textMuted());
			cx += bw + 4;
		}

		int bodyY = catY + 20;
		int bodyH = h - (bodyY - y) - 22;
		int listW = (int) (w * 0.48);
		int npW = w - listW - 26;
		int listX = x + 10;
		int npX = listX + listW + 6;

		// Track List
		RenderUtils.drawRoundedRect(g, listX, bodyY, listW, bodyH, Math.max(2, cornerR - 2), theme.panel());
		List<MusicTrack> tracks = getVisibleTracks(mm);
		int maxScroll = Math.max(0, tracks.size() * 22 - (bodyH - 8));
		scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

		g.enableScissor(listX + 2, bodyY + 4, listX + listW - 2, bodyY + bodyH - 4);
		int ty = bodyY + 5 - scrollOffset;
		if (tracks.isEmpty()) {
			if ("Online Search".equals(selectedCategory)) {
				g.centeredText(this.font, mm.isOnlineSearching() ? "Searching online streams..." : mm.getOnlineStatus(), listX + listW / 2, bodyY + 26, theme.cyanAccent());
				// Clickable quick prompt pills
				RenderUtils.drawRoundedRect(g, listX + 16, bodyY + 48, listW - 32, 18, 4, theme.panelAlt());
				g.centeredText(this.font, "Try: undress rehearsal phonk", listX + listW / 2, bodyY + 53, theme.textPrimary());
				RenderUtils.drawRoundedRect(g, listX + 16, bodyY + 72, listW - 32, 18, 4, theme.panelAlt());
				g.centeredText(this.font, "Try: dark phonk", listX + listW / 2, bodyY + 77, theme.textPrimary());
			} else {
				g.centeredText(this.font, "No matching local tracks — click Search Online", listX + listW / 2, bodyY + 30, theme.textMuted());
			}
		} else {
			for (MusicTrack t : tracks) {
				if (ty + 20 >= bodyY && ty <= bodyY + bodyH) {
					boolean active = t == mm.getCurrentTrack();
					boolean hov = RenderUtils.isHovered(mouseX, mouseY, listX + 5, ty, listW - 10, 20);
					if (active || hov) {
						RenderUtils.drawRoundedRect(g, listX + 5, ty, listW - 10, 20, 4, active ? RenderUtils.withAlpha(theme.accent(), 145) : theme.panelAlt());
					}
					String prefix = t.isOnline() ? "[WEB] " : "";
					String row = prefix + t.artist() + " - " + t.title();
					if (this.font.width(row) > listW - 44) row = this.font.plainSubstrByWidth(row, listW - 48) + "...";
					g.text(this.font, row, listX + 10, ty + 6, active ? 0xFFFFFFFF : theme.textPrimary(), false);

					boolean fav = mm.isFavorite(t.id());
					g.text(this.font, fav ? "*" : "+", listX + listW - 18, ty + 6, fav ? 0xFFFBBF24 : theme.textMuted(), false);
				}
				ty += 22;
			}
		}
		g.disableScissor();

		// Now Playing + Controls + Playlists Card
		RenderUtils.drawRoundedRect(g, npX, bodyY, npW, bodyH, Math.max(2, cornerR - 2), theme.panel());
		MusicTrack cur = mm.getCurrentTrack();
		if (cur != null) {
			int artX = npX + 12;
			int artY = bodyY + 12;
			int artSize = 54;
			drawAlbumArtwork(g, artX, artY, artSize, cur);

			int infoX = artX + artSize + 12;
			int infoW = npW - artSize - 32;
			g.text(this.font, trimToWidth(cur.artist(), infoW), infoX, artY + 6, theme.textMuted(), false);
			g.text(this.font, trimToWidth(cur.title(), infoW), infoX, artY + 19, theme.textPrimary(), false);
			g.text(this.font, trimToWidth(cur.album(), infoW), infoX, artY + 32, theme.cyanAccent(), false);

			// Progress bar
			int barX = npX + 12;
			int barY = artY + artSize + 12;
			int barW = npW - 24;
			int elapsed = mm.getElapsedSeconds();
			int dur = Math.max(1, cur.durationSeconds());
			double prog = Math.max(0.0, Math.min(1.0, (double) elapsed / dur));

			RenderUtils.drawRoundedRect(g, barX, barY, barW, 5, 2, 0xFF1F1633);
			RenderUtils.drawRoundedRect(g, barX, barY, Math.max(5, (int) (barW * prog)), 5, 2, theme.accent());
			String timeStr = String.format("%d:%02d / %s", elapsed / 60, elapsed % 60, cur.formattedDuration());
			g.text(this.font, timeStr, barX + barW - this.font.width(timeStr), barY + 9, theme.textMuted(), false);
			g.text(this.font, cur.providerLabel(), barX, barY + 9, theme.cyanAccent(), false);

			// Transport controls: Shuffle | Prev | Play/Pause | Stop | Next | Repeat
			int ctrlY = barY + 26;
			int btnW = 34;
			int gap = 5;
			int startX = npX + (npW - (btnW * 6 + gap * 5)) / 2;
			drawCtrl(g, startX, ctrlY, btnW, 20, mm.isShuffle() ? "SHF*" : "SHF", mm.isShuffle(), theme);
			drawCtrl(g, startX + (btnW + gap), ctrlY, btnW, 20, "<<", false, theme);
			drawCtrl(g, startX + (btnW + gap) * 2, ctrlY, btnW, 20, mm.isPlaying() ? "||" : "|>", mm.isPlaying(), theme);
			drawCtrl(g, startX + (btnW + gap) * 3, ctrlY, btnW, 20, "[]", false, theme);
			drawCtrl(g, startX + (btnW + gap) * 4, ctrlY, btnW, 20, ">>", false, theme);
			String rep = switch (mm.getRepeatMode()) {
				case OFF -> "R:0";
				case ALL -> "R:A";
				case ONE -> "R:1";
			};
			drawCtrl(g, startX + (btnW + gap) * 5, ctrlY, btnW, 20, rep, mm.getRepeatMode() != MusicManager.RepeatMode.OFF, theme);

			// Volume slider
			int vy = ctrlY + 28;
			g.text(this.font, "Vol " + (int) Math.round(mm.getVolume() * 100) + "%", barX, vy, theme.textMuted(), false);
			volBarX = barX + 54;
			volBarW = barW - 54;
			RenderUtils.drawRoundedRect(g, volBarX, vy + 2, volBarW, 5, 2, 0xFF1F1633);
			RenderUtils.drawRoundedRect(g, volBarX, vy + 2, Math.max(5, (int) (volBarW * mm.getVolume())), 5, 2, theme.accent());

			// Playlists row
			int plY = vy + 18;
			g.text(this.font, "Playlists:", barX, plY, theme.textMuted(), false);
			int pxBtn = barX + 54;
			for (String plName : mm.getPlaylists().keySet()) {
				int pwBtn = this.font.width(plName) + 10;
				if (pxBtn + pwBtn > npX + npW - 10) break;
				boolean plAct = plName.equals(selectedPlaylist);
				RenderUtils.drawRoundedRect(g, pxBtn, plY - 2, pwBtn, 14, 4, plAct ? theme.accent() : theme.panelAlt());
				g.centeredText(this.font, plName, pxBtn + pwBtn / 2, plY + 1, plAct ? 0xFFFFFFFF : theme.textPrimary());
				pxBtn += pwBtn + 4;
			}

			// Source disclosure note
			List<net.minecraft.util.FormattedCharSequence> notes = this.font.split(Component.literal(cur.sourceNote()), barW);
			int nyPos = plY + 18;
			for (var line : notes) {
				if (nyPos < bodyY + bodyH - 8) {
					g.text(this.font, line, barX, nyPos, theme.textMuted(), false);
					nyPos += 10;
				}
			}
		}

		g.centeredText(this.font, "Press Enter or click Search Online for web songs (Audius + Deezer)  |  M toggles Player", x + w / 2, y + h - 14, theme.textMuted());
	}

	private String trimToWidth(String text, int maxW) {
		if (this.font.width(text) <= maxW) return text;
		return this.font.plainSubstrByWidth(text, Math.max(10, maxW - 10)) + "...";
	}

	private void drawCtrl(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean active, ThemeManager.ThemePreset theme) {
		RenderUtils.drawRoundedRect(g, x, y, w, h, 5, active ? theme.accent() : theme.panelAlt());
		RenderUtils.drawRoundedOutline(g, x, y, w, h, 5, theme.border());
		g.centeredText(this.font, label, x + w / 2, y + 6, active ? 0xFFFFFFFF : theme.textPrimary());
	}

	private void drawAlbumArtwork(GuiGraphicsExtractor g, int x, int y, int size, MusicTrack track) {
		RenderUtils.drawRoundedRect(g, x, y, size, size, 6, track.artSecondaryColor());
		RenderUtils.drawRoundedRect(g, x + 4, y + 4, size - 8, (size - 8) / 3, 3, track.artPrimaryColor());
		RenderUtils.drawRoundedRect(g, x + size / 2 - 8, y + size / 2 - 4, 16, 16, 8, 0xFF0A0812);
		RenderUtils.drawRoundedRect(g, x + size / 2 - 3, y + size / 2 + 1, 6, 6, 3, track.artPrimaryColor());
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x();
		double mouseY = event.y();
		NightfallClient client = NightfallClient.getInstance();
		MusicManager mm = client.getMusicManager();

		int x = px();
		int y = py();
		int w = pw();
		int h = ph();

		if (RenderUtils.isHovered(mouseX, mouseY, x + w - 28, y + 8, 18, 18)) {
			this.onClose();
			return true;
		}

		int sx = x + 10;
		int sy = y + 41;
		int searchBtnW = 86;
		int sw = w - 24 - searchBtnW;
		searchFocused = RenderUtils.isHovered(mouseX, mouseY, sx, sy, sw, 20);

		int sbX = sx + sw + 4;
		if (RenderUtils.isHovered(mouseX, mouseY, sbX, sy, searchBtnW, 20)) {
			triggerOnlineSearch(mm, null);
			return true;
		}

		int catY = sy + 24;
		int cx = x + 10;
		for (String cat : QUICK_CATS) {
			String label = cat.replace("Minecraft ", "");
			int bw = this.font.width(label) + 10;
			if (cx + bw > x + w - 10) break;
			if (RenderUtils.isHovered(mouseX, mouseY, cx, catY, bw, 15)) {
				selectedCategory = cat;
				selectedPlaylist = null;
				scrollOffset = 0;
				return true;
			}
			cx += bw + 4;
		}

		int bodyY = catY + 20;
		int bodyH = h - (bodyY - y) - 22;
		int listW = (int) (w * 0.48);
		int npW = w - listW - 26;
		int listX = x + 10;
		int npX = listX + listW + 6;

		// Quick suggestion pills when Online Search is empty
		List<MusicTrack> tracks = getVisibleTracks(mm);
		if (tracks.isEmpty() && "Online Search".equals(selectedCategory)) {
			if (RenderUtils.isHovered(mouseX, mouseY, listX + 16, bodyY + 48, listW - 32, 18)) {
				triggerOnlineSearch(mm, "undress rehearsal phonk");
				return true;
			}
			if (RenderUtils.isHovered(mouseX, mouseY, listX + 16, bodyY + 72, listW - 32, 18)) {
				triggerOnlineSearch(mm, "dark phonk");
				return true;
			}
		}

		// Track list clicks
		int ty = bodyY + 5 - scrollOffset;
		for (MusicTrack t : tracks) {
			if (RenderUtils.isHovered(mouseX, mouseY, listX + 5, ty, listW - 10, 20) && mouseY >= bodyY && mouseY <= bodyY + bodyH) {
				if (mouseX >= listX + listW - 26) {
					mm.toggleFavorite(t.id());
				} else {
					mm.play(t);
				}
				return true;
			}
			ty += 22;
		}

		// Transport controls & Volume & Playlists
		int ctrlY = bodyY + 12 + 54 + 12 + 26;
		int btnW = 34;
		int gap = 5;
		int startX = npX + (npW - (btnW * 6 + gap * 5)) / 2;
		if (RenderUtils.isHovered(mouseX, mouseY, startX, ctrlY, btnW, 20)) { mm.toggleShuffle(); return true; }
		if (RenderUtils.isHovered(mouseX, mouseY, startX + (btnW + gap), ctrlY, btnW, 20)) { mm.previous(tracks); return true; }
		if (RenderUtils.isHovered(mouseX, mouseY, startX + (btnW + gap) * 2, ctrlY, btnW, 20)) { mm.togglePlayPause(); return true; }
		if (RenderUtils.isHovered(mouseX, mouseY, startX + (btnW + gap) * 3, ctrlY, btnW, 20)) { mm.stop(); return true; }
		if (RenderUtils.isHovered(mouseX, mouseY, startX + (btnW + gap) * 4, ctrlY, btnW, 20)) { mm.next(tracks); return true; }
		if (RenderUtils.isHovered(mouseX, mouseY, startX + (btnW + gap) * 5, ctrlY, btnW, 20)) { mm.cycleRepeatMode(); return true; }

		int vy = ctrlY + 28;
		if (volBarW > 0 && RenderUtils.isHovered(mouseX, mouseY, volBarX, vy - 2, volBarW, 12)) {
			draggingVolume = true;
			mm.setVolume((float) ((mouseX - volBarX) / volBarW));
			return true;
		}

		int plY = vy + 18;
		int barX = npX + 12;
		int pxBtn = barX + 54;
		for (String plName : mm.getPlaylists().keySet()) {
			int pwBtn = this.font.width(plName) + 10;
			if (pxBtn + pwBtn > npX + npW - 10) break;
			if (RenderUtils.isHovered(mouseX, mouseY, pxBtn, plY - 2, pwBtn, 14)) {
				selectedPlaylist = plName.equals(selectedPlaylist) ? null : plName;
				scrollOffset = 0;
				return true;
			}
			pxBtn += pwBtn + 4;
		}

		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (draggingVolume && volBarW > 0) {
			NightfallClient.getInstance().getMusicManager().setVolume((float) ((event.x() - volBarX) / volBarW));
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		draggingVolume = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scrollOffset = Math.max(0, scrollOffset - (int) (scrollY * 18));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (searchFocused) {
			if (key == InputConstants.KEY_RETURN || key == 335) {
				triggerOnlineSearch(NightfallClient.getInstance().getMusicManager(), null);
				return true;
			}
			if (key == InputConstants.KEY_BACKSPACE && !searchQuery.isEmpty()) {
				searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
				scrollOffset = 0;
				return true;
			}
			if (key == InputConstants.KEY_ESCAPE) {
				searchFocused = false;
				return true;
			}
		} else if (key == NightfallClient.getInstance().getKeybindManager().getMusicPlayerKey()) {
			this.onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (searchFocused && event.isAllowedChatCharacter()) {
			searchQuery += event.codepointAsString();
			scrollOffset = 0;
			return true;
		}
		return super.charTyped(event);
	}
}
