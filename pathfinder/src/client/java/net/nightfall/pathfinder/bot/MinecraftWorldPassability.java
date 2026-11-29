package net.nightfall.pathfinder.bot;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.nightfall.pathfinder.algo.WorldPassability;

public final class MinecraftWorldPassability implements WorldPassability {
	private final Level level;

	public MinecraftWorldPassability(Level level) {
		this.level = level;
	}

	@Override
	public boolean isSolid(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		if (!level.isLoaded(pos)) return false;
		BlockState state = level.getBlockState(pos);
		return !state.getCollisionShape(level, pos).isEmpty() && !isHazard(x, y, z);
	}

	@Override
	public boolean isPassable(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		if (!level.isLoaded(pos)) return false;
		if (isHazard(x, y, z)) return false;
		BlockState state = level.getBlockState(pos);
		if (state.getCollisionShape(level, pos).isEmpty()) return true;
		return false;
	}

	@Override
	public boolean isHazard(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		if (!level.isLoaded(pos)) return false;
		BlockState state = level.getBlockState(pos);
		FluidState fluid = state.getFluidState();
		if (fluid.is(FluidTags.LAVA)) return true;
		Block b = state.getBlock();
		return b == Blocks.LAVA
			|| b == Blocks.FIRE
			|| b == Blocks.SOUL_FIRE
			|| b == Blocks.MAGMA_BLOCK
			|| b == Blocks.CACTUS
			|| b == Blocks.SWEET_BERRY_BUSH
			|| b == Blocks.WITHER_ROSE
			|| b == Blocks.CAMPFIRE
			|| b == Blocks.SOUL_CAMPFIRE
			|| b == Blocks.POWDER_SNOW;
	}

	@Override
	public boolean isWater(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		if (!level.isLoaded(pos)) return false;
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	@Override
	public boolean isBreakable(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		if (!level.isLoaded(pos)) return false;
		if (isHazard(x, y, z)) return false;
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) return false;
		if (!state.getFluidState().isEmpty()) return false;
		float speed = state.getDestroySpeed(level, pos);
		return speed >= 0.0f && speed < 40.0f;
	}

	@Override
	public double breakCost(int x, int y, int z) {
		BlockPos pos = new BlockPos(x, y, z);
		BlockState state = level.getBlockState(pos);
		float speed = Math.max(0.2f, state.getDestroySpeed(level, pos));
		return 3.5 + speed * 2.2;
	}
}
