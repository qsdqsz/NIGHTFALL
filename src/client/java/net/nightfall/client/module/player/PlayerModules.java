package net.nightfall.client.module.player;

import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.event.PacketEvent;
import net.nightfall.client.mixin.FishingHookAccessor;
import net.nightfall.client.mixin.MinecraftAccessor;
import net.nightfall.client.mixin.MultiPlayerGameModeAccessor;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.setting.BooleanSetting;
import net.nightfall.client.setting.ModeSetting;
import net.nightfall.client.setting.NumberSetting;
import net.nightfall.client.util.InventoryUtils;

public final class PlayerModules {
	private PlayerModules() {}

	public static void registerAll(ModuleManager manager) {
		manager.register(new AutoEat());
		manager.register(new AutoFish());
		manager.register(new AutoTool());
		manager.register(new AutoMine());
		manager.register(new FastPlace());
		manager.register(new FastBreak());
		manager.register(new ChestStealer());
		manager.register(new InventoryManager());
		manager.register(new AutoRespawn());
		manager.register(new AntiHunger());
		manager.register(new MultiTask());
		manager.register(new AutoReconnect());
		PlayerModulesPart2.registerAll(manager);
	}

	public static final class AutoEat extends Module {
		private final NumberSetting hungerThreshold = addSetting(new NumberSetting("Hunger", "Eat below hunger points", 14, 1, 19, 1));
		private final BooleanSetting avoidHarmful = addSetting(new BooleanSetting("Safe Food", "Skip rotten flesh / spider eyes", true));
		private int prevSlot = -1;
		private boolean eating = false;

		public AutoEat() {
			super("Auto Eat", "Automatically eats food from hotbar when hungry.", Category.PLAYER);
		}

		@Override
		protected void onDisable() {
			stopEating();
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			if (mc.player.getFoodData().getFoodLevel() <= hungerThreshold.get().intValue()) {
				int foodSlot = findFoodSlot();
				if (foodSlot != -1) {
					if (!eating) {
						prevSlot = mc.player.getInventory().getSelectedSlot();
						eating = true;
					}
					mc.player.getInventory().setSelectedSlot(foodSlot);
					mc.options.keyUse.setDown(true);
					return;
				}
			}
			if (eating) stopEating();
		}

		private void stopEating() {
			if (!eating) return;
			mc.options.keyUse.setDown(false);
			if (mc.player != null && prevSlot >= 0 && prevSlot <= 8) {
				mc.player.getInventory().setSelectedSlot(prevSlot);
			}
			eating = false;
			prevSlot = -1;
		}

		private int findFoodSlot() {
			if (mc.player == null) return -1;
			Inventory inv = mc.player.getInventory();
			for (int i = 0; i < 9; i++) {
				ItemStack s = inv.getItem(i);
				if (s.isEmpty() || !s.has(DataComponents.FOOD)) continue;
				if (avoidHarmful.get()) {
					String id = s.getItem().toString().toLowerCase();
					if (id.contains("rotten_flesh") || id.contains("spider_eye") || id.contains("pufferfish") || id.contains("poisonous_potato")) {
						continue;
					}
				}
				return i;
			}
			return -1;
		}
	}

	public static final class AutoFish extends Module {
		private final NumberSetting recastDelay = addSetting(new NumberSetting("Recast Delay", "Ticks before recasting rod", 10, 2, 40, 1));
		private int cooldown = 0;
		private boolean waitingRecast = false;

		public AutoFish() {
			super("Auto Fish", "Detects fishing hook bites and automatically reels and recasts.", Category.PLAYER);
		}

		@Override
		protected void onDisable() {
			cooldown = 0;
			waitingRecast = false;
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			if (!mc.player.getMainHandItem().is(Items.FISHING_ROD) && !mc.player.getOffhandItem().is(Items.FISHING_ROD)) {
				return;
			}
			InteractionHand hand = mc.player.getMainHandItem().is(Items.FISHING_ROD) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;

			if (waitingRecast) {
				if (--cooldown <= 0) {
					mc.gameMode.useItem(mc.player, hand);
					waitingRecast = false;
				}
				return;
			}

			if (mc.player.fishing != null) {
				FishingHookAccessor hook = (FishingHookAccessor) mc.player.fishing;
				if (hook.nightfall$isBiting() || hook.nightfall$getNibble() > 0) {
					mc.gameMode.useItem(mc.player, hand);
					waitingRecast = true;
					cooldown = recastDelay.get().intValue();
				}
			}
		}
	}

	public static final class AutoTool extends Module {
		private final BooleanSetting switchBack = addSetting(new BooleanSetting("Switch Back", "Restore previous slot after mining", true));
		private int savedSlot = -1;

