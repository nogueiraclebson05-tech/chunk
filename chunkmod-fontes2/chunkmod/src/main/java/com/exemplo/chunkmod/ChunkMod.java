package com.exemplo.chunkmod;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@Mod(ChunkMod.MODID)
public class ChunkMod {
    public static final String MODID = "chunkmod";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MODID);

    public static final DeferredBlock<ChunkDestroyerBlock> CHUNK_DESTROYER =
            BLOCKS.registerBlock("chunk_destroyer", ChunkDestroyerBlock::new,
                    BlockBehaviour.Properties.of().strength(3.5f).requiresCorrectToolForDrops());

    public static final DeferredItem<BlockItem> CHUNK_DESTROYER_ITEM =
            ITEMS.registerSimpleBlockItem("chunk_destroyer", CHUNK_DESTROYER);

    public static final Supplier<BlockEntityType<ChunkDestroyerBE>> CHUNK_DESTROYER_BE =
            BLOCK_ENTITIES.register("chunk_destroyer", () ->
                    BlockEntityType.Builder.of(ChunkDestroyerBE::new, CHUNK_DESTROYER.get()).build(null));

    public static final Supplier<MenuType<ChunkDestroyerMenu>> CHUNK_DESTROYER_MENU =
            MENUS.register("chunk_destroyer", () -> IMenuTypeExtension.create(ChunkDestroyerMenu::new));

    public ChunkMod(IEventBus modBus, ModContainer container) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modBus.addListener(this::registerCapabilities);
        modBus.addListener(this::addCreative);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,
                CHUNK_DESTROYER_BE.get(), (be, side) -> be.energy);
        // Funis/tubos só podem RETIRAR itens (não inserir)
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                CHUNK_DESTROYER_BE.get(), (be, side) -> be.outputOnly);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(CHUNK_DESTROYER_ITEM.get());
        }
    }
}
