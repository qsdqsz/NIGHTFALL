package net.nightfall.client.module.world;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.nightfall.client.mixin.MultiPlayerGameModeAccessor;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.module.render.RenderModules;
import net.nightfall.client.setting.BooleanSetting;
import net.nightfall.client.setting.ModeSetting;
import net.nightfall.client.setting.NumberSetting;
import net.nightfall.client.util.InventoryUtils;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

public final class WorldModules {
	private WorldModules() {}

	public static void registerAll(ModuleManager manager) {
		manager.register(new Scaffold());
		manager.register(new Nuker());
		manager.register(new Tunnel());
		manager.register(new HighwayBuilder());
		manager.register(new VeinMiner());
		manager.register(new AutoBuild());
		manager.register(new SpeedMine());
		manager.register(new AirPlace());
		WorldModulesPart2.registerAll(manager);
	}

	static int findSolidBlockHotbar(Minecraft mc) {
		if (mc.player == null) return -1;
		for (int i = 0; i < 9; i++) {
			ItemStack s = mc.player.getInventory().getItem(i);
			if (!s.isEmpty() && s.getItem() instanceof BlockItem bi) {
				Block b = bi.getBlock();
				if (b != Blocks.TORCH && b != Blocks.SOUL_TORCH && b != Blocks.TNT && b != Blocks.SAND && b != Blocks.GRAVEL) {
					return i;
				}
			}
		}
		return -1;
	}

	public static final class Scaffold extends Module {
		private final BooleanSetting tower = addSetting(new BooleanSetting("Tower", "Elevate upward quickly while holding Space", true));
		private final BooleanSetting safeWalk = addSetting(new BooleanSetting("Safe Sneak", "Prevent stepping off edges when out of blocks", true));
		private int cooldown = 0;

		public Scaffold() {
			super("Scaffold", "Automatically places solid blocks underneath you as you move.", Category.WORLD);
		}

		@Override
		protected void onDisable() {
			mc.options.keyShift.setDown(false);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			int blockSlot = findSolidBlockHotbar(mc);
			if (blockSlot == -1) {
				if (safeWalk.get() && mc.player.onGround()) {
					BlockPos below = mc.player.blockPosition().below();
					if (mc.level.getBlockState(below).canBeReplaced()) mc.options.keyShift.setDown(true);
				}
				return;
			}
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			BlockPos under = BlockPos.containing(mc.player.getX(), mc.player.getY() - 0.1, mc.player.getZ());
			if (mc.level.getBlockState(under).canBeReplaced()) {
				if (InventoryUtils.placeBlockAt(mc, under, blockSlot)) {
					cooldown = 1;
				}
			} else if (tower.get() && mc.options.keyJump.isDown() && !mc.player.onGround()) {
				BlockPos underBelow = under.below();
				if (!mc.level.getBlockState(underBelow).isAir() && mc.level.getBlockState(mc.player.blockPosition()).canBeReplaced()) {
					mc.player.setDeltaMovement(mc.player.getDeltaMovement().x, 0.42, mc.player.getDeltaMovement().z);
					InventoryUtils.placeBlockAt(mc, mc.player.blockPosition(), blockSlot);
					cooldown = 2;
				}
			}
		}
	}

	public static final class Nuker extends Module implements RenderModules.WorldGizmoRenderer {
		private final NumberSetting radius = addSetting(new NumberSetting("Radius", "Block break radius around player", 3.0, 1.5, 5.0, 0.5));
		private final NumberSetting perTick = addSetting(new NumberSetting("Blocks/Tick", "Max blocks to break per tick", 2, 1, 6, 1));
		private final ModeSetting mode = addSetting(new ModeSetting("Shape", "Which vertical level to clear", "Flatten", "Flatten", "All", "Above Feet"));
		private BlockPos activeTarget;

		public Nuker() {
			super("Nuker", "Automatically mines nearby blocks within configurable radius and shape.", Category.WORLD);
		}

		@Override
		protected void onDisable() {
			activeTarget = null;
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			int r = (int) Math.ceil(radius.get());
			BlockPos center = mc.player.blockPosition();
			int count = 0;
			activeTarget = null;
			for (int dy = r; dy >= -r; dy--) {
				if ("Flatten".equals(mode.get()) && dy < 0) continue;
				if ("Above Feet".equals(mode.get()) && dy < 1) continue;
				for (int dx = -r; dx <= r; dx++) {
					for (int dz = -r; dz <= r; dz++) {
						BlockPos pos = center.offset(dx, dy, dz);
						if (mc.player.distanceToSqr(Vec3.atCenterOf(pos)) > radius.get() * radius.get()) continue;
						BlockState state = mc.level.getBlockState(pos);
						if (state.isAir() || state.getDestroySpeed(mc.level, pos) < 0) continue;
						if (state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.LAVA) continue;
						activeTarget = pos;
						mc.gameMode.startDestroyBlock(pos, Direction.UP);
						mc.gameMode.continueDestroyBlock(pos, Direction.UP);
						InventoryUtils.swingHand(mc.player);
						if (++count >= perTick.getInt()) return;
					}
				}
			}
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			if (activeTarget != null) {
				Gizmos.cuboid(activeTarget, GizmoStyle.stroke(0xFFC77DFF, 2.0f)).setAlwaysOnTop();
			}
		}
	}

