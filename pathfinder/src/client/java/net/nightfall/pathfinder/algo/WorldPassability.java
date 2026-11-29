package net.nightfall.pathfinder.algo;

public interface WorldPassability {
	boolean isSolid(int x, int y, int z);

	boolean isPassable(int x, int y, int z);

	boolean isHazard(int x, int y, int z);

	boolean isWater(int x, int y, int z);

	boolean isBreakable(int x, int y, int z);

	double breakCost(int x, int y, int z);

	record PathOptions(
		boolean allowSprint,
		boolean allowBreak,
		boolean allowParkour,
		int maxFallDistance,
		int maxIterations
	) {
		public static PathOptions defaults() {
			return new PathOptions(true, true, true, 3, 10000);
		}
	}
}
