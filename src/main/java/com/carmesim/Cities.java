package com.carmesim;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** As quatro cidades grandes (5 x 5 quarteirões). */
public final class Cities {
    public static final int SIDE = 7;
    public static final String[] NAMES = {"favela", "metropole", "noturno", "vila"};
    public static final int SHACK = 6, TOWER = 7, NEON = 8, FARM = 9, MARKET = 10;
    public static final int CENTER = 11, PARK = 15, SHOP = 16, APARTMENT = 17;

    /** theme: 0 favela (pobre), 1 metrópole, 2 distrito noturno, 3 vila rural. */
    public static List<Integer> layout(int theme, RandomSource random) {
        List<Integer> kinds = new ArrayList<>(switch (theme) {
            case 0 -> List.of(City.HIDEOUT, City.HIDEOUT, City.CAFE, MARKET);
            case 1 -> List.of(City.CCG, City.CCG, City.HOSPITAL, City.CAFE, City.HOUSE, City.HOUSE);
            case 2 -> List.of(City.CAFE, City.CAFE, City.HIDEOUT, City.HOSPITAL, MARKET, City.HOUSE);
            default -> List.of(City.HOSPITAL, City.CCG, MARKET, City.HOUSE, City.HOUSE, City.HOUSE);
        });
        int[] filler = switch (theme) {
            case 0 -> new int[]{SHACK, SHACK, SHACK, SHACK, MARKET, PARK};
            case 1 -> new int[]{TOWER, TOWER, APARTMENT, SHOP, PARK, TOWER};
            case 2 -> new int[]{NEON, NEON, SHOP, APARTMENT, NEON, MARKET};
            default -> new int[]{FARM, FARM, City.HOUSE, PARK, City.HOUSE, SHOP};
        };
        while (kinds.size() < SIDE * SIDE - 1) kinds.add(filler[random.nextInt(filler.length)]);
        for (int i = kinds.size() - 1; i > 0; i--) Collections.swap(kinds, i, random.nextInt(i + 1));
        kinds.add(SIDE * SIDE / 2, CENTER + theme);
        return kinds;
    }

    static void build(Buildings.Site s, int kind) {
        BlockPos o = s.origin();
        int style = Math.floorMod(o.getX() / City.PLOT + o.getZ() / City.PLOT * 3, 3);
        switch (kind) {
            case SHACK -> shacks(s, style);
            case TOWER -> tower(s, style);
            case NEON -> neon(s, style);
            case FARM -> farm(s, style);
            case MARKET -> market(s);
            case PARK -> park(s, style);
            case SHOP -> shop(s, style);
            case APARTMENT -> apartment(s, style);
            default -> {
                center(s, 4 + kind - CENTER);
                s.human(3, 0, 8);
            }
        }
    }

