package com.lukeneedham.minecartcoupling;

import com.lukeneedham.minecartcoupling.client.ClientKeyHandler;
import com.lukeneedham.minecartcoupling.client.RenderCart;
import com.lukeneedham.minecartcoupling.common.carts.MinecartHooks;
import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingHandler;
import com.lukeneedham.minecartcoupling.common.carts.coupling.CouplingItem;
import com.lukeneedham.minecartcoupling.common.carts.engine.FurnaceEngineHandler;
import com.lukeneedham.minecartcoupling.common.config.EngineConfig;
import com.lukeneedham.minecartcoupling.common.gui.ModGuiHandler;
import com.lukeneedham.minecartcoupling.common.packet.ClientServerCommunication;
import com.lukeneedham.minecartcoupling.common.packet.couplingsync.CouplingSyncMessage;
import com.lukeneedham.minecartcoupling.common.packet.couplingsync.CouplingSyncMessageHandler;
import com.lukeneedham.minecartcoupling.common.packet.enginesync.EngineSyncMessage;
import com.lukeneedham.minecartcoupling.common.packet.enginesync.EngineSyncMessageHandler;
import com.lukeneedham.minecartcoupling.common.packet.opengui.OpenFuelGuiMessage;
import com.lukeneedham.minecartcoupling.common.packet.opengui.OpenFuelGuiMessageHandler;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.relauncher.Side;

@net.minecraftforge.fml.common.Mod(modid = Mod.MOD_ID, name = Mod.NAME, version = Mod.VERSION)
public class Mod {
    public static final String MOD_ID = "minecartcoupling";
    public static final String NAME = "Minecart Coupling";
    public static final String VERSION = "1.0";

    @net.minecraftforge.fml.common.Mod.Instance(MOD_ID)
    public static Mod instance;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        EngineConfig.load(event.getSuggestedConfigurationFile());

        MinecraftForge.EVENT_BUS.register(MinecartHooks.INSTANCE);
        MinecraftForge.EVENT_BUS.register(CouplingHandler.getInstance());
        // The engine ticks its fuel on cart updates, but applies velocity at the
        // end of the world tick so coupling springs cannot change the train's
        // speed after the engine has driven it.
        MinecraftForge.EVENT_BUS.register(FurnaceEngineHandler.getInstance());

        ClientServerCommunication.channel.registerMessage(
                CouplingSyncMessageHandler.class,
                CouplingSyncMessage.class,
                2,
                Side.CLIENT
        );
        ClientServerCommunication.channel.registerMessage(
                EngineSyncMessageHandler.class,
                EngineSyncMessage.class,
                3,
                Side.CLIENT
        );
        ClientServerCommunication.channel.registerMessage(
                OpenFuelGuiMessageHandler.class,
                OpenFuelGuiMessage.class,
                4,
                Side.SERVER
        );

        NetworkRegistry.INSTANCE.registerGuiHandler(this, new ModGuiHandler());

        EntityMinecart.setCollisionHandler(MinecartHooks.INSTANCE);

        if (event.getSide() == Side.CLIENT) {
            RenderingRegistry.registerEntityRenderingHandler(EntityMinecart.class, RenderCart::new);
            MinecraftForge.EVENT_BUS.register(new ClientKeyHandler());
        }
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        // All mods have registered their items by now, so the coupling item
        // can pick Future MC's chain when that mod is installed.
        CouplingItem.init();
    }
}
