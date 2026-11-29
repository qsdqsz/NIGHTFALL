package net.nightfall.pathfinder.bot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.nightfall.pathfinder.algo.AStarPathfinder;
import net.nightfall.pathfinder.algo.GridPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class PathExecutor {
	public enum TaskMode {
		IDLE("Idle"),
		GOTO("Goto"),
		MINE("Mine"),
		FOLLOW("Follow"),
		TUNNEL("Tunnel"),
		FARM("Farm"),
		EXPLORE("Explore");

		public final String label;

		TaskMode(String label) {
			this.label = label;
		}
	}

	private final PathfinderConfig config;

	private TaskMode mode = TaskMode.IDLE;
	private boolean paused = false;
	private List<GridPos> activePath = Collections.emptyList();
	private int pathIndex = 0;

	private GridPos goalPos = null;
	private GridPos miningTarget = null;
	private String query = "";
	private int tunnelRemaining = -1;
	private Direction tunnelDir = Direction.NORTH;

	private GridPos lastTrackedPlayerPos = null;
	private int stuckTicks = 0;
	private int repathCooldown = 0;
	private int mineSwingTicks = 0;

	public PathExecutor(PathfinderConfig config) {
		this.config = config;
	}

	public TaskMode getMode() {
		return mode;
	}

	public boolean isPaused() {
		return paused;
	}

	public boolean isActive() {
		return mode != TaskMode.IDLE;
	}

	public String getStatusLine() {
		if (mode == TaskMode.IDLE) return "Idle";
		String state = paused ? " [PAUSED]" : "";
		return switch (mode) {
			case GOTO -> "Goto -> " + (goalPos != null ? goalPos.toString() : "?") + " (" + remainingNodes() + " nodes)" + state;
			case MINE -> "Mine '" + query + "'" + (miningTarget != null ? " @ " + miningTarget : "") + state;
			case FOLLOW -> "Follow '" + query + "'" + (goalPos != null ? " -> " + goalPos : "") + state;
			case TUNNEL -> "Tunnel " + tunnelDir.getName() + (tunnelRemaining >= 0 ? " (" + tunnelRemaining + "m left)" : "") + state;
			case FARM -> "Farm crops" + (miningTarget != null ? " @ " + miningTarget : "") + state;
			case EXPLORE -> "Explore -> " + (goalPos != null ? goalPos.toString() : "?") + state;
			default -> "Idle";
		};
	}

	public int remainingNodes() {
		return Math.max(0, activePath.size() - pathIndex);
	}

	public void startGoto(Minecraft mc, int x, int y, int z) {
		resetTaskState();
		this.mode = TaskMode.GOTO;
		this.goalPos = new GridPos(x, y, z);
		recomputePath(mc);
		chat(mc, "Pathing to " + goalPos + " (" + activePath.size() + " nodes).");
	}

	public void startGotoXZ(Minecraft mc, int x, int z) {
		if (mc.level == null || mc.player == null) return;
		int y = findBestSurfaceY(mc.level, x, z, mc.player.blockPosition().getY());
		startGoto(mc, x, y, z);
	}

	public void startMine(Minecraft mc, String blockQuery) {
		resetTaskState();
		this.mode = TaskMode.MINE;
		this.query = blockQuery.toLowerCase(Locale.ROOT).replace("minecraft:", "");
		findNextMineTarget(mc);
		if (miningTarget == null) {
			chat(mc, "No '" + query + "' found within scan radius (32 blocks).");
			stop(mc, false);
		} else {
			chat(mc, "Mining '" + query + "' -> target at " + miningTarget);
		}
	}

	public void startFollow(Minecraft mc, String targetQuery) {
		resetTaskState();
		this.mode = TaskMode.FOLLOW;
		this.query = targetQuery.toLowerCase(Locale.ROOT);
		chat(mc, "Following target matching '" + targetQuery + "'.");
	}

	public void startTunnel(Minecraft mc, int lengthBlocks) {
		if (mc.player == null) return;
		resetTaskState();
		this.mode = TaskMode.TUNNEL;
		this.tunnelDir = mc.player.getDirection();
		this.tunnelRemaining = lengthBlocks > 0 ? lengthBlocks : -1;
		chat(mc, "Tunneling " + tunnelDir.getName() + (tunnelRemaining > 0 ? " for " + tunnelRemaining + " blocks." : " continuously (.stop to cancel)."));
	}

	public void startFarm(Minecraft mc) {
		resetTaskState();
		this.mode = TaskMode.FARM;
		findNextMatureCrop(mc);
		chat(mc, miningTarget != null ? "Farming mature crops near " + miningTarget : "Scanning for mature crops...");
	}

	public void startExplore(Minecraft mc) {
		if (mc.player == null || mc.level == null) return;
		resetTaskState();
		this.mode = TaskMode.EXPLORE;
		pickExploreTarget(mc);
		chat(mc, "Exploring toward " + goalPos + ".");
	}

	public void pause(Minecraft mc) {
		if (mode == TaskMode.IDLE) {
			chat(mc, "Nothing is running.");
			return;
		}
		paused = true;
		releaseMovementKeys(mc);
		chat(mc, "Paused (" + mode.label + ").");
	}

	public void resume(Minecraft mc) {
		if (mode == TaskMode.IDLE) {
			chat(mc, "Nothing to resume.");
			return;
		}
		paused = false;
		chat(mc, "Resumed (" + mode.label + ").");
	}

	public void stop(Minecraft mc, boolean announce) {
		boolean wasActive = mode != TaskMode.IDLE;
		resetTaskState();
		releaseMovementKeys(mc);
		if (announce) {
			chat(mc, wasActive ? "Stopped pathing & released controls." : "Already idle.");
		}
	}

	public void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			if (mode != TaskMode.IDLE) {
				resetTaskState();
			}
			return;
		}
		if (mode == TaskMode.IDLE) return;

		if (paused || mc.gui.screen() != null) {
			releaseMovementKeys(mc);
			return;
		}

		if (repathCooldown > 0) repathCooldown--;

		switch (mode) {
			case GOTO -> tickGoto(mc);
			case EXPLORE -> tickExplore(mc);
			case FOLLOW -> tickFollow(mc);
			case MINE -> tickMineOrFarm(mc, false);
			case FARM -> tickMineOrFarm(mc, true);
			case TUNNEL -> tickTunnel(mc);
			default -> {}
		}
	}

	private void tickGoto(Minecraft mc) {
		if (goalPos == null) {
			stop(mc, false);
			return;
		}
		LocalPlayer p = mc.player;
		GridPos cur = toGrid(p.blockPosition());
		if (cur.euclideanDist(goalPos) <= 1.35) {
			chat(mc, "Arrived at " + goalPos + ".");
			stop(mc, false);
			return;
		}
		followActivePath(mc, () -> recomputePath(mc));
	}

	private void tickExplore(Minecraft mc) {
		if (goalPos == null || toGrid(mc.player.blockPosition()).horizontalDist(goalPos) <= 3.0) {
			pickExploreTarget(mc);
			return;
		}
		followActivePath(mc, () -> {
			if (!recomputePath(mc)) {
				pickExploreTarget(mc);
			}
		});
	}

	private void tickFollow(Minecraft mc) {
		Entity target = findFollowEntity(mc);
		if (target == null) {
			releaseMovementKeys(mc);
			return;
		}
		GridPos targetGrid = toGrid(target.blockPosition());
		double dist = mc.player.distanceTo(target);
		if (dist <= 2.6) {
			releaseMovementKeys(mc);
			lookAt(mc.player, target.getEyePosition());
			return;
		}
		if (goalPos == null || goalPos.euclideanDist(targetGrid) >= 2.2) {
			goalPos = targetGrid;
			if (repathCooldown == 0) {
				recomputePath(mc);
				repathCooldown = 10;
			}
		}
		followActivePath(mc, () -> recomputePath(mc));
	}

	private void tickMineOrFarm(Minecraft mc, boolean farmOnly) {
		if (miningTarget == null || !isTargetValid(mc.level, miningTarget, farmOnly)) {
			miningTarget = null;
			if (farmOnly) findNextMatureCrop(mc);
			else findNextMineTarget(mc);
			if (miningTarget == null) {
				releaseMovementKeys(mc);
				if (repathCooldown == 0) {
					repathCooldown = 25;
				}
				return;
			}
		}

		Vec3 targetCenter = new Vec3(miningTarget.x() + 0.5, miningTarget.y() + 0.5, miningTarget.z() + 0.5);
		double reachSq = mc.player.getEyePosition().distanceToSqr(targetCenter);
		if (reachSq <= 4.1 * 4.1) {
			releaseMovementKeys(mc);
			BlockPos bp = new BlockPos(miningTarget.x(), miningTarget.y(), miningTarget.z());
			BlockState state = mc.level.getBlockState(bp);
			if (!state.isAir()) {
				selectBestTool(mc, state);
				lookAt(mc.player, targetCenter);
				if (mc.gameMode != null) {
					if (farmOnly) {
						mc.gameMode.startDestroyBlock(bp, Direction.UP);
					} else {
						mc.gameMode.startDestroyBlock(bp, Direction.UP);
						mc.gameMode.continueDestroyBlock(bp, Direction.UP);
					}
					mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
				}
			}
			return;
		}

		if (goalPos == null || !goalPos.equals(miningTarget)) {
			goalPos = miningTarget;
			recomputePath(mc);
		}
		followActivePath(mc, () -> {
			if (!recomputePath(mc)) {
				miningTarget = null;
			}
		});
	}

	private void tickTunnel(Minecraft mc) {
		LocalPlayer p = mc.player;
		Level level = mc.level;
		BlockPos feet = p.blockPosition();
		BlockPos aheadFeet = feet.relative(tunnelDir);
		BlockPos aheadHead = aheadFeet.above();
		BlockPos aheadFloor = aheadFeet.below();

		// Safety stop near lava or missing floor
		if (isDangerous(level, aheadFeet) || isDangerous(level, aheadHead) || isDangerous(level, aheadFeet.relative(tunnelDir)) || level.getFluidState(aheadFloor).is(FluidTags.LAVA)) {
			chat(mc, "Tunnel stopped: hazard detected ahead.");
			stop(mc, false);
			return;
		}

		BlockPos toBreak = null;
		if (!level.getBlockState(aheadHead).isAir() && level.getBlockState(aheadHead).getDestroySpeed(level, aheadHead) >= 0) {
			toBreak = aheadHead;
		} else if (!level.getBlockState(aheadFeet).isAir() && level.getBlockState(aheadFeet).getDestroySpeed(level, aheadFeet) >= 0) {
			toBreak = aheadFeet;
		}

		if (toBreak != null) {
			releaseMovementKeys(mc);
			BlockState st = level.getBlockState(toBreak);
			selectBestTool(mc, st);
			lookAt(p, Vec3.atCenterOf(toBreak));
			if (mc.gameMode != null) {
				mc.gameMode.startDestroyBlock(toBreak, tunnelDir.getOpposite());
				mc.gameMode.continueDestroyBlock(toBreak, tunnelDir.getOpposite());
				p.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
			}
			return;
		}

		if (level.getBlockState(aheadFloor).getCollisionShape(level, aheadFloor).isEmpty()) {
			chat(mc, "Tunnel stopped: drop/gap detected ahead.");
			stop(mc, false);
			return;
		}

		// Step forward cleanly into the cleared block
		Vec3 center = new Vec3(aheadFeet.getX() + 0.5, aheadFeet.getY(), aheadFeet.getZ() + 0.5);
		float yaw = computeYawTo(p.getX(), p.getZ(), center.x, center.z);
		p.setYRot(yaw);
		mc.options.keyUp.setDown(true);
		mc.options.keySprint.setDown(false);

		if (lastTrackedPlayerPos != null && !lastTrackedPlayerPos.equals(toGrid(feet)) && tunnelRemaining > 0) {
			tunnelRemaining--;
			if (tunnelRemaining == 0) {
				chat(mc, "Tunnel length completed.");
				stop(mc, false);
				return;
			}
		}
		lastTrackedPlayerPos = toGrid(feet);
	}

	private void followActivePath(Minecraft mc, Runnable onRepathNeeded) {
		LocalPlayer p = mc.player;
		Level level = mc.level;

		if (activePath.isEmpty() || pathIndex >= activePath.size()) {
			if (repathCooldown == 0) {
				repathCooldown = 12;
				onRepathNeeded.run();
			}
			releaseMovementKeys(mc);
			return;
		}

		GridPos curGrid = toGrid(p.blockPosition());
		if (lastTrackedPlayerPos == null || !lastTrackedPlayerPos.equals(curGrid)) {
			lastTrackedPlayerPos = curGrid;
			stuckTicks = 0;
		} else {
			stuckTicks++;
			if (stuckTicks > 28 && repathCooldown == 0) {
				stuckTicks = 0;
				repathCooldown = 10;
				onRepathNeeded.run();
				return;
			}
		}

		GridPos waypoint = activePath.get(pathIndex);
		while (pathIndex < activePath.size() - 1
			&& Math.hypot(p.getX() - (waypoint.x() + 0.5), p.getZ() - (waypoint.z() + 0.5)) < 0.42
			&& Math.abs(p.getY() - waypoint.y()) <= 0.85) {
			pathIndex++;
			waypoint = activePath.get(pathIndex);
		}

		// Check if node requires breaking obstacle blocks in the way
		if (config.allowBreak) {
			BlockPos wpFeet = new BlockPos(waypoint.x(), waypoint.y(), waypoint.z());
			BlockPos wpHead = wpFeet.above();
			BlockPos breakPos = null;
			if (!isClear(level, wpHead)) breakPos = wpHead;
			else if (!isClear(level, wpFeet)) breakPos = wpFeet;
			else if (waypoint.y() > curGrid.y() && !isClear(level, p.blockPosition().above(2))) {
				breakPos = p.blockPosition().above(2);
			}

			if (breakPos != null) {
				BlockState st = level.getBlockState(breakPos);
				if (st.getDestroySpeed(level, breakPos) >= 0) {
					releaseMovementKeys(mc);
					selectBestTool(mc, st);
					lookAt(p, Vec3.atCenterOf(breakPos));
					if (mc.gameMode != null) {
						mc.gameMode.startDestroyBlock(breakPos, Direction.UP);
						mc.gameMode.continueDestroyBlock(breakPos, Direction.UP);
						if (++mineSwingTicks % 2 == 0) {
							p.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
						}
					}
					stuckTicks = Math.max(0, stuckTicks - 1);
					return;
				}
			}
		}

		double targetX = waypoint.x() + 0.5;
		double targetZ = waypoint.z() + 0.5;
		float targetYaw = computeYawTo(p.getX(), p.getZ(), targetX, targetZ);
		float diff = Mth.wrapDegrees(targetYaw - p.getYRot());
		p.setYRot(p.getYRot() + Mth.clamp(diff, -32.0f, 32.0f));

		mc.options.keyUp.setDown(true);
		boolean sprint = config.allowSprint && Math.abs(diff) < 28.0f && waypoint.y() == curGrid.y() && p.getFoodData().getFoodLevel() > 6;
		mc.options.keySprint.setDown(sprint);

		boolean jump = waypoint.y() > curGrid.y()
			|| curGrid.horizontalDist(waypoint) > 1.65
			|| p.isInWater()
			|| p.horizontalCollision;
		mc.options.keyJump.setDown(jump);
	}

	private boolean recomputePath(Minecraft mc) {
		if (mc.player == null || mc.level == null || goalPos == null) return false;
		GridPos start = toGrid(mc.player.blockPosition());
		MinecraftWorldPassability world = new MinecraftWorldPassability(mc.level);
		AStarPathfinder.PathResult result = AStarPathfinder.findPath(world, start, goalPos, config.toOptions(), 1.25);
		this.activePath = result.path();
		this.pathIndex = activePath.size() > 1 ? 1 : 0;
		return activePath.size() > 1;
	}

	private void findNextMineTarget(Minecraft mc) {
		if (mc.level == null || mc.player == null) return;
		BlockPos c = mc.player.blockPosition();
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(c.offset(-28, -14, -28), c.offset(28, 16, 28))) {
			BlockState st = mc.level.getBlockState(pos);
			if (st.isAir()) continue;
			String path = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().toLowerCase(Locale.ROOT);
			if (path.contains(query)) {
				double d = pos.distSqr(c);
				if (d < bestDist) {
					bestDist = d;
					best = pos.immutable();
				}
			}
		}
		this.miningTarget = best != null ? toGrid(best) : null;
	}

	private void findNextMatureCrop(Minecraft mc) {
		if (mc.level == null || mc.player == null) return;
		BlockPos c = mc.player.blockPosition();
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		for (BlockPos pos : BlockPos.betweenClosed(c.offset(-24, -4, -24), c.offset(24, 6, 24))) {
			BlockState st = mc.level.getBlockState(pos);
			boolean mature = (st.getBlock() instanceof CropBlock crop && crop.isMaxAge(st))
				|| (st.getBlock() == Blocks.NETHER_WART && st.getValue(NetherWartBlock.AGE) >= 3);
			if (mature) {
				double d = pos.distSqr(c);
				if (d < bestDist) {
					bestDist = d;
					best = pos.immutable();
				}
			}
		}
		this.miningTarget = best != null ? toGrid(best) : null;
	}

	private boolean isTargetValid(Level level, GridPos pos, boolean farmOnly) {
		BlockPos bp = new BlockPos(pos.x(), pos.y(), pos.z());
		if (!level.isLoaded(bp)) return false;
		BlockState st = level.getBlockState(bp);
		if (st.isAir()) return false;
		if (farmOnly) {
			return (st.getBlock() instanceof CropBlock crop && crop.isMaxAge(st))
				|| (st.getBlock() == Blocks.NETHER_WART && st.getValue(NetherWartBlock.AGE) >= 3);
		}
		String path = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().toLowerCase(Locale.ROOT);
		return path.contains(query);
	}

	private void pickExploreTarget(Minecraft mc) {
		if (mc.player == null || mc.level == null) return;
		double angle = Math.toRadians(mc.player.getYRot()) + (Math.random() - 0.5) * 0.9;
		int tx = Mth.floor(mc.player.getX() - Math.sin(angle) * 38.0);
		int tz = Mth.floor(mc.player.getZ() + Math.cos(angle) * 38.0);
		int ty = findBestSurfaceY(mc.level, tx, tz, mc.player.blockPosition().getY());
		this.goalPos = new GridPos(tx, ty, tz);
		recomputePath(mc);
	}

	private Entity findFollowEntity(Minecraft mc) {
		if (mc.level == null || mc.player == null) return null;
		Entity best = null;
		double bestDist = Double.MAX_VALUE;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || !(e instanceof LivingEntity)) continue;
			boolean match;
			if ("player".equals(query) || "players".equals(query)) {
				match = e instanceof Player;
			} else {
				String name = e.getName().getString().toLowerCase(Locale.ROOT);
				String type = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().toLowerCase(Locale.ROOT);
				match = name.contains(query) || type.contains(query);
			}
			if (match) {
				double d = mc.player.distanceToSqr(e);
				if (d < bestDist) {
					bestDist = d;
					best = e;
				}
			}
		}
		return best;
	}

	public void renderWorldGizmos(Minecraft mc) {
		if (!config.renderPath || mode == TaskMode.IDLE) return;
		if (activePath.size() > 1) {
			for (int i = Math.max(0, pathIndex - 1); i < activePath.size() - 1; i++) {
				GridPos a = activePath.get(i);
				GridPos b = activePath.get(i + 1);
				Vec3 p1 = new Vec3(a.x() + 0.5, a.y() + 0.15, a.z() + 0.5);
				Vec3 p2 = new Vec3(b.x() + 0.5, b.y() + 0.15, b.z() + 0.5);
				Gizmos.line(p1, p2, paused ? 0xFFFACC15 : 0xFF38BDF8, 2.5f).setAlwaysOnTop();
			}
		}
		GridPos mark = miningTarget != null ? miningTarget : goalPos;
		if (mark != null) {
			BlockPos bp = new BlockPos(mark.x(), mark.y(), mark.z());
			Gizmos.cuboid(bp, GizmoStyle.strokeAndFill(0xFFC77DFF, 2.2f, 0x339D4EDD)).setAlwaysOnTop();
		}
	}

	private static int findBestSurfaceY(Level level, int x, int z, int fallbackY) {
		int startY = Math.min(level.getMaxY() - 2, Math.max(level.getMinY() + 2, fallbackY + 24));
		int minY = Math.max(level.getMinY() + 1, fallbackY - 32);
		for (int y = startY; y >= minY; y--) {
			BlockPos feet = new BlockPos(x, y, z);
			BlockPos head = feet.above();
			BlockPos floor = feet.below();
			if (!level.isLoaded(feet)) break;
			if (!level.getBlockState(floor).getCollisionShape(level, floor).isEmpty()
				&& level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
				&& level.getBlockState(head).getCollisionShape(level, head).isEmpty()) {
				return y;
			}
		}
		return fallbackY;
	}

	private static void selectBestTool(Minecraft mc, BlockState state) {
		if (mc.player == null) return;
		int bestSlot = -1;
		float bestSpeed = 1.0f;
		for (int i = 0; i < 9; i++) {
			ItemStack stack = mc.player.getInventory().getItem(i);
			float speed = stack.isEmpty() ? 1.0f : stack.getDestroySpeed(state);
			if (speed > bestSpeed) {
				bestSpeed = speed;
				bestSlot = i;
			}
		}
		if (bestSlot != -1) {
			mc.player.getInventory().setSelectedSlot(bestSlot);
		}
	}

	private static boolean isClear(Level level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	private static boolean isDangerous(Level level, BlockPos pos) {
		BlockState st = level.getBlockState(pos);
		return st.getFluidState().is(FluidTags.LAVA) || st.getBlock() == Blocks.LAVA || st.getBlock() == Blocks.FIRE;
	}

	private static float computeYawTo(double fromX, double fromZ, double toX, double toZ) {
		double dx = toX - fromX;
		double dz = toZ - fromZ;
		return (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
	}

	private static void lookAt(LocalPlayer player, Vec3 target) {
		Vec3 eye = player.getEyePosition();
		double dx = target.x - eye.x;
		double dy = target.y - eye.y;
		double dz = target.z - eye.z;
		double horiz = Math.hypot(dx, dz);
		float yaw = (float) (Math.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
		float pitch = (float) -(Math.atan2(dy, horiz) * (180.0 / Math.PI));
		player.setYRot(yaw);
		player.setXRot(Mth.clamp(pitch, -89.5f, 89.5f));
	}

	private static GridPos toGrid(BlockPos pos) {
		return new GridPos(pos.getX(), pos.getY(), pos.getZ());
	}

	private void releaseMovementKeys(Minecraft mc) {
		if (mc.options == null) return;
		mc.options.keyUp.setDown(false);
		mc.options.keySprint.setDown(false);
		mc.options.keyJump.setDown(false);
	}

	private void resetTaskState() {
		this.mode = TaskMode.IDLE;
		this.paused = false;
		this.activePath = new ArrayList<>();
		this.pathIndex = 0;
		this.goalPos = null;
		this.miningTarget = null;
		this.query = "";
		this.tunnelRemaining = -1;
		this.lastTrackedPlayerPos = null;
		this.stuckTicks = 0;
		this.repathCooldown = 0;
	}

	public static void chat(Minecraft mc, String msg) {
		mc.execute(() -> {
			if (mc.player != null) {
				mc.player.sendSystemMessage(Component.literal("[Pathfinder] " + msg));
			}
		});
	}
}
