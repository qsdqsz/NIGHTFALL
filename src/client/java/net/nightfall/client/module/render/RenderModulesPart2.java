package net.nightfall.client.module.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.NumberSetting;
import net.nightfall.client.setting.StringSetting;

import java.util.*;

public final class RenderModulesPart2 {
	private RenderModulesPart2() {}

	public static void registerAll(ModuleManager mm) {
		mm.register(new SkeletonESP());
		mm.register(new HealthESP());
		mm.register(new ArmorESP());
		mm.register(new Search());
		mm.register(new Breadcrumbs());
		mm.register(new HoleESP());
		mm.register(new LogoutSpots());
		mm.register(new BetterTab());
		mm.register(new BetterTooltips());
	}

	public static class SkeletonESP extends Module implements RenderModules.WorldGizmoRenderer {
		public SkeletonESP() {
			super("Skeleton ESP", "Draws limb/spine bone lines over nearby players.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (Player p : mc.level.players()) {
				if (p == mc.player) continue;
				Vec3 base = p.position();
				Vec3 pelvis = base.add(0, 0.75, 0);
				Vec3 shoulders = base.add(0, 1.4, 0);
				Vec3 head = base.add(0, 1.75, 0);
				Gizmos.line(pelvis, head, 0xFFC77DFF, 1.5f).setAlwaysOnTop();
				Gizmos.line(shoulders.add(-0.32, 0, 0), shoulders.add(0.32, 0, 0), 0xFFC77DFF, 1.5f).setAlwaysOnTop();
				Gizmos.line(pelvis, base.add(-0.15, 0, 0), 0xFF38BDF8, 1.5f).setAlwaysOnTop();
				Gizmos.line(pelvis, base.add(0.15, 0, 0), 0xFF38BDF8, 1.5f).setAlwaysOnTop();
			}
		}
	}

	public static class HealthESP extends Module implements RenderModules.WorldGizmoRenderer {
		public HealthESP() {
			super("Health ESP", "Displays numeric HP tags above living entities.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (!(e instanceof LivingEntity le) || le == mc.player || mc.player.distanceTo(le) > 32) continue;
				float hp = le.getHealth();
				int col = hp > le.getMaxHealth() * 0.5f ? 0xFF4ADE80 : 0xFFF43F5E;
				Gizmos.billboardText(String.format(java.util.Locale.ROOT, "%.1f HP", hp),
					le.position().add(0, le.getBbHeight() + 0.35, 0), TextGizmo.Style.forColorAndCentered(col)).setAlwaysOnTop();
			}
		}
	}

	public static class ArmorESP extends Module implements RenderModules.WorldGizmoRenderer {
		public ArmorESP() {
			super("Armor ESP", "Shows equipped armor piece count above nearby players.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (Player p : mc.level.players()) {
				if (p == mc.player) continue;
				int pieces = 0;
				for (EquipmentSlot s : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
					if (!p.getItemBySlot(s).isEmpty()) pieces++;
				}
				Gizmos.billboardText("Armor: " + pieces + "/4", p.position().add(0, p.getBbHeight() + 0.9, 0),
					TextGizmo.Style.forColorAndCentered(0xFF38BDF8)).setAlwaysOnTop();
			}
		}
	}

	public static class Search extends Module implements RenderModules.WorldGizmoRenderer {
		private final StringSetting blockQuery = addSetting(new StringSetting("Block Filter", "Block ID substring to highlight", "spawner"));
		private final NumberSetting radius = addSetting(new NumberSetting("Radius", "Block search radius", 20, 8, 32, 2));