	public static final class Tunnel extends Module {
		private final ModeSetting size = addSetting(new ModeSetting("Size", "Tunnel cross-section", "1x2", "1x2", "2x2", "3x3"));
		private int cooldown = 0;

		public Tunnel() {
			super("Tunnel", "Mines a straight tunnel in front of your facing direction.", Category.WORLD);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			Direction dir = mc.player.getDirection();
			Direction right = dir.getClockWise();
			BlockPos base = mc.player.blockPosition().relative(dir);
			int width = "3x3".equals(size.get()) ? 1 : ("2x2".equals(size.get()) ? 1 : 0);
			int height = "3x3".equals(size.get()) ? 2 : 1;

			for (int y = height; y >= 0; y--) {
				for (int w = ("2x2".equals(size.get()) ? 0 : -width); w <= width; w++) {
					BlockPos pos = base.above(y).relative(right, w);
					BlockState s = mc.level.getBlockState(pos);
					if (!s.isAir() && s.getDestroySpeed(mc.level, pos) >= 0) {
						mc.gameMode.startDestroyBlock(pos, dir.getOpposite());
						mc.gameMode.continueDestroyBlock(pos, dir.getOpposite());
						InventoryUtils.swingHand(mc.player);
						cooldown = 1;
						return;
					}
				}
			}
		}
	}

	public static final class HighwayBuilder extends Module {
		private final NumberSetting width = addSetting(new NumberSetting("Width", "Half-width of highway floor", 1, 1, 2, 1));
		private int cooldown = 0;

		public HighwayBuilder() {
			super("Highway Builder", "Clears overhead space and places floor blocks along your cardinal path.", Category.WORLD);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			Direction dir = mc.player.getDirection();
			Direction right = dir.getClockWise();
			BlockPos base = mc.player.blockPosition().relative(dir);
			int half = width.getInt();

			// Place floor first
			int blockSlot = findSolidBlockHotbar(mc);
			if (blockSlot != -1) {
				for (int w = -half; w <= half; w++) {
					BlockPos floor = base.below().relative(right, w);
					if (mc.level.getBlockState(floor).canBeReplaced() && InventoryUtils.placeBlockAt(mc, floor, blockSlot)) {
						cooldown = 1;
						return;
					}
				}
			}
			// Clear space above
			for (int y = 0; y <= 2; y++) {
				for (int w = -half; w <= half; w++) {
					BlockPos clear = base.above(y).relative(right, w);
					BlockState st = mc.level.getBlockState(clear);
					if (!st.isAir() && st.getDestroySpeed(mc.level, clear) >= 0) {
						mc.gameMode.startDestroyBlock(clear, dir.getOpposite());
						mc.gameMode.continueDestroyBlock(clear, dir.getOpposite());
						InventoryUtils.swingHand(mc.player);
						cooldown = 1;
						return;
					}
				}
			}
		}
	}

	public static final class VeinMiner extends Module {
		private final NumberSetting maxVein = addSetting(new NumberSetting("Max Vein", "Maximum connected blocks to queue", 24, 4, 64, 4));
		private final Queue<BlockPos> queue = new ArrayDeque<>();
		private Block targetBlock;

		public VeinMiner() {
			super("Vein Miner", "Automatically mines connected blocks of the same ore or log vein.", Category.WORLD);
		}

		@Override
		protected void onDisable() {
			queue.clear();
			targetBlock = null;
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (mc.options.keyAttack.isDown() && mc.hitResult instanceof BlockHitResult hit && mc.hitResult.getType() == HitResult.Type.BLOCK) {
				BlockPos origin = hit.getBlockPos();
				BlockState st = mc.level.getBlockState(origin);
				String id = st.getBlock().toString().toLowerCase();
				if (queue.isEmpty() && (id.contains("ore") || id.contains("log") || id.contains("ancient_debris"))) {
					targetBlock = st.getBlock();
					collectVein(origin);
				}
			}
			if (!queue.isEmpty() && targetBlock != null) {
				BlockPos next = queue.peek();
				if (next == null || mc.level.getBlockState(next).getBlock() != targetBlock || mc.player.distanceToSqr(Vec3.atCenterOf(next)) > 25.0) {
					queue.poll();
					return;
				}
				mc.gameMode.startDestroyBlock(next, Direction.UP);
				mc.gameMode.continueDestroyBlock(next, Direction.UP);
				InventoryUtils.swingHand(mc.player);
				if (mc.level.getBlockState(next).isAir()) queue.poll();
			}
		}

