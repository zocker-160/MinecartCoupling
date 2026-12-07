package com.lukeneedham.minecartcoupling.common.carts.engine;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * Chooses the rail direction a cart should start moving in. Used when the engine
 * is switched on while the cart is standing still: the player's view decides
 * the direction, but it is projected onto the actual rail so a cart never starts
 * off perpendicular to its track.
 */
public final class RailHeading {

    private static final double EPSILON = 1.0E-3;

    private RailHeading() {
    }

    /**
     * @param wantX/wantZ direction the player is looking in
     * @param awayX/awayZ direction from the player towards the cart, used when
     *                    the view is perpendicular to the rail
     * @return a normalised {x, z} heading along the rail at the cart's position,
     * or null if the cart is not on a rail
     */
    @Nullable
    public static double[] find(EntityMinecart cart, double wantX, double wantZ,
                                double awayX, double awayZ) {
        World world = cart.world;
        if (world == null) {
            return null;
        }

        BlockPos pos = railPosition(cart);
        IBlockState state = world.getBlockState(pos);
        if (!BlockRailBase.isRailBlock(state)) {
            return null;
        }

        BlockRailBase rail = (BlockRailBase) state.getBlock();
        BlockRailBase.EnumRailDirection direction = rail.getRailDirection(world, pos, state, cart);

        double baseX;
        double baseZ;
        switch (direction) {
            case NORTH_SOUTH:
                baseX = 0.0;
                baseZ = 1.0;
                break;
            case EAST_WEST:
            case ASCENDING_EAST:
            case ASCENDING_WEST:
                baseX = 1.0;
                baseZ = 0.0;
                break;
            case ASCENDING_NORTH:
            case ASCENDING_SOUTH:
                baseX = 0.0;
                baseZ = 1.0;
                break;
            case SOUTH_EAST:
                baseX = 1.0;
                baseZ = -1.0;
                break;
            case SOUTH_WEST:
                baseX = -1.0;
                baseZ = -1.0;
                break;
            case NORTH_WEST:
                baseX = -1.0;
                baseZ = 1.0;
                break;
            case NORTH_EAST:
                baseX = 1.0;
                baseZ = 1.0;
                break;
            default:
                return null;
        }

        double dot = baseX * wantX + baseZ * wantZ;
        if (Math.abs(dot) < EPSILON) {
            // Looking at the side of the cart: roll away from the player.
            dot = baseX * awayX + baseZ * awayZ;
        }
        if (Math.abs(dot) < EPSILON) {
            // Player is standing on the rail line; use the way the cart faces.
            double yaw = Math.toRadians(cart.rotationYaw);
            double facingX = -Math.sin(yaw);
            double facingZ = Math.cos(yaw);
            dot = baseX * facingX + baseZ * facingZ;
        }
        double sign = dot < 0.0 ? -1.0 : 1.0;

        double length = Math.sqrt(baseX * baseX + baseZ * baseZ);
        return new double[]{sign * baseX / length, sign * baseZ / length};
    }

    /**
     * Same block lookup as {@code EntityMinecart.getCurrentRailPosition()}.
     */
    private static BlockPos railPosition(EntityMinecart cart) {
        int x = MathHelper.floor(cart.posX);
        int y = MathHelper.floor(cart.posY);
        int z = MathHelper.floor(cart.posZ);
        BlockPos pos = new BlockPos(x, y, z);
        if (BlockRailBase.isRailBlock(cart.world, new BlockPos(x, y - 1, z))) {
            pos = new BlockPos(x, y - 1, z);
        }
        return pos;
    }
}
