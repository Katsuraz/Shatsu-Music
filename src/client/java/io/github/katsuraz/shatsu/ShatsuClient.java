package io.github.katsuraz.shatsu;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Phase 1 entrypoint. No playback or browser features are initialized yet. */
public final class ShatsuClient implements ClientModInitializer {
    public static final String MOD_ID = "shatsu_music";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("Shatsu foundation initialized; music providers are not implemented yet.");
    }
}
