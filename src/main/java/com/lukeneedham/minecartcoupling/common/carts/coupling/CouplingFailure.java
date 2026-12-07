package com.lukeneedham.minecartcoupling.common.carts.coupling;

/**
 * Why two minecarts cannot currently be coupled. Reported to the player
 * trying to couple them.
 */
public enum CouplingFailure {
    /** The carts can be coupled. */
    NONE(""),
    /** The two carts are the same minecart. */
    SAME_CART("self"),
    /** Both coupling ends of one of the carts are already occupied. */
    NO_FREE_COUPLING("no_free_coupling"),
    /** The two carts are already coupled to each other. */
    ALREADY_COUPLED("already_coupled"),
    /** The carts are further apart than the couplable distance. */
    TOO_FAR_APART("too_far_apart"),
    /** The carts are already linked through other couplings. */
    SAME_TRAIN("same_train");

    /** Suffix of the "coupling_failed_" status message shown for this reason. */
    public final String messageKeySuffix;

    CouplingFailure(String messageKeySuffix) {
        this.messageKeySuffix = messageKeySuffix;
    }
}
