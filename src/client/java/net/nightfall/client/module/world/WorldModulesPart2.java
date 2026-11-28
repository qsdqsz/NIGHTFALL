package net.nightfall.client.module.world;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.nightfall.client.NightfallClient;
import net.nightfall.client.event.PacketEvent;
import net.nightfall.client.module.Category;
import net.nightfall.client.module.Module;
import net.nightfall.client.module.ModuleManager;
import net.nightfall.client.module.ModuleStatus;
import net.nightfall.client.module.render.RenderModules;
import net.nightfall.client.setting.BooleanSetting;
import net.nightfall.client.setting.ColorSetting;
import net.nightfall.client.setting.ModeSetting;
import net.nightfall.client.setting.NumberSetting;
import net.nightfall.client.setting.StringSetting;
import net.nightfall.client.util.InventoryUtils;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class WorldModulesPart2 {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private WorldModulesPart2() {}

	public static void registerAll(ModuleManager manager) {
		manager.register(new AutoFarm());
		manager.register(new BuildHeight());
		manager.register(new AutoBridge());
		manager.register(new BlockFinder());
		manager.register(new StashFinder());
		manager.register(new SpawnProofer());
		manager.register(new SchematicSupport());
		manager.register(new WorldDownloader());
	}

	public static final class AutoFarm extends Module {
		private final NumberSetting radius = addSetting(new NumberSetting("Radius", "Crop scan radius", 4.0, 2.0, 5.5, 0.5));
		private final BooleanSetting boneMeal = addSetting(new BooleanSetting("Bone Meal", "Apply bone meal to immature crops", false));
		private int cooldown = 0;

		public AutoFarm() {
			super("Auto Farm", "Harvests mature crops, plants seeds on empty farmland, and optionally bone-meals.", Category.WORLD);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			int r = (int) Math.ceil(radius.get());
			BlockPos center = mc.player.blockPosition();
			for (int dx = -r; dx <= r; dx++) {
				for (int dy = -2; dy <= 2; dy++) {
					for (int dz = -r; dz <= r; dz++) {
						BlockPos pos = center.offset(dx, dy, dz);
						if (mc.player.distanceToSqr(Vec3.atCenterOf(pos)) > radius.get() * radius.get()) continue;
						BlockState state = mc.level.getBlockState(pos);
						if (state.getBlock() instanceof CropBlock crop) {
							if (crop.isMaxAge(state)) {
								mc.gameMode.startDestroyBlock(pos, Direction.UP);
								InventoryUtils.swingHand(mc.player);
								cooldown = 2;
								return;
							} else if (boneMeal.get()) {
								int bm = InventoryUtils.findHotbarSlot(mc.player, Items.BONE_MEAL);
								if (bm != -1) {
									int prev = mc.player.getInventory().getSelectedSlot();
									mc.player.getInventory().setSelectedSlot(bm);
									mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
									InventoryUtils.swingHand(mc.player);
									mc.player.getInventory().setSelectedSlot(prev);
									cooldown = 3;
									return;
								}
							}
						} else if (state.getBlock() == Blocks.FARMLAND && mc.level.getBlockState(pos.above()).isAir()) {
							int seedSlot = InventoryUtils.findHotbarSlot(mc.player, s -> s.is(Items.WHEAT_SEEDS) || s.is(Items.CARROT) || s.is(Items.POTATO) || s.is(Items.BEETROOT_SEEDS));
							if (seedSlot != -1) {
								int prev = mc.player.getInventory().getSelectedSlot();
								mc.player.getInventory().setSelectedSlot(seedSlot);
								mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
								InventoryUtils.swingHand(mc.player);
								mc.player.getInventory().setSelectedSlot(prev);
								cooldown = 2;
								return;
							}
						}
					}
				}
			}
		}
	}

	public static final class BuildHeight extends Module {
		public BuildHeight() {
			super(
				"Build Height",
				"Rewrites UP placements near world height limit to DOWN face so blocks interact cleanly.",
				Category.WORLD,
				ModuleStatus.SERVER_DEPENDENT,
				"Allows interacting on the top-most buildable layer; servers still enforce max Y."
			);
		}

		@Override
		protected void onEnable() {
			NightfallClient.getInstance().getEventBus().subscribe(PacketEvent.class, this, e -> {
				if (mc.level == null || e.getDirection() != PacketEvent.Direction.SEND) return;
				if (e.getPacket() instanceof ServerboundUseItemOnPacket pkt) {
					BlockHitResult hit = pkt.hitResult();
					if (hit.getBlockPos().getY() >= mc.level.getMaxY() && hit.getDirection() == Direction.UP && mc.getConnection() != null) {
						e.cancel();
						BlockHitResult adjusted = new BlockHitResult(hit.getLocation(), Direction.DOWN, hit.getBlockPos(), hit.isInside());
						mc.getConnection().send(new ServerboundUseItemOnPacket(pkt.hand(), adjusted, pkt.sequence()));
					}
				}
			});
		}
	}

	public static final class AutoBridge extends Module {
		private final BooleanSetting holdSneak = addSetting(new BooleanSetting("Safe Edge", "Hold sneak while placing forward", true));
		private int cooldown = 0;

		public AutoBridge() {
			super("Auto Bridge", "Bridges forward beneath your path along your facing direction.", Category.WORLD);
		}

		@Override
		protected void onDisable() {
			mc.options.keyShift.setDown(false);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			int slot = WorldModules.findSolidBlockHotbar(mc);
			if (slot == -1) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			Direction dir = mc.player.getDirection();
			BlockPos under = mc.player.blockPosition().below();
			BlockPos ahead = under.relative(dir);
			if (holdSneak.get()) {
				mc.options.keyShift.setDown(mc.level.getBlockState(under).canBeReplaced() || mc.level.getBlockState(ahead).canBeReplaced());
			}
			if (mc.level.getBlockState(under).canBeReplaced() && InventoryUtils.placeBlockAt(mc, under, slot)) {
				cooldown = 1;
				return;
			}
			if (mc.level.getBlockState(ahead).canBeReplaced() && InventoryUtils.placeBlockAt(mc, ahead, slot)) {
				cooldown = 2;
			}
		}
	}

	public static final class BlockFinder extends Module implements RenderModules.WorldGizmoRenderer {
		private final StringSetting query = addSetting(new StringSetting("Block Query", "Substring of block ID to find", "diamond_ore"));
		private final NumberSetting radius = addSetting(new NumberSetting("Radius", "Scan radius around player", 24, 8, 40, 4));
		private final ColorSetting color = addSetting(new ColorSetting("Color", "Highlight color", 0xFF38BDF8));
		private final List<BlockPos> matches = new ArrayList<>();
		private int scanCooldown = 0;

		public BlockFinder() {
			super("Block Finder", "Searches nearby terrain for any block ID substring and renders 3D outlines.", Category.WORLD);
		}

		@Override
		protected void onDisable() {
			matches.clear();
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			if (scanCooldown > 0) {
				scanCooldown--;
				return;
			}
			scanCooldown = 20;
			matches.clear();
			String q = query.get().trim().toLowerCase();
			if (q.isEmpty()) return;
			int r = radius.getInt();
			BlockPos c = mc.player.blockPosition();
			for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -16, -r), c.offset(r, 16, r))) {
				Block b = mc.level.getBlockState(pos).getBlock();
				if (b == Blocks.AIR) continue;
				String key = BuiltInRegistries.BLOCK.getKey(b).toString().toLowerCase();
				if (key.contains(q)) {
					matches.add(pos.immutable());
					if (matches.size() >= 180) return;
				}
			}
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (BlockPos p : matches) {
				Gizmos.cuboid(p, GizmoStyle.stroke(color.get(), 2.0f)).setAlwaysOnTop();
			}
		}

		@Override
		public String getHudTag() {
			return matches.isEmpty() ? "" : String.valueOf(matches.size());
		}
	}

	public static final class StashFinder extends Module implements RenderModules.WorldGizmoRenderer {
		private final NumberSetting minContainers = addSetting(new NumberSetting("Min Containers", "Chests/shulkers/barrels needed to log stash", 4, 2, 20, 1));
		private final NumberSetting radius = addSetting(new NumberSetting("Scan Radius", "Loaded scan radius around player", 32, 16, 48, 4));
		private final List<BlockPos> stashes = new ArrayList<>();
		private int scanTimer = 0;

		public StashFinder() {
			super("Stash Finder", "Detects dense storage clusters and logs their coordinates.", Category.WORLD);
		}

		@Override
		protected void onDisable() {
			stashes.clear();
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null) return;
			if (++scanTimer < 40) return;
			scanTimer = 0;

			List<BlockPos> found = new ArrayList<>();
			int r = radius.getInt();
			BlockPos c = mc.player.blockPosition();
			for (BlockPos pos : BlockPos.betweenClosed(c.offset(-r, -20, -r), c.offset(r, 20, r))) {
				BlockEntity be = mc.level.getBlockEntity(pos);
				if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity || be instanceof ShulkerBoxBlockEntity) {
					found.add(pos.immutable());
				}
			}
			stashes.clear();
			if (found.size() >= minContainers.getInt()) {
				stashes.addAll(found);
				BlockPos first = found.get(0);
				saveStashLog(first, found.size());
			}
		}

		private void saveStashLog(BlockPos pos, int count) {
			try {
				Path out = NightfallClient.getInstance().getConfigManager().getRootDir().resolve("stashes.txt");
				String line = String.format(java.util.Locale.ROOT, "Stash (%d containers) @ %d, %d, %d%n", count, pos.getX(), pos.getY(), pos.getZ());
				String existing = Files.exists(out) ? Files.readString(out, StandardCharsets.UTF_8) : "";
				if (!existing.contains(pos.getX() + ", " + pos.getY() + ", " + pos.getZ())) {
					Files.writeString(out, existing + line, StandardCharsets.UTF_8);
				}
			} catch (Exception ignored) {}
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			for (BlockPos p : stashes) {
				Gizmos.cuboid(p, GizmoStyle.stroke(0xFFFBBF24, 2.2f)).setAlwaysOnTop();
			}
			if (!stashes.isEmpty()) {
				BlockPos lead = stashes.get(0);
				Gizmos.billboardText("STASH (" + stashes.size() + ")", Vec3.atCenterOf(lead).add(0, 1.3, 0),
					TextGizmo.Style.forColorAndCentered(0xFFFBBF24)).setAlwaysOnTop();
			}
		}
	}

	public static final class SpawnProofer extends Module {
		private final NumberSetting radius = addSetting(new NumberSetting("Radius", "Torch placement radius", 4.0, 2.0, 5.5, 0.5));
		private int cooldown = 0;

		public SpawnProofer() {
			super("Spawn Proofer", "Places torches on valid dark surfaces to block hostile mob spawns.", Category.WORLD);
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || mc.gameMode == null) return;
			if (cooldown > 0) {
				cooldown--;
				return;
			}
			int torchSlot = InventoryUtils.findHotbarSlot(mc.player, Items.TORCH);
			if (torchSlot == -1) return;

			int r = (int) Math.ceil(radius.get());
			BlockPos c = mc.player.blockPosition();
			for (int dx = -r; dx <= r; dx++) {
				for (int dy = -2; dy <= 2; dy++) {
					for (int dz = -r; dz <= r; dz++) {
						BlockPos ground = c.offset(dx, dy, dz);
						BlockPos airAbove = ground.above();
						if (mc.player.distanceToSqr(Vec3.atCenterOf(airAbove)) > radius.get() * radius.get()) continue;
						BlockState gs = mc.level.getBlockState(ground);
						if (!gs.isSolidRender() || !mc.level.getBlockState(airAbove).isAir()) continue;
						if (mc.level.getBrightness(LightLayer.BLOCK, airAbove) == 0) {
							int prev = mc.player.getInventory().getSelectedSlot();
							mc.player.getInventory().setSelectedSlot(torchSlot);
							mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false));
							InventoryUtils.swingHand(mc.player);
							mc.player.getInventory().setSelectedSlot(prev);
							cooldown = 4;
							return;
						}
					}
				}
			}
		}
	}

	public static final class SchematicSupport extends Module implements RenderModules.WorldGizmoRenderer {
		private record SchematicBlock(int dx, int dy, int dz, String blockId) {}

		private final StringSetting schematicName = addSetting(new StringSetting("Schematic", "Name in config/nightfall/schematics/", "nightfall_sample"));
		private final ModeSetting action = addSetting(new ModeSetting("Action", "Action when toggled or idle", "Preview", "Preview", "Capture 5x3x5", "Auto Build"));
		private final BooleanSetting autoPlace = addSetting(new BooleanSetting("Auto Place", "Place matching hotbar blocks inside hologram", false));
		private final List<SchematicBlock> blocks = new ArrayList<>();
		private BlockPos anchor;
		private int placeCooldown = 0;

		public SchematicSupport() {
			super(
				"Schematic Support",
				"Captures, previews in 3D, and builds NIGHTFALL JSON schematics.",
				Category.WORLD,
				ModuleStatus.PARTIAL,
				"Supports NIGHTFALL JSON schematics (.json); native Litematica .litematic files are not parsed."
			);
		}

		@Override
		protected void onEnable() {
			if (mc.player == null) return;
			anchor = mc.player.blockPosition().relative(mc.player.getDirection(), 2);
			if ("Capture 5x3x5".equals(action.get())) {
				captureRegion();
			} else {
				loadSchematic();
			}
		}

		@Override
		protected void onDisable() {
			blocks.clear();
		}

		@Override
		public void onTick() {
			if (mc.player == null || mc.level == null || anchor == null) return;
			if (!(autoPlace.get() || "Auto Build".equals(action.get()))) return;
			if (placeCooldown > 0) {
				placeCooldown--;
				return;
			}
			for (SchematicBlock sb : blocks) {
				BlockPos target = anchor.offset(sb.dx, sb.dy, sb.dz);
				if (!mc.level.getBlockState(target).canBeReplaced()) continue;
				Block wanted = BuiltInRegistries.BLOCK.getValue(Identifier.parse(sb.blockId));
				Item item = wanted.asItem();
				if (item == Items.AIR) continue;
				int slot = InventoryUtils.findHotbarSlot(mc.player, item);
				if (slot != -1 && InventoryUtils.placeBlockAt(mc, target, slot)) {
					placeCooldown = 2;
					return;
				}
			}
		}

		private void captureRegion() {
			if (mc.level == null || anchor == null) return;
			blocks.clear();
			JsonArray arr = new JsonArray();
			for (int dx = -2; dx <= 2; dx++) {
				for (int dy = 0; dy <= 2; dy++) {
					for (int dz = -2; dz <= 2; dz++) {
						BlockPos p = anchor.offset(dx, dy, dz);
						BlockState st = mc.level.getBlockState(p);
						if (st.isAir()) continue;
						String id = BuiltInRegistries.BLOCK.getKey(st.getBlock()).toString();
						blocks.add(new SchematicBlock(dx, dy, dz, id));
						JsonObject obj = new JsonObject();
						obj.addProperty("dx", dx);
						obj.addProperty("dy", dy);
						obj.addProperty("dz", dz);
						obj.addProperty("block", id);
						arr.add(obj);
					}
				}
			}
			try {
				Path dir = NightfallClient.getInstance().getConfigManager().getRootDir().resolve("schematics");
				Files.createDirectories(dir);
				JsonObject root = new JsonObject();
				root.addProperty("name", schematicName.get());
				root.add("blocks", arr);
				Files.writeString(dir.resolve(schematicName.get() + ".json"), GSON.toJson(root), StandardCharsets.UTF_8);
				NightfallClient.getInstance().getNotifications().push("Schematic", "Saved " + blocks.size() + " blocks", true);
			} catch (Exception ignored) {}
		}

		private void loadSchematic() {
			blocks.clear();
			try {
				Path dir = NightfallClient.getInstance().getConfigManager().getRootDir().resolve("schematics");
				Path file = dir.resolve(schematicName.get() + ".json");
				if (!Files.exists(file)) {
					// Seed a clean 3x1x3 neon pillar sample schematic if none exists yet
					blocks.add(new SchematicBlock(0, 0, 0, "minecraft:obsidian"));
					blocks.add(new SchematicBlock(0, 1, 0, "minecraft:amethyst_block"));
					blocks.add(new SchematicBlock(0, 2, 0, "minecraft:glowstone"));
					return;
				}
				JsonObject root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
				if (root.has("blocks") && root.get("blocks").isJsonArray()) {
					for (var el : root.getAsJsonArray("blocks")) {
						JsonObject obj = el.getAsJsonObject();
						blocks.add(new SchematicBlock(obj.get("dx").getAsInt(), obj.get("dy").getAsInt(), obj.get("dz").getAsInt(), obj.get("block").getAsString()));
					}
				}
			} catch (Exception ignored) {}
		}

		@Override
		public void renderWorldGizmos(Minecraft mc) {
			if (anchor == null) return;
			for (SchematicBlock sb : blocks) {
				BlockPos target = anchor.offset(sb.dx, sb.dy, sb.dz);
				boolean placed = mc.level != null && !mc.level.getBlockState(target).isAir();
				int col = placed ? 0xFF34D399 : 0xFFC77DFF;
				Gizmos.cuboid(target, GizmoStyle.stroke(col, 1.8f)).setAlwaysOnTop();
			}
		}
	}

	public static final class WorldDownloader extends Module {
		private final StringSetting exportName = addSetting(new StringSetting("Export Name", "Snapshot folder name", "my_owned_world"));
		private final NumberSetting radius = addSetting(new NumberSetting("Radius", "Cubic snapshot radius around player", 12, 4, 24, 2));
		private final BooleanSetting onlySingleplayer = addSetting(new BooleanSetting("Owned Worlds Only", "Restrict to local integrated server / owned worlds", true));
		private int exportedBlocks = 0;

		public WorldDownloader() {
			super(
				"World Downloader",
				"Exports loaded terrain around you in worlds you own to JSON block snapshots.",
				Category.WORLD,
				ModuleStatus.PARTIAL,
				"Exports clean NIGHTFALL JSON region snapshots; full Anvil .mca binary writing is not bundled."
			);
		}

		@Override
		protected void onEnable() {
			if (mc.player == null || mc.level == null) {
				setEnabled(false);
				return;
			}
			if (onlySingleplayer.get() && !mc.isLocalServer()) {
				NightfallClient.getInstance().getNotifications().push("World Downloader", "Enable on owned singleplayer world", false);
				setEnabled(false);
				return;
			}
			exportSnapshot();
			setEnabled(false);
		}

		private void exportSnapshot() {
			if (mc.player == null || mc.level == null) return;
			BlockPos c = mc.player.blockPosition();
			int r = radius.getInt();
			JsonArray blocks = new JsonArray();
			exportedBlocks = 0;
			for (int dx = -r; dx <= r; dx++) {
				for (int dy = -6; dy <= 10; dy++) {
					for (int dz = -r; dz <= r; dz++) {
						BlockPos pos = c.offset(dx, dy, dz);
						BlockState st = mc.level.getBlockState(pos);
						if (st.isAir()) continue;
						JsonObject b = new JsonObject();
						b.addProperty("x", pos.getX());
						b.addProperty("y", pos.getY());
						b.addProperty("z", pos.getZ());
						b.addProperty("id", BuiltInRegistries.BLOCK.getKey(st.getBlock()).toString());
						blocks.add(b);
						exportedBlocks++;
					}
				}
			}
			try {
				Path dir = NightfallClient.getInstance().getConfigManager().getRootDir().resolve("world-exports");
				Files.createDirectories(dir);
				JsonObject root = new JsonObject();
				root.addProperty("originX", c.getX());
				root.addProperty("originY", c.getY());
				root.addProperty("originZ", c.getZ());
				root.addProperty("count", exportedBlocks);
				root.add("blocks", blocks);
				Files.writeString(dir.resolve(exportName.get() + ".json"), GSON.toJson(root), StandardCharsets.UTF_8);
				NightfallClient.getInstance().getNotifications().push("World Downloader", "Saved " + exportedBlocks + " blocks", true);
			} catch (Exception ignored) {}
		}
	}
}
