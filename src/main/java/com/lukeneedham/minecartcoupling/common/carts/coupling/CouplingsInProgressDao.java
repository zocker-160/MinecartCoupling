package com.lukeneedham.minecartcoupling.common.carts.coupling;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;

import javax.annotation.Nullable;

/**
 * Server side state of the couplings a player currently has started.
 */
public enum CouplingsInProgressDao {
    SERVER_INSTANCE;

    /**
     * PlayerId to MinecartId
     */
    public BiMap<Integer, Integer> couplingInProgressMap = HashBiMap.create();

    /**
     * Marks the player as currently coupling the given cart.
     * <p>
     * A cart can only be part of one coupling in progress at a time and a player
     * can only work on one coupling at a time, so any conflicting entries are
     * dropped instead of throwing (a plain {@link BiMap#put} would throw on
     * duplicate values).
     *
     * @return the player that was coupling this cart before, or null
     */
    public @Nullable
    Integer startCoupling(int playerId, int cartId) {
        couplingInProgressMap.remove(playerId);
        Integer displacedPlayer = couplingInProgressMap.inverse().remove(cartId);
        couplingInProgressMap.put(playerId, cartId);
        return displacedPlayer;
    }

    /**
     * Forgets the coupling progress of a player (e.g. on logout).
     */
    public void removePlayer(int playerId) {
        couplingInProgressMap.remove(playerId);
    }

    /**
     * Forgets any coupling progress involving the given cart (e.g. on removal).
     */
    public void removeCart(int cartId) {
        couplingInProgressMap.inverse().remove(cartId);
    }
}
