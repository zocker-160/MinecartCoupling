package com.lukeneedham.minecartcoupling.common.config;

import com.lukeneedham.minecartcoupling.common.util.Game;
import net.minecraftforge.common.config.Configuration;
import org.apache.logging.log4j.Level;

import java.io.File;

/**
 * Reads the mod's config file.
 * <p>
 * The engine speed is configured in blocks per second because that is what a
 * player can reason about, while the physics works in blocks per tick.
 */
public final class EngineConfig {

    private static final String CATEGORY = Configuration.CATEGORY_GENERAL;
    private static final String SPEED_KEY = "engineSpeed";

    /**
     * Vanilla rail movement clamps cart motion to 0.4 blocks per tick, which is
     * 8 blocks per second. Anything above that cannot actually be reached.
     */
    public static final double MAX_SPEED_BLOCKS_PER_SECOND = 8.0;

    public static final double DEFAULT_SPEED_BLOCKS_PER_SECOND = 8.0;

    private static final double MIN_SPEED_BLOCKS_PER_SECOND = 0.1;

    private static double speedBlocksPerTick = DEFAULT_SPEED_BLOCKS_PER_SECOND / 20.0;

    private EngineConfig() {
    }

    public static void load(File file) {
        Configuration config = new Configuration(file);
        try {
            config.load();

            float blocksPerSecond = config.getFloat(
                    SPEED_KEY,
                    CATEGORY,
                    (float) DEFAULT_SPEED_BLOCKS_PER_SECOND,
                    (float) MIN_SPEED_BLOCKS_PER_SECOND,
                    (float) MAX_SPEED_BLOCKS_PER_SECOND,
                    "Speed of a running furnace minecart engine in blocks per second."
                            + " Vanilla rails cap minecart speed at 8 blocks per second,"
                            + " so values above 8 have no effect."
            );
            speedBlocksPerTick = blocksPerSecond / 20.0;

            Game.log().msg(Level.INFO, "Furnace engine speed set to {0} blocks/second.", blocksPerSecond);
        } catch (Exception e) {
            Game.log().throwable(
                    "Failed to load the minecart coupling config; using the default engine speed.", e);
        } finally {
            if (config.hasChanged()) {
                config.save();
            }
        }
    }

    /**
     * The configured engine speed in blocks per tick, ready for the physics.
     */
    public static double getSpeedBlocksPerTick() {
        return speedBlocksPerTick;
    }
}
