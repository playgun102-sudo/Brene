package com.agropescajacare.brene.entity;

import com.agropescajacare.brene.block.BreneChestBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class BreneEntity extends PathfinderMob {
    public static final int WORK_RADIUS = 16;
    public static final int INTERNAL_SLOTS = 9;
    private static final int CHECK_INTERVAL_TICKS = 40;

    private final SimpleContainer internalInventory = new SimpleContainer(INTERNAL_SLOTS);
    private BreneState state = BreneState.OCIOSO;

    @Nullable
    private BlockPos homeChestPos;
    @Nullable
    private ResourceKey<Level> homeDimension;
    @Nullable
    private BlockPos targetChestPos;

    private int tickCooldown = 0;

    public BreneEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        BlockPos nearest = findNearestAvailableBreneChest(8);
        if (nearest == null) {
            player.displayClientMessage(Component.translatable("message.brene_module.no_chest_nearby"), true);
            return InteractionResult.CONSUME;
        }

        releaseOldHomeChest();

        BlockEntity be = level().getBlockEntity(nearest);
        if (be instanceof BreneChestBlockEntity chest) {
            chest.setAssignedBreneUuid(this.getUUID());
            this.homeChestPos = nearest.immutable();
            this.homeDimension = level().dimension();
            this.state = BreneState.VERIFICANDO;
            player.displayClientMessage(
                    Component.translatable("message.brene_module.linked", nearest.getX(), nearest.getY(), nearest.getZ()),
                    true
            );
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) return;

        if (--tickCooldown > 0) return;
        tickCooldown = CHECK_INTERVAL_TICKS;

        if (!isHomeChestValid()) {
            homeChestPos = null;
            homeDimension = null;
            targetChestPos = null;
            state = BreneState.OCIOSO;
            return;
        }

        switch (state) {
            case OCIOSO -> {
                if (hasCarriedItems() || homeChestHasItems()) {
                    state = BreneState.VERIFICANDO;
                } else {
                    moveNear(homeChestPos);
                }
            }
            case VERIFICANDO -> {
                if (hasCarriedItems()) {
                    targetChestPos = findDestinationForCarriedItems();
                    state = targetChestPos != null ? BreneState.TRANSPORTANDO : BreneState.SEM_ESPACO;
                } else if (homeChestHasItems()) {
                    state = BreneState.COLETANDO;
                } else {
                    state = BreneState.OCIOSO;
                }
            }
            case COLETANDO -> {
                if (homeChestPos != null && distanceToSqr(homeChestPos.getCenter()) > 4.0) {
                    moveNear(homeChestPos);
                    return;
                }
                collectSafeItemsFromHomeChest();
                if (hasCarriedItems()) {
                    targetChestPos = findDestinationForCarriedItems();
                    state = targetChestPos != null ? BreneState.TRANSPORTANDO : BreneState.SEM_ESPACO;
                } else {
                    state = BreneState.OCIOSO;
                }
            }
            case TRANSPORTANDO -> {
                if (targetChestPos == null) {
                    state = BreneState.VERIFICANDO;
                    return;
                }
                if (distanceToSqr(targetChestPos.getCenter()) <= 4.0) {
                    state = BreneState.ORGANIZANDO;
                } else {
                    moveNear(targetChestPos);
                }
            }
            case ORGANIZANDO -> {
                if (targetChestPos != null) {
                    depositCarriedItems(targetChestPos);
                }
                targetChestPos = null;
                state = hasCarriedItems() ? BreneState.VERIFICANDO : BreneState.RETORNANDO;
            }
            case RETORNANDO -> {
                if (homeChestPos != null && distanceToSqr(homeChestPos.getCenter()) <= 4.0) {
                    state = homeChestHasItems() ? BreneState.VERIFICANDO : BreneState.OCIOSO;
                } else if (homeChestPos != null) {
                    moveNear(homeChestPos);
                }
            }
            case SEM_ESPACO -> {
                targetChestPos = findDestinationForCarriedItems();
                if (targetChestPos != null) {
                    state = BreneState.TRANSPORTANDO;
                } else if (homeChestPos != null) {
                    moveNear(homeChestPos);
                }
            }
        }
    }

    private void moveNear(BlockPos pos) {
        this.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0);
    }

    private boolean isHomeChestValid() {
        if (homeChestPos == null || homeDimension == null) return false;
        if (!level().dimension().equals(homeDimension)) return false;
        if (!level().isLoaded(homeChestPos)) return false;
        BlockEntity be = level().getBlockEntity(homeChestPos);
        return be instanceof BreneChestBlockEntity chest && this.getUUID().equals(chest.getAssignedBreneUuid());
    }

    private void releaseOldHomeChest() {
        if (homeChestPos != null && homeDimension != null && level().dimension().equals(homeDimension) && level().isLoaded(homeChestPos)) {
            if (level().getBlockEntity(homeChestPos) instanceof BreneChestBlockEntity oldChest) {
                if (this.getUUID().equals(oldChest.getAssignedBreneUuid())) {
                    oldChest.setAssignedBreneUuid(null);
                }
            }
        }
    }

    @Nullable
    private BlockPos findNearestAvailableBreneChest(int radius) {
        BlockPos origin = blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-radius, -4, -radius), origin.offset(radius, 4, radius))) {
            if (!level().isLoaded(pos)) continue;
            if (level().getBlockEntity(pos) instanceof BreneChestBlockEntity chest && !chest.isAssignedToOther(this.getUUID())) {
                double d = pos.distSqr(origin);
                if (d < bestDist) {
                    bestDist = d;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    private List<BlockPos> scanWorkAreaChests() {
        List<BlockPos> result = new ArrayList<>();
        if (homeChestPos == null) return result;

        for (BlockPos pos : BlockPos.betweenClosed(
                homeChestPos.offset(-WORK_RADIUS, -WORK_RADIUS, -WORK_RADIUS),
                homeChestPos.offset(WORK_RADIUS, WORK_RADIUS, WORK_RADIUS))) {
            if (pos.equals(homeChestPos)) continue;
            if (pos.distSqr(homeChestPos) > WORK_RADIUS * WORK_RADIUS) continue;
            if (!level().isLoaded(pos)) continue;
            if (level().getBlockEntity(pos) instanceof ChestBlockEntity) {
                result.add(pos.immutable());
            }
        }
        return result;
    }

    private boolean homeChestHasItems() {
        if (homeChestPos == null || !level().isLoaded(homeChestPos)) return false;
        return level().getBlockEntity(homeChestPos) instanceof BreneChestBlockEntity chest && chest.hasItems();
    }

    private boolean hasCarriedItems() {
        for (int i = 0; i < internalInventory.getContainerSize(); i++) {
            if (!internalInventory.getItem(i).isEmpty()) return true;
        }
        return false;
    }

    private void collectSafeItemsFromHomeChest() {
        if (homeChestPos == null || !(level().getBlockEntity(homeChestPos) instanceof BreneChestBlockEntity home)) return;
        List<BlockPos> destinations = scanWorkAreaChests();
        if (destinations.isEmpty()) return;

        for (int i = 0; i < home.getContainerSize(); i++) {
            ItemStack source = home.getItem(i);
            if (source.isEmpty()) continue;
            if (findDestinationForStack(source, destinations) == null) continue;

            ItemStack remainder = internalInventory.addItem(source.copy());
            if (remainder.getCount() != source.getCount()) {
                home.setItem(i, remainder);
                home.setChanged();
            }
        }
    }

    @Nullable
    private BlockPos findDestinationForCarriedItems() {
        List<BlockPos> destinations = scanWorkAreaChests();
        for (int i = 0; i < internalInventory.getContainerSize(); i++) {
            ItemStack stack = internalInventory.getItem(i);
            if (!stack.isEmpty()) {
                BlockPos dest = findDestinationForStack(stack, destinations);
                if (dest != null) return dest;
            }
        }
        return null;
    }

    @Nullable
    private BlockPos findDestinationForStack(ItemStack stack, List<BlockPos> chests) {
        BlockPos emptyFallback = null;
        for (BlockPos pos : chests) {
            if (!(level().getBlockEntity(pos) instanceof Container container)) continue;
            boolean hasSameItem = false;
            boolean isEmpty = true;
            boolean hasRoom = false;

            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack slot = container.getItem(i);
                if (slot.isEmpty()) {
                    hasRoom = true;
                } else {
                    isEmpty = false;
                    if (ItemStack.isSameItemSameComponents(slot, stack)) {
                        hasSameItem = true;
                        if (slot.getCount() < slot.getMaxStackSize()) {
                            hasRoom = true;
                        }
                    }
                }
            }
            if (hasSameItem && hasRoom) return pos;
            if (isEmpty && emptyFallback == null) emptyFallback = pos;
        }
        return emptyFallback;
    }

    private void depositCarriedItems(BlockPos destPos) {
        if (!level().isLoaded(destPos)) return;
        if (!(level().getBlockEntity(destPos) instanceof Container target)) return;

        for (int i = 0; i < internalInventory.getContainerSize(); i++) {
            ItemStack carried = internalInventory.getItem(i);
            if (carried.isEmpty()) continue;

            ItemStack remaining = insertIntoContainer(target, carried.copy());
            internalInventory.setItem(i, remaining);
        }
        target.setChanged();
    }

    private ItemStack insertIntoContainer(Container target, ItemStack stack) {
        for (int i = 0; i < target.getContainerSize() && !stack.isEmpty(); i++) {
            ItemStack slot = target.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                int space = Math.min(target.getMaxStackSize(), slot.getMaxStackSize()) - slot.getCount();
                if (space > 0) {
                    int moved = Math.min(space, stack.getCount());
                    slot.grow(moved);
                    stack.shrink(moved);
                }
            }
        }
        for (int i = 0; i < target.getContainerSize() && !stack.isEmpty(); i++) {
            if (target.getItem(i).isEmpty()) {
                target.setItem(i, stack.copy());
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("BreneState", state.name());
        tag.put("BreneInventory", internalInventory.createTag(registryAccess()));
        if (homeChestPos != null) {
            tag.putInt("HomeX", homeChestPos.getX());
            tag.putInt("HomeY", homeChestPos.getY());
            tag.putInt("HomeZ", homeChestPos.getZ());
        }
        if (homeDimension != null) {
            tag.putString("HomeDim", homeDimension.location().toString());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("BreneState")) {
            try {
                this.state = BreneState.valueOf(tag.getString("BreneState"));
            } catch (IllegalArgumentException ignored) {
                this.state = BreneState.OCIOSO;
            }
        }
        if (tag.contains("BreneInventory")) {
            internalInventory.fromTag(tag.getList("BreneInventory", 10), registryAccess());
        }
        if (tag.contains("HomeX")) {
            this.homeChestPos = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
        if (tag.contains("HomeDim")) {
            this.homeDimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(tag.getString("HomeDim")));
        }
    }
}