    /** Casca retangular oca com porta na frente (z menor). */
    private static void room(Buildings.Site s, int x1, int z1, int x2, int z2, int h, Block wall, Block roof) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                boolean edge = x == x1 || x == x2 || z == z1 || z == z2;
                for (int y = 0; y < h; y++) if (edge) s.set(x, y, z, wall);
                s.set(x, h, z, roof);
            }
        }
        int door = (x1 + x2) / 2;
        s.set(door, 0, z1, Blocks.AIR);
        s.set(door, 1, z1, Blocks.AIR);
    }

    private static void shacks(Buildings.Site s, int style) {
        Block[] walls = {Blocks.OAK_PLANKS, Blocks.BROWN_TERRACOTTA, Blocks.COBBLESTONE};
        for (int x = 0; x < City.PLOT; x++)
            for (int z = 0; z < City.PLOT; z++) s.set(x, -1, z, (x * 7 + z * 3) % 5 == 0 ? Blocks.GRAVEL : Blocks.COARSE_DIRT);
        room(s, 3, 3, 7, 7, 3, walls[style], Blocks.SPRUCE_SLAB);
        room(s, 9, 8, 13, 12, 3, walls[(style + 1) % 3], Blocks.STONE_SLAB);
        room(s, 3, 10, 6, 13, 3, walls[(style + 2) % 3], Blocks.SPRUCE_SLAB);
        s.set(8, 0, 4, Blocks.CAMPFIRE);
        s.set(11, 0, 4, Blocks.BARREL);
        s.set(12, 0, 4, Blocks.COBWEB);
        s.set(5, 2, 6, Blocks.LANTERN);
        s.human(5, 0, 5);
        s.human(11, 0, 10);
    }

    private static void tower(Buildings.Site s, int style) {
        Block[] walls = {Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.CYAN_TERRACOTTA};
        int floors = 3 + style;
        for (int f = 0; f < floors; f++) {
            for (int x = 3; x <= 12; x++) {
                for (int z = 3; z <= 12; z++) {
                    boolean edge = x == 3 || x == 12 || z == 3 || z == 12;
                    for (int y = 0; y < 3; y++) {
                        if (edge) s.set(x, f * 4 + y, z, y == 1 && (x + z) % 3 != 0 ? Blocks.LIGHT_BLUE_STAINED_GLASS : walls[style]);
                    }
                    s.set(x, f * 4 + 3, z, Blocks.SMOOTH_STONE);
                }
            }
            s.set(8, f * 4 + 2, 8, Blocks.SEA_LANTERN);
        }
        var ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, net.minecraft.core.Direction.NORTH);
        for (int y = 0; y < floors * 4; y++) s.set(11, y, 11, ladder);
        s.set(7, 0, 3, Blocks.AIR);
        s.set(7, 1, 3, Blocks.AIR);
        s.human(6, 0, 7);
    }

    private static void neon(Buildings.Site s, int style) {
        Block[] glow = {Blocks.MAGENTA_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS};
        room(s, 3, 4, 12, 12, 6, Blocks.BLACK_CONCRETE, Blocks.POLISHED_BLACKSTONE);
        for (int x = 3; x <= 12; x++) {
            s.set(x, 3, 3, glow[style]);
            s.set(x, 6, 4, Blocks.SEA_LANTERN);
        }
        for (int x = 5; x <= 10; x++) s.set(x, 0, 9, Blocks.DARK_OAK_SLAB);
        s.set(5, 3, 8, Blocks.SHROOMLIGHT);
        s.set(10, 3, 8, Blocks.SHROOMLIGHT);
        s.human(6, 0, 7);
        s.human(9, 0, 10);
    }

    private static void farm(Buildings.Site s, int style) {
        for (int x = 0; x < City.PLOT; x++)
            for (int z = 0; z < City.PLOT; z++) s.set(x, -1, z, x < 1 || z < 1 ? Blocks.DIRT_PATH : Blocks.GRASS_BLOCK);
        room(s, 3, 3, 8, 8, 4, style == 0 ? Blocks.SPRUCE_PLANKS : Blocks.OAK_PLANKS, Blocks.DARK_OAK_PLANKS);
        for (int x = 10; x <= 13; x++) {
            for (int z = 3; z <= 13; z++) {
                if (x == 12) s.set(x, -1, z, Blocks.WATER);
                else {
                    s.set(x, -1, z, Blocks.FARMLAND);
                    s.set(x, 0, z, (style == 1 ? Carmesim.COFFEE_CROP.get() : Blocks.WHEAT).defaultBlockState());
                }
            }
        }
        s.set(5, 0, 12, Blocks.HAY_BLOCK);
        s.set(6, 0, 12, Blocks.HAY_BLOCK);
        s.set(5, 3, 5, Blocks.LANTERN);
        s.human(5, 0, 5);
    }

    private static void market(Buildings.Site s) {
        Block[] wool = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL, Blocks.GREEN_WOOL};
        int i = 0;
        for (int x : new int[]{3, 9}) {
            for (int z : new int[]{3, 9}) {
                for (int dx = 0; dx <= 3; dx++) {
                    for (int dz = 0; dz <= 3; dz++) s.set(x + dx, 3, z + dz, wool[(i + dx) % 4]);
                    s.set(x + dx, 0, z + 1, Blocks.BARREL);
                }
                for (int y = 0; y < 3; y++) {
                    s.set(x, y, z, Blocks.OAK_FENCE);
                    s.set(x + 3, y, z + 3, Blocks.OAK_FENCE);
                }
                i++;
            }
        }
        s.npc(8, 0, 8, ModEntities.MERCHANT.get());
        s.human(7, 0, 3);
    }

    private static void fill(Buildings.Site s, int x1, int y1, int z1, int x2, int y2, int z2, Block b) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++) s.set(x, y, z, b);
    }

    private static void tree(Buildings.Site s, int x, int z, Block log, Block leaves) {
        var leaf = leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                for (int y = 3; y <= 5; y++)
                    if (Math.abs(dx) + Math.abs(dz) + (y - 3) < 4) s.set(x + dx, y, z + dz, leaf);
        fill(s, x, 0, z, x, 4, z, log);
    }

    private static void park(Buildings.Site s, int style) {
        fill(s, 3, -1, 3, 12, -1, 12, Blocks.GRASS_BLOCK);
        Block log = style == 1 ? Blocks.CHERRY_LOG : style == 2 ? Blocks.BIRCH_LOG : Blocks.OAK_LOG;
        Block leaves = style == 1 ? Blocks.CHERRY_LEAVES : style == 2 ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES;
        tree(s, 5, 5, log, leaves);
        tree(s, 10, 10, log, leaves);
        if (style != 0) tree(s, 10, 4, log, leaves);
        fill(s, 4, 0, 10, 6, 0, 10, Blocks.OAK_SLAB);
        s.set(8, 0, 8, Blocks.LANTERN);
    }

    private static void shop(Buildings.Site s, int style) {
        Block[] walls = {Blocks.YELLOW_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.LIME_TERRACOTTA};
        Block[] awning = {Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.GREEN_WOOL};
        room(s, 3, 5, 12, 11, 4, walls[style], Blocks.SMOOTH_STONE_SLAB);
        for (int x = 4; x <= 11; x++) {
            s.set(x, 3, 4, x % 2 == 0 ? awning[style] : Blocks.WHITE_WOOL);
            if (x < 7 || x > 8) s.set(x, 1, 5, Blocks.GLASS);
        }
        fill(s, 4, 0, 10, 11, 1, 10, style == 0 ? Blocks.BOOKSHELF : Blocks.BARREL);
        fill(s, 5, 0, 8, 7, 0, 8, Blocks.SMOOTH_STONE);
        s.set(8, 3, 8, Blocks.SEA_LANTERN);
        s.human(6, 0, 9);
    }

    private static void apartment(Buildings.Site s, int style) {
        Block[] walls = {Blocks.TERRACOTTA, Blocks.STONE_BRICKS, Blocks.SANDSTONE};
        int floors = 2 + style;
        for (int f = 0; f < floors; f++) {
            room(s, 4, 4, 11, 11, f * 4 + 3, walls[style], Blocks.SPRUCE_PLANKS);
            for (int i = 6; i <= 9; i += 3) {
                s.set(i, f * 4 + 1, 4, Blocks.GLASS);
                s.set(i, f * 4 + 1, 11, Blocks.GLASS);
            }
            fill(s, 3, f * 4 + 3, 3, 12, f * 4 + 3, 3, Blocks.SPRUCE_SLAB);
        }
        var ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, net.minecraft.core.Direction.NORTH);
        for (int y = 0; y < floors * 4 - 1; y++) s.set(10, y, 10, ladder);
        s.human(6, 0, 8);
    }

    /** Centros: 0 bosque, 1 monumento, 2 coreto, 3 feira; 4 campinho, 5 torre-marco, 6 palco, 7 capela. */
    static void center(Buildings.Site s, int type) {
        switch (type) {
            case 0 -> park(s, 1);
            case 1 -> {
                fill(s, 5, 0, 5, 10, 0, 10, Blocks.POLISHED_ANDESITE);
                fill(s, 7, 1, 7, 8, 7, 8, Blocks.CHISELED_STONE_BRICKS);
                fill(s, 7, 8, 7, 8, 8, 8, Blocks.GOLD_BLOCK);
            }
            case 2 -> {
                fill(s, 4, 0, 4, 11, 0, 11, Blocks.SPRUCE_SLAB);
                for (int x : new int[]{4, 11}) for (int z : new int[]{4, 11}) fill(s, x, 0, z, x, 3, z, Blocks.SPRUCE_FENCE);
                fill(s, 4, 4, 4, 11, 4, 11, Blocks.DARK_OAK_SLAB);
                s.set(8, 3, 8, Blocks.GLOWSTONE);
            }
            case 3 -> market(s);
            case 4 -> {
                fill(s, 2, -1, 2, 13, -1, 13, Blocks.GREEN_CONCRETE);
                fill(s, 2, -1, 7, 13, -1, 7, Blocks.WHITE_CONCRETE);
                for (int z : new int[]{3, 12}) {
                    fill(s, 5, 2, z, 10, 2, z, Blocks.IRON_BLOCK);
                    fill(s, 5, 0, z, 5, 1, z, Blocks.IRON_BLOCK);
                    fill(s, 10, 0, z, 10, 1, z, Blocks.IRON_BLOCK);
                }
            }
            case 5 -> {
                for (int y = 0; y < 20; y++) {
                    int r = y < 6 ? 3 : y < 14 ? 2 : 1;
                    fill(s, 8 - r, y, 8 - r, 7 + r, y, 7 + r, y % 4 == 3 ? Blocks.SEA_LANTERN : Blocks.QUARTZ_BLOCK);
                }
                fill(s, 8, 20, 8, 8, 21, 8, Blocks.LIGHTNING_ROD);
            }
            case 6 -> {
                fill(s, 3, 0, 8, 12, 0, 12, Blocks.BLACK_CONCRETE);
                fill(s, 3, 1, 12, 12, 5, 12, Blocks.PURPLE_STAINED_GLASS);
                fill(s, 3, 6, 9, 12, 6, 9, Blocks.IRON_BARS);
                for (int x = 4; x <= 11; x += 3) s.set(x, 5, 9, Blocks.SHROOMLIGHT);
                fill(s, 4, 0, 4, 11, 0, 4, Blocks.OAK_SLAB);
            }
            default -> {
                room(s, 4, 5, 11, 12, 5, Blocks.WHITE_CONCRETE, Blocks.DARK_OAK_PLANKS);
                fill(s, 6, 6, 5, 9, 9, 8, Blocks.WHITE_CONCRETE);
                fill(s, 6, 10, 5, 9, 10, 8, Blocks.DARK_OAK_PLANKS);
                s.set(7, 8, 5, Blocks.BELL);
                for (int z = 7; z <= 9; z += 2) {
                    fill(s, 5, 0, z, 6, 0, z, Blocks.OAK_SLAB);
                    fill(s, 9, 0, z, 10, 0, z, Blocks.OAK_SLAB);
                }
                s.set(8, 4, 10, Blocks.GLOWSTONE);
            }
        }
    }

    /** Constrói a cidade inteira (comando). */
    public static void place(WorldGenLevel level, BlockPos corner, int theme, RandomSource random, @Nullable BoundingBox clip) {
        var kinds = layout(theme, random);
        for (int i = 0; i < SIDE * SIDE; i++) {
            City.plot(level, corner.offset(i % SIDE * City.PLOT, 0, i / SIDE * City.PLOT), kinds.get(i), clip);
        }
    }
}
