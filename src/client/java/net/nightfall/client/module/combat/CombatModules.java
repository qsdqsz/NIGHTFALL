package net.nightfall.client.module.combat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.event.PacketEvent;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.BooleanSetting;
import net.nightfall.client.setting.ModeSetting;
import net.nightfall.client.setting.NumberSetting;
import net.nightfall.client.util.InventoryUtils;
import net.nightfall.client.util.TargetingHelper;

import java.util.List;

public final class CombatModules {
	private CombatModules() {}

	public static void registerAll(ModuleManager mm) {
		mm.register(new KillAura());
		mm.register(new AimAssist());
		mm.register(new TriggerBot());
		mm.register(new AutoClicker());
		mm.register(new Criticals());
		mm.register(new Reach());
		mm.register(new Velocity());
		mm.register(new AntiKnockback());
		mm.register(new AutoTotem());
		mm.register(new AutoArmor());
		mm.register(new AutoWeapon());
		mm.register(new AutoCrystal());
		mm.register(new CrystalAura());
		CombatModulesPart2.registerAll(mm);
	}

	public static class KillAura extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Maximum attack distance", 4.2, 2.0, 6.0, 0.1));
		private final NumberSetting cps = addSetting(new NumberSetting("CPS", "Attack rate when cooldown ignored", 10.0, 1.0, 20.0, 0.5));
		private final BooleanSetting respectCooldown = addSetting(new BooleanSetting("Cooldown Sync", "Wait for vanilla 1.9+ attack charge", true));
		private final ModeSetting targetMode = addSetting(new ModeSetting("Target Mode", "Target sorting priority", "Closest", "Closest", "Lowest Health", "Angle"));
		private final BooleanSetting players = addSetting(new BooleanSetting("Players", "Target other players", true));
		private final BooleanSetting monsters = addSetting(new BooleanSetting("Monsters", "Target hostile mobs", true));
		private final BooleanSetting animals = addSetting(new BooleanSetting("Animals", "Target passive animals", false));
		private final BooleanSetting throughWalls = addSetting(new BooleanSetting("Through Walls", "Ignore line of sight", false));
		private final BooleanSetting autoRotate = addSetting(new BooleanSetting("Rotate", "Face target before swinging", true));
		private long lastAttackMs = 0L;

		public KillAura() {
			super("KillAura", "Automatically attacks nearby targets within range.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Works in singleplayer/permissive servers; high range (>3.0) is checked by servers.");
		}

		@Override
		public String getHudTag() { return range.formatValue(); }

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			List<LivingEntity> targets = TargetingHelper.findTargets(mc, range.get(), players.get(), monsters.get(), animals.get(), throughWalls.get(), targetMode.get());
			if (targets.isEmpty()) return;

			LivingEntity target = targets.get(0);
			if (autoRotate.get()) {
				float[] rot = TargetingHelper.getRotationsTo(mc.player, target);
				mc.player.setYRot(rot[0]);
				mc.player.setXRot(rot[1]);
			}

			boolean ready;
			if (respectCooldown.get()) {
				ready = mc.player.getAttackStrengthScale(0.5f) >= 0.95f;
			} else {
				long interval = Math.max(40L, (long) (1000.0 / cps.get()));
				ready = (System.currentTimeMillis() - lastAttackMs) >= interval;
			}

