package com.envarcade.handheldradio.compat.create;

import com.simibubi.create.content.contraptions.bearing.BearingRenderer;
import com.simibubi.create.content.contraptions.bearing.BearingVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public class CreateClientContent {
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CreateContent.TRACKING_BEARING_ENTITY, BearingRenderer::new);
    }

    public static void registerVisuals() {
        SimpleBlockEntityVisualizer.builder(CreateContent.TRACKING_BEARING_ENTITY).factory(BearingVisual::new).skipVanillaRender(bearing -> true).apply();
    }
}
