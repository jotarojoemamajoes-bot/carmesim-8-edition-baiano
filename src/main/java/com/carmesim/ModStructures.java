package com.carmesim;

import java.util.List;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.Optional;

public final class ModStructures {
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, Carmesim.ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, Carmesim.ID);

    public static final RegistryObject<StructureType<Building>> CAFE =
            TYPES.register("cafe", () -> () -> Building.CAFE_CODEC);
    public static final RegistryObject<StructureType<Building>> CCG =
            TYPES.register("ccg", () -> () -> Building.CCG_CODEC);
    public static final RegistryObject<StructureType<Town>> CITY =
            TYPES.register("cidade", () -> () -> Town.CODEC);
    public static final List<RegistryObject<StructureType<BigTown>>> BIG = java.util.stream.IntStream.range(0, 4)
            .mapToObj(i -> TYPES.register(Cities.NAMES[i], () -> (StructureType<BigTown>) () -> BigTown.codec(i))).toList();

    public static final List<RegistryObject<StructureType<Ruin>>> RUINS = java.util.stream.IntStream.range(0, Ruins.NAMES.length)
            .mapToObj(i -> TYPES.register(Ruins.NAMES[i], () -> (StructureType<Ruin>) () -> Ruin.codec(i))).toList();

    public static class Ruin extends Structure {
        private final int kind;
        Ruin(StructureSettings settings, int kind) {
            super(settings);
            this.kind = kind;
        }
        static Codec<Ruin> codec(int kind) { return Structure.simpleCodec(s -> new Ruin(s, kind)); }
        @Override
        protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
            int cx = ctx.chunkPos().getMinBlockX(), cz = ctx.chunkPos().getMinBlockZ();
            int y = ctx.chunkGenerator().getBaseHeight(cx + 8, cz + 8, Heightmap.Types.WORLD_SURFACE_WG,
                    ctx.heightAccessor(), ctx.randomState());
            if (y <= ctx.chunkGenerator().getSeaLevel()) return Optional.empty();
            return onTopOfChunkCenter(ctx, Heightmap.Types.WORLD_SURFACE_WG, builder -> {
                var kinds = Ruins.layout(kind, ctx.random());
                int side = Ruins.side(kind);
                for (int i = 0; i < kinds.size(); i++) {
                    builder.addPiece(new PlotPiece(kinds.get(i), new BlockPos(cx + (i % side - side / 2) * City.PLOT, y,
                            cz + (i / side - side / 2) * City.PLOT)));
                }
            });
        }
        @Override
        public StructureType<?> type() { return RUINS.get(kind).get(); }
    }

    public static boolean inCity(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var manager = level.structureManager();
        if (manager.getStructureWithPieceAt(pos, CITY_KEY).isValid()) return true;
        for (String name : Cities.NAMES) {
            var key = ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(Carmesim.ID, name));
            if (manager.getStructureWithPieceAt(pos, key).isValid()) return true;
        }
        return false;
    }
    public static final ResourceKey<Structure> CITY_KEY =
            ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(Carmesim.ID, "cidade"));
    public static final RegistryObject<StructurePieceType> PLOT =
            PIECES.register("quarteirao", () -> (StructurePieceType.ContextlessType) PlotPiece::new);
    public static final RegistryObject<StructurePieceType> PIECE =
            PIECES.register("building", () -> (StructurePieceType.ContextlessType) Piece::new);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    public static class Building extends Structure {
        static final Codec<Building> CAFE_CODEC = Structure.simpleCodec(s -> new Building(s, false));
        static final Codec<Building> CCG_CODEC = Structure.simpleCodec(s -> new Building(s, true));
        private final boolean ccg;

        Building(StructureSettings settings, boolean ccg) {
            super(settings);
            this.ccg = ccg;
        }

        @Override
        protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
            int x = ctx.chunkPos().getMinBlockX() + 2, z = ctx.chunkPos().getMinBlockZ() + 2;
            int y = ctx.chunkGenerator().getBaseHeight(x + 5, z + 5, Heightmap.Types.WORLD_SURFACE_WG,
                    ctx.heightAccessor(), ctx.randomState());
            return onTopOfChunkCenter(ctx, Heightmap.Types.WORLD_SURFACE_WG,
                    builder -> builder.addPiece(new Piece(ccg, new BlockPos(x, y, z))));
        }

        @Override
        public StructureType<?> type() {
            return ccg ? CCG.get() : CAFE.get();
        }
    }

    public static class Piece extends StructurePiece {
        private final boolean ccg;
        private final BlockPos origin;

        Piece(boolean ccg, BlockPos origin) {
            super(PIECE.get(), 0, new BoundingBox(origin.getX(), origin.getY() - 4, origin.getZ() - 1,
                    origin.getX() + Buildings.SIZE - 1, origin.getY() + 15, origin.getZ() + Buildings.SIZE - 1));
            this.ccg = ccg;
            this.origin = origin;
        }

        Piece(CompoundTag tag) {
            super(PIECE.get(), tag);
            this.ccg = tag.getBoolean("ccg");
            this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putBoolean("ccg", ccg);
            tag.putInt("ox", origin.getX());
            tag.putInt("oy", origin.getY());
            tag.putInt("oz", origin.getZ());
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
            Buildings.build(level, origin, ccg, box);
        }
    }

    public static class Town extends Structure {
        static final Codec<Town> CODEC = Structure.simpleCodec(Town::new);

        Town(StructureSettings settings) {
            super(settings);
        }

        @Override
        protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
            int cx = ctx.chunkPos().getMinBlockX(), cz = ctx.chunkPos().getMinBlockZ();
            int y = ctx.chunkGenerator().getBaseHeight(cx + 8, cz + 8, Heightmap.Types.WORLD_SURFACE_WG,
                    ctx.heightAccessor(), ctx.randomState());
            if (y <= ctx.chunkGenerator().getSeaLevel()) return Optional.empty();
            return onTopOfChunkCenter(ctx, Heightmap.Types.WORLD_SURFACE_WG, builder -> {
                var kinds = City.layout(ctx.random());
                for (int i = 0; i < City.SIDE * City.SIDE; i++) {
                    builder.addPiece(new PlotPiece(kinds.get(i),
                            new BlockPos(cx + (i % City.SIDE - 2) * City.PLOT, y, cz + (i / City.SIDE - 2) * City.PLOT)));
                }
            });
        }

        @Override
        public StructureType<?> type() {
            return CITY.get();
        }
    }

    public static class BigTown extends Structure {
        private final int theme;
        BigTown(StructureSettings settings, int theme) {
            super(settings);
            this.theme = theme;
        }
        static Codec<BigTown> codec(int theme) {
            return Structure.simpleCodec(s -> new BigTown(s, theme));
        }
        @Override
        protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
            int cx = ctx.chunkPos().getMinBlockX(), cz = ctx.chunkPos().getMinBlockZ();
            int y = ctx.chunkGenerator().getBaseHeight(cx + 8, cz + 8, Heightmap.Types.WORLD_SURFACE_WG,
                    ctx.heightAccessor(), ctx.randomState());
            if (y <= ctx.chunkGenerator().getSeaLevel()) return Optional.empty();
            return onTopOfChunkCenter(ctx, Heightmap.Types.WORLD_SURFACE_WG, builder -> {
                var kinds = Cities.layout(theme, ctx.random());
                for (int i = 0; i < Cities.SIDE * Cities.SIDE; i++) {
                    builder.addPiece(new PlotPiece(kinds.get(i), new BlockPos(cx + (i % Cities.SIDE - Cities.SIDE / 2) * City.PLOT, y,
                            cz + (i / Cities.SIDE - Cities.SIDE / 2) * City.PLOT)));
                }
            });
        }
        @Override
        public StructureType<?> type() {
            return BIG.get(theme).get();
        }
    }
    public static class PlotPiece extends StructurePiece {
        private final int kind;
        private final BlockPos origin;

        PlotPiece(int kind, BlockPos origin) {
            super(PLOT.get(), 0, new BoundingBox(origin.getX(), origin.getY() - 7, origin.getZ(),
                    origin.getX() + City.PLOT - 1, origin.getY() + 22, origin.getZ() + City.PLOT - 1));
            this.kind = kind;
            this.origin = origin;
        }

        PlotPiece(CompoundTag tag) {
            super(PLOT.get(), tag);
            this.kind = tag.getInt("kind");
            this.origin = new BlockPos(tag.getInt("ox"), tag.getInt("oy"), tag.getInt("oz"));
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putInt("kind", kind);
            tag.putInt("ox", origin.getX());
            tag.putInt("oy", origin.getY());
            tag.putInt("oz", origin.getZ());
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
            City.plot(level, origin, kind, box);
        }
    }
}
