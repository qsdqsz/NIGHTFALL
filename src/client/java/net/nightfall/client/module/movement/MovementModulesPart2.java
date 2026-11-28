package net.nightfall.client.module.movement;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.NumberSetting;

public final class MovementModulesPart2 {
	private MovementModulesPart2() {}

	public static void registerAll(ModuleManager mm) {
		mm.register(new MovementModules.Blink());
		mm.register(new Freecam());
		mm.register(new Timer());
		mm.register(new Phase());
		mm.register(new Parkour());
		mm.register(new AntiLevitation());
		mm.register(new AirJump());
		mm.register(new Strafe());
		mm.register(new Dolphin());
		mm.register(new FastSwim());
		mm.register(new AutoJump());
		mm.register(new BoatFly());
		mm.register(new HorseSpeed());
	}

	public static class Freecam extends Module {
		private final NumberSetting speed = addSetting(new NumberSetting("Speed", "Spectator camera fly speed", 0.08, 0.02, 0.25, 0.01));
		private double savedX, savedY, savedZ;

		public Freecam() {
			super("Freecam", "Detaches client camera movement from your saved position.", Category.MOVEMENT,
				ModuleStatus.PARTIAL, "Client-side no-clip fly preview; restores position on disable.");
		}

		@Override
		protected void onEnable() {
			if (mc.player != null) {
				savedX = mc.player.getX();
				savedY = mc.player.getY();
				savedZ = mc.player.getZ();
				mc.player.noPhysics = true;
				mc.player.getAbilities().mayfly = true;
				mc.player.getAbilities().flying = true;
				mc.player.getAbilities().setFlyingSpeed(speed.getFloat());
			}
		}

		@Override
		protected void onDisable() {
			if (mc.player != null) {
				mc.player.noPhysics = false;
				if (!mc.player.isCreative() && !mc.player.isSpectator()) {
					mc.player.getAbilities().flying = false;
					mc.player.getAbilities().mayfly = false;
				}
				mc.player.getAbilities().setFlyingSpeed(0.05f);
				mc.player.setPos(savedX, savedY, savedZ);
			}
		}

		@Override
		public void onTick() {
			if (mc.player != null) {
				mc.player.noPhysics = true;
				mc.player.getAbilities().flying = true;
				mc.player.getAbilities().setFlyingSpeed(speed.getFloat());
			}
		}
	}

	public static class Timer extends Module {
		private final NumberSetting factor = addSetting(new NumberSetting("Speed", "Client tick speed factor", 1.5, 0.2, 3.0, 0.1));

		public Timer() {
			super("Timer", "Adjusts client movement simulation pacing.", Category.MOVEMENT,
				ModuleStatus.PARTIAL, "Applies client velocity scaling without altering server tick rate.");
		}

		@Override
		public String getHudTag() { return factor.formatValue() + "x"; }

		@Override
		public void onTick() {
			if (mc.player == null || factor.get() == 1.0) return;
			Vec3 v = mc.player.getDeltaMovement();
			double scale = Math.min(1.45, Math.max(0.5, factor.get()));
			if (mc.options.keyUp.isDown() && mc.player.onGround()) {
				mc.player.setDeltaMovement(v.x * scale, v.y, v.z * scale);
			}
		}
	}

	public static class Phase extends Module {
		public Phase() {
			super("Phase", "Disables client collision checks while sneaking.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Sets noPhysics locally; servers enforce block collision.");
		}

		@Override
		protected void onDisable() {
			if (mc.player != null) mc.player.noPhysics = false;
		}

		@Override
		public void onTick() {
			if (mc.player != null) {
				mc.player.noPhysics = mc.player.isShiftKeyDown();
			}
		}
	}

	public static class Parkour extends Module {
		public Parkour() {
			super("Parkour", "Jumps automatically at the exact edge of a block.", Category.MOVEMENT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			if (mc.player.onGround() && mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown()) {
				Vec3 look = Vec3.directionFromRotation(0, mc.player.getYRot()).scale(0.45);
				var ahead = mc.player.blockPosition().offset((int) Math.round(look.x), -1, (int) Math.round(look.z));
				if (mc.level.getBlockState(ahead).isAir()) {
					mc.player.jumpFromGround();
				}
			}
		}
	}

	public static class AntiLevitation extends Module {
		public AntiLevitation() {
			super("Anti Levitation", "Counteracts upward Levitation effect drift.", Category.MOVEMENT);
		}

		@Override
		public void onTick() {
			if (mc.player != null && mc.player.hasEffect(MobEffects.LEVITATION)) {
				Vec3 v = mc.player.getDeltaMovement();
				mc.player.setDeltaMovement(v.x, Math.min(v.y, -0.02), v.z);
			}
		}
	}

