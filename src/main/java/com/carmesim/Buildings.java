package com.carmesim;

import com.carmesim.entity.NpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import javax.annotation.Nullable;

/** Desenha o café e o prédio da CCG bloco a bloco (11 x 11). */
public final class Buildings {
    public static final int SIZE = 11;

    record Site(WorldGenLevel level, BlockPos origin, @Nullable BoundingBox clip) {
        BlockPos at(int x, int y, int z) { return origin.offset(x, y, z); }

        void set(int x, int y, int z, BlockState state) {
            BlockPos pos = at(x, y, z);
            if (clip == null || clip.isInside(pos)) level.setBlock(pos, state, 2);
        }

        void set(int x, int y, int z, Block block) { set(x, y, z, block.defaultBlockState()); }

        /** Ghoul habitante de ruína. role: 0 comum, 3 quimera, ou papel de Gang. */
        void ghoul(int x, int y, int z, int role, int rank) {
            BlockPos pos = at(x, y, z);
            if (clip != null && !clip.isInside(pos)) return;
            var mob = ModEntities.GHOUL.get().create(level.getLevel());
            if (mob == null) return;
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0F, 0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
            Gang gang = role >= Gang.MEMBER ? Gang.byIndex(role % 10) : null;
            mob.forceRank(Math.min(6, rank), role >= Gang.BOSS ? gang.boss : gang != null ? gang.member : role == 3 ? "Cobaia" : "Errante");
            mob.setRole(role);
            if (role == 3) mob.setKagune(Organ.byIndex(x), Organ.byIndex(x).partner(mob.getRandom()));
            if (role >= Gang.BOSS) {
                mob.setKagune(gang.first, gang.second);
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(140 + rank * 36);
                mob.setHealth(mob.getMaxHealth());
            }
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
        }

        void chest(int x, int y, int z) {
            BlockPos pos = at(x, y, z);
            if (clip != null && !clip.isInside(pos)) return;
            level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 2);
            net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.setLootTable(level,
                    net.minecraft.util.RandomSource.create(pos.asLong()), pos,
                    new net.minecraft.resources.ResourceLocation(Carmesim.ID, "chests/ruina"));
        }

