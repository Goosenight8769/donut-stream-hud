package com.donutstreamhud;

import com.donutstreamhud.config.HudConfig;
import com.donutstreamhud.hud.ViewerHud;
import com.donutstreamhud.stream.ViewerTracker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DonutStreamHud implements ClientModInitializer {
    public static final String MOD_ID = "donutstreamhud";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        HudConfig.load();
        ViewerTracker.start();

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "viewer_hud"),
                ViewerHud::render);

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> ViewerTracker.stop());
        LOGGER.info("Donut Stream HUD loaded");
    }
}
