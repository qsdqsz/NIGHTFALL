package net.nightfall.client.module.movement;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.event.PacketEvent;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.BooleanSetting;
import net.nightfall.client.setting.ModeSetting;
import net.nightfall.client.setting.NumberSetting;

import java.util.ArrayList;
import java.util.List;

public final class MovementModules {
	private MovementModules() {}

	public static void registerAll(ModuleManager mm) {
		mm.register(new Sprint());
		mm.register(new Speed());
		mm.register(new Fly());
		mm.register(new ElytraFly());
		mm.register(new NoFall());
		mm.register(new Step());
		mm.register(new LongJump());
		mm.register(new HighJump());
		mm.register(new Spider());
		mm.register(new Jesus());
		mm.register(new NoSlow());
		mm.register(new SafeWalk());
		mm.register(new AutoWalk());
		mm.register(new InventoryMove());
		MovementModulesPart2.registerAll(mm);
	}

	public static class Sprint extends Module {
		private final BooleanSetting omni = addSetting(new BooleanSetting("Omni Sprint", "Sprint even when strafing", false));

		public Sprint() {
			super("Sprint", "Automatically sprints while moving.", Category.MOVEMENT);
		}

		@Override
		protected void onDisable() {
			if (mc.player != null) mc.player.setSprinting(false);
		}

		@Override
		public void onTick() {
			if (mc.player == null) return;
			boolean moving = mc.options.keyUp.isDown() || (omni.get() && (mc.options.keyLeft.isDown() || mc.options.keyRight.isDown() || mc.options.keyDown.isDown()));
			if (moving && !mc.player.isShiftKeyDown() && !mc.player.horizontalCollision && mc.player.getFoodData().getFoodLevel() > 6) {
				mc.player.setSprinting(true);
			}
		}
	}

	public static class Speed extends Module {
		private final ModeSetting mode = addSetting(new ModeSetting("Mode", "Speed implementation", "Strafe", "Strafe", "Attribute"));
		private final NumberSetting multiplier = addSetting(new NumberSetting("Speed", "Movement speed multiplier", 1.35, 1.0, 3.0, 0.05));

		public Speed() {
			super("Speed", "Increases horizontal movement speed.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Works on singleplayer/permissive servers; standard servers enforce speed limits.");
		}

		@Override
		protected void onDisable() {
			if (mc.player != null && mc.player.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
				mc.player.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.1);
			}
		}

		@Override
		public String getHudTag() { return multiplier.formatValue() + "x"; }

