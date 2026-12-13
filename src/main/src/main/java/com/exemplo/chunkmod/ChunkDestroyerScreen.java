package com.exemplo.chunkmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Tela desenhada por código (sem textura PNG), com barra de energia e de progresso. */
public class ChunkDestroyerScreen extends AbstractContainerScreen<ChunkDestroyerMenu> {
    private static final int BAR_X = 8, BAR_W = 160, BAR_H = 10;
    private static final int ENERGY_Y = 18, PROGRESS_Y = 32, STATUS_Y = 46;

    public ChunkDestroyerScreen(ChunkDestroyerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = ChunkDestroyerMenu.IMAGE_HEIGHT;
        this.inventoryLabelY = ChunkDestroyerMenu.PLAYER_INV_Y - 11;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);

        if (isHovering(BAR_X, ENERGY_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            g.renderTooltip(this.font, Component.translatable("screen.chunkmod.energy_tooltip",
                    String.format("%,d", menu.getEnergy()), String.format("%,d", menu.getCapacity())), mouseX, mouseY);
        }
        if (isHovering(BAR_X, PROGRESS_Y, BAR_W, BAR_H, mouseX, mouseY)) {
            g.renderTooltip(this.font, Component.translatable("screen.chunkmod.progress_tooltip",
                    String.format("%.1f", menu.getProgressPermille() / 10.0)), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        // painel
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF000000);
        g.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, 0xFFC6C6C6);
        // fundo dos slots
        for (Slot s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF373737);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
        }
        drawBar(g, x + BAR_X, y + ENERGY_Y, menu.getEnergy(), menu.getCapacity(), 0xFFD02020);
        drawBar(g, x + BAR_X, y + PROGRESS_Y, menu.getProgressPermille(), 1000, 0xFF3CB043);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        long cap = Math.max(1, menu.getCapacity());
        int energyPct = (int) (100L * menu.getEnergy() / cap);

        g.drawString(font, Component.translatable("screen.chunkmod.energy", energyPct), BAR_X + 3, ENERGY_Y + 1, 0xFFFFFF, true);
        g.drawString(font, Component.translatable("screen.chunkmod.progress",
                String.format("%.1f", menu.getProgressPermille() / 10.0)), BAR_X + 3, PROGRESS_Y + 1, 0xFFFFFF, true);
        g.drawString(font, Component.translatable("screen.chunkmod.status",
                Component.translatable("screen.chunkmod.status." + menu.getStatus())), BAR_X, STATUS_Y, 0x404040, false);
    }

    private static void drawBar(GuiGraphics g, int x, int y, long value, long max, int color) {
        g.fill(x - 1, y - 1, x + BAR_W + 1, y + BAR_H + 1, 0xFF373737);
        g.fill(x, y, x + BAR_W, y + BAR_H, 0xFF8B8B8B);
        if (max > 0) {
            int w = (int) (BAR_W * Math.min(Math.max(value, 0), max) / max);
            if (w > 0) g.fill(x, y, x + w, y + BAR_H, color);
        }
    }
}
