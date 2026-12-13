package com.exemplo.chunkmod;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

public class ChunkDestroyerMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = 27;
    public static final int SLOT_Y = 62;
    public static final int PLAYER_INV_Y = SLOT_Y + 54 + 14;      // 130
    public static final int IMAGE_HEIGHT = PLAYER_INV_Y + 58 + 25; // 213

    private final ContainerData data;
    private final ContainerLevelAccess access;

    /** Construtor do CLIENTE (recebe a posição enviada pelo servidor). */
    public ChunkDestroyerMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv,
                inv.player.level().getBlockEntity(buf.readBlockPos()) instanceof ChunkDestroyerBE b ? b : null,
                new SimpleContainerData(ChunkDestroyerBE.DATA_COUNT));
    }

    /** Construtor do SERVIDOR. 'be' pode ser null apenas no cliente, se o bloco ainda não carregou. */
    public ChunkDestroyerMenu(int id, Inventory inv, ChunkDestroyerBE be, ContainerData data) {
        super(ChunkMod.CHUNK_DESTROYER_MENU.get(), id);
        checkContainerDataCount(data, ChunkDestroyerBE.DATA_COUNT);
        this.data = data;
        this.access = (be != null && be.getLevel() != null)
                ? ContainerLevelAccess.create(be.getLevel(), be.getBlockPos())
                : ContainerLevelAccess.NULL;

        IItemHandler handler = be != null ? be.inventory : new ItemStackHandler(MACHINE_SLOTS);
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new OutputSlot(handler, c + r * 9, 8 + c * 18, SLOT_Y + r * 18));

        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, PLAYER_INV_Y + r * 18));
        for (int c = 0; c < 9; c++)
            addSlot(new Slot(inv, c, 8 + c * 18, PLAYER_INV_Y + 58));

        addDataSlots(data);
    }

    // ----- Getters usados pela tela -----
    public int getEnergy()   { return (data.get(1) << 16) | (data.get(0) & 0xFFFF); }
    public int getCapacity() { return (data.get(3) << 16) | (data.get(2) & 0xFFFF); }
    public int getProgressPermille() { return data.get(4); }
    public int getStatus()   { return data.get(5); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        if (index >= MACHINE_SLOTS) return ItemStack.EMPTY; // não se coloca nada na máquina
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (!moveItemStackTo(stack, MACHINE_SLOTS, MACHINE_SLOTS + 36, true)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ChunkMod.CHUNK_DESTROYER.get());
    }

    /** Slot de saída: o jogador só pode retirar. */
    private static class OutputSlot extends SlotItemHandler {
        OutputSlot(IItemHandler h, int index, int x, int y) { super(h, index, x, y); }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
    }
}
