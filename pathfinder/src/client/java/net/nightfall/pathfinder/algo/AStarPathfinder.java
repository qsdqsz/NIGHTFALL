package net.nightfall.pathfinder.algo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class AStarPathfinder {
	public record PathResult(
		List<GridPos> path,
		boolean reachedGoal,
		boolean partial,
		int exploredNodes
	) {}

	private static final class Node {
		final GridPos pos;
		final double gCost;
		final double fCost;
		final Node parent;

		Node(GridPos pos, double gCost, double fCost, Node parent) {
			this.pos = pos;
			this.gCost = gCost;
			this.fCost = fCost;
			this.parent = parent;
		}
	}

	private static final int[][] CARDINALS = {
		{ 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 }
	};

	private static final int[][] DIAGONALS = {
		{ 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 }
	};

	private AStarPathfinder() {}

	public static PathResult findPath(
		WorldPassability world,
		GridPos start,
		GridPos goal,
		WorldPassability.PathOptions opts,
		double goalTolerance
	) {
		if (start.equals(goal) || start.euclideanDist(goal) <= goalTolerance) {
			return new PathResult(List.of(start), true, false, 1);
		}

		PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(n -> n.fCost));
		Map<GridPos, Double> bestG = new HashMap<>();
		Set<GridPos> closed = new HashSet<>();

		Node startNode = new Node(start, 0.0, start.heuristic(goal), null);
		open.add(startNode);
		bestG.put(start, 0.0);

		Node closestNode = startNode;
		double closestDist = start.euclideanDist(goal);
		int explored = 0;

		while (!open.isEmpty() && explored < opts.maxIterations()) {
			Node current = open.poll();
			if (!closed.add(current.pos)) continue;
			explored++;

			double distToGoal = current.pos.euclideanDist(goal);
			if (distToGoal < closestDist) {
				closestDist = distToGoal;
				closestNode = current;
			}

			if (current.pos.equals(goal) || distToGoal <= goalTolerance) {
				return new PathResult(reconstruct(current), true, false, explored);
			}

			for (NeighborEdge edge : getNeighbors(world, current.pos, opts)) {
				if (closed.contains(edge.pos)) continue;
				double nextG = current.gCost + edge.cost;
				Double existing = bestG.get(edge.pos);
				if (existing == null || nextG < existing) {
					bestG.put(edge.pos, nextG);
					double f = nextG + edge.pos.heuristic(goal);
					open.add(new Node(edge.pos, nextG, f, current));
				}
			}
		}

		List<GridPos> fallback = reconstruct(closestNode);
		return new PathResult(fallback, false, fallback.size() > 1, explored);
	}

	private record NeighborEdge(GridPos pos, double cost) {}

	private static List<NeighborEdge> getNeighbors(WorldPassability world, GridPos cur, WorldPassability.PathOptions opts) {
		List<NeighborEdge> out = new ArrayList<>(16);
		int x = cur.x();
		int y = cur.y();
		int z = cur.z();

		// 1. Cardinal flat, step-up (+1), drop-down (-1..-maxFall), and 1-block parkour gap jumps
		for (int[] d : CARDINALS) {
			int nx = x + d[0];
			int nz = z + d[1];

			// Flat walk
			double flatCost = transitionCost(world, nx, y, nz, opts, 1.0);
			if (flatCost > 0) {
				out.add(new NeighborEdge(new GridPos(nx, y, nz), flatCost));
			}

			// Step / Jump Up (+1) requires headroom at cur(y+2) and standing space at target(y+1, y+2)
			if (!world.isHazard(x, y + 2, z)) {
				double headClearCost = opts.allowBreak() && !world.isPassable(x, y + 2, z)
					? (world.isBreakable(x, y + 2, z) ? world.breakCost(x, y + 2, z) : -1)
					: (world.isPassable(x, y + 2, z) ? 0 : -1);
				if (headClearCost >= 0) {
					double upCost = transitionCost(world, nx, y + 1, nz, opts, 1.45 + headClearCost);
					if (upCost > 0) {
						out.add(new NeighborEdge(new GridPos(nx, y + 1, nz), upCost));
					}
				}
			}

			// Safe drops (-1 down to -maxFallDistance)
			if (canOccupyBody(world, nx, y, nz, false)) {
				for (int drop = 1; drop <= opts.maxFallDistance(); drop++) {
					int ny = y - drop;
					if (world.isHazard(nx, ny, nz) || world.isHazard(nx, ny + 1, nz) || world.isHazard(nx, ny - 1, nz)) {
						break;
					}
					if (!world.isPassable(nx, ny, nz)) {
						break;
					}
					boolean hasGround = world.isSolid(nx, ny - 1, nz) || world.isWater(nx, ny, nz) || world.isWater(nx, ny - 1, nz);
					if (hasGround && world.isPassable(nx, ny + 1, nz)) {
						out.add(new NeighborEdge(new GridPos(nx, ny, nz), 1.0 + drop * 0.35));
						break;
					}
				}
			}

			// Optional 1-block Parkour gap jump (jumping from (x,y,z) over empty (nx,y,nz) to (x+2*dx, y, z+2*dz))
			if (opts.allowParkour()
				&& world.isPassable(x, y + 2, z)
				&& world.isPassable(nx, y, nz)
				&& world.isPassable(nx, y + 1, nz)
				&& world.isPassable(nx, y + 2, nz)
				&& !world.isSolid(nx, y - 1, nz)) {
				int px = x + d[0] * 2;
				int pz = z + d[1] * 2;
				if (!world.isHazard(px, y - 1, pz)
					&& world.isSolid(px, y - 1, pz)
					&& world.isPassable(px, y, pz)
					&& world.isPassable(px, y + 1, pz)
					&& !world.isHazard(px, y, pz)
					&& !world.isHazard(px, y + 1, pz)) {
					out.add(new NeighborEdge(new GridPos(px, y, pz), 2.35));
				}
			}
		}

		// 2. Diagonal flat moves (require at least clear non-hazard corner clearance)
		for (int[] d : DIAGONALS) {
			int nx = x + d[0];
			int nz = z + d[1];
			if (!canOccupyBody(world, x + d[0], y, z, false) || !canOccupyBody(world, x, y, z + d[1], false)) {
				continue;
			}
			double diagCost = transitionCost(world, nx, y, nz, opts, 1.414);
			if (diagCost > 0) {
				out.add(new NeighborEdge(new GridPos(nx, y, nz), diagCost));
			}
		}

		return out;
	}

	private static boolean canOccupyBody(WorldPassability world, int x, int y, int z, boolean allowBreak) {
		if (world.isHazard(x, y, z) || world.isHazard(x, y + 1, z)) return false;
		if (world.isPassable(x, y, z) && world.isPassable(x, y + 1, z)) return true;
		if (!allowBreak) return false;
		boolean feetOk = world.isPassable(x, y, z) || world.isBreakable(x, y, z);
		boolean headOk = world.isPassable(x, y + 1, z) || world.isBreakable(x, y + 1, z);
		return feetOk && headOk;
	}

	private static double transitionCost(
		WorldPassability world,
		int x,
		int y,
		int z,
		WorldPassability.PathOptions opts,
		double baseCost
	) {
		if (world.isHazard(x, y, z) || world.isHazard(x, y + 1, z) || world.isHazard(x, y - 1, z)) {
			return -1;
		}
		boolean hasSupport = world.isSolid(x, y - 1, z) || world.isWater(x, y, z) || world.isWater(x, y - 1, z);
		if (!hasSupport) return -1;

		double extra = 0.0;
		if (!world.isPassable(x, y, z)) {
			if (!opts.allowBreak() || !world.isBreakable(x, y, z)) return -1;
			extra += world.breakCost(x, y, z);
		}
		if (!world.isPassable(x, y + 1, z)) {
			if (!opts.allowBreak() || !world.isBreakable(x, y + 1, z)) return -1;
			extra += world.breakCost(x, y + 1, z);
		}
		if (world.isWater(x, y, z)) {
			extra += 1.2;
		}
		return baseCost + extra;
	}

	private static List<GridPos> reconstruct(Node end) {
		List<GridPos> path = new ArrayList<>();
		Node cur = end;
		while (cur != null) {
			path.add(cur.pos);
			cur = cur.parent;
		}
		Collections.reverse(path);
		return path;
	}
}
