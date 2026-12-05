package com.punchyhands;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Лодка с сундуком: при сильном падении сундук отрывается от лодки,
 * ставится блоком рядом, открывается, а лишние предметы вылетают.
 */
public final class BoatFx {
    private BoatFx() { }

    private static final Map<UUID, Entity> TRACKED = new HashMap<>();
    private static final Map<UUID, Double> MAXFALL = new HashMap<>();

    public static void init() {
        ServerEntityEvents.ENTITY_LOAD.register((e, w) -> {
            if (isChestBoat(e)) TRACKED.put(e.getUUID(), e);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((e, w) -> {
            TRACKED.remove(e.getUUID());
            MAXFALL.remove(e.getUUID());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> tick());
    }

    private static String idOf(Entity e) {
        return String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()));
    }

    private static boolean isChestBoat(Entity e) {
        String id = idOf(e);
        return id.endsWith("chest_boat") || id.endsWith("chest_raft");
    }

    private static void tick() {
        Cfg c = Cfg.I;
        if (!c.boatDetach || TRACKED.isEmpty()) return;
        for (Entity e : new ArrayList<>(TRACKED.values())) {
            if (e.isRemoved()) {
                TRACKED.remove(e.getUUID());
                MAXFALL.remove(e.getUUID());
                continue;
            }
            UUID id = e.getUUID();
            double fd = e.fallDistance;
            double max = MAXFALL.getOrDefault(id, 0.0);
            if (fd > max) {
                MAXFALL.put(id, fd);
            } else if (fd < max - 0.001) {
                MAXFALL.remove(id);
                if (max >= c.boatFall) detach(e);
            }
        }
    }

    private static void detach(Entity e) {
        if (!(e.level() instanceof ServerLevel sl)) return;
        Cfg c = Cfg.I;
        double x = e.getX(), y = e.getY(), z = e.getZ();
        RandomSource r = sl.getRandom();

        // 1) забрать предметы из сундука лодки
        List<ItemStack> items = new ArrayList<>();
        if (e instanceof Container cont) {
            for (int i = 0; i < cont.getContainerSize(); i++) {
                ItemStack s = cont.removeItemNoUpdate(i);
                if (!s.isEmpty()) items.add(s);
            }
        }

        // 2) заменить лодку с сундуком на обычную лодку
        String id = idOf(e);
        String plain = id.replace("chest_boat", "boat").replace("chest_raft", "raft");
        EntityType<?> nt = null;
        for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) {
            if (String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(t)).equals(plain)) { nt = t; break; }
        }
        if (nt != null) {
            Entity nb = nt.create(sl, EntitySpawnReason.TRIGGERED);
            if (nb != null) {
                nb.setPos(x, y, z);
                nb.setYRot(e.getYRot());
                nb.setXRot(e.getXRot());
                nb.setDeltaMovement(e.getDeltaMovement());
                List<Entity> riders = new ArrayList<>(e.getPassengers());
                for (Entity p : riders) p.stopRiding();
                sl.addFreshEntity(nb);
                for (Entity p : riders) p.startRiding(nb);
                e.discard();
            }
        }

        // 3) поставить открытый сундук рядом
        boolean placed = false;
        if (c.boatPlaceChest) {
            BlockPos pos = BlockPos.containing(x, y + 0.2, z);
            for (int k = 0; k < 3 && !placed; k++) {
                BlockPos t = pos.above(k);
                if (sl.getBlockState(t).isAir()) {
                    sl.setBlock(t, Blocks.CHEST.defaultBlockState(), 3);
                    BlockEntity be = sl.getBlockEntity(t);
                    if (be instanceof ChestBlockEntity ch) {
                        int slot = 0;
                        List<ItemStack> left = new ArrayList<>();
                        for (ItemStack s : items) {
                            if (slot < ch.getContainerSize()) ch.setItem(slot++, s);
                            else left.add(s);
                        }
                        ch.setChanged();
                        items = left;
                        sl.blockEvent(t, Blocks.CHEST, 1, 1);
                        placed = true;
                    } else {
                        sl.removeBlock(t, false);
                    }
                }
            }
        }

        // 4) всё, что не поместилось, и сам сундук (если не поставили) — на землю
        if (!placed) items.add(new ItemStack(Items.CHEST));
        for (ItemStack s : items) {
            ItemEntity ie = new ItemEntity(sl, x, y + 0.6, z, s,
                    (r.nextDouble() - 0.5) * 0.2, 0.25, (r.nextDouble() - 0.5) * 0.2);
            sl.addFreshEntity(ie);
        }

        if (c.boatSound) sl.playSound(null, x, y, z, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 1f, 1f);
        if (c.boatParticles) sl.sendParticles(ParticleTypes.POOF, x, y + 0.5, z, 14, 0.3, 0.2, 0.3, 0.02);
    }
}
