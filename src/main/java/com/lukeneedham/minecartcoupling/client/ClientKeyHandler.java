package com.lukeneedham.minecartcoupling.client;

import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingsDao;
import com.lukeneedham.minecartcoupling.common.packet.ClientServerCommunication;
import com.lukeneedham.minecartcoupling.common.packet.opengui.OpenFuelGuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Client side key handling for opening the furnace cart GUI.
 * <p>
 * Sneak-right-click still works on foot, but pressing shift while riding makes
 * the player dismount before the cart can be interacted with. A keybind gives
 * riders a reliable way to open the GUI.
 */
@SideOnly(Side.CLIENT)
public final class ClientKeyHandler {

    /** Reach used when looking for a cart to open. The server validates again. */
    private static final double SEARCH_RADIUS = 8.0;

    private static final KeyBinding OPEN_FUEL_GUI = new KeyBinding(
            "key.minecartcoupling.open_fuel_gui",
            Keyboard.KEY_U,
            "key.categories.minecartcoupling"
    );

    private boolean openKeyWasDown;

    public ClientKeyHandler() {
        ClientRegistry.registerKeyBinding(OPEN_FUEL_GUI);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft mc = Minecraft.getMinecraft();
        boolean down = mc.player != null && OPEN_FUEL_GUI.isKeyDown();
        if (down && !openKeyWasDown && mc.player != null && mc.world != null && mc.currentScreen == null) {
            openFuelGui(mc.player);
        }
        openKeyWasDown = down;
    }

    private static void openFuelGui(EntityPlayer player) {
        EntityMinecartFurnace cart = findTarget(player);
        if (cart == null) {
            player.sendStatusMessage(
                    new TextComponentTranslation("message.minecartcoupling.no_furnace_cart"), true);
            return;
        }
        ClientServerCommunication.channel.sendToServer(new OpenFuelGuiMessage(cart.getEntityId()));
    }

    /**
     * Prioritises the cart under the crosshair, then the cart the player is
     * riding (or its train's engine), then the nearest visible furnace cart.
     */
    private static EntityMinecartFurnace findTarget(EntityPlayer player) {
        RayTraceResult hit = Minecraft.getMinecraft().objectMouseOver;
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.ENTITY
                && hit.entityHit instanceof EntityMinecartFurnace) {
            return (EntityMinecartFurnace) hit.entityHit;
        }

        Entity riding = player.getRidingEntity();
        if (riding instanceof EntityMinecart) {
            EntityMinecartFurnace engine = findEngineInTrain((EntityMinecart) riding);
            // The server and the container both enforce this reach, so don't
            // request a cart that would only be rejected.
            if (engine != null && player.getDistanceSq(engine) <= SEARCH_RADIUS * SEARCH_RADIUS) {
                return engine;
            }
        }

        Vec3d eyes = player.getPositionEyes(1.0F);
        EntityMinecartFurnace nearest = null;
        double nearestDistance = SEARCH_RADIUS * SEARCH_RADIUS;
        AxisAlignedBB searchBox = player.getEntityBoundingBox().grow(SEARCH_RADIUS);

        for (EntityMinecartFurnace cart : player.world.getEntitiesWithinAABB(
                EntityMinecartFurnace.class, searchBox)) {
            if (!cart.isEntityAlive()) {
                continue;
            }
            double distance = player.getDistanceSq(cart);
            if (distance >= nearestDistance) {
                continue;
            }
            Vec3d cartCenter = new Vec3d(cart.posX, cart.posY + 0.5, cart.posZ);
            if (player.world.rayTraceBlocks(eyes, cartCenter, false, true, false) != null) {
                continue;
            }
            nearest = cart;
            nearestDistance = distance;
        }
        return nearest;
    }

    /**
     * Walks the client side coupling chain from the ridden cart, so the engine
     * can also be opened when riding one of the helper carts of a train.
     */
    private static EntityMinecartFurnace findEngineInTrain(EntityMinecart start) {
        CouplingsDao couplings = CouplingsDao.CLIENT_INSTANCE;
        Set<Integer> visited = new HashSet<>();
        Deque<EntityMinecart> queue = new ArrayDeque<>();
        queue.add(start);

        while (!queue.isEmpty()) {
            EntityMinecart cart = queue.removeFirst();
            if (!visited.add(cart.getEntityId())) {
                continue;
            }
            if (cart instanceof EntityMinecartFurnace) {
                return (EntityMinecartFurnace) cart;
            }
            EntityMinecart a = couplings.getCoupledCartA(cart);
            EntityMinecart b = couplings.getCoupledCartB(cart);
            if (a != null) {
                queue.addLast(a);
            }
            if (b != null) {
                queue.addLast(b);
            }
        }
        return null;
    }
}
