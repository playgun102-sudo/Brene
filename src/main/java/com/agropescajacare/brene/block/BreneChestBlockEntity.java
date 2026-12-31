package com.agropescajacare.brene.block;

import com.agropescajacare.brene.registry.BreneBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class BreneChestBlockEntity extends RandomizableContainerBlockEntity {
    public static final int CONTAINER_SIZE = 27;
    private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);

    @Nullable
    private UUID assignedBreneUuid;

    public BreneChestBlockEntity(BlockPos pos, BlockState state) {
        super(BreneBlockEntities.BRENE_CHEST, pos, state);
    }

    @Nullable
    public UUID getAssignedBreneUuid() {
        return assignedBreneUuid;
    }

    public boolean isAssignedToOther(UUID breneUuid) {
        return assignedBreneUuid != null && !assignedBreneUuid.equals(breneUuid);
    }

    public void setAssignedBreneUuid(@Nullable UUID uuid) {
        this.assignedBreneUuid = uuid;
        setChanged();
    }

    public boolean hasItems() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) return true;
        }
        return false;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.brene_module.brene_chest");
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory) {
        return ChestMenu.threeRows(containerId, playerInventory, this);
    }

    @Override
    public int getContainerSize() {
        return CONTAINER_SIZE;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        if (assignedBreneUuid != null) {
            tag.putUUID("AssignedBrene", assignedBreneUuid);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.assignedBreneUuid = tag.hasUUID("AssignedBrene") ? tag.getUUID("AssignedBrene") : null;
    }
}
