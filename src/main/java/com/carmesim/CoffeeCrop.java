package com.carmesim;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Pé de café: 4 estágios, planta em terra arada. */
public class CoffeeCrop extends CropBlock {
    public CoffeeCrop() { super(BlockBehaviour.Properties.copy(Blocks.WHEAT)); }

    @Override
    public IntegerProperty getAgeProperty() { return BlockStateProperties.AGE_3; }

    @Override
    public int getMaxAge() { return 3; }

    @Override
    protected net.minecraft.world.level.ItemLike getBaseSeedId() { return Carmesim.COFFEE_SEEDS.get(); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.AGE_3);
    }
}