		@Override
		public void onTick() {
			if (mc.player == null) return;
			if ("Attribute".equals(mode.get()) && mc.player.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
				mc.player.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.1 * multiplier.get());
				return;
			}
			double forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
			double strafe = (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0);
			if (forward == 0 && strafe == 0) return;
			double yaw = Math.toRadians(mc.player.getYRot());
			double speed = 0.22 * multiplier.get();
			double len = Math.hypot(forward, strafe);
			forward /= len;
			strafe /= len;
			double vx = (-Math.sin(yaw) * forward - Math.cos(yaw) * strafe) * speed;
			double vz = (Math.cos(yaw) * forward - Math.sin(yaw) * strafe) * speed;
			mc.player.setDeltaMovement(vx, mc.player.getDeltaMovement().y, vz);
		}
	}

	public static class Fly extends Module {
		private final NumberSetting speed = addSetting(new NumberSetting("Speed", "Flight speed", 0.08, 0.02, 0.25, 0.01));

		public Fly() {
			super("Fly", "Grants creative-style flight.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Requires server allow-flight or singleplayer creative/permissive server.");
		}

		@Override
		protected void onEnable() {
			if (mc.player != null) {
				mc.player.getAbilities().mayfly = true;
				mc.player.getAbilities().flying = true;
				mc.player.getAbilities().setFlyingSpeed(speed.getFloat());
			}
		}

		@Override
		protected void onDisable() {
			if (mc.player != null && !mc.player.isCreative() && !mc.player.isSpectator()) {
				mc.player.getAbilities().flying = false;
				mc.player.getAbilities().mayfly = false;
				mc.player.getAbilities().setFlyingSpeed(0.05f);
			}
		}

		@Override
		public void onTick() {
			if (mc.player != null) {
				mc.player.getAbilities().mayfly = true;
				mc.player.getAbilities().setFlyingSpeed(speed.getFloat());
			}
		}
	}

	public static class ElytraFly extends Module {
		private final NumberSetting boostSpeed = addSetting(new NumberSetting("Boost Speed", "Horizontal elytra cruise speed", 1.2, 0.4, 3.0, 0.1));

		public ElytraFly() {
			super("Elytra Fly", "Stabilizes altitude and boosts speed while gliding with an Elytra.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Active while gliding with Elytra.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || !mc.player.isFallFlying()) return;
			Vec3 look = mc.player.getLookAngle();
			if (mc.options.keyUp.isDown()) {
				double s = boostSpeed.get() * 0.65;
				double vy = mc.options.keyJump.isDown() ? 0.35 : (mc.options.keyShift.isDown() ? -0.35 : 0.0);
				mc.player.setDeltaMovement(look.x * s, vy, look.z * s);
			} else {
				mc.player.setDeltaMovement(0, 0, 0);
			}
		}
	}

	public static class NoFall extends Module {
		public NoFall() {
			super("No Fall", "Marks move packets as on-ground to reduce fall damage.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Effective on singleplayer/permissive servers; vanilla servers track fall distance.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.getConnection() == null) return;
			if (mc.player.fallDistance > 2.5) {
				mc.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(true, mc.player.horizontalCollision));
				mc.player.fallDistance = 0;
			}
		}
	}

	public static class Step extends Module {
		private final NumberSetting height = addSetting(new NumberSetting("Height", "Step-up block height", 1.5, 0.6, 3.0, 0.5));

		public Step() {
			super("Step", "Increases automatic step-up height over blocks.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Uses Attributes.STEP_HEIGHT; high step values require permissive servers.");
		}

		@Override
		protected void onDisable() {
			if (mc.player != null && mc.player.getAttribute(Attributes.STEP_HEIGHT) != null) {
				mc.player.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(0.6);
			}
		}

		@Override
		public String getHudTag() { return height.formatValue(); }

		@Override
		public void onTick() {
			if (mc.player != null && mc.player.getAttribute(Attributes.STEP_HEIGHT) != null) {
				mc.player.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(height.get());
			}
		}
	}

	public static class LongJump extends Module {
		private final NumberSetting boost = addSetting(new NumberSetting("Boost", "Horizontal jump velocity boost", 1.5, 1.0, 2.5, 0.1));

		public LongJump() {
			super("Long Jump", "Extends jump distance horizontally.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Applies forward impulse at jump takeoff.");
		}

		@Override
		public void onTick() {
			if (mc.player == null) return;
			if (mc.options.keyJump.isDown() && mc.player.onGround() && mc.options.keyUp.isDown()) {
				double yaw = Math.toRadians(mc.player.getYRot());
				double s = 0.36 * boost.get();
				mc.player.setDeltaMovement(-Math.sin(yaw) * s, 0.42, Math.cos(yaw) * s);
			}
		}
	}

	public static class HighJump extends Module {
		private final NumberSetting jumpHeight = addSetting(new NumberSetting("Height", "Jump strength multiplier", 1.5, 1.0, 3.0, 0.1));

		public HighJump() {
			super("High Jump", "Increases jump height via Attributes.JUMP_STRENGTH.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Uses JUMP_STRENGTH attribute; servers may validate jump height.");
		}

		@Override
		protected void onDisable() {
			if (mc.player != null && mc.player.getAttribute(Attributes.JUMP_STRENGTH) != null) {
				mc.player.getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0.42);
			}
		}

		@Override
		public void onTick() {
			if (mc.player != null && mc.player.getAttribute(Attributes.JUMP_STRENGTH) != null) {
				mc.player.getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0.42 * jumpHeight.get());
			}
		}
	}

	public static class Spider extends Module {
		private final NumberSetting climbSpeed = addSetting(new NumberSetting("Climb Speed", "Upward wall climb speed", 0.22, 0.1, 0.5, 0.02));

		public Spider() {
			super("Spider", "Allows climbing solid walls when colliding horizontally.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Lifts player vertically on wall contact.");
		}

		@Override
		public void onTick() {
			if (mc.player != null && mc.player.horizontalCollision && mc.options.keyUp.isDown()) {
				Vec3 v = mc.player.getDeltaMovement();
				mc.player.setDeltaMovement(v.x, climbSpeed.get(), v.z);
			}
		}
	}

	public static class Jesus extends Module {
		public Jesus() {
			super("Jesus", "Keeps the player buoyed on top of water surfaces.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Applies upward buoyancy at water level.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.player.isShiftKeyDown()) return;
			if (mc.player.isInWater() || mc.player.isInLava()) {
				Vec3 v = mc.player.getDeltaMovement();
				mc.player.setDeltaMovement(v.x, 0.08, v.z);
			}
		}
	}

	public static class NoSlow extends Module {
		public NoSlow() {
			super("No Slow", "Reduces movement slowdown while eating, drinking, or blocking.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Maintains momentum during item use.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || !mc.player.isUsingItem() || !mc.options.keyUp.isDown()) return;
			double yaw = Math.toRadians(mc.player.getYRot());
			Vec3 v = mc.player.getDeltaMovement();
			mc.player.setDeltaMovement(-Math.sin(yaw) * 0.22, v.y, Math.cos(yaw) * 0.22);
		}
	}

	public static class SafeWalk extends Module {
		public SafeWalk() {
			super("Safe Walk", "Sneaks automatically at block edges to prevent falling off.", Category.MOVEMENT);
		}

		@Override
		protected void onDisable() {
			if (mc.options != null) mc.options.keyShift.setDown(false);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			if (!mc.player.onGround()) return;
			var below = mc.player.blockPosition().below();
			boolean onEdge = mc.level.getBlockState(below).isAir()
				&& mc.level.getBlockState(mc.player.blockPosition().below(2)).isAir();
			mc.options.keyShift.setDown(onEdge);
		}
	}

	public static class AutoWalk extends Module {
		public AutoWalk() {
			super("Auto Walk", "Continuously holds the forward movement key.", Category.MOVEMENT);
		}

		@Override
		protected void onDisable() {
			if (mc.options != null) mc.options.keyUp.setDown(false);
		}

		@Override
		public void onTick() {
			if (mc.options != null && mc.gui.screen() == null) {
				mc.options.keyUp.setDown(true);
			}
		}
	}

	public static class InventoryMove extends Module {
		public InventoryMove() {
			super("Inventory Move", "Allows WASD movement and jumping while non-chat screens are open.", Category.MOVEMENT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gui.screen() == null) return;
			if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen) return;
			mc.options.keyUp.setDown(com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.options.keyUp.getDefaultKey().getValue()));
			mc.options.keyDown.setDown(com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.options.keyDown.getDefaultKey().getValue()));
			mc.options.keyLeft.setDown(com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.options.keyLeft.getDefaultKey().getValue()));
			mc.options.keyRight.setDown(com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.options.keyRight.getDefaultKey().getValue()));
			mc.options.keyJump.setDown(com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.options.keyJump.getDefaultKey().getValue()));
		}
	}

	public static class Blink extends Module {
		private final List<Packet<?>> buffered = new ArrayList<>();
		private boolean flushing = false;

		public Blink() {
			super("Blink", "Buffers outgoing movement packets and flushes them on disable.", Category.MOVEMENT,
				ModuleStatus.SERVER_DEPENDENT, "Queues ServerboundMovePlayerPacket until toggled off.");
		}

		@Override
		protected void onEnable() {
			buffered.clear();
			NightfallClient.getInstance().getEventBus().subscribe(PacketEvent.class, this, event -> {
				if (!flushing && event.getDirection() == PacketEvent.Direction.SEND && event.getPacket() instanceof ServerboundMovePlayerPacket pkt) {
					buffered.add(pkt);
					event.cancel();
				}
			});
		}

		@Override
		protected void onDisable() {
			if (mc.getConnection() != null) {
				flushing = true;
				for (Packet<?> p : buffered) {
					mc.getConnection().send(p);
				}
				flushing = false;
			}
			buffered.clear();
		}

		@Override
		public String getHudTag() { return String.valueOf(buffered.size()); }
	}
}
