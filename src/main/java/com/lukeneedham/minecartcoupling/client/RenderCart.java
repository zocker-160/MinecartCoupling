package com.lukeneedham.minecartcoupling.client;

import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingsDao;
import com.lukeneedham.minecartcoupling.common.packet.enginesync.ClientEngineSync;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderMinecart;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class RenderCart extends RenderMinecart<EntityMinecart> {

    /** Height of the coupling point above the cart's feet: the middle of the
     *  cart body as seen from the side (the end wall runs from 3 to 11 pixels
     *  above the rail, so 4 px sits just above the floor edge). */
    private static final double ATTACH_HEIGHT = 0.25;
    /** Half length of the cart body: the outer face of an end wall. */
    private static final double END_WALL_HALF = 0.625;
    /** Height of the cart model's own origin above the cart's feet. */
    private static final double MODEL_ORIGIN_HEIGHT = 0.375;
    /** The attach point's height in model space (the model renders Y-flipped). */
    private static final double ATTACH_MODEL_Y = MODEL_ORIGIN_HEIGHT - ATTACH_HEIGHT;

    /** Iron grey of the coupling chain. */
    private static final float CHAIN_R = 0.55F;
    private static final float CHAIN_G = 0.55F;
    private static final float CHAIN_B = 0.58F;

    /**
     * Gauge dimensions are expressed in 1/16 units of the furnace block's own
     * 0..1 coordinate space, so every edge sits on the block's 16x16 texture
     * grid. The block is rendered at 0.75 scale, so these become 0.75x smaller
     * in world space, but they still follow the cart's yaw, pitch and block
     * position exactly.
     */
    private static final double PIXEL = 1.0 / 16.0;
    /** Y of the furnace block's top face. */
    private static final double GAUGE_BASE = 1.0;
    /** 8 px square base plate, 1 px thick. */
    private static final double GAUGE_BASE_HEIGHT = PIXEL;
    private static final double GAUGE_BASE_HALF = 4.0 * PIXEL;
    /** 4 px square shaft. */
    private static final double GAUGE_SHAFT_HALF = 2.0 * PIXEL;
    /** 6 px square cap, 1 px thick. */
    private static final double GAUGE_CAP_HALF = 3.0 * PIXEL;
    private static final double GAUGE_SHAFT_TOP = GAUGE_BASE + 4.0 * PIXEL;
    private static final double GAUGE_TOP = GAUGE_SHAFT_TOP + PIXEL;

    public RenderCart(RenderManager renderManager) {
        super(renderManager);
    }

    @Override
    public void doRender(EntityMinecart minecart, double x, double y, double z, float yaw, float partialTicks) {
        super.doRender(minecart, x, y, z, yaw, partialTicks);

        // x/y/z is the cart's interpolated position relative to the camera, so the
        // camera position follows by subtracting them again. Everything below is
        // drawn in that same camera relative space.
        double camX = interpolateValue(minecart.lastTickPosX, minecart.posX, partialTicks) - x;
        double camY = interpolateValue(minecart.lastTickPosY, minecart.posY, partialTicks) - y;
        double camZ = interpolateValue(minecart.lastTickPosZ, minecart.posZ, partialTicks) - z;

        drawExistingCouplings(minecart, x, y, z, yaw, partialTicks, camX, camY, camZ);
    }

    /**
     * Draws the fuel gauge immediately after the furnace block, while the
     * renderer's block transform is still active. This makes the gauge share
     * the block's exact position, yaw and slope pitch.
     */
    @Override
    protected void renderCartContents(EntityMinecart minecart, float partialTicks, IBlockState state) {
        super.renderCartContents(minecart, partialTicks, state);
        if (minecart instanceof EntityMinecartFurnace) {
            drawFuelGauge(minecart);
        }
    }

    /**
     * Draws a small vertical sight glass on the furnace cart's roof. The
     * coloured fuel column rises from the bottom of the tube, so the height of
     * the colour shows the remaining fuel at a glance. The empty part of the
     * tube stays dark, and metal flanges top and bottom make it read as a small
     * chimney rather than a floating bar.
     */
    private void drawFuelGauge(EntityMinecart minecart) {
        ClientEngineSync.State state = ClientEngineSync.getState(minecart.getEntityId());
        if (state == null) {
            return;
        }

        boolean enabled = state.enabled;
        float fraction = state.getFraction();
        if (!enabled && state.getFuelTicksNow() <= 0) {
            // A furnace cart that has never been used as an engine has nothing to
            // show; don't clutter every vanilla furnace cart with an empty tube.
            return;
        }

        float r;
        float g;
        float b;
        if (!enabled) {
            r = 0.12F;
            g = 0.12F;
            b = 0.13F;
        } else if (state.getFuelTicksNow() <= 200) {
            r = 0.86F;
            g = 0.16F;
            b = 0.12F;
        } else {
            r = 0.16F;
            g = 0.45F;
            b = 0.95F;
        }

        // The fuel column runs inside the shaft. Unlike the chimney geometry,
        // the level itself is not snapped to the pixel grid, so the fill moves
        // smoothly as fuel burns down. A thin red sliver stays visible when the
        // engine is armed but empty, so "off because empty" is still readable.
        double fillBottom = GAUGE_BASE + GAUGE_BASE_HEIGHT;
        double fillTop = GAUGE_SHAFT_TOP;
        double level = fillBottom + (fillTop - fillBottom) * fraction;
        level = Math.max(fillBottom, Math.min(fillTop, level));
        if (fraction <= 0.0F && enabled) {
            level = fillBottom + 0.5 * PIXEL;
        }

        GlStateManager.pushMatrix();
        // The display block is baked in 0..1 block coordinates and is rotated
        // internally by the block renderer. In the matrix that is active here,
        // the block's visual centre is at (0.5, y, -0.5), so the gauge has to be
        // drawn from that point to sit exactly on top of the furnace block.
        GlStateManager.translate(0.5, 0.0, -0.5);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableBlend();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_COLOR); // GL_QUADS

        // 8 px base plate, 1 px thick, sitting on top of the block. Its
        // underside is left out so it does not fight with the block's own top face.
        addSquarePrism(buffer, GAUGE_BASE, fillBottom, GAUGE_BASE_HALF,
                0.09F, 0.09F, 0.10F, false, true);

        // 4 px shaft: coloured up to the fuel level, dark above it.
        if (level > fillBottom) {
            addSquarePrism(buffer, fillBottom, level, GAUGE_SHAFT_HALF,
                    r, g, b, false, false);
        }
        if (level < fillTop) {
            addSquarePrism(buffer, level, fillTop, GAUGE_SHAFT_HALF,
                    0.03F, 0.03F, 0.04F, false, false);
        }

        // 6 px cap on top of the shaft.
        addSquarePrism(buffer, fillTop, GAUGE_TOP, GAUGE_CAP_HALF,
                0.09F, 0.09F, 0.10F, false, true);

        tessellator.draw();

        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    /**
     * Adds a square vertical prism whose edges are aligned to the block's
     * 16x16 texture grid. `drawBottom`/`drawTop` let the caller omit the
     * shared faces between stacked pieces so the parts read as one solid
     * chimney instead of several overlapping boxes.
     */
    private static void addSquarePrism(BufferBuilder buffer, double y0, double y1, double half,
                                       float r, float g, float b,
                                       boolean drawBottom, boolean drawTop) {
        addShadedQuad(buffer, r, g, b, 0.85F,
                -half, y0, -half, half, y0, -half, half, y1, -half, -half, y1, -half);
        addShadedQuad(buffer, r, g, b, 0.75F,
                -half, y0, half, -half, y1, half, half, y1, half, half, y0, half);
        addShadedQuad(buffer, r, g, b, 0.70F,
                -half, y0, -half, -half, y1, -half, -half, y1, half, -half, y0, half);
        addShadedQuad(buffer, r, g, b, 0.80F,
                half, y0, -half, half, y0, half, half, y1, half, half, y1, -half);

        if (drawTop) {
            addShadedQuad(buffer, r, g, b, 1.0F,
                    -half, y1, -half, half, y1, -half, half, y1, half, -half, y1, half);
        }
        if (drawBottom) {
            addShadedQuad(buffer, r, g, b, 0.55F,
                    -half, y0, -half, -half, y0, half, half, y0, half, half, y0, -half);
        }
    }

    private static void addShadedQuad(BufferBuilder buffer,
                                      float r, float g, float b, float shade,
                                      double x0, double y0, double z0,
                                      double x1, double y1, double z1,
                                      double x2, double y2, double z2,
                                      double x3, double y3, double z3) {
        float shadedR = r * shade;
        float shadedG = g * shade;
        float shadedB = b * shade;
        buffer.pos(x0, y0, z0).color(shadedR, shadedG, shadedB, 1.0F).endVertex();
        buffer.pos(x1, y1, z1).color(shadedR, shadedG, shadedB, 1.0F).endVertex();
        buffer.pos(x2, y2, z2).color(shadedR, shadedG, shadedB, 1.0F).endVertex();
        buffer.pos(x3, y3, z3).color(shadedR, shadedG, shadedB, 1.0F).endVertex();
    }

    private void drawExistingCouplings(EntityMinecart minecart, double x, double y, double z, float yaw,
                                       float partialTicks, double camX, double camY, double camZ) {
        CouplingsDao lm = CouplingsDao.CLIENT_INSTANCE;
        drawChainTo(minecart, lm.getCoupledCartA(minecart), x, y, z, yaw, partialTicks, camX, camY, camZ);
        drawChainTo(minecart, lm.getCoupledCartB(minecart), x, y, z, yaw, partialTicks, camX, camY, camZ);
    }

    private void drawChainTo(EntityMinecart minecart, EntityMinecart other, double x, double y, double z, float yaw,
                             float partialTicks, double camX, double camY, double camZ) {
        if (other == null || other == minecart) {
            return;
        }

        double otherX = interpolateValue(other.lastTickPosX, other.posX, partialTicks) - camX;
        double otherY = interpolateValue(other.lastTickPosY, other.posY, partialTicks) - camY;
        double otherZ = interpolateValue(other.lastTickPosZ, other.posZ, partialTicks) - camZ;

        // Off rails both models are drawn with the interpolated entity yaw;
        // on rails they follow the rail tangent instead. wallCouplingPoint
        // replicates the vanilla transform either way, so the chain ends sit
        // exactly on the walls the player sees.
        double otherYaw = interpolateValue(other.prevRotationYaw, other.rotationYaw, partialTicks);

        // Attach points: on the outer face of each cart's end wall, on the end
        // that faces the other cart. Anchoring every end to its own cart keeps
        // the chain on the carts through curves and on slopes, where the
        // straight line between the cart centres points elsewhere. The points
        // come back absolute in the local draw space.
        Vec3d ownEnd = wallCouplingPoint(minecart, x, y, z, camX, camY, camZ, otherX, otherZ, yaw);
        Vec3d otherEnd = wallCouplingPoint(other, otherX, otherY, otherZ, camX, camY, camZ, x, z, otherYaw);
        double spanX = otherEnd.x - ownEnd.x;
        double spanY = otherEnd.y - ownEnd.y;
        double spanZ = otherEnd.z - ownEnd.z;
        if (spanX * spanX + spanY * spanY + spanZ * spanZ < 1.0E-6) {
            // Degenerate chain, e.g. two carts on the very same spot; skip it.
            return;
        }

        // Both carts draw the chain: entities are culled individually when they
        // leave the view frustum, so restricting the draw to one cart of the pair
        // would make the chain vanish while part of it is still on screen. The
        // link parity is measured from the same canonical end on both sides, so
        // the two passes produce identical geometry.
        boolean ownEndIsCanonical = minecart.getEntityId() < other.getEntityId();
        drawChain(ownEnd.x, ownEnd.y, ownEnd.z, otherEnd.x, otherEnd.y, otherEnd.z, ownEndIsCanonical);
    }

    /**
     * Coupling point on the outer face of the end wall that faces the target,
     * carried through the very same transform the vanilla renderer applies to
     * the cart model: position snapped onto the rail, turned along the rail
     * tangent and pitched on slopes.
     * <p>
     * Vanilla does not simply draw the cart at its entity position and yaw:
     * on rails the model is re-anchored to the rail shape every frame, and on
     * slopes it is tilted to lie on the diagonal, which drops the rear wall
     * and raises the front one. Replicating that transform keeps the chain
     * ends glued to the walls the player sees through curves and up and down
     * slopes alike, instead of floating off a tilted wall.
     *
     * @param ix iy iz the cart's interpolated position in the local draw space
     * @param camX camY camZ the camera position in world space
     * @param targetX targetZ where the chain runs to, in the local draw space
     * @param yawDegrees the interpolated entity yaw, used off the rails
     */
    private Vec3d wallCouplingPoint(EntityMinecart cart, double ix, double iy, double iz,
                                    double camX, double camY, double camZ,
                                    double targetX, double targetZ, double yawDegrees) {
        // Off the rails the vanilla renderer turns the model to the entity's
        // interpolated yaw (rotation 180 - yaw) and leaves it level. The axis
        // below expresses that orientation, matching the on-rail case.
        double px = ix;
        double py = iy;
        double pz = iz;
        double yaw = Math.toRadians(yawDegrees) - Math.PI;
        double pitch = 0.0;

        // On a rail the model is snapped onto the rail shape and turned along
        // the tangent, pitched to lie on the diagonal. Everything below
        // mirrors the vanilla RenderMinecart.doRender prologue: same rail
        // queries, same tangent order, same slope fudge.
        Vec3d railPos = cart.getPos(ix + camX, iy + camY, iz + camZ);
        if (railPos != null) {
            Vec3d ahead = cart.getPosOffset(ix + camX, iy + camY, iz + camZ, 0.3);
            Vec3d behind = cart.getPosOffset(ix + camX, iy + camY, iz + camZ, -0.3);
            if (ahead == null) {
                ahead = railPos;
            }
            if (behind == null) {
                behind = railPos;
            }
            px = railPos.x - camX;
            py = (ahead.y + behind.y) * 0.5 - camY;
            pz = railPos.z - camZ;

            double tx = behind.x - ahead.x;
            double ty = behind.y - ahead.y;
            double tz = behind.z - ahead.z;
            if (tx * tx + ty * ty + tz * tz != 0.0) {
                yaw = Math.atan2(tz, tx);
                // Vanilla's slope fudge: atan of the raw tangent rise, scaled
                // to 73 degrees per radian.
                pitch = Math.atan(ty) * (73.0 * Math.PI / 180.0);
            }
        }

        double c = Math.cos(pitch);
        double s = Math.sin(pitch);
        double yawCos = Math.cos(yaw);
        double yawSin = Math.sin(yaw);

        // The wall whose outward direction faces the target. The horizontal
        // reach of a wall face always points along (cos yaw, sin yaw), so the
        // facing test works for pitched carts as well.
        double xSign = (targetX - px) * yawCos + (targetZ - pz) * yawSin >= 0.0 ? 1.0 : -1.0;

        // Carry the wall point (outer face, ATTACH_HEIGHT above the feet)
        // through the model's scale(-1, -1, 1) flip, the slope pitch
        // (rotation about the width axis) and the tangent yaw (about up).
        // The damage wobble rotation is deliberately not replicated: it only
        // rocks the cart for a few ticks after a bump.
        double forward = END_WALL_HALF * xSign * c + ATTACH_MODEL_Y * s;
        double height = END_WALL_HALF * xSign * s - ATTACH_MODEL_Y * c;

        return new Vec3d(px + forward * yawCos,
                py + MODEL_ORIGIN_HEIGHT + height,
                pz + forward * yawSin);
    }

    /**
     * Draws a procedural chain of interlocking links sagging between two points.
     * <p>
     * Alternating links are rotated by 90 degrees, and every link is made of four
     * bars, all drawn as untextured quads in one batch.
     *
     * @param canonicalAtStart whether the chain starts at the canonical end (the
     *                         cart with the lower entity id); used to keep the
     *                         link pattern identical when both carts draw
     */
    private static void drawChain(double ax, double ay, double az, double bx, double by, double bz,
                                  boolean canonicalAtStart) {
        double dx = bx - ax;
        double dy = by - ay;
        double dz = bz - az;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!(dist > 1.0E-4) || Double.isNaN(dist) || Double.isInfinite(dist)) {
            return;
        }

        // The chain hangs while the carts are close together and pulls taut as
        // they separate.
        double sag = 0.05 + 0.23 * Math.max(0.0, 1.0 - dist / 3.5);
        double curveLength = dist + 2.0 * sag;
        // Links are spaced so that they always touch, never stretch apart.
        int links = MathHelper.clamp((int) Math.round(curveLength / 0.13), 4, 64);
        double spacing = curveLength / (links - 1);
        double halfLength = spacing * 0.55;
        double halfWidth = 0.035;
        double bar = 0.018;

        double controlX = (ax + bx) * 0.5;
        double controlY = (ay + by) * 0.5 - sag;
        double controlZ = (az + bz) * 0.5;

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        buffer.begin(7, DefaultVertexFormats.POSITION_COLOR); // GL_QUADS

        for (int i = 0; i < links; i++) {
            double t = i / (double) (links - 1);
            double u = 1.0 - t;

            // Quadratic bezier: from a through the sagging control point to b.
            double px = u * u * ax + 2.0 * u * t * controlX + t * t * bx;
            double py = u * u * ay + 2.0 * u * t * controlY + t * t * by;
            double pz = u * u * az + 2.0 * u * t * controlZ + t * t * bz;

            // Tangent of the curve at this point.
            double tx = 2.0 * u * (controlX - ax) + 2.0 * t * (bx - controlX);
            double ty = 2.0 * u * (controlY - ay) + 2.0 * t * (by - controlY);
            double tz = 2.0 * u * (controlZ - az) + 2.0 * t * (bz - controlZ);
            double tangentLength = Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tangentLength < 1.0E-6) {
                continue;
            }
            tx /= tangentLength;
            ty /= tangentLength;
            tz /= tangentLength;

            // World up made perpendicular to the chain.
            double upX = -tx * ty;
            double upY = 1.0 - ty * ty;
            double upZ = -tz * ty;
            double upLength = Math.sqrt(upX * upX + upY * upY + upZ * upZ);
            if (upLength < 1.0E-4) {
                // Chain running straight up: any perpendicular axis will do.
                upX = 1.0;
                upY = 0.0;
                upZ = 0.0;
                upLength = 1.0;
            }
            upX /= upLength;
            upY /= upLength;
            upZ /= upLength;

            // Perpendicular to both the tangent and the up axis.
            double sideX = ty * upZ - tz * upY;
            double sideY = tz * upX - tx * upZ;
            double sideZ = tx * upY - ty * upX;

            // Alternate the link orientation by 90 degrees so the links interlock.
            // Counted from the canonical end so both carts of a pair choose the
            // same orientation for the same physical link.
            int linkIndex = canonicalAtStart ? i : links - 1 - i;
            boolean flat = (linkIndex & 1) != 0;
            double otherX = flat ? sideX : upX;
            double otherY = flat ? sideY : upY;
            double otherZ = flat ? sideZ : upZ;

            float shade = flat ? 0.8F : 1.0F;
            float r = CHAIN_R * shade;
            float g = CHAIN_G * shade;
            float b = CHAIN_B * shade;

            // The four bars of the link: two ends, two long sides.
            addBar(buffer, px, py, pz, tx, ty, tz, otherX, otherY, otherZ,
                    halfLength - bar, halfLength, -halfWidth, halfWidth, r, g, b);
            addBar(buffer, px, py, pz, tx, ty, tz, otherX, otherY, otherZ,
                    -halfLength, -halfLength + bar, -halfWidth, halfWidth, r, g, b);
            addBar(buffer, px, py, pz, tx, ty, tz, otherX, otherY, otherZ,
                    -halfLength, halfLength, halfWidth - bar, halfWidth, r, g, b);
            addBar(buffer, px, py, pz, tx, ty, tz, otherX, otherY, otherZ,
                    -halfLength, halfLength, -halfWidth, -halfWidth + bar, r, g, b);
        }

        tessellator.draw();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
    }

    /**
     * Adds one bar of a chain link as a single quad. The bar spans l0..l1 along
     * the link's long axis and o0..o1 across its width.
     */
    private static void addBar(BufferBuilder buffer,
                               double px, double py, double pz,
                               double longX, double longY, double longZ,
                               double otherX, double otherY, double otherZ,
                               double l0, double l1, double o0, double o1,
                               float r, float g, float b) {
        addLinkVertex(buffer, px, py, pz, longX, longY, longZ, otherX, otherY, otherZ, l0, o0, r, g, b);
        addLinkVertex(buffer, px, py, pz, longX, longY, longZ, otherX, otherY, otherZ, l0, o1, r, g, b);
        addLinkVertex(buffer, px, py, pz, longX, longY, longZ, otherX, otherY, otherZ, l1, o1, r, g, b);
        addLinkVertex(buffer, px, py, pz, longX, longY, longZ, otherX, otherY, otherZ, l1, o0, r, g, b);
    }

    private static void addLinkVertex(BufferBuilder buffer,
                                      double px, double py, double pz,
                                      double longX, double longY, double longZ,
                                      double otherX, double otherY, double otherZ,
                                      double along, double across,
                                      float r, float g, float b) {
        buffer.pos(px + longX * along + otherX * across,
                py + longY * along + otherY * across,
                pz + longZ * along + otherZ * across)
                .color(r, g, b, 1.0F)
                .endVertex();
    }

    /**
     * Gets the value between start and end according to pct
     */
    private double interpolateValue(double start, double end, double pct) {
        return start + (end - start) * pct;
    }
}
