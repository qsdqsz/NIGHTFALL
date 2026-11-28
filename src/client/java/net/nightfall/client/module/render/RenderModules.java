package net.nightfall.client.module.render;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.BooleanSetting;
import net.nightfall.client.setting.ColorSetting;
import net.nightfall.client.setting.NumberSetting;
import net.nightfall.client.setting.StringSetting;

public final class RenderModules {
	private RenderModules() {}

	public static void registerAll(ModuleManager mm) {
		mm.register(new Fullbright());
		mm.register(new ESP());
		mm.register(new PlayerESP());
		mm.register(new EntityESP());
		mm.register(new StorageESP());
		mm.register(new Tracers());
		mm.register(new Nametags());
		mm.register(new XRay());
		mm.register(new FreeLook());
		mm.register(new Zoom());
		mm.register(new Waypoints());
		mm.register(new Trajectories());
		mm.register(new ItemESP());
		mm.register(new BlockOverlay());
		mm.register(new Chams());
		mm.register(new CameraClip());
		mm.register(new Fog());
		RenderModulesPart2.registerAll(mm);

		LevelRenderEvents.BEFORE_GIZMOS.register(ctx -> {
			Minecraft mc = Minecraft.getInstance();
			NightfallClient client = NightfallClient.getInstance();
			if (client == null || mc.player == null || mc.level == null) return;
			for (Module m : client.getModuleManager().getModules()) {
				if (m.isEnabled() && m instanceof WorldGizmoRenderer renderer) {
					renderer.renderWorldGizmos(mc);
				}
			}
		});
	}

	public interface WorldGizmoRenderer {
		void renderWorldGizmos(Minecraft mc);
	}

	public static class Fullbright extends Module {
		private double previousGamma = 1.0;

		public Fullbright() {
			super("Fullbright", "Maximizes gamma and applies client Night Vision so dark areas stay clear.", Category.RENDER);
		}

		@Override
		protected void onEnable() {
			if (mc.options != null) {
				previousGamma = mc.options.gamma().get();
				mc.options.gamma().set(16.0);
			}
		}

		@Override
		protected void onDisable() {
			if (mc.options != null) {
				mc.options.gamma().set(Math.min(1.0, previousGamma));
			}
			if (mc.player != null) {
				mc.player.removeEffect(MobEffects.NIGHT_VISION);
			}
		}

		@Override
		public void onTick() {
			if (mc.player != null) {
				mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
			}
		}
	}

	public static class ESP extends Module implements WorldGizmoRenderer {
		private final ColorSetting color = addSetting(new ColorSetting("Color", "ESP box color", 0xFFC77DFF));
		private final NumberSetting lineWidth = addSetting(new NumberSetting("Width", "Outline stroke width", 2.0, 1.0, 4.0, 0.5));

		public ESP() {
			super("ESP", "Draws glowing 3D bounding boxes around nearby entities.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (!(e instanceof LivingEntity) || e == mc.player) continue;
				int c = e instanceof Player ? 0xFF38BDF8 : color.get();
				Gizmos.cuboid(e.getBoundingBox(), GizmoStyle.stroke(c, lineWidth.getFloat())).setAlwaysOnTop();
			}
		}
	}

	public static class PlayerESP extends Module implements WorldGizmoRenderer {
		private final ColorSetting color = addSetting(new ColorSetting("Color", "Player ESP color", 0xFF38BDF8));

		public PlayerESP() {
			super("Player ESP", "Highlights other players with high-contrast 3D boxes.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (Player p : mc.level.players()) {
				if (p == mc.player) continue;
				Gizmos.cuboid(p.getBoundingBox(), GizmoStyle.stroke(color.get(), 2.2f)).setAlwaysOnTop();
			}
		}
	}

	public static class EntityESP extends Module implements WorldGizmoRenderer {
		private final BooleanSetting hostiles = addSetting(new BooleanSetting("Hostiles", "Show hostile mobs", true));
		private final BooleanSetting passives = addSetting(new BooleanSetting("Passives", "Show passive mobs", true));

		public EntityESP() {
			super("Entity ESP", "Color-codes hostile and passive entities in 3D.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (!(e instanceof LivingEntity) || e instanceof Player) continue;
				boolean isHostile = e instanceof Monster;
				if (isHostile && !hostiles.get()) continue;
				if (!isHostile && !passives.get()) continue;
				int c = isHostile ? 0xFFF43F5E : 0xFF34D399;
				Gizmos.cuboid(e.getBoundingBox(), GizmoStyle.stroke(c, 1.8f)).setAlwaysOnTop();
			}
		}
	}

