package net.nightfall.pathfinder.algo;

public record GridPos(int x, int y, int z) {
	public GridPos offset(int dx, int dy, int dz) {
		return new GridPos(x + dx, y + dy, z + dz);
	}

	public double horizontalDist(GridPos other) {
		double dx = other.x - x;
		double dz = other.z - z;
		return Math.hypot(dx, dz);
	}

	public double euclideanDist(GridPos other) {
		double dx = other.x - x;
		double dy = other.y - y;
		double dz = other.z - z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	public double heuristic(GridPos goal) {
		int dx = Math.abs(goal.x - x);
		int dy = Math.abs(goal.y - y);
		int dz = Math.abs(goal.z - z);
		int minXZ = Math.min(dx, dz);
		int maxXZ = Math.max(dx, dz);
		double octileXZ = (maxXZ - minXZ) + minXZ * 1.41421356237;
		return (octileXZ + dy * 1.15) * 1.001;
	}

	@Override
	public String toString() {
		return x + " " + y + " " + z;
	}
}
