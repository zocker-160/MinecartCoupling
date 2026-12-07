package com.lukeneedham.minecartcoupling.common.carts.coupling;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import org.jetbrains.annotations.Nullable;

/**
 * The item consumed by couplings: Future MC's metal chain when that mod is
 * present, otherwise the vanilla lead as fallback.
 */
public final class CouplingItem {

    private static final ResourceLocation FUTURE_MC_CHAIN = new ResourceLocation("futuremc", "chain");

    @Nullable
    private static Item resolved;

    private CouplingItem() {
    }

    /**
     * Resolves the coupling item. Future MC registers its chain item during
     * the registry events, which finish before the init stage, so calling
     * this from init is safe.
     */
    public static void init() {
        resolved = find();
    }

    private static Item find() {
        if (Loader.isModLoaded("futuremc")) {
            // Null when Future MC is installed but its chain block is turned
            // off in Future MC's own config; fall back to the lead then.
            Item chain = Item.REGISTRY.getObject(FUTURE_MC_CHAIN);
            if (chain != null) {
                return chain;
            }
        }
        return Items.LEAD;
    }

    public static Item get() {
        if (resolved == null) {
            resolved = find();
        }
        return resolved;
    }

    public static boolean isCouplingItem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == get();
    }
}
