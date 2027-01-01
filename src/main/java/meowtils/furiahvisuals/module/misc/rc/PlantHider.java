package meowtils.furiahvisuals.module.misc.rc;

/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.block.Block
 *  net.minecraft.block.state.IBlockState
 *  net.minecraft.init.Blocks
 */

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

public final class PlantHider {
    private PlantHider() {
    }

    public static boolean isHidden(Object state) {
        if (!RcOptions.perfEnabled || !RcOptions.perfHidePlants) {
            return false;
        }
        if (!(state instanceof IBlockState)) {
            return false;
        }
        Block block = ((IBlockState)state).getBlock();
        return block == Blocks.tallgrass || block == Blocks.yellow_flower || block == Blocks.red_flower || block == Blocks.double_plant || block == Blocks.deadbush || block == Blocks.sapling;
    }
}