		public Search() {
			super("Search", "Finds and highlights any block matching your search filter.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			String q = blockQuery.get().trim().toLowerCase();
			if (q.isEmpty()) return;
			BlockPos c = mc.player.blockPosition();
			int r = radius.getInt();
			for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -12, -r), c.offset(r, 12, r))) {
				Block b = mc.level.getBlockState(pos).getBlock();
				if (b != Blocks.AIR && b.toString().toLowerCase().contains(q)) {
					Gizmos.cuboid(pos.immutable(), GizmoStyle.stroke(0xFF38BDF8, 2.0f)).setAlwaysOnTop();
				}
			}
		}
	}

	public static class Breadcrumbs extends Module implements RenderModules.WorldGizmoRenderer {
		private final List<Vec3> trail = new ArrayList<>();

		public Breadcrumbs() {
			super("Breadcrumbs", "Draws a glowing purple path behind your movement.", Category.RENDER);
		}

		@Override
		protected void onDisable() {
			trail.clear();
		}

		@Override
		public void onTick() {
			if (mc.player == null) return;
			Vec3 pos = mc.player.position().add(0, 0.1, 0);
			if (trail.isEmpty() || trail.get(trail.size() - 1).distanceTo(pos) > 0.6) {
				trail.add(pos);
				if (trail.size() > 300) trail.remove(0);
			}
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (int i = 1; i < trail.size(); i++) {
				Gizmos.line(trail.get(i - 1), trail.get(i), 0xFFC77DFF, 2.0f);
			}
		}
	}

	public static class HoleESP extends Module implements RenderModules.WorldGizmoRenderer {
		private final NumberSetting radius = addSetting(new NumberSetting("Radius", "Hole scan radius", 10, 4, 18, 2));

		public HoleESP() {
			super("Hole ESP", "Highlights safe 1x1 obsidian/bedrock PvP holes nearby.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			BlockPos c = mc.player.blockPosition();
			int r = radius.getInt();
			for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -4, -r), c.offset(r, 4, r))) {
				if (!mc.level.getBlockState(p).isAir() || !mc.level.getBlockState(p.above()).isAir()) continue;
				if (!isBlastSafe(mc, p.below())) continue;
				if (isBlastSafe(mc, p.north()) && isBlastSafe(mc, p.south()) && isBlastSafe(mc, p.east()) && isBlastSafe(mc, p.west())) {
					boolean allBedrock = mc.level.getBlockState(p.below()).is(Blocks.BEDROCK)
						&& mc.level.getBlockState(p.north()).is(Blocks.BEDROCK)
						&& mc.level.getBlockState(p.south()).is(Blocks.BEDROCK);
					int col = allBedrock ? 0xFF4ADE80 : 0xFFA855F7;
					AABB box = new AABB(p.getX(), p.getY(), p.getZ(), p.getX() + 1, p.getY() + 0.1, p.getZ() + 1);
					Gizmos.cuboid(box, GizmoStyle.strokeAndFill(col, 2.0f, (col & 0x00FFFFFF) | 0x44000000));
				}
			}
		}

		private boolean isBlastSafe(Minecraft mc, BlockPos p) {
			Block b = mc.level.getBlockState(p).getBlock();
			return b == Blocks.OBSIDIAN || b == Blocks.BEDROCK || b == Blocks.CRYING_OBSIDIAN;
		}
	}

	public static class LogoutSpots extends Module implements RenderModules.WorldGizmoRenderer {
		private final Map<String, Vec3> lastSeen = new LinkedHashMap<>();
		private final Map<String, Vec3> loggedOut = new LinkedHashMap<>();

		public LogoutSpots() {
			super("Logout Spots", "Marks where players leave render distance or disconnect.", Category.RENDER);
		}

		@Override
		protected void onDisable() {
			lastSeen.clear();
			loggedOut.clear();
		}

		@Override
		public void onTick() {
			if (mc.level == null || mc.player == null) return;
			Set<String> present = new HashSet<>();
			for (Player p : mc.level.players()) {
				if (p == mc.player) continue;
				String name = p.getName().getString();
				present.add(name);
				lastSeen.put(name, p.position());
				loggedOut.remove(name);
			}
			for (var entry : lastSeen.entrySet()) {
				if (!present.contains(entry.getKey())) {
					loggedOut.put(entry.getKey(), entry.getValue());
				}
			}
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (var e : loggedOut.entrySet()) {
				Vec3 p = e.getValue();
				Gizmos.cuboid(new AABB(p.x - 0.3, p.y, p.z - 0.3, p.x + 0.3, p.y + 1.8, p.z + 0.3), GizmoStyle.stroke(0xFFF43F5E, 2.0f)).setAlwaysOnTop();
				Gizmos.billboardText("Logout: " + e.getKey(), p.add(0, 2.1, 0), TextGizmo.Style.forColorAndCentered(0xFFFCA5A5)).setAlwaysOnTop();
			}
		}
	}

	public static class BetterTab extends Module {
		public BetterTab() {
			super("Better Tab", "Tracks extended player latency & friend tags for tab/HUD lists.", Category.RENDER,
				ModuleStatus.PARTIAL, "Exposes enhanced server player info in HUD; vanilla tab width preserved.");
		}
	}

	public static class BetterTooltips extends Module {
		public BetterTooltips() {
			super("Better Tooltips", "Inspects held item durability & enchantment summary.", Category.RENDER,
				ModuleStatus.PARTIAL, "Provides item durability & shulker summary data to HUD overlays.");
		}
	}
}