	public static class StorageESP extends Module implements WorldGizmoRenderer {
		private final NumberSetting radius = addSetting(new NumberSetting("Radius", "Block entity scan radius", 32, 8, 64, 4));

		public StorageESP() {
			super("Storage ESP", "Highlights nearby chests, barrels, shulker boxes, ender chests, and hoppers.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			BlockPos center = mc.player.blockPosition();
			int r = radius.getInt();
			int maxR = Math.min(r, 28);
			for (BlockPos pos : BlockPos.betweenClosed(center.offset(-maxR, -16, -maxR), center.offset(maxR, 16, maxR))) {
				BlockEntity be = mc.level.getBlockEntity(pos);
				if (be == null) continue;
				int c = 0;
				if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity) c = 0xFFFBBF24;
				else if (be instanceof EnderChestBlockEntity) c = 0xFFC084FC;
				else if (be instanceof ShulkerBoxBlockEntity) c = 0xFFF472B6;
				else if (be instanceof HopperBlockEntity || be instanceof AbstractFurnaceBlockEntity) c = 0xFF94A3B8;
				if (c != 0) {
					Gizmos.cuboid(pos.immutable(), GizmoStyle.stroke(c, 2.0f)).setAlwaysOnTop();
				}
			}
		}
	}

	public static class Tracers extends Module implements WorldGizmoRenderer {
		private final BooleanSetting playersOnly = addSetting(new BooleanSetting("Players Only", "Trace players only", true));
		private final ColorSetting color = addSetting(new ColorSetting("Color", "Tracer line color", 0xFF9D4EDD));

		public Tracers() {
			super("Tracers", "Draws directional 3D lines from your view toward entities.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			Vec3 start = mc.gameRenderer.mainCamera().position().add(Vec3.directionFromRotation(mc.player.getXRot(), mc.player.getYRot()).scale(1.2));
			for (Entity e : mc.level.entitiesForRendering()) {
				if (!(e instanceof LivingEntity) || e == mc.player) continue;
				if (playersOnly.get() && !(e instanceof Player)) continue;
				Vec3 target = e.position().add(0, e.getBbHeight() * 0.5, 0);
				Gizmos.line(start, target, e instanceof Player ? 0xFF38BDF8 : color.get(), 1.5f).setAlwaysOnTop();
			}
		}
	}

	public static class Nametags extends Module implements WorldGizmoRenderer {
		public Nametags() {
			super("Nametags", "Displays clear floating name, health, and distance labels above players.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (Player p : mc.level.players()) {
				if (p == mc.player) continue;
				String label = String.format(java.util.Locale.ROOT, "%s [%.1f HP | %.0fm]", p.getName().getString(), p.getHealth(), mc.player.distanceTo(p));
				Gizmos.billboardText(label, p.position().add(0, p.getBbHeight() + 0.65, 0),
					TextGizmo.Style.forColorAndCentered(0xFFF5F3FF).withScale(1.1f)).setAlwaysOnTop();
			}
		}
	}

	public static class XRay extends Module implements WorldGizmoRenderer {
		private final NumberSetting radius = addSetting(new NumberSetting("Scan Radius", "Ore highlight scan radius", 18, 8, 32, 2));

