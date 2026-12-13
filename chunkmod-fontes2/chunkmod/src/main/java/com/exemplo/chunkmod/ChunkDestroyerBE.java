package com.exemplo.chunkmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

public class ChunkDestroyerBE extends BlockEntity implements MenuProvider {
    public static final int STATUS_WORKING = 0;
    public static final int STATUS_NO_ENERGY = 1;
    public static final int STATUS_INVENTORY_FULL = 2;
    public static final int STATUS_FINISHED = 3;
    public static final int DATA_COUNT = 6;

    public final MachineEnergy energy = new MachineEnergy();

    public final ItemStackHandler inventory = new ItemStackHandler(27) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };

    /** Visão exposta a funis/tubos: só permite retirar. */
    public final IItemHandler outputOnly = new IItemHandler() {
        @Override public int getSlots() { return inventory.getSlots(); }
        @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return inventory.extractItem(slot, amount, simulate); }
        @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
    };

    private int cursor = 0;
    private int status = STATUS_WORKING;

    /** Dados sincronizados com a GUI (o vanilla envia 16 bits por valor, por isso energia é dividida em duas partes). */
    public final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> energy.getEnergyStored() & 0xFFFF;
                case 1 -> energy.getEnergyStored() >>> 16;
                case 2 -> energy.getMaxEnergyStored() & 0xFFFF;
                case 3 -> energy.getMaxEnergyStored() >>> 16;
                case 4 -> permille();
                case 5 -> status;
                default -> 0;
            };
        }
        @Override public void set(int i, int v) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ChunkDestroyerBE(BlockPos pos, BlockState state) {
        super(ChunkMod.CHUNK_DESTROYER_BE.get(), pos, state);
    }

    private int totalPositions() {
        return 256 * (level != null ? level.getHeight() : 384);
    }

    private int permille() {
        int total = totalPositions();
        return (int) Math.min(1000L, cursor * 1000L / total);
    }

    // ---------- GUI ----------
    @Override public Component getDisplayName() { return Component.translatable("block.chunkmod.chunk_destroyer"); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ChunkDestroyerMenu(id, inv, this, data);
    }

    // ---------- Lógica ----------
    public static void serverTick(Level level, BlockPos pos, BlockState state, ChunkDestroyerBE be) {
        if (level instanceof ServerLevel sl) be.work(sl);
    }

    private void work(ServerLevel level) {
        int minY = level.getMinBuildHeight();
        int height = level.getHeight();
        int total = 256 * height;

        if (cursor >= total) { status = STATUS_FINISHED; return; }
        status = STATUS_WORKING;

        int cost = Config.COST_PER_BLOCK.get();
        int maxBreak = Config.BLOCKS_PER_TICK.get();
        int maxScan = Config.SCAN_PER_TICK.get();
        boolean clearFluids = Config.CLEAR_FLUIDS.get();

        ChunkPos cp = new ChunkPos(worldPosition);
        ItemStack tool = createSilkTouchTool(level);

        int broken = 0, scanned = 0;
        while (cursor < total && broken < maxBreak && scanned < maxScan) {
            int layer = cursor / 256;
            int r = cursor % 256;
            BlockPos p = new BlockPos(
                    cp.getMinBlockX() + (r >> 4),
                    minY + height - 1 - layer,
                    cp.getMinBlockZ() + (r & 15));

            BlockState s = level.getBlockState(p);

            if (s.isAir() || p.equals(worldPosition) || s.getDestroySpeed(level, p) < 0) {
                cursor++; scanned++;
                continue;
            }

            // Líquidos: remove de graça (sem drops) ou ignora, conforme a config
            if (s.getBlock() instanceof LiquidBlock) {
                if (clearFluids) setAir(level, p);
                cursor++; scanned++;
                continue;
            }

            if (energy.getEnergyStored() < cost) { status = STATUS_NO_ENERGY; break; }

            BlockEntity be = level.getBlockEntity(p);

            // 1) Monta TODA a lista de itens que sairiam deste bloco (drops + conteúdo de baús etc.)
            List<ItemStack> drops = new ArrayList<>();
            for (ItemStack d : Block.getDrops(s, level, p, be, null, tool)) drops.add(d.copy());
            drops.addAll(readContents(level, p, be));

            // 2) Se não cabe tudo no inventário, PAUSA sem quebrar nada (zero perda)
            if (!fitsAll(drops)) { status = STATUS_INVENTORY_FULL; break; }

            // 3) Só agora tira o conteúdo do bloco, guarda os itens e remove o bloco
            clearContents(level, p, be);
            energy.use(cost);
            for (ItemStack d : drops) ItemHandlerHelper.insertItem(inventory, d, false);
            setAir(level, p);

            broken++; cursor++; scanned++;
        }
        if (scanned > 0) setChanged();
    }

    private static void setAir(ServerLevel level, BlockPos p) {
        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** Simula a inserção numa cópia do inventário. */
    private boolean fitsAll(List<ItemStack> items) {
        ItemStackHandler tmp = new ItemStackHandler(inventory.getSlots());
        for (int i = 0; i < inventory.getSlots(); i++) tmp.setStackInSlot(i, inventory.getStackInSlot(i).copy());
        for (ItemStack s : items) {
            if (!ItemHandlerHelper.insertItem(tmp, s.copy(), false).isEmpty()) return false;
        }
        return true;
    }

    /** Lê (sem remover) o conteúdo de baús, barris, funis, máquinas modded com inventário etc. */
    private List<ItemStack> readContents(ServerLevel level, BlockPos p, BlockEntity be) {
        List<ItemStack> out = new ArrayList<>();
        if (be == null || be instanceof ShulkerBoxBlockEntity) return out; // shulker já guarda o conteúdo no próprio item
        if (be instanceof Container c) {
            for (int i = 0; i < c.getContainerSize(); i++) {
                ItemStack st = c.getItem(i);
                if (!st.isEmpty()) out.add(st.copy());
            }
        } else {
            IItemHandler h = level.getCapability(Capabilities.ItemHandler.BLOCK, p, null);
            if (h != null) {
                for (int i = 0; i < h.getSlots(); i++) {
                    int n = h.getStackInSlot(i).getCount();
                    if (n <= 0) continue;
                    ItemStack st = h.extractItem(i, n, true);
                    if (!st.isEmpty()) out.add(st);
                }
            }
        }
        return out;
    }

    /** Esvazia o bloco para o conteúdo não cair no chão quando ele for removido. */
    private void clearContents(ServerLevel level, BlockPos p, BlockEntity be) {
        if (be == null || be instanceof ShulkerBoxBlockEntity) return;
        if (be instanceof Container c) {
            c.clearContent();
        } else {
            IItemHandler h = level.getCapability(Capabilities.ItemHandler.BLOCK, p, null);
            if (h != null) {
                for (int i = 0; i < h.getSlots(); i++) {
                    int n = h.getStackInSlot(i).getCount();
                    if (n > 0) h.extractItem(i, n, false);
                }
            }
        }
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack st = inventory.getStackInSlot(i);
            if (!st.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, st);
        }
    }

    private static ItemStack createSilkTouchTool(ServerLevel level) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        var silk = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH);
        tool.enchant(silk, 1);
        return tool;
    }

    // ---------- Persistência ----------
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putInt("Energy", energy.getEnergyStored());
        tag.put("Inventory", inventory.serializeNBT(reg));
        tag.putInt("Cursor", cursor);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        energy.setEnergy(tag.getInt("Energy"));
        inventory.deserializeNBT(reg, tag.getCompound("Inventory"));
        cursor = tag.getInt("Cursor");
    }
}
