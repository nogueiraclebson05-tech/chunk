package com.exemplo.chunkmod;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = ChunkMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ChunkModClient {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ChunkMod.CHUNK_DESTROYER_MENU.get(), ChunkDestroyerScreen::new);
    }
}