		public AutoTool() {
			super("Auto Tool", "Automatically selects the fastest tool for the targeted block.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			if (!mc.options.keyAttack.isDown()) {
				if (switchBack.get() && savedSlot != -1) {
					mc.player.getInventory().setSelectedSlot(savedSlot);
					savedSlot = -1;
				}
				return;
			}
			if (mc.hitResult instanceof BlockHitResult hit && mc.hitResult.getType() == HitResult.Type.BLOCK) {
				BlockState state = mc.level.getBlockState(hit.getBlockPos());
				if (state.isAir()) return;
				int bestSlot = -1;
				float bestSpeed = 1.0f;
				for (int i = 0; i < 9; i++) {
					ItemStack s = mc.player.getInventory().getItem(i);
					float spd = InventoryUtils.getToolDestroySpeed(s, state);
					if (spd > bestSpeed) {
						bestSpeed = spd;
						bestSlot = i;
					}
				}
				if (bestSlot != -1 && bestSlot != mc.player.getInventory().getSelectedSlot()) {
					if (savedSlot == -1) savedSlot = mc.player.getInventory().getSelectedSlot();
					mc.player.getInventory().setSelectedSlot(bestSlot);
				}
			}
		}
	}

	public static final class AutoMine extends Module {
		private final BooleanSetting holdKey = addSetting(new BooleanSetting("Hold Attack", "Keep primary mining key held down", true));

		public AutoMine() {
			super("Auto Mine", "Continuously mines the targeted block.", Category.PLAYER);
		}

		@Override
		protected void onDisable() {
			mc.options.keyAttack.setDown(false);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			if (holdKey.get()) {
				mc.options.keyAttack.setDown(true);
			}
			if (mc.hitResult instanceof BlockHitResult hit && mc.hitResult.getType() == HitResult.Type.BLOCK) {
				mc.gameMode.continueDestroyBlock(hit.getBlockPos(), hit.getDirection());
			}
		}
	}

	public static final class FastPlace extends Module {
		private final NumberSetting delay = addSetting(new NumberSetting("Delay", "Place delay in ticks", 0, 0, 4, 1));

		public FastPlace() {
			super("Fast Place", "Reduces right-click block and item use cooldown.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			MinecraftAccessor acc = (MinecraftAccessor) mc;
			if (acc.nightfall$getRightClickDelay() > delay.get().intValue()) {
				acc.nightfall$setRightClickDelay(delay.get().intValue());
			}
		}
	}

	public static final class FastBreak extends Module {
		private final NumberSetting breakDelay = addSetting(new NumberSetting("Break Delay", "Cooldown ticks between blocks", 0, 0, 4, 1));
		private final BooleanSetting instantStopPacket = addSetting(new BooleanSetting("Early Stop Packet", "Send stop packet at threshold", true));

		public FastBreak() {
			super("Fast Break", "Removes mining delay between consecutive blocks.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.gameMode == null || mc.player == null) return;
			MultiPlayerGameModeAccessor acc = (MultiPlayerGameModeAccessor) mc.gameMode;
			if (acc.nightfall$getDestroyDelay() > breakDelay.get().intValue()) {
				acc.nightfall$setDestroyDelay(breakDelay.get().intValue());
			}
			if (instantStopPacket.get() && mc.options.keyAttack.isDown() && mc.hitResult instanceof BlockHitResult hit && mc.getConnection() != null) {
				BlockPos pos = hit.getBlockPos();
				if (mc.level != null && mc.level.getBlockState(pos).getDestroySpeed(mc.level, pos) == 0f) {
					mc.getConnection().send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, pos, hit.getDirection()));
				}
			}
		}
	}

	public static final class ChestStealer extends Module {
		private final NumberSetting delayTicks = addSetting(new NumberSetting("Delay", "Ticks between item moves", 2, 0, 10, 1));
		private final BooleanSetting autoClose = addSetting(new BooleanSetting("Auto Close", "Close chest once empty", true));
		private int timer = 0;

		public ChestStealer() {
			super("Chest Stealer", "Quickly loots items from open chests and barrels.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			if (!(mc.gui.screen() instanceof ContainerScreen)) return;
			if (!(mc.player.containerMenu instanceof ChestMenu chest)) return;

			if (timer > 0) {
				timer--;
				return;
			}
			int containerSlots = chest.getRowCount() * 9;
			for (int i = 0; i < containerSlots && i < chest.slots.size(); i++) {
				if (chest.getSlot(i).hasItem()) {
					mc.gameMode.handleContainerInput(chest.containerId, i, 0, ContainerInput.QUICK_MOVE, mc.player);
					timer = delayTicks.get().intValue();
					return;
				}
			}
			if (autoClose.get()) {
				mc.player.closeContainer();
			}
		}
	}

	public static final class InventoryManager extends Module {
		private final NumberSetting delayTicks = addSetting(new NumberSetting("Delay", "Ticks between inventory actions", 3, 1, 12, 1));
		private final NumberSetting weaponSlot = addSetting(new NumberSetting("Weapon Slot", "Hotbar slot (1-9) for best weapon", 1, 1, 9, 1));
		private final BooleanSetting dropJunk = addSetting(new BooleanSetting("Drop Junk", "Discard gravel, seeds, rotten flesh", false));
		private int timer = 0;

