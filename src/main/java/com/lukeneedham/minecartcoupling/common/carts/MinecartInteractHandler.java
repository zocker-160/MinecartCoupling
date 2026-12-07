package com.lukeneedham.minecartcoupling.common.carts;

import com.lukeneedham.minecartcoupling.Mod;
import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingFailure;
import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingItem;
import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingsDao;
import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingsInProgressDao;
import com.lukeneedham.minecartcoupling.common.carts.engine.EngineData;
import com.lukeneedham.minecartcoupling.common.carts.engine.RailHeading;
import com.lukeneedham.minecartcoupling.common.gui.ModGuiHandler;
import com.lukeneedham.minecartcoupling.common.util.Game;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.event.entity.minecart.MinecartInteractEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

import javax.annotation.Nullable;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber()
public class MinecartInteractHandler {

    @SubscribeEvent
    public static void onMinecartHit(AttackEntityEvent event) {

        if (Game.isClient(event.getEntity().world)) {
            return;
        }
        Entity target = event.getTarget();
        if (!(target instanceof EntityMinecart)) {
            return;
        }

        EntityMinecart minecart = (EntityMinecart) target;
        CouplingsDao lm = CouplingsDao.SERVER_INSTANCE;

        EntityMinecart coupledCartA = lm.getCoupledCartA(minecart);
        if (coupledCartA != null) {
            lm.breakCoupling(minecart, coupledCartA);
            minecart.dropItem(CouplingItem.get(), 1);
        }
        EntityMinecart coupledCartB = lm.getCoupledCartB(minecart);
        if (coupledCartB != null) {
            lm.breakCoupling(minecart, coupledCartB);
            minecart.dropItem(CouplingItem.get(), 1);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(MinecartInteractEvent event) {
        EntityPlayer player = event.getPlayer();
        EntityMinecart minecart = event.getMinecart();
        ItemStack held = event.getItem();

        boolean coupling = CouplingItem.isCouplingItem(held);
        boolean sneaking = player.isSneaking();

        if (coupling && !sneaking) {
            // Coupling works as before. The client deliberately does not cancel
            // the event, so vanilla can show the coupling item in the player's
            // hand while the server creates the coupling.
            if (Game.isClient(player.world)) {
                return;
            }
            event.setCanceled(true);
            coupleCart(player, held, minecart);
            return;
        }

        if (!(minecart instanceof EntityMinecartFurnace)) {
            return;
        }

        if (Game.isClient(player.world)) {
            // Cancel on the client as well, otherwise the vanilla furnace cart
            // would add its own world-space push and fight the engine.
            event.setCanceled(true);
            return;
        }

        event.setCanceled(true);
        EntityMinecartFurnace cart = (EntityMinecartFurnace) minecart;

        // The mod engine never uses vanilla's push vector or private fuel field.
        cart.pushX = 0.0;
        cart.pushZ = 0.0;

        if (sneaking) {
            openFuelGui(player, cart);
            return;
        }
        if (!held.isEmpty() && EngineData.isFuel(held)) {
            insertFuel(player, cart, held);
            return;
        }
        toggleEngine(player, cart);
    }

    private static void openFuelGui(EntityPlayer player, EntityMinecartFurnace cart) {
        // Make sure the opening player has the latest engine state for the gauge.
        EngineData.sendSync(cart);
        player.openGui(Mod.instance, ModGuiHandler.FURNACE_CART, cart.world, cart.getEntityId(), 0, 0);
    }

    /**
     * Inserts a single item from the held stack. Automatically arms the engine
     * if it is off, so right-clicking with coal just works.
     */
    private static void insertFuel(EntityPlayer player, EntityMinecartFurnace cart, ItemStack held) {
        ItemStack stored = EngineData.getFuelStack(cart);
        boolean sameItem = stored.isEmpty()
                || (stored.isItemEqual(held) && ItemStack.areItemStackTagsEqual(stored, held));
        if (!sameItem) {
            player.sendStatusMessage(
                    new TextComponentTranslation("message.minecartcoupling.fuel_slot_full"), true);
            return;
        }

        int limit = Math.min(64, held.getMaxStackSize());
        int count = stored.isEmpty() ? 0 : stored.getCount();
        if (count >= limit) {
            player.sendStatusMessage(
                    new TextComponentTranslation("message.minecartcoupling.fuel_slot_full"), true);
            return;
        }

        ItemStack updated = held.copy();
        updated.setCount(count + 1);
        EngineData.setFuelStack(cart, updated);
        if (!player.isCreative()) {
            held.shrink(1);
        }

        cart.world.playSound(null, cart.posX, cart.posY, cart.posZ,
                SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE, SoundCategory.BLOCKS, 0.5F, 1.0F);

        if (!EngineData.isEnabled(cart)) {
            EngineData.setEnabled(cart, true);
            setStartHeading(player, cart);
            player.sendStatusMessage(
                    new TextComponentTranslation("message.minecartcoupling.engine_on"), true);
        }
        EngineData.sendSync(cart);
    }

    private static void toggleEngine(EntityPlayer player, EntityMinecartFurnace cart) {
        boolean enable = !EngineData.isEnabled(cart);
        if (enable) {
            setStartHeading(player, cart);
            EngineData.setEnabled(cart, true);
            if (EngineData.getFuelTicks(cart) <= 0 && EngineData.getFuelStack(cart).isEmpty()) {
                player.sendStatusMessage(
                        new TextComponentTranslation("message.minecartcoupling.engine_no_fuel"), true);
            }
        } else {
            EngineData.setEnabled(cart, false);
        }

        EngineData.sendSync(cart);
        player.sendStatusMessage(new TextComponentTranslation(enable
                ? "message.minecartcoupling.engine_on"
                : "message.minecartcoupling.engine_off"), true);
    }

    /**
     * A stopped cart has no direction of travel, so the player's view decides
     * where it starts rolling. The view is projected onto the actual rail; if it
     * is perpendicular to the track, the cart rolls away from the player.
     */
    private static void setStartHeading(EntityPlayer player, EntityMinecartFurnace cart) {
        Vec3d look = player.getLookVec();
        double awayX = cart.posX - player.posX;
        double awayZ = cart.posZ - player.posZ;
        double[] heading = RailHeading.find(cart, look.x, look.z, awayX, awayZ);
        if (heading != null) {
            EngineData.setHeading(cart, heading[0], heading[1]);
        } else {
            EngineData.setHeading(cart, look.x, look.z);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player.world == null || event.player.world.isRemote) {
            return;
        }
        CouplingsInProgressDao.SERVER_INSTANCE.removePlayer(event.player.getEntityId());
    }

    private static void coupleCart(EntityPlayer player, ItemStack couplingStack, EntityMinecart cart) {
        CouplingsInProgressDao progress = CouplingsInProgressDao.SERVER_INSTANCE;
        @Nullable Integer lastId = progress.couplingInProgressMap.remove(player.getEntityId());

        EntityMinecart last = null;
        if (lastId != null) {
            Entity entity = cart.world.getEntityByID(lastId);
            if (entity instanceof EntityMinecart) {
                last = (EntityMinecart) entity;
            }
        }

        if (last == null || !last.isEntityAlive()) {
            // First cart of a new coupling; if another player was working on this
            // cart, their coupling progress is superseded.
            progress.startCoupling(player.getEntityId(), cart.getEntityId());
            player.sendStatusMessage(
                    new TextComponentTranslation("message.minecartcoupling.coupling_started"), true);
            return;
        }

        CouplingsDao lm = CouplingsDao.SERVER_INSTANCE;
        if (lm.areCoupled(cart, last, false)) {
            lm.breakCoupling(cart, last);
            cart.dropItem(CouplingItem.get(), 1);
            player.sendStatusMessage(
                    new TextComponentTranslation("message.minecartcoupling.coupling_removed"), true);
            return;
        }

        CouplingFailure failure = lm.getCouplingFailure(last, cart);
        if (failure != CouplingFailure.NONE) {
            player.sendStatusMessage(new TextComponentTranslation(
                    "message.minecartcoupling.coupling_failed_" + failure.messageKeySuffix), true);
            return;
        }

        lm.createCoupling(last, cart);
        if (!player.isCreative()) {
            couplingStack.shrink(1);
        }
        player.sendStatusMessage(
                new TextComponentTranslation("message.minecartcoupling.coupling_created"), true);
    }

}