			if (ready) {
				mc.gameMode.attack(mc.player, target);
				InventoryUtils.swingHand(mc.player);
				lastAttackMs = System.currentTimeMillis();
			}
		}
	}

	public static class AimAssist extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Max aim assist distance", 4.5, 2.0, 7.0, 0.1));
		private final NumberSetting fov = addSetting(new NumberSetting("FOV", "Max field of view cone", 90.0, 15.0, 180.0, 5.0, "deg"));
		private final NumberSetting speed = addSetting(new NumberSetting("Smooth Speed", "Rotation interpolation speed", 0.35, 0.05, 1.0, 0.05));
		private final BooleanSetting onlyOnClick = addSetting(new BooleanSetting("Click Only", "Only assist while holding attack", false));

		public AimAssist() {
			super("Aim Assist", "Smoothly guides camera toward valid targets in FOV.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			if (onlyOnClick.get() && !mc.options.keyAttack.isDown()) return;
			List<LivingEntity> targets = TargetingHelper.findTargets(mc, range.get(), true, true, false, false, "Angle");
			if (targets.isEmpty()) return;

			LivingEntity t = targets.get(0);
			if (TargetingHelper.angleTo(mc.player, t) > fov.get()) return;
			float[] rot = TargetingHelper.getRotationsTo(mc.player, t);
			float s = speed.getFloat();
			float dy = Mth.wrapDegrees(rot[0] - mc.player.getYRot());
			float dp = rot[1] - mc.player.getXRot();
			mc.player.setYRot(mc.player.getYRot() + dy * s);
			mc.player.setXRot(Mth.clamp(mc.player.getXRot() + dp * s, -90f, 90f));
		}
	}

	public static class TriggerBot extends Module {
		private final NumberSetting minCharge = addSetting(new NumberSetting("Min Charge", "Minimum attack charge (0-1)", 0.95, 0.1, 1.0, 0.05));
		private final BooleanSetting playersOnly = addSetting(new BooleanSetting("Players Only", "Only trigger on players", false));

		public TriggerBot() {
			super("Trigger Bot", "Automatically attacks the entity under your crosshair.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			if (!(mc.hitResult instanceof EntityHitResult ehr)) return;
			Entity e = ehr.getEntity();
			if (!(e instanceof LivingEntity living) || !living.isAlive()) return;
			if (playersOnly.get() && !(e instanceof Player)) return;
			if (TargetingHelper.isFriend(e)) return;
			if (mc.player.getAttackStrengthScale(0.5f) >= minCharge.getFloat()) {
				mc.gameMode.attack(mc.player, living);
				InventoryUtils.swingHand(mc.player);
			}
		}
	}

	public static class AutoClicker extends Module {
		private final NumberSetting cps = addSetting(new NumberSetting("CPS", "Clicks per second", 11.0, 1.0, 20.0, 0.5));
		private final ModeSetting button = addSetting(new ModeSetting("Button", "Mouse button to repeat", "Left", "Left", "Right"));
		private long lastClickMs = 0L;

		public AutoClicker() {
			super("Auto Clicker", "Repeats attack or use actions while holding the mouse button.", Category.COMBAT);
		}

		@Override
		public String getHudTag() { return cps.formatValue() + " CPS"; }

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
			boolean held = "Left".equals(button.get()) ? mc.options.keyAttack.isDown() : mc.options.keyUse.isDown();
			if (!held) return;
			long interval = Math.max(45L, (long) (1000.0 / cps.get()));
			long now = System.currentTimeMillis();
			if (now - lastClickMs < interval) return;
			lastClickMs = now;
			if ("Left".equals(button.get())) {
				if (mc.hitResult instanceof EntityHitResult ehr) {
					mc.gameMode.attack(mc.player, ehr.getEntity());
				}
				InventoryUtils.swingHand(mc.player);
			} else {
				mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
			}
		}
	}

	public static class Criticals extends Module {
		private final ModeSetting mode = addSetting(new ModeSetting("Mode", "Crit trigger method", "Jump", "Jump", "Packet"));

		public Criticals() {
			super("Criticals", "Forces critical hits on ground attacks.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Packet mode requires permissive server; Jump mode uses standard micro-hop.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.getConnection() == null) return;
			if (mc.options.keyAttack.isDown() && mc.hitResult instanceof EntityHitResult && mc.player.onGround()) {
				if ("Jump".equals(mode.get())) {
					mc.player.jumpFromGround();
				} else {
					double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
					mc.getConnection().send(new ServerboundMovePlayerPacket.Pos(x, y + 0.0625, z, false, mc.player.horizontalCollision));
					mc.getConnection().send(new ServerboundMovePlayerPacket.Pos(x, y, z, false, mc.player.horizontalCollision));
				}
			}
		}
	}

	public static class Reach extends Module {
		private final NumberSetting distance = addSetting(new NumberSetting("Distance", "Target reach distance", 4.5, 3.0, 6.0, 0.1));

		public Reach() {
			super("Reach", "Extends client interaction reach range.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Vanilla servers validate 3.0 block hit reach server-side.");
		}

		public double getReachDistance() { return distance.get(); }

		@Override
		public String getHudTag() { return distance.formatValue(); }
	}

	public static class Velocity extends Module {
		private final NumberSetting horizontal = addSetting(new NumberSetting("Horizontal", "Horizontal KB scale", 0.0, 0.0, 1.0, 0.05));
		private final NumberSetting vertical = addSetting(new NumberSetting("Vertical", "Vertical KB scale", 0.0, 0.0, 1.0, 0.05));

		public Velocity() {
			super("Velocity", "Scales or cancels incoming entity knockback packets.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Modifies client velocity packet handling; servers may enforce anti-KB checks.");
		}

		@Override
		protected void onEnable() {
			NightfallClient.getInstance().getEventBus().subscribe(PacketEvent.class, this, event -> {
				if (event.getDirection() != PacketEvent.Direction.RECEIVE || mc.player == null) return;
				if (event.getPacket() instanceof ClientboundSetEntityMotionPacket pkt && pkt.id() == mc.player.getId()) {
					if (horizontal.get() == 0.0 && vertical.get() == 0.0) {
						event.cancel();
					}
				}
			});
		}

		@Override
		public String getHudTag() {
			return (int) (horizontal.get() * 100) + "%";
		}
	}

	public static class AntiKnockback extends Module {
		public AntiKnockback() {
			super("Anti Knockback", "Cancels incoming velocity packets on the client.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Suppresses ClientboundSetEntityMotionPacket; server validation still applies.");
		}

		@Override
		protected void onEnable() {
			NightfallClient.getInstance().getEventBus().subscribe(PacketEvent.class, this, event -> {
				if (event.getDirection() == PacketEvent.Direction.RECEIVE && mc.player != null
					&& event.getPacket() instanceof ClientboundSetEntityMotionPacket pkt
					&& pkt.id() == mc.player.getId()) {
					event.cancel();
				}
			});
		}
	}

	public static class AutoTotem extends Module {
		private final NumberSetting minHealth = addSetting(new NumberSetting("Health Threshold", "Equip totem below HP (20 = always)", 20.0, 2.0, 20.0, 1.0));

		public AutoTotem() {
			super("Auto Totem", "Automatically moves a Totem of Undying into your offhand.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			if (mc.player.getHealth() > minHealth.get()) return;
			if (mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) return;
			int slot = InventoryUtils.findInventorySlot(mc.player, Items.TOTEM_OF_UNDYING);
			if (slot != -1) {
				InventoryUtils.swapToOffhand(mc, slot);
			}
		}
	}

	public static class AutoArmor extends Module {
		private final NumberSetting delayTicks = addSetting(new NumberSetting("Delay", "Ticks between equip checks", 4, 1, 20, 1));
		private int tickCounter = 0;

		public AutoArmor() {
			super("Auto Armor", "Automatically equips better armor pieces from your inventory.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
			if (++tickCounter < delayTicks.getInt()) return;
			tickCounter = 0;

			for (int i = 0; i < 36; i++) {
				ItemStack stack = mc.player.getInventory().getItem(i);
				if (stack.isEmpty() || !stack.has(DataComponents.EQUIPPABLE)) continue;
				var eq = stack.get(DataComponents.EQUIPPABLE);
				if (eq == null) continue;
				EquipmentSlot slot = eq.slot();
				if (!slot.isArmor()) continue;
				ItemStack current = mc.player.getItemBySlot(slot);
				if (armorScore(stack) > armorScore(current)) {
					int cSlot = InventoryUtils.toContainerSlot(i);
					mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, cSlot, 0, ContainerInput.QUICK_MOVE, mc.player);
					return;
				}
			}
		}

		private int armorScore(ItemStack s) {
			if (s.isEmpty()) return 0;
			String n = s.getItem().toString().toLowerCase();
			int base = n.contains("netherite") ? 50 : n.contains("diamond") ? 40 : n.contains("iron") ? 30 : n.contains("chainmail") ? 22 : n.contains("gold") ? 18 : 10;
			return base + (s.isEnchanted() ? 5 : 0);
		}
	}

	public static class AutoWeapon extends Module {
		public AutoWeapon() {
			super("Auto Weapon", "Switches to the strongest melee weapon when attacking an entity.", Category.COMBAT);
		}

		@Override
		public void onTick() {
			if (mc.player == null) return;
			if (mc.options.keyAttack.isDown() && mc.hitResult instanceof EntityHitResult) {
				int best = InventoryUtils.findBestWeaponHotbar(mc.player);
				if (best != -1) {
					mc.player.getInventory().setSelectedSlot(best);
				}
			}
		}
	}

	public static class AutoCrystal extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Crystal attack range", 4.5, 2.0, 6.0, 0.1));

		public AutoCrystal() {
			super("Auto Crystal", "Automatically detonates nearby End Crystals near targets.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Detonates crystals within interaction range.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof EndCrystal crystal && mc.player.distanceTo(crystal) <= range.get()) {
					mc.gameMode.attack(mc.player, crystal);
					InventoryUtils.swingHand(mc.player);
					return;
				}
			}
		}
	}

	public static class CrystalAura extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Crystal Aura range", 4.5, 2.0, 6.0, 0.1));

		public CrystalAura() {
			super("Crystal Aura", "Targets nearby End Crystals around enemies.", Category.COMBAT,
				ModuleStatus.SERVER_DEPENDENT, "Breaks nearby End Crystals when targets are present.");
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			List<LivingEntity> targets = TargetingHelper.findTargets(mc, range.get() + 2.0, true, true, false, false, "Closest");
			if (targets.isEmpty()) return;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof EndCrystal crystal && mc.player.distanceTo(crystal) <= range.get()) {
					mc.gameMode.attack(mc.player, crystal);
					InventoryUtils.swingHand(mc.player);
					return;
				}
			}
		}
	}
}
