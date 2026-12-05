package com.punchyhands;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PunchyHands implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("punchyhands");

    @Override
    public void onInitialize() {
        Cfg.load();
        BoatFx.init();
        LOGGER.info("[PunchyHands] loaded");
    }
}
