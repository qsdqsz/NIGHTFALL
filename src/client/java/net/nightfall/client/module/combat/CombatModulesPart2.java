package net.nightfall.client.module.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.ModeSetting;
import net.nightfall.client.setting.NumberSetting;
import net.nightfall.client.util.InventoryUtils;
import net.nightfall.client.util.TargetingHelper;

import java.util.List;

public final class CombatModulesPart2 {
	private CombatModulesPart2() {}

	public static void registerAll(ModuleManager mm) {
		mm.register(new BedAura());
		mm.register(new AnchorAura());
		mm.register(new Surround());
		mm.register(new HoleFill());
		mm.register(new AutoTrap());
		mm.register(new Offhand());
		mm.register(new ShieldBreaker());
		mm.register(new Quiver());
		mm.register(new AutoPotion());
		mm.register(new AutoShield());
		mm.register(new TargetStrafe());
		mm.register(new BowAimbot());
		mm.register(new ProjectileAimbot());
		mm.register(new AutoSoup());
	}

	public static class BedAura extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Bed search radius", 4.5, 2.0, 6.0, 0.5));

		public BedAura() {
			super("Bed Aura", "Interacts with beds near enemies in Nether/End dimensions.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Active outside Overworld where beds explode.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD) return;
			BlockPos center = mc.player.blockPosition();
			int r = range.getInt();
			for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 2, r))) {
				if (mc.level.getBlockState(pos).getBlock() instanceof BedBlock) {
					mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
					return;
				}
			}
		}
	}

	public static class AnchorAura extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Anchor search radius", 4.5, 2.0, 6.0, 0.5));

		public AnchorAura() {
			super("Anchor Aura", "Charges and triggers nearby Respawn Anchors.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Triggers Respawn Anchors in Overworld/End.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (mc.level.dimension() == net.minecraft.world.level.Level.NETHER) return;
			BlockPos center = mc.player.blockPosition();
			int r = range.getInt();
			for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 2, r))) {
				var state = mc.level.getBlockState(pos);
				if (state.is(Blocks.RESPAWN_ANCHOR)) {
					int charges = state.getValue(RespawnAnchorBlock.CHARGE);
					if (charges == 0) {
						int glow = InventoryUtils.findHotbarSlot(mc.player, Items.GLOWSTONE);
						if (glow != -1) {
							mc.player.getInventory().setSelectedSlot(glow);
							mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
						}
					} else {
						mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
					}
					return;
				}
			}
		}
	}

	public static class Surround extends Module {
		public Surround() {
			super("Surround", "Places obsidian around your feet to reduce explosion damage.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || !mc.player.onGround()) return;
			int obs = InventoryUtils.findHotbarSlot(mc.player, Items.OBSIDIAN);
			if (obs == -1) return;
			BlockPos feet = mc.player.blockPosition();
			for (Direction dir : new Direction[] { Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST }) {
				if (InventoryUtils.placeBlockAt(mc, feet.relative(dir), obs)) return;
			}
		}
	}

	public static class HoleFill extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Hole scan radius", 4.0, 2.0, 6.0, 0.5));

		public HoleFill() {
			super("Hole Fill", "Fills 1x1 obsidian/bedrock holes near nearby players.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			int obs = InventoryUtils.findHotbarSlot(mc.player, Items.OBSIDIAN);
			if (obs == -1) return;
			BlockPos c = mc.player.blockPosition();
			int r = range.getInt();
			for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 1, r))) {
				if (p.equals(c)) continue;
				if (mc.level.getBlockState(p).isAir() && !mc.level.getBlockState(p.below()).isAir()
					&& !mc.level.getBlockState(p.north()).isAir() && !mc.level.getBlockState(p.south()).isAir()
					&& !mc.level.getBlockState(p.east()).isAir() && !mc.level.getBlockState(p.west()).isAir()) {
					if (InventoryUtils.placeBlockAt(mc, p, obs)) return;
				}
			}
		}
	}

	public static class AutoTrap extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Target range", 4.5, 2.0, 6.0, 0.5));

		public AutoTrap() {
			super("Auto Trap", "Places blocks around and above the closest target.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			int obs = InventoryUtils.findHotbarSlot(mc.player, Items.OBSIDIAN);
			if (obs == -1) return;
			List<LivingEntity> targets = TargetingHelper.findTargets(mc, range.get(), true, false, false, false, "Closest");
			if (targets.isEmpty()) return;
			BlockPos tp = targets.get(0).blockPosition();
			BlockPos[] offsets = { tp.north(), tp.south(), tp.east(), tp.west(), tp.above(2) };
			for (BlockPos pos : offsets) {
				if (InventoryUtils.placeBlockAt(mc, pos, obs)) return;
			}
		}
	}

	public static class Offhand extends Module {
		private final ModeSetting item = addSetting(new ModeSetting("Item", "Preferred offhand item", "Totem", "Totem", "Golden Apple", "Shield", "Crystal"));

		public Offhand() {
			super("Offhand", "Keeps your chosen utility item equipped in your offhand.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			var target = switch (item.get()) {
				case "Golden Apple" -> Items.GOLDEN_APPLE;
				case "Shield" -> Items.SHIELD;
				case "Crystal" -> Items.END_CRYSTAL;
				default -> Items.TOTEM_OF_UNDYING;
			};
			if (mc.player.getOffhandItem().is(target)) return;
			int slot = InventoryUtils.findInventorySlot(mc.player, target);
			if (slot != -1) InventoryUtils.swapToOffhand(mc, slot);
		}
	}

	public static class ShieldBreaker extends Module {
		public ShieldBreaker() {
			super("Shield Breaker", "Switches to an axe when attacking a blocking player.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null) return;
			if (mc.options.keyAttack.isDown() && mc.hitResult instanceof EntityHitResult ehr && ehr.getEntity() instanceof Player target && target.isBlocking()) {
				int axe = InventoryUtils.findHotbarSlot(mc.player, s -> s.getItem().toString().toLowerCase().contains("_axe"));
				if (axe != -1) mc.player.getInventory().setSelectedSlot(axe);
			}
		}
	}

	public static class Quiver extends Module {
		public Quiver() {
			super("Quiver", "Aims upward when drawing a bow to catch self-buff arrows.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null) return;
			if (mc.player.isUsingItem() && mc.player.getUseItem().is(Items.BOW)) {
				mc.player.setXRot(-89.0f);
			}
		}
	}

	public static class AutoPotion extends Module {
		private final NumberSetting minHealth = addSetting(new NumberSetting("Health", "Throw healing potion below HP", 10.0, 2.0, 18.0, 1.0));
		private long lastThrowMs = 0L;

		public AutoPotion() {
			super("Auto Potion", "Throws splash healing potions downward when health is low.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			if (mc.player.getHealth() > minHealth.get() || System.currentTimeMillis() - lastThrowMs < 1200L) return;
			int slot = InventoryUtils.findHotbarSlot(mc.player, s -> s.is(Items.SPLASH_POTION));
			if (slot != -1) {
				int prev = mc.player.getInventory().getSelectedSlot();
				float prevPitch = mc.player.getXRot();
				mc.player.getInventory().setSelectedSlot(slot);
				mc.player.setXRot(88.0f);
				mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
				mc.player.setXRot(prevPitch);
				mc.player.getInventory().setSelectedSlot(prev);
				lastThrowMs = System.currentTimeMillis();
			}
		}
	}

	public static class AutoShield extends Module {
		private final NumberSetting triggerRange = addSetting(new NumberSetting("Range", "Threat distance to raise shield", 4.0, 2.0, 8.0, 0.5));

		public AutoShield() {
			super("Auto Shield", "Automatically raises your shield when threats approach.", Category.COMBAT);
		}

		@Override
		protected void onDisable() {
			if (mc.options != null) mc.options.keyUse.setDown(false);
		}

		@Override
		public void onTick() {
			if (mc.player == null) return;
			boolean hasShield = mc.player.getOffhandItem().is(Items.SHIELD) || mc.player.getMainHandItem().is(Items.SHIELD);
			if (!hasShield) return;
			boolean threat = !TargetingHelper.findTargets(mc, triggerRange.get(), true, true, false, false, "Closest").isEmpty();
			mc.options.keyUse.setDown(threat);
		}
	}

	public static class TargetStrafe extends Module {
		private final NumberSetting radius = addSetting(new NumberSetting("Radius", "Orbit radius around target", 2.5, 1.0, 5.0, 0.25));

		public TargetStrafe() {
			super("Target Strafe", "Strafes smoothly around the nearest active target.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Controls movement keys around target.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			List<LivingEntity> targets = TargetingHelper.findTargets(mc, radius.get() + 2.5, true, true, false, false, "Closest");
			if (targets.isEmpty()) return;
			LivingEntity target = targets.get(0);
			float[] rot = TargetingHelper.getRotationsTo(mc.player, target);
			double rad = Math.toRadians(rot[0] + 90.0);
			double speed = 0.22;
			double dist = mc.player.distanceTo(target);
			double forward = dist > radius.get() ? 0.08 : -0.04;
			double yawRad = Math.toRadians(rot[0]);
			mc.player.setDeltaMovement(
				-Math.sin(yawRad) * forward + Math.cos(rad) * speed,
				mc.player.getDeltaMovement().y,
				Math.cos(yawRad) * forward + Math.sin(rad) * speed
			);
		}
	}

	public static class BowAimbot extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Max bow target range", 32.0, 8.0, 64.0, 2.0));

		public BowAimbot() {
			super("Bow Aimbot", "Leads targets and compensates for arrow gravity while drawing a bow.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || !mc.player.isUsingItem() || !mc.player.getUseItem().is(Items.BOW)) return;
			List<LivingEntity> targets = TargetingHelper.findTargets(mc, range.get(), true, true, false, false, "Closest");
			if (targets.isEmpty()) return;
			LivingEntity t = targets.get(0);
			double dist = mc.player.distanceTo(t);
			Vec3 pred = t.position().add(0, t.getBbHeight() * 0.6 + dist * 0.035, 0).add(t.getDeltaMovement().scale(dist * 0.35));
			Vec3 eye = mc.player.getEyePosition();
			double dx = pred.x - eye.x, dy = pred.y - eye.y, dz = pred.z - eye.z;
			double h = Math.sqrt(dx * dx + dz * dz);
			mc.player.setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
			mc.player.setXRot((float) Mth.clamp(-Math.toDegrees(Math.atan2(dy, h)), -90.0, 90.0));
		}
	}

	public static class ProjectileAimbot extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Max projectile range", 24.0, 6.0, 48.0, 2.0));

		public ProjectileAimbot() {
			super("Projectile Aimbot", "Compensates aim for bows, crossbows, tridents, and throwables.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null) return;
			var item = mc.player.getMainHandItem().getItem();
			if (item != Items.BOW && item != Items.CROSSBOW && item != Items.TRIDENT && item != Items.SNOWBALL && item != Items.ENDER_PEARL) return;
			if (!mc.player.isUsingItem() && !mc.options.keyUse.isDown()) return;
			List<LivingEntity> targets = TargetingHelper.findTargets(mc, range.get(), true, true, false, false, "Angle");
			if (targets.isEmpty()) return;
			LivingEntity t = targets.get(0);
			double dist = mc.player.distanceTo(t);
			Vec3 pred = t.position().add(0, t.getBbHeight() * 0.6 + dist * 0.04, 0).add(t.getDeltaMovement().scale(dist * 0.3));
			Vec3 eye = mc.player.getEyePosition();
			double dx = pred.x - eye.x, dy = pred.y - eye.y, dz = pred.z - eye.z;
			double h = Math.sqrt(dx * dx + dz * dz);
			mc.player.setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
			mc.player.setXRot((float) Mth.clamp(-Math.toDegrees(Math.atan2(dy, h)), -90.0, 90.0));
		}
	}

	public static class AutoSoup extends Module {
		private final NumberSetting minHealth = addSetting(new NumberSetting("Health", "Eat stew below HP", 12.0, 2.0, 18.0, 1.0));

		public AutoSoup() {
			super("Auto Soup", "Consumes Mushroom Stew from hotbar when health drops.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null || mc.player.getHealth() > minHealth.get()) return;
			int soup = InventoryUtils.findHotbarSlot(mc.player, Items.MUSHROOM_STEW);
			if (soup != -1) {
				int prev = mc.player.getInventory().getSelectedSlot();
				mc.player.getInventory().setSelectedSlot(soup);
				mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
				mc.player.getInventory().setSelectedSlot(prev);
			}
		}
	}
}