        /** Morador da cidade. */
        void human(int x, int y, int z) {
            BlockPos pos = at(x, y, z);
            if (clip != null && !clip.isInside(pos)) return;
            // metade dos moradores: menos entidades, menos travamento
            if (((pos.getX() ^ pos.getZ()) & 3) != 0) return;
            var human = ModEntities.HUMAN.get().create(level.getLevel());
            if (human == null) return;
            human.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0F, 0F);
            human.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
            human.setPersistenceRequired();
            level.addFreshEntity(human);
        }

        void npc(int x, int y, int z, EntityType<NpcEntity> type) {
            BlockPos pos = at(x, y, z);
            if (clip != null && !clip.isInside(pos)) return;
            NpcEntity npc = type.create(level.getLevel());
            if (npc == null) return;
            npc.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 180F, 0F);
            npc.setPersistenceRequired();
            level.addFreshEntity(npc);
        }
    }

    public static void build(WorldGenLevel level, BlockPos origin, boolean ccg, @Nullable BoundingBox clip) {
        Site s = new Site(level, origin, clip);
        if (ccg) ccg(s);
        else cafe(s);
    }

    public static void hospital(WorldGenLevel level, BlockPos origin, @Nullable BoundingBox clip) {
        Site s = new Site(level, origin, clip);
        foundation(s);
        floor(s, 0, Blocks.SMOOTH_QUARTZ, Blocks.WHITE_CONCRETE, Blocks.QUARTZ_PILLAR);
        door(s);
        lamps(s, 3);
        // cruz vermelha sobre a porta
        for (int x = 4; x <= 6; x++) s.set(x, 6, 0, Blocks.RED_CONCRETE);
        s.set(5, 5, 0, Blocks.RED_CONCRETE);
        s.set(5, 7, 0, Blocks.RED_CONCRETE);
        BlockState bed = Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
        for (int x : new int[]{1, 3, 7, 9}) {
            s.set(x, 0, 8, bed.setValue(BedBlock.PART, BedPart.FOOT));
            s.set(x, 0, 9, bed.setValue(BedBlock.PART, BedPart.HEAD));
        }
        s.set(1, 0, 1, Blocks.CAULDRON);
        s.set(9, 0, 1, Blocks.BREWING_STAND);
        s.npc(5, 0, 6, ModEntities.DOCTOR.get());
    }

    /** Fundação, piso, paredes com janelas e teto de um andar. */
    private static void floor(Site s, int base, Block floor, Block wall, Block corner) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                boolean edgeX = x == 0 || x == SIZE - 1, edgeZ = z == 0 || z == SIZE - 1;
                s.set(x, base - 1, z, floor);
                for (int y = 0; y < 4; y++) {
                    Block b = Blocks.AIR;
                    if (edgeX && edgeZ) b = corner;
                    else if (edgeX || edgeZ) {
                        int along = edgeX ? z : x;
                        b = (y == 1 || y == 2) && along % 3 != 0 && along != 5 ? Blocks.GLASS : wall;
                    }
                    s.set(x, base + y, z, b);
                }
                s.set(x, base + 4, z, floor);
            }
        }
    }

    private static void foundation(Site s) {
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++)
                for (int y = -4; y < -1; y++) s.set(x, y, z, Blocks.COBBLESTONE);
    }

    private static void door(Site s) {
        s.set(5, 0, 0, Blocks.AIR);
        s.set(5, 1, 0, Blocks.AIR);
    }

    private static void lamps(Site s, int y) {
        BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        for (int x : new int[]{3, 7})
            for (int z : new int[]{3, 7}) s.set(x, y, z, lamp);
    }

    private static BlockState chair(Direction back) {
        return Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, back);
    }

    /** Café de esquina: tijolos, madeira escura, toldo, salão embaixo e refúgio em cima. */
    private static void cafe(Site s) {
        foundation(s);
        floor(s, 0, Blocks.DARK_OAK_PLANKS, Blocks.BRICKS, Blocks.STRIPPED_DARK_OAK_LOG);
        floor(s, 5, Blocks.DARK_OAK_PLANKS, Blocks.WHITE_TERRACOTTA, Blocks.STRIPPED_DARK_OAK_LOG);
        // vitrines largas na frente e porta
        for (int x : new int[]{1, 2, 3, 7, 8, 9})
            for (int y = 0; y < 3; y++) s.set(x, y, 0, y == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.GLASS);
        door(s);
        // toldo listrado sobre a calçada
        for (int x = 0; x < SIZE; x++) s.set(x, 3, -1, x % 2 == 0 ? Blocks.GREEN_WOOL : Blocks.WHITE_WOOL);
        // beiral do telhado
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++)
                if (x == 0 || z == 0 || x == SIZE - 1 || z == SIZE - 1) s.set(x, 10, z, Blocks.DARK_OAK_SLAB);
        lamps(s, 3);
        lamps(s, 8);
        // canteiros de café nas laterais
        var coffee = Carmesim.COFFEE_CROP.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_3, 3);
        for (int z = 2; z <= 8; z++) {
            for (int x : new int[]{-1, SIZE}) {
                s.set(x, -1, z, Blocks.FARMLAND);
                s.set(x, 0, z, coffee);
            }
        }
        // mesas com cadeiras
        for (int x : new int[]{2, 8}) {
            s.set(x, 0, 3, Blocks.SPRUCE_FENCE);
            s.set(x, 1, 3, Blocks.BROWN_CARPET);
            s.set(x, 0, 2, chair(Direction.NORTH));
            s.set(x, 0, 4, chair(Direction.SOUTH));
        }
        // balcão com banquetas e máquina de café
        for (int x = 2; x <= 7; x++) {
            s.set(x, 0, 6, Blocks.STRIPPED_SPRUCE_LOG);
            if (x % 2 == 0) s.set(x, 0, 5, chair(Direction.NORTH));
        }
        s.set(3, 1, 6, Blocks.FLOWER_POT);
        s.set(6, 1, 6, Blocks.BREWING_STAND);
        for (int x = 2; x <= 7; x++) {
            s.set(x, 0, 9, Blocks.BARREL);
            s.set(x, 2, 9, Blocks.BOOKSHELF);
        }
        s.set(1, 1, 5, Carmesim.CAFE_BOARD.get());
        // escada para o andar de cima
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        for (int y = 0; y <= 5; y++) s.set(9, y, 9, ladder);
        // refúgio: camas, sofá e o canto do mascareiro
        for (int x : new int[]{1, 3}) {
            BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
            s.set(x, 5, 8, bed.setValue(BedBlock.PART, BedPart.FOOT));
            s.set(x, 5, 9, bed.setValue(BedBlock.PART, BedPart.HEAD));
        }
        for (int z = 3; z <= 5; z++) s.set(1, 5, z, chair(Direction.WEST));
        for (int x = 7; x <= 9; x++) s.set(x, 5, 3, Blocks.DARK_OAK_SLAB);
        s.npc(5, 0, 8, ModEntities.WAITER.get());
    }

    private static void ccg(Site s) {
        foundation(s);
        floor(s, 0, Blocks.SMOOTH_STONE, Blocks.WHITE_CONCRETE, Blocks.POLISHED_ANDESITE);
        floor(s, 5, Blocks.SMOOTH_STONE, Blocks.WHITE_CONCRETE, Blocks.POLISHED_ANDESITE);
        floor(s, 10, Blocks.SMOOTH_QUARTZ, Blocks.LIGHT_GRAY_CONCRETE, Blocks.POLISHED_ANDESITE);
        door(s);
        lamps(s, 3);
        lamps(s, 8);
        lamps(s, 13);
        // escada até o segundo andar, apoiada na parede do fundo
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        for (int y = 0; y <= 10; y++) s.set(9, y, 9, ladder);
        // recepção
        for (int x = 3; x <= 7; x++) s.set(x, 0, 7, Blocks.SMOOTH_QUARTZ);
        // bonecos de treino no andar de cima
        for (int x : new int[]{2, 5, 8}) {
            s.set(x, 5, 3, Blocks.HAY_BLOCK);
            s.set(x, 6, 3, Blocks.HAY_BLOCK);
        }
        s.set(1, 1, 5, Carmesim.CCG_BOARD.get());
        s.npc(5, 0, 8, ModEntities.TRAINER.get());
        // laboratório no terceiro andar
        for (int x = 2; x <= 7; x++) s.set(x, 10, 7, Blocks.SMOOTH_QUARTZ);
        s.set(2, 11, 7, Blocks.BREWING_STAND);
        s.set(7, 11, 7, Blocks.END_ROD);
        s.set(1, 10, 2, Blocks.CAULDRON);
        s.set(1, 10, 4, Blocks.SMITHING_TABLE);
        for (int z = 2; z <= 4; z += 2) {
            s.set(9, 10, z, Blocks.IRON_BLOCK);
            s.set(9, 11, z, Blocks.RED_STAINED_GLASS);
        }
        s.npc(5, 10, 8, ModEntities.SCIENTIST.get());
    }
}