		private void collectVein(BlockPos origin) {
			if (mc.level == null) return;
			Set<BlockPos> visited = new HashSet<>();
			Queue<BlockPos> bfs = new ArrayDeque<>();
			bfs.add(origin);
			visited.add(origin);
			int limit = maxVein.getInt();
			while (!bfs.isEmpty() && visited.size() < limit) {
				BlockPos cur = bfs.poll();
				if (!cur.equals(origin)) queue.add(cur);
				for (BlockPos offset : BlockPos.betweenClosed(cur.offset(-1, -1, -1), cur.offset(1, 1, 1))) {
					BlockPos p = offset.immutable();
					if (!visited.contains(p) && mc.level.getBlockState(p).getBlock() == targetBlock) {
						visited.add(p);
						bfs.add(p);
					}
				}
			}
		}
	}

	public static final class AutoBuild extends Module {
		private final ModeSetting structure = addSetting(new ModeSetting("Structure", "Structure template around player", "Platform 3x3", "Platform 3x3", "Wall 3x3", "Pillar 3h"));
		private int cooldown = 0;

		public AutoBuild() {
			super("Auto Build", "Builds quick preset structures using hotbar blocks.", Category.WORLD);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			int slot = findSolidBlockHotbar(mc);
			if (slot == -1) return;
			BlockPos base = mc.player.blockPosition();
			Direction fwd = mc.player.getDirection();
			Direction right = fwd.getClockWise();

			switch (structure.get()) {
				case "Wall 3x3" -> {
					BlockPos origin = base.relative(fwd, 2);
					for (int y = 0; y < 3; y++) {
						for (int w = -1; w <= 1; w++) {
							BlockPos p = origin.above(y).relative(right, w);
							if (InventoryUtils.placeBlockAt(mc, p, slot)) {
								cooldown = 1;
								return;
							}
						}
					}
				}
				case "Pillar 3h" -> {
					BlockPos origin = base.relative(fwd, 2);
					for (int y = 0; y < 3; y++) {
						if (InventoryUtils.placeBlockAt(mc, origin.above(y), slot)) {
							cooldown = 1;
							return;
						}
					}
				}
				default -> {
					BlockPos floorCenter = base.below();
					for (int x = -1; x <= 1; x++) {
						for (int z = -1; z <= 1; z++) {
							if (InventoryUtils.placeBlockAt(mc, floorCenter.offset(x, 0, z), slot)) {
								cooldown = 1;
								return;
							}
						}
					}
				}
			}
			setEnabled(false);
		}
	}

	public static final class SpeedMine extends Module {
		private final NumberSetting speed = addSetting(new NumberSetting("Packet Boost", "Send early completion packets", 1.25, 1.0, 2.0, 0.05));

		public SpeedMine() {
			super("Speed Mine", "Eliminates block-break cooldown and speeds packet mining.", Category.WORLD);
		}

		@Override
		public void onTick() {
			if (mc.gameMode == null || mc.player == null || mc.getConnection() == null) return;
			((MultiPlayerGameModeAccessor) mc.gameMode).nightfall$setDestroyDelay(0);
			if (mc.options.keyAttack.isDown() && mc.hitResult instanceof BlockHitResult hit && mc.hitResult.getType() == HitResult.Type.BLOCK) {
				if (speed.get() >= 1.5) {
					mc.getConnection().send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, hit.getBlockPos(), hit.getDirection()));
				}
			}
		}
	}

	public static final class AirPlace extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Reach", "Air placement distance", 4.5, 2.5, 5.5, 0.5));
		private int cooldown = 0;

		public AirPlace() {
			super(
				"Air Place",
				"Attempts to place blocks in mid-air at your crosshair raycast.",
				Category.WORLD,
				ModuleStatus.SERVER_DEPENDENT,
				"Vanilla servers reject floating placements without adjacent support blocks."
			);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			if (mc.options.keyUse.isDown() && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.MISS) {
				if (!(mc.player.getMainHandItem().getItem() instanceof BlockItem)) return;
				Vec3 end = mc.player.getEyePosition().add(mc.player.getLookAngle().scale(range.get()));
				BlockPos target = BlockPos.containing(end);
				if (mc.level.getBlockState(target).canBeReplaced()) {
					BlockHitResult fakeHit = new BlockHitResult(end, Direction.UP, target, false);
					mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, fakeHit);
					InventoryUtils.swingHand(mc.player);
					cooldown = 4;
				}
			}
		}
	}
}
