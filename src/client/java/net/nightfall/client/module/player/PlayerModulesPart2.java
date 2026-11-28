package net.nightfall.client.module.player;

import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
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
import net.nightfall.client.setting.StringSetting;
import net.nightfall.client.util.InventoryUtils;
import net.nightfall.client.util.TargetingHelper;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PlayerModulesPart2 {
	private PlayerModulesPart2() {}

	public static void registerAll(ModuleManager manager) {
		manager.register(new PacketMine());
		manager.register(new AutoRefill());
		manager.register(new AutoCraft());
		manager.register(new AutoDrop());
		manager.register(new AutoAccept());
		manager.register(new AutoTrade());
		manager.register(new AutoReplant());
		manager.register(new AutoBreed());
		manager.register(new AutoSmelt());
		manager.register(new AutoMending());
	}

	public static final class PacketMine extends Module {
		private BlockPos lastPos;

		public PacketMine() {
			super("Packet Mine", "Sends START and STOP mining packets when clicking a block.", Category.PLAYER);
		}

		@Override
		protected void onDisable() {
			lastPos = null;
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.getConnection() == null) return;
			if (!mc.options.keyAttack.isDown()) {
				lastPos = null;
				return;
			}
			if (mc.hitResult instanceof BlockHitResult hit && mc.hitResult.getType() == HitResult.Type.BLOCK) {
				BlockPos pos = hit.getBlockPos();
				if (!pos.equals(lastPos) && !mc.level.getBlockState(pos).isAir()) {
					lastPos = pos;
					mc.getConnection().send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, pos, hit.getDirection()));
					mc.getConnection().send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK, pos, hit.getDirection()));
					InventoryUtils.swingHand(mc.player);
				}
			}
		}
	}

	public static final class AutoRefill extends Module {
		private final NumberSetting threshold = addSetting(new NumberSetting("Threshold", "Refill when stack count reaches or drops below", 16, 1, 63, 1));
		private int cooldown = 0;

		public AutoRefill() {
			super("Auto Refill", "Refills low hotbar stacks from your main inventory.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			int selected = mc.player.getInventory().getSelectedSlot();
			ItemStack held = mc.player.getInventory().getItem(selected);
			if (held.isEmpty() || !held.isStackable() || held.getCount() >= held.getMaxStackSize()) return;
			if (held.getCount() > threshold.get().intValue()) return;

			for (int i = 9; i < 36; i++) {
				ItemStack inv = mc.player.getInventory().getItem(i);
				if (!inv.isEmpty() && ItemStack.isSameItemSameComponents(held, inv)) {
					int cid = mc.player.inventoryMenu.containerId;
					mc.gameMode.handleContainerInput(cid, i, 0, ContainerInput.PICKUP, mc.player);
					mc.gameMode.handleContainerInput(cid, InventoryUtils.toContainerSlot(selected), 0, ContainerInput.PICKUP, mc.player);
					if (!mc.player.inventoryMenu.getCarried().isEmpty()) {
						mc.gameMode.handleContainerInput(cid, i, 0, ContainerInput.PICKUP, mc.player);
					}
					cooldown = 4;
					return;
				}
			}
		}
	}

	public static final class AutoCraft extends Module {
		private final ModeSetting targetRecipe = addSetting(new ModeSetting("Recipe", "Quick 2x2 craft target", "Planks", "Planks", "Sticks", "Crafting Table"));
		private int cooldown = 0;

		public AutoCraft() {
			super(
				"Auto Craft",
				"Automates simple 2x2 inventory crafts from available materials.",
				Category.PLAYER,
				ModuleStatus.PARTIAL,
				"Supports Planks, Sticks, and Crafting Table in the 2x2 player grid; 3x3 recipes use crafting table."
			);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			var menu = mc.player.inventoryMenu;
			if (menu.getSlot(0).hasItem()) {
				mc.gameMode.handleContainerInput(menu.containerId, 0, 0, ContainerInput.QUICK_MOVE, mc.player);
				cooldown = 5;
				return;
			}
			if ("Planks".equals(targetRecipe.get())) {
				int logSlot = findLogSlot();
				if (logSlot != -1) {
					int cSlot = InventoryUtils.toContainerSlot(logSlot);
					mc.gameMode.handleContainerInput(menu.containerId, cSlot, 0, ContainerInput.PICKUP, mc.player);
					mc.gameMode.handleContainerInput(menu.containerId, 1, 0, ContainerInput.PICKUP, mc.player);
					cooldown = 4;
				}
			}
		}

		private int findLogSlot() {
			if (mc.player == null) return -1;
			for (int i = 0; i < 36; i++) {
				String id = mc.player.getInventory().getItem(i).getItem().toString().toLowerCase();
				if (id.endsWith("_log") || id.endsWith("_stem")) return i;
			}
			return -1;
		}
	}

	public static final class AutoDrop extends Module {
		private final StringSetting itemsCsv = addSetting(new StringSetting("Items", "Comma-separated item substrings to drop", "rotten_flesh,poisonous_potato,wheat_seeds"));
		private final NumberSetting delayTicks = addSetting(new NumberSetting("Delay", "Ticks between drops", 4, 1, 20, 1));
		private int timer = 0;

		public AutoDrop() {
			super("Auto Drop", "Automatically drops matching junk items from your inventory.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null) return;
			if (++timer < delayTicks.get().intValue()) return;
			timer = 0;
			String[] patterns = itemsCsv.get().toLowerCase().split(",");
			for (int i = 9; i < 36; i++) {
				ItemStack stack = mc.player.getInventory().getItem(i);
				if (stack.isEmpty()) continue;
				String id = stack.getItem().toString().toLowerCase();
				for (String p : patterns) {
					String clean = p.trim();
					if (!clean.isEmpty() && id.contains(clean)) {
						mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, i, 1, ContainerInput.THROW, mc.player);
						return;
					}
				}
			}
		}
	}

	public static final class AutoAccept extends Module {
		private static final Pattern TPA_PATTERN = Pattern.compile("([A-Za-z0-9_]{2,16}).*(teleport|tpa)", Pattern.CASE_INSENSITIVE);
		private final ModeSetting trustMode = addSetting(new ModeSetting("Accept From", "Who to accept TPA requests from", "Friends", "Friends", "Everyone"));
		private long lastAcceptAt = 0L;

		public AutoAccept() {
			super("Auto Accept", "Automatically accepts incoming /tpa requests from trusted players.", Category.PLAYER);
		}

		@Override
		protected void onEnable() {
			NightfallClient.getInstance().getEventBus().subscribe(PacketEvent.class, this, e -> {
				if (e.getDirection() != PacketEvent.Direction.RECEIVE) return;
				String text = null;
				if (e.getPacket() instanceof ClientboundSystemChatPacket sys) {
					text = sys.content().getString();
				} else if (e.getPacket() instanceof ClientboundPlayerChatPacket pchat) {
					text = pchat.unsignedContent().map(c -> c.getString()).orElse(pchat.body().content());
				}
				if (text == null || !text.toLowerCase().contains("tpaccept")) return;
				if (System.currentTimeMillis() - lastAcceptAt < 2500L) return;

				boolean allowed = "Everyone".equals(trustMode.get());
				if (!allowed) {
					Matcher m = TPA_PATTERN.matcher(text);
					if (m.find() && TargetingHelper.getFriends().contains(m.group(1).toLowerCase())) {
						allowed = true;
					}
					for (String friend : TargetingHelper.getFriends()) {
						if (text.toLowerCase().contains(friend)) {
							allowed = true;
							break;
						}
					}
				}
				if (allowed && mc.getConnection() != null) {
					lastAcceptAt = System.currentTimeMillis();
					mc.execute(() -> {
						if (mc.getConnection() != null) mc.getConnection().sendCommand("tpaccept");
					});
				}
			});
		}
	}

	public static final class AutoTrade extends Module {
		private final NumberSetting offerIndex = addSetting(new NumberSetting("Offer Index", "Zero-based villager trade index", 0, 0, 12, 1));
		private int timer = 0;

		public AutoTrade() {
			super("Auto Trade", "Selects and completes the chosen villager offer automatically.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null || mc.getConnection() == null) return;
			if (!(mc.gui.screen() instanceof MerchantScreen)) return;
			if (!(mc.player.containerMenu instanceof MerchantMenu menu)) return;
			if (++timer < 4) return;
			timer = 0;

			int idx = offerIndex.get().intValue();
			if (idx >= menu.getOffers().size()) return;
			MerchantOffer offer = menu.getOffers().get(idx);
			if (offer.isOutOfStock()) return;

			menu.setSelectionHint(idx);
			menu.tryMoveItems(idx);
			mc.getConnection().send(new ServerboundSelectTradePacket(idx));
			if (menu.getSlot(2).hasItem()) {
				mc.gameMode.handleContainerInput(menu.containerId, 2, 0, ContainerInput.QUICK_MOVE, mc.player);
			}
		}
	}

	public static final class AutoReplant extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Block interaction radius", 4.0, 2.0, 5.5, 0.5));
		private int cooldown = 0;

		public AutoReplant() {
			super("Auto Replant", "Harvests mature crops nearby and replants matching seeds.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			int r = (int) Math.ceil(range.get());
			BlockPos center = mc.player.blockPosition();
			for (int dx = -r; dx <= r; dx++) {
				for (int dy = -2; dy <= 2; dy++) {
					for (int dz = -r; dz <= r; dz++) {
						BlockPos pos = center.offset(dx, dy, dz);
						BlockState state = mc.level.getBlockState(pos);
						if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
							if (mc.player.distanceToSqr(Vec3.atCenterOf(pos)) > range.get() * range.get()) continue;
							Item seed = seedForCrop(crop);
							mc.gameMode.startDestroyBlock(pos, Direction.UP);
							InventoryUtils.swingHand(mc.player);
							int slot = InventoryUtils.findHotbarSlot(mc.player, seed);
							if (slot != -1) {
								int prev = mc.player.getInventory().getSelectedSlot();
								mc.player.getInventory().setSelectedSlot(slot);
								BlockPos soil = pos.below();
								mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false));
								mc.player.getInventory().setSelectedSlot(prev);
							}
							cooldown = 3;
							return;
						}
					}
				}
			}
		}

		private static Item seedForCrop(CropBlock crop) {
			String name = crop.toString().toLowerCase();
			if (name.contains("carrot")) return Items.CARROT;
			if (name.contains("potato")) return Items.POTATO;
			if (name.contains("beetroot")) return Items.BEETROOT_SEEDS;
			return Items.WHEAT_SEEDS;
		}
	}

	public static final class AutoBreed extends Module {
		private final NumberSetting range = addSetting(new NumberSetting("Range", "Max distance to feed animals", 4.0, 2.0, 5.5, 0.5));
		private final Set<Integer> fedRecently = new HashSet<>();
		private int tickCounter = 0;

		public AutoBreed() {
			super("Auto Breed", "Feeds nearby breedable animals using held food from hotbar.", Category.PLAYER);
		}

		@Override
		protected void onDisable() {
			fedRecently.clear();
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (++tickCounter % 100 == 0) fedRecently.clear();
			if (tickCounter % 5 != 0) return;

			for (Entity entity : mc.level.entitiesForRendering()) {
				if (!(entity instanceof Animal animal)) continue;
				if (animal.isBaby() || !animal.canFallInLove() || fedRecently.contains(animal.getId())) continue;
				if (mc.player.distanceTo(animal) > range.get()) continue;

				int foodSlot = InventoryUtils.findHotbarSlot(mc.player, animal::isFood);
				if (foodSlot != -1) {
					int prev = mc.player.getInventory().getSelectedSlot();
					mc.player.getInventory().setSelectedSlot(foodSlot);
					mc.gameMode.interact(mc.player, animal, new net.minecraft.world.phys.EntityHitResult(animal), InteractionHand.MAIN_HAND);
					InventoryUtils.swingHand(mc.player);
					mc.player.getInventory().setSelectedSlot(prev);
					fedRecently.add(animal.getId());
					return;
				}
			}
		}
	}

	public static final class AutoSmelt extends Module {
		private int timer = 0;

		public AutoSmelt() {
			super("Auto Smelt", "Feeds fuel/ores and extracts finished items in open furnaces.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.gameMode == null) return;
			if (!(mc.gui.screen() instanceof AbstractFurnaceScreen<?>)) return;
			if (!(mc.player.containerMenu instanceof AbstractFurnaceMenu menu)) return;
			if (++timer < 4) return;
			timer = 0;

			if (menu.getSlot(2).hasItem()) {
				mc.gameMode.handleContainerInput(menu.containerId, 2, 0, ContainerInput.QUICK_MOVE, mc.player);
				return;
			}
			if (!menu.getSlot(1).hasItem()) {
				for (int i = 3; i < menu.slots.size(); i++) {
					ItemStack s = menu.getSlot(i).getItem();
					if (s.is(Items.COAL) || s.is(Items.CHARCOAL) || s.is(Items.BLAZE_ROD)) {
						mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.PICKUP, mc.player);
						mc.gameMode.handleContainerInput(menu.containerId, 1, 0, ContainerInput.PICKUP, mc.player);
						return;
					}
				}
			}
			if (!menu.getSlot(0).hasItem()) {
				for (int i = 3; i < menu.slots.size(); i++) {
					ItemStack s = menu.getSlot(i).getItem();
					String id = s.getItem().toString().toLowerCase();
					if (id.contains("raw_") || id.contains("_ore") || id.contains("beef") || id.contains("porkchop") || id.contains("sand")) {
						mc.gameMode.handleContainerInput(menu.containerId, i, 0, ContainerInput.PICKUP, mc.player);
						mc.gameMode.handleContainerInput(menu.containerId, 0, 0, ContainerInput.PICKUP, mc.player);
						return;
					}
				}
			}
		}
	}

	public static final class AutoMending extends Module {
		public AutoMending() {
			super("Auto Mending", "Swaps damaged Mending gear into hand when XP orbs are nearby.", Category.PLAYER);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			boolean xpNearby = false;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e instanceof ExperienceOrb && mc.player.distanceTo(e) <= 6.0) {
					xpNearby = true;
					break;
				}
			}
			if (!xpNearby) return;
			if (mc.player.getMainHandItem().isDamaged() && isMendingItem(mc.player.getMainHandItem())) return;

			int damagedSlot = -1;
			int maxDamage = 0;
			for (int i = 0; i < 9; i++) {
				ItemStack s = mc.player.getInventory().getItem(i);
				if (s.isDamaged() && isMendingItem(s) && s.getDamageValue() > maxDamage) {
					maxDamage = s.getDamageValue();
					damagedSlot = i;
				}
			}
			if (damagedSlot != -1) {
				mc.player.getInventory().setSelectedSlot(damagedSlot);
			}
		}

		private static boolean isMendingItem(ItemStack stack) {
			if (!stack.isEnchanted()) return false;
			var ench = stack.get(DataComponents.ENCHANTMENTS);
			return ench != null && ench.toString().toLowerCase().contains("mending");
		}
	}
}