		public InventoryManager() {
			super("Inventory Manager", "Keeps best weapon in target hotbar slot and cleans junk.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
			if (++timer < delayTicks.get().intValue()) return;
			timer = 0;

			int targetHotbar = weaponSlot.get().intValue() - 1;
			int bestWeaponInv = -1;
			float bestScore = InventoryUtils.weaponScore(mc.player.getInventory().getItem(targetHotbar));
			for (int i = 0; i < 36; i++) {
				ItemStack s = mc.player.getInventory().getItem(i);
				float sc = InventoryUtils.weaponScore(s);
				if (sc > bestScore) {
					bestScore = sc;
					bestWeaponInv = i;
				}
			}
			if (bestWeaponInv != -1 && bestWeaponInv != targetHotbar) {
				InventoryUtils.moveSlotToHotbar(mc, bestWeaponInv, targetHotbar);
				return;
			}

			if (dropJunk.get()) {
				for (int i = 9; i < 36; i++) {
					ItemStack s = mc.player.getInventory().getItem(i);
					if (s.is(Items.ROTTEN_FLESH) || s.is(Items.POISONOUS_POTATO) || s.is(Items.WHEAT_SEEDS)) {
						mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, i, 1, ContainerInput.THROW, mc.player);
						return;
					}
				}
			}
		}
	}

	public static final class AutoRespawn extends Module {
		private final NumberSetting delayTicks = addSetting(new NumberSetting("Delay", "Ticks before respawning", 5, 0, 40, 1));
		private int timer = 0;

		public AutoRespawn() {
			super("Auto Respawn", "Automatically clicks respawn when the death screen appears.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null) return;
			if (mc.gui.screen() instanceof DeathScreen) {
				if (++timer >= delayTicks.get().intValue()) {
					mc.player.respawn();
					mc.setScreenAndShow(null);
					timer = 0;
				}
			} else {
				timer = 0;
			}
		}
	}

	public static final class AntiHunger extends Module {
		public AntiHunger() {
			super(
				"Anti Hunger",
				"Suppresses client sprint packets to limit hunger drain where servers allow.",
				Category.PLAYER,
				ModuleStatus.SERVER_DEPENDENT,
				"Server calculates final exhaustion; client stops sprint-packet toggles."
			);
		}

		@Override
		protected void onEnable() {
			NightfallClient.getInstance().getEventBus().subscribe(PacketEvent.class, this, e -> {
				if (e.getDirection() == PacketEvent.Direction.SEND && e.getPacket() instanceof ServerboundPlayerCommandPacket pkt) {
					if (pkt.getAction() == ServerboundPlayerCommandPacket.Action.START_SPRINTING) {
						e.cancel();
					}
				}
			});
		}
	}

	public static final class MultiTask extends Module {
		public MultiTask() {
			super(
				"Multi Task",
				"Permits client attack/use interactions while another hand action is active.",
				Category.PLAYER,
				ModuleStatus.PARTIAL,
				"Allows client swing requests during eating; vanilla servers may ignore off-tick packets."
			);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			if (mc.player.isUsingItem() && mc.options.keyAttack.isDown() && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult ehr) {
				if (mc.player.getAttackStrengthScale(0.5f) >= 0.9f) {
					mc.gameMode.attack(mc.player, ehr.getEntity());
					InventoryUtils.swingHand(mc.player);
				}
			}
		}
	}

	public static final class AutoReconnect extends Module {
		private final NumberSetting delaySeconds = addSetting(new NumberSetting("Delay (s)", "Seconds before reconnecting", 5, 1, 30, 1));
		private ServerData lastServer;
		private long disconnectAt = 0L;

		public AutoReconnect() {
			super("Auto Reconnect", "Automatically reconnects to your last multiplayer server after disconnect.", Category.PLAYER);
		}

		@Override
		protected void onDisable() {
			disconnectAt = 0L;
		}

		@Override
		public void onTick() {
			if (mc.getCurrentServer() != null) {
				lastServer = mc.getCurrentServer();
				disconnectAt = 0L;
				return;
			}
			if (mc.gui.screen() instanceof DisconnectedScreen && lastServer != null) {
				if (disconnectAt == 0L) {
					disconnectAt = System.currentTimeMillis();
				}
				long elapsed = System.currentTimeMillis() - disconnectAt;
				if (elapsed >= delaySeconds.get().longValue() * 1000L) {
					disconnectAt = 0L;
					ServerAddress addr = ServerAddress.parseString(lastServer.ip);
					ConnectScreen.startConnecting(new TitleScreen(), mc, addr, lastServer, false, null);
				}
			} else {
				disconnectAt = 0L;
			}
		}
	}
}
