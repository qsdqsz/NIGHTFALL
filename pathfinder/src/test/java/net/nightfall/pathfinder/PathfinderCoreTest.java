package net.nightfall.pathfinder;

import net.nightfall.pathfinder.algo.AStarPathfinder;
import net.nightfall.pathfinder.algo.GridPos;
import net.nightfall.pathfinder.algo.WorldPassability;
import net.nightfall.pathfinder.command.PathfinderCommand;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PathfinderCoreTest {

	private static final class MockWorld implements WorldPassability {
		final Set<GridPos> solidBlocks = new HashSet<>();
		final Set<GridPos> hazards = new HashSet<>();
		final Set<GridPos> gapsInFloor = new HashSet<>();
		boolean breakableWalls = false;

		@Override
		public boolean isSolid(int x, int y, int z) {
			if (y == 63 && !gapsInFloor.contains(new GridPos(x, y, z))) return true;
			return solidBlocks.contains(new GridPos(x, y, z));
		}

		@Override
		public boolean isPassable(int x, int y, int z) {
			return y > 63 && !solidBlocks.contains(new GridPos(x, y, z)) && !hazards.contains(new GridPos(x, y, z));
		}

		@Override
		public boolean isHazard(int x, int y, int z) {
			return hazards.contains(new GridPos(x, y, z));
		}

		@Override
		public boolean isWater(int x, int y, int z) {
			return false;
		}

		@Override
		public boolean isBreakable(int x, int y, int z) {
			return breakableWalls && solidBlocks.contains(new GridPos(x, y, z));
		}

		@Override
		public double breakCost(int x, int y, int z) {
			return 12.0;
		}
	}

	@Test
	void findsPathAroundSolidWallAndHazards() {
		MockWorld world = new MockWorld();
		// Put a 2-high wall across z = 3 from x = -2 to x = 2
		for (int x = -2; x <= 2; x++) {
			world.solidBlocks.add(new GridPos(x, 64, 3));
			world.solidBlocks.add(new GridPos(x, 65, 3));
		}
		// Put lava next to left side (-3, 63, 3) so it prefers going right around +3
		world.hazards.add(new GridPos(-3, 63, 3));

		AStarPathfinder.PathResult res = AStarPathfinder.findPath(
			world,
			new GridPos(0, 64, 0),
			new GridPos(0, 64, 6),
			new WorldPassability.PathOptions(true, false, false, 3, 5000),
			0.5
		);

		assertTrue(res.reachedGoal());
		assertEquals(new GridPos(0, 64, 0), res.path().getFirst());
		assertEquals(new GridPos(0, 64, 6), res.path().getLast());
		for (GridPos p : res.path()) {
			assertFalse(world.solidBlocks.contains(p));
			assertFalse(world.hazards.contains(p));
		}
	}

	@Test
	void climbsOneBlockStairAndDropsSafely() {
		MockWorld world = new MockWorld();
		// Full-width elevated ridge across z = -15..15 at x = 2..3
		for (int z = -15; z <= 15; z++) {
			world.solidBlocks.add(new GridPos(2, 64, z));
			world.solidBlocks.add(new GridPos(3, 64, z));
		}

		AStarPathfinder.PathResult res = AStarPathfinder.findPath(
			world,
			new GridPos(0, 64, 0),
			new GridPos(5, 64, 0),
			new WorldPassability.PathOptions(true, false, false, 3, 4000),
			0.5
		);

		assertTrue(res.reachedGoal());
		assertTrue(res.path().stream().anyMatch(p -> p.y() == 65), "Should climb onto elevated step");
	}

	@Test
	void usesParkourJumpOverOneBlockGapWhenEnabled() {
		MockWorld world = new MockWorld();
		// Full canyon chasm at x = 2 across z = -25..25, plus walls at z != 0
		for (int z = -25; z <= 25; z++) {
			world.gapsInFloor.add(new GridPos(2, 63, z));
			if (z != 0) {
				world.solidBlocks.add(new GridPos(2, 64, z));
				world.solidBlocks.add(new GridPos(2, 65, z));
			}
		}

		AStarPathfinder.PathResult noParkour = AStarPathfinder.findPath(
			world,
			new GridPos(0, 64, 0),
			new GridPos(4, 64, 0),
			new WorldPassability.PathOptions(true, false, false, 3, 250),
			0.5
		);
		assertFalse(noParkour.reachedGoal());

		AStarPathfinder.PathResult withParkour = AStarPathfinder.findPath(
			world,
			new GridPos(0, 64, 0),
			new GridPos(4, 64, 0),
			new WorldPassability.PathOptions(true, false, true, 3, 2500),
			0.5
		);
		assertTrue(withParkour.reachedGoal());
		assertTrue(withParkour.path().contains(new GridPos(1, 64, 0)));
		assertTrue(withParkour.path().contains(new GridPos(3, 64, 0)));
	}

	@Test
	void parsesDotAndHashAndBaritoneSubcommandsCorrectly() {
		assertFalse(PathfinderCommand.isPathfinderMessage(".toggle KillAura", ".", "#", false));
		assertTrue(PathfinderCommand.isPathfinderMessage(".goto 100 64 -200", ".", "#", false));
		assertTrue(PathfinderCommand.isPathfinderMessage(".b mine diamond_ore", ".", "#", false));
		assertTrue(PathfinderCommand.isPathfinderMessage("#stop", ".", "#", false));
		assertTrue(PathfinderCommand.isPathfinderMessage(".help", ".", "#", true));
		assertFalse(PathfinderCommand.isPathfinderMessage(".help", ".", "#", false));

		PathfinderCommand.ParsedCommand mine = PathfinderCommand.parse(".b mine ancient_debris", ".", "#");
		assertEquals(PathfinderCommand.Action.MINE, mine.action());
		assertArrayEquals(new String[] { "ancient_debris" }, mine.args());

		PathfinderCommand.ParsedCommand gotoCmd = PathfinderCommand.parse("#goto ~10 70 ~-5", ".", "#");
		assertEquals(PathfinderCommand.Action.GOTO, gotoCmd.action());
		assertArrayEquals(new String[] { "~10", "70", "~-5" }, gotoCmd.args());
	}
}