		public XRay() {
			super("X-Ray", "Highlights valuable ore blocks around you through terrain.", Category.RENDER,
				ModuleStatus.PARTIAL, "Uses 3D Gizmo ore highlighting without breaking vanilla chunk culling.");
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			BlockPos c = mc.player.blockPosition();
			int r = radius.getInt();
			for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -16, -r), c.offset(r, 16, r))) {
				Block b = mc.level.getBlockState(pos).getBlock();
				int col = 0;
				if (b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE) col = 0xFF22D3EE;
				else if (b == Blocks.ANCIENT_DEBRIS) col = 0xFFF43F5E;
				else if (b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE) col = 0xFF10B981;
				else if (b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE) col = 0xFFFACC15;
				else if (b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE) col = 0xFFE2E8F0;
				if (col != 0) {
					Gizmos.cuboid(pos.immutable(), GizmoStyle.stroke(col, 2.0f)).setAlwaysOnTop();
				}
			}
		}
	}

	public static class FreeLook extends Module {
		private float lockedYaw;

		public FreeLook() {
			super("Free Look", "Locks movement yaw while allowing camera inspection.", Category.RENDER,
				ModuleStatus.PARTIAL, "Preserves movement direction; full detached 3rd-person orbit depends on camera hooks.");
		}

		@Override
		protected void onEnable() {
			if (mc.player != null) lockedYaw = mc.player.getYRot();
		}

		@Override
		protected void onDisable() {
			if (mc.player != null) mc.player.setYRot(lockedYaw);
		}
	}

	public static class Zoom extends Module {
		private final NumberSetting factor = addSetting(new NumberSetting("Zoom Factor", "FOV magnification", 3.0, 1.5, 8.0, 0.5, "x"));

		public Zoom() {
			super("Zoom", "Smoothly narrows camera FOV for long-distance inspection.", Category.RENDER);
		}

		public float getZoomFactor() { return factor.getFloat(); }

		@Override
		public String getHudTag() { return factor.formatValue(); }
	}

	public static class Waypoints extends Module implements WorldGizmoRenderer {
		private final StringSetting newLabel = addSetting(new StringSetting("Waypoint Label", "Label for .waypoint or auto-mark", "Home"));
		private BlockPos savedPos;

		public Waypoints() {
			super("Waypoints", "Marks your saved coordinate with a 3D pillar and distance label.", Category.RENDER);
		}

		@Override
		protected void onEnable() {
			if (mc.player != null && savedPos == null) {
				savedPos = mc.player.blockPosition();
			}
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			if (savedPos == null) return;
			AABB pillar = new AABB(savedPos.getX() + 0.2, savedPos.getY(), savedPos.getZ() + 0.2, savedPos.getX() + 0.8, savedPos.getY() + 12, savedPos.getZ() + 0.8);
			Gizmos.cuboid(pillar, GizmoStyle.stroke(0xFFC77DFF, 2.0f)).setAlwaysOnTop();
			double d = Math.sqrt(mc.player.blockPosition().distSqr(savedPos));
			Gizmos.billboardText(newLabel.get() + " (" + (int) d + "m)", Vec3.atCenterOf(savedPos).add(0, 2.2, 0),
				TextGizmo.Style.forColorAndCentered(0xFF38BDF8)).setAlwaysOnTop();
		}
	}

	public static class Trajectories extends Module implements WorldGizmoRenderer {
		public Trajectories() {
			super("Trajectories", "Simulates and draws the predicted flight path of bows and throwables.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			Vec3 pos = mc.player.getEyePosition();
			Vec3 dir = Vec3.directionFromRotation(mc.player.getXRot(), mc.player.getYRot()).scale(1.5);
			Vec3 cur = pos;
			Vec3 vel = dir;
			for (int i = 0; i < 24; i++) {
				Vec3 next = cur.add(vel);
				Gizmos.line(cur, next, 0xFF38BDF8, 1.8f);
				cur = next;
				vel = vel.scale(0.99).add(0, -0.05, 0);
			}
		}
	}

	public static class ItemESP extends Module implements WorldGizmoRenderer {
		public ItemESP() {
			super("Item ESP", "Highlights dropped items on the ground with boxes and item names.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof ItemEntity ie) {
					Gizmos.cuboid(ie.getBoundingBox(), GizmoStyle.stroke(0xFFFBBF24, 1.5f)).setAlwaysOnTop();
					Gizmos.billboardText(ie.getItem().getHoverName().getString() + " x" + ie.getItem().getCount(),
						ie.position().add(0, 0.55, 0), TextGizmo.Style.forColorAndCentered(0xFFFDE68A)).setAlwaysOnTop();
				}
			}
		}
	}

	public static class BlockOverlay extends Module implements WorldGizmoRenderer {
		private final ColorSetting color = addSetting(new ColorSetting("Color", "Targeted block outline color", 0xFF9D4EDD));

		public BlockOverlay() {
			super("Block Overlay", "Draws a custom purple highlight around the block you are looking at.", Category.RENDER);
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			if (mc.hitResult instanceof BlockHitResult bhr) {
				BlockPos pos = bhr.getBlockPos();
				if (!mc.level.getBlockState(pos).isAir()) {
					Gizmos.cuboid(pos, GizmoStyle.strokeAndFill(color.get(), 2.5f, 0x339D4EDD));
				}
			}
		}
	}

	public static class Chams extends Module {
		public Chams() {
			super("Chams", "Renders entities with glowing visibility outlines through walls.", Category.RENDER);
		}
	}

	public static class CameraClip extends Module {
		private static final NumberSetting distance = new NumberSetting("Distance", "3rd person camera distance", 4.0, 2.0, 12.0, 0.5);

		public CameraClip() {
			super("Camera Clip", "Prevents third-person camera from clipping into blocks.", Category.RENDER);
			addSetting(distance);
		}

		public static float getDistance() {
			return distance.getFloat();
		}
	}

	public static class Fog extends Module {
		public Fog() {
			super("Fog", "Removes restrictive world fog for maximum visibility.", Category.RENDER);
		}
	}
}
