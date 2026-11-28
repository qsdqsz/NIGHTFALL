package net.nightfall.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class TargetingHelper {
	private static final Set<String> FRIENDS = new HashSet<>();

	private TargetingHelper() {}

	public static Set<String> getFriends() {
		return FRIENDS;
	}

	public static void addFriend(String name) {
		if (name != null && !name.isBlank()) {
			FRIENDS.add(name.trim().toLowerCase());
		}
	}

	public static void removeFriend(String name) {
		if (name != null) {
			FRIENDS.remove(name.trim().toLowerCase());
		}
	}

	public static boolean isFriend(Entity entity) {
		if (!(entity instanceof Player p)) return false;
		return FRIENDS.contains(p.getName().getString().toLowerCase());
	}

	public static List<LivingEntity> findTargets(
		Minecraft mc,
		double range,
		boolean targetPlayers,
		boolean targetMonsters,
		boolean targetAnimals,
		boolean throughWalls,
		String sortMode
	) {
		List<LivingEntity> result = new ArrayList<>();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) return result;

		for (Entity entity : mc.level.entitiesForRendering()) {
			if (!(entity instanceof LivingEntity living)) continue;
			if (living == player || !living.isAlive() || living.isRemoved()) continue;
			if (living instanceof Player) {
				if (!targetPlayers || isFriend(living)) continue;
			} else if (living instanceof Monster) {
				if (!targetMonsters) continue;
			} else if (living instanceof Animal) {
				if (!targetAnimals) continue;
			} else {
				if (!targetMonsters) continue;
			}

			double dist = player.distanceTo(living);
			if (dist > range) continue;
			if (!throughWalls && !player.hasLineOfSight(living)) continue;
			result.add(living);
		}

		Comparator<LivingEntity> cmp = switch (sortMode) {
			case "Lowest Health" -> Comparator.comparingDouble(LivingEntity::getHealth);
			case "Angle" -> Comparator.comparingDouble(e -> angleTo(player, e));
			default -> Comparator.comparingDouble(player::distanceTo);
		};
		result.sort(cmp);
		return result;
	}

	public static float[] getRotationsTo(LocalPlayer player, Entity target) {
		Vec3 eye = player.getEyePosition();
		Vec3 aim = target.position().add(0, target.getBbHeight() * 0.65, 0);
		double dx = aim.x - eye.x;
		double dy = aim.y - eye.y;
		double dz = aim.z - eye.z;
		double horiz = Math.sqrt(dx * dx + dz * dz);
		float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
		float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
		return new float[] { yaw, Mth.clamp(pitch, -90f, 90f) };
	}

	public static double angleTo(LocalPlayer player, Entity target) {
		float[] rot = getRotationsTo(player, target);
		float yawDiff = Math.abs(Mth.wrapDegrees(rot[0] - player.getYRot()));
		float pitchDiff = Math.abs(rot[1] - player.getXRot());
		return Math.sqrt(yawDiff * yawDiff + pitchDiff * pitchDiff);
	}
}