	public static class AirJump extends Module {
		public AirJump() {
			super("Air Jump", "Allows jumping while airborne.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Marks player onGround on jump press.");
		}

		@Override
		public void onTick() {
			if (mc.player != null && mc.options.keyJump.consumeClick() && !mc.player.onGround()) {
				mc.player.jumpFromGround();
			}
		}
	}

	public static class Strafe extends Module {
		private final NumberSetting speed = addSetting(new NumberSetting("Speed", "Air strafe velocity", 0.25, 0.15, 0.6, 0.02));

		public Strafe() {
			super("Strafe", "Maintains responsive directional control in mid-air.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Redirects horizontal air momentum smoothly.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.player.onGround()) return;
			double forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
			double strafe = (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0);
			if (forward == 0 && strafe == 0) return;
			double len = Math.hypot(forward, strafe);
			forward /= len;
			strafe /= len;
			double yaw = Math.toRadians(mc.player.getYRot());
			double s = speed.get();
			mc.player.setDeltaMovement(
				(-Math.sin(yaw) * forward - Math.cos(yaw) * strafe) * s,
				mc.player.getDeltaMovement().y,
				(Math.cos(yaw) * forward - Math.sin(yaw) * strafe) * s
			);
		}
	}

	public static class Dolphin extends Module {
		public Dolphin() {
			super("Dolphin", "Provides mild automatic buoyancy when swimming in water.", Category.MOVEMENT);
		}

		@Override
		public void onTick() {
			if (mc.player != null && mc.player.isInWater() && !mc.player.isShiftKeyDown()) {
				Vec3 v = mc.player.getDeltaMovement();
				mc.player.setDeltaMovement(v.x, Math.max(v.y, 0.06), v.z);
			}
		}
	}

	public static class FastSwim extends Module {
		private final NumberSetting multiplier = addSetting(new NumberSetting("Multiplier", "Swim speed boost", 1.35, 1.0, 2.5, 0.05));

		public FastSwim() {
			super("Fast Swim", "Boosts horizontal swim velocity underwater.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Scales horizontal velocity in water.");
		}

		@Override
		public void onTick() {
			if (mc.player != null && mc.player.isInWater() && mc.options.keyUp.isDown()) {
				Vec3 v = mc.player.getDeltaMovement();
				double m = Math.min(1.12, 1.0 + (multiplier.get() - 1.0) * 0.15);
				mc.player.setDeltaMovement(v.x * m, v.y, v.z * m);
			}
		}
	}

	public static class AutoJump extends Module {
		public AutoJump() {
			super("Auto Jump", "Automatically jumps continuously while moving.", Category.MOVEMENT);
		}

		@Override
		public void onTick() {
			if (mc.player != null && mc.player.onGround() && mc.options.keyUp.isDown()) {
				mc.player.jumpFromGround();
			}
		}
	}

	public static class BoatFly extends Module {
		private final NumberSetting speed = addSetting(new NumberSetting("Speed", "Boat flight speed", 0.5, 0.1, 1.5, 0.05));

		public BoatFly() {
			super("Boat Fly", "Allows vertical and horizontal flight while riding a boat.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Modifies client boat entity velocity.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || !(mc.player.getVehicle() instanceof AbstractBoat boat)) return;
			double vy = mc.options.keyJump.isDown() ? speed.get() * 0.6 : (mc.options.keyShift.isDown() ? -speed.get() * 0.6 : 0.0);
			double yaw = Math.toRadians(boat.getYRot());
			double forward = mc.options.keyUp.isDown() ? speed.get() : 0.0;
			boat.setDeltaMovement(-Math.sin(yaw) * forward, vy, Math.cos(yaw) * forward);
		}
	}

	public static class HorseSpeed extends Module {
		private final NumberSetting speed = addSetting(new NumberSetting("Speed", "Mounted horse speed multiplier", 1.4, 1.0, 2.5, 0.1));

		public HorseSpeed() {
			super("Horse Speed", "Increases movement velocity while riding horses.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Modifies client mount velocity.");
		}

		@Override
		public void onTick() {
			if (mc.player != null && mc.player.getVehicle() instanceof AbstractHorse horse && mc.options.keyUp.isDown()) {
				double yaw = Math.toRadians(mc.player.getYRot());
				double s = 0.25 * speed.get();
				horse.setDeltaMovement(-Math.sin(yaw) * s, horse.getDeltaMovement().y, Math.cos(yaw) * s);
			}
		}
	}
}
