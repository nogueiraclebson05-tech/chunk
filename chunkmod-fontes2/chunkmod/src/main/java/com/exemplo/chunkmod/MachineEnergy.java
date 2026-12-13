package com.exemplo.chunkmod;

import net.neoforged.neoforge.energy.EnergyStorage;

/** Armazenamento de energia que lê capacidade e taxa de entrada da config. Só recebe, nunca fornece. */
public class MachineEnergy extends EnergyStorage {
    public MachineEnergy() { super(1, 1, 0); }

    @Override public int getMaxEnergyStored() { return Config.ENERGY_CAPACITY.get(); }
    @Override public boolean canReceive() { return true; }
    @Override public boolean canExtract() { return false; }
    @Override public int extractEnergy(int maxExtract, boolean simulate) { return 0; }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        int received = Math.min(getMaxEnergyStored() - energy, Math.min(Config.MAX_RECEIVE.get(), toReceive));
        if (received <= 0) return 0;
        if (!simulate) energy += received;
        return received;
    }

    public void use(int amount) { energy = Math.max(0, energy - amount); }
    public void setEnergy(int value) { energy = Math.max(0, value); }
}
