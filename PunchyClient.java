package com.punchyhands;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class PunchyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Cfg.load();
        ClientTickEvents.END_CLIENT_TICK.register(Hand::tick);
        PunchyHands.LOGGER.info("[PunchyHands] client ready");
    }
}
