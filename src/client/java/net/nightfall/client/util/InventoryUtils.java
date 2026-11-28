package net.nightfall.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

public final class InventoryUtils {
	private InventoryUtils() {}

	public static int findHotbarSlot(LocalPlayer player, Item item) {
		Inventory inv = player.getInventory();
		for (int i = 0; i < 9; i++) {
			if (inv.getItem(i).is(item)) return i;
		}
		return -1;
	}

	public static int findHotbarSlot(LocalPlayer player, Predicate<ItemStack> predicate) {
		Inventory inv = player.getInventory();
		for (int i = 0; i < 9; i++) {
			if (predicate.test(inv.getItem(i))) return i;
		}
		return -1;
	}

	public static int findInventorySlot(LocalPlayer player, Item item) {
		Inventory inv = player.getInventory();
		for (int i = 0; i < 36; i++) {
			if (inv.getItem(i).is(item)) return i;
		}
		return -1;
	}

	public static int toContainerSlot(int inventoryIndex) {
		return inventoryIndex < 9 ? inventoryIndex + 36 : inventoryIndex;
	}

	public static void swapToOffhand(Minecraft mc, int inventoryIndex) {
		if (mc.player == null || mc.gameMode == null || inventoryIndex < 0) return;
		int slot = toContainerSlot(inventoryIndex);
		int cid = mc.player.inventoryMenu.containerId;
		mc.gameMode.handleContainerInput(cid, slot, 0, ContainerInput.PICKUP, mc.player);
		mc.gameMode.handleContainerInput(cid, 45, 0, ContainerInput.PICKUP, mc.player);
		mc.gameMode.handleContainerInput(cid, slot, 0, ContainerInput.PICKUP, mc.player);
	}

	public static void moveSlotToHotbar(Minecraft mc, int inventoryIndex, int hotbarIndex) {
		if (mc.player == null || mc.gameMode == null || inventoryIndex < 0 || hotbarIndex < 0 || hotbarIndex > 8) return;
		int slot = toContainerSlot(inventoryIndex);
		mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot, hotbarIndex, ContainerInput.SWAP, mc.player);
	}

	public static float getToolDestroySpeed(ItemStack stack, BlockState state) {
		if (stack.isEmpty()) return 1.0f;
		return stack.getDestroySpeed(state);
	}

	public static boolean isWeapon(ItemStack stack) {
		if (stack.isEmpty()) return false;
		if (stack.has(DataComponents.WEAPON)) return true;
		String name = stack.getItem().toString().toLowerCase();
		return name.contains("sword") || name.contains("axe") || name.contains("trident") || name.contains("mace");
	}

	public static int findBestWeaponHotbar(LocalPlayer player) {
		int bestSlot = -1;
		float bestScore = -1f;
		Inventory inv = player.getInventory();
		for (int i = 0; i < 9; i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty()) continue;
			float score = weaponScore(s);
			if (score > bestScore) {
				bestScore = score;
				bestSlot = i;
			}
		}
		return bestScore > 0 ? bestSlot : -1;
	}

	public static float weaponScore(ItemStack stack) {
		String id = stack.getItem().toString().toLowerCase();
		float base = 0f;
		if (id.contains("netherite_sword")) base = 8f;
		else if (id.contains("diamond_sword")) base = 7f;
		else if (id.contains("iron_sword")) base = 6f;
		else if (id.contains("stone_sword")) base = 5f;
		else if (id.contains("wooden_sword") || id.contains("golden_sword")) base = 4f;
		else if (id.contains("netherite_axe")) base = 7.5f;
		else if (id.contains("diamond_axe")) base = 6.8f;
		else if (id.contains("mace")) base = 7.2f;
		else if (id.contains("trident")) base = 6.5f;
		else if (stack.has(DataComponents.WEAPON)) base = 5.5f;
		if (base > 0 && stack.isEnchanted()) base += 1.0f;
		return base;
	}

	public static boolean placeBlockAt(Minecraft mc, BlockPos pos, int hotbarSlot) {
		if (mc.player == null || mc.level == null || mc.gameMode == null || hotbarSlot < 0 || hotbarSlot > 8) return false;
		if (!mc.level.getBlockState(pos).canBeReplaced()) return false;

		for (Direction dir : Direction.values()) {
			BlockPos neighbor = pos.relative(dir);
			if (!mc.level.getBlockState(neighbor).canBeReplaced()) {
				int prev = mc.player.getInventory().getSelectedSlot();
				mc.player.getInventory().setSelectedSlot(hotbarSlot);
				Vec3 hitVec = Vec3.atCenterOf(neighbor).add(Vec3.atLowerCornerOf(dir.getOpposite().getUnitVec3i()).scale(0.5));
				BlockHitResult hit = new BlockHitResult(hitVec, dir.getOpposite(), neighbor, false);
				mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
				swingHand(mc.player);
				mc.player.getInventory().setSelectedSlot(prev);
				return true;
			}
		}
		return false;
	}

	public static void swingHand(LocalPlayer player) {
		if (player != null) {
			player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		}
	}
}
