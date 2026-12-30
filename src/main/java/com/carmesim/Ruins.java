package com.carmesim;

import com.carmesim.entity.GhoulEntity;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.*;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Galpões, prédios, metrô, laboratório e distritos em ruínas, habitados por ghouls e gangues. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Ruins {
    public static final int GALPAO = 18, PREDIO = 19, METRO = 20, LAB = 21, RUINA = 22, VIADUTO = 23;
    public static final String[] NAMES = {"galpao", "predio_abandonado", "metro", "laboratorio_rc", "distrito_ruinas"};
    public static final int DISTRICT = 5;

    public static int side(int type) { return type == 4 ? DISTRICT : 1; }

    public static List<Integer> layout(int type, net.minecraft.util.RandomSource random) {
        if (type < 4) return List.of(GALPAO + type);
        List<Integer> kinds = new ArrayList<>(List.of(GALPAO, GALPAO, METRO, LAB, VIADUTO, VIADUTO, VIADUTO));
        while (kinds.size() < DISTRICT * DISTRICT - 1) kinds.add(random.nextInt(3) == 0 ? PREDIO : RUINA);
        for (int i = kinds.size() - 1; i > 0; i--) Collections.swap(kinds, i, random.nextInt(i + 1));
        kinds.add(DISTRICT * DISTRICT / 2, PREDIO);
        return kinds;
    }

    /** Mesma semente por quarteirão: cada pedaço gerado sai igual. */
    static void build(Buildings.Site s, int kind) {
        Random r = new Random(s.origin().asLong() * 31 + kind);
        rubble(s, r);
        switch (kind) {
            case GALPAO -> warehouse(s, r);
            case PREDIO -> building(s, r, 4 + r.nextInt(2), 2, 13);
            case METRO -> subway(s, r);
            case LAB -> lab(s, r);
            case VIADUTO -> highway(s, r);
            default -> building(s, r, 1 + r.nextInt(3), 3 + r.nextInt(2), 11 + r.nextInt(2));
        }
    }

    private static Block pick(Random r, Block... blocks) { return blocks[r.nextInt(blocks.length)]; }

    private static void rubble(Buildings.Site s, Random r) {
        for (int x = 0; x < City.PLOT; x++) {
            for (int z = 0; z < City.PLOT; z++) {
                boolean road = x < 2 || z < 2;
                s.set(x, -1, z, road ? pick(r, Blocks.GRAY_CONCRETE, Blocks.GRAY_CONCRETE, Blocks.GRAY_CONCRETE_POWDER, Blocks.GRAVEL)
                        : pick(r, Blocks.COARSE_DIRT, Blocks.GRAVEL, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE));
                if (r.nextInt(26) == 0) s.set(x, 0, z, pick(r, Blocks.COBBLESTONE_SLAB, Blocks.STONE_BRICK_SLAB, Blocks.DEAD_BUSH));
            }
        }
    }

    private static void ladder(Buildings.Site s, int x, int z, int from, int to) {
        var state = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH);
        for (int y = from; y <= to; y++) {
            s.set(x, y, z + 1, Blocks.STONE_BRICKS);
            s.set(x, y, z, state);
        }
    }

    private static void building(Buildings.Site s, Random r, int floors, int a, int b) {
        Block wall = pick(r, Blocks.STONE_BRICKS, Blocks.BRICKS, Blocks.LIGHT_GRAY_CONCRETE, Blocks.TERRACOTTA);
        Gang gang = Gang.byIndex(r.nextInt(Gang.values().length));
        for (int f = 0; f < floors; f++) {
            int base = f * 4;
            double damage = 0.02 + 0.3 * f / floors; // quanto mais alto, mais destruído
            for (int x = a; x <= b; x++) {
                for (int z = a; z <= b; z++) {
                    boolean edge = x == a || x == b || z == a || z == b;
                    boolean collapsed = f == floors - 1 && x + z > a + b + 3 + r.nextInt(3);
                    for (int y = 0; y < 3; y++) {
                        if (!edge || collapsed || r.nextDouble() < damage) continue;
                        boolean window = y == 1 && (x + z) % 3 != 0;
                        s.set(x, base + y, z, window ? (r.nextInt(3) == 0 ? Blocks.GLASS_PANE : Blocks.AIR)
                                : r.nextInt(6) == 0 ? Blocks.CRACKED_STONE_BRICKS : wall);
                    }
                    if (!collapsed && (edge || r.nextDouble() > damage * 0.6)) s.set(x, base + 3, z, Blocks.SMOOTH_STONE);
                    if (!edge && r.nextInt(45) == 0) s.set(x, base, z, pick(r, Blocks.COBWEB, Blocks.BARREL, Blocks.COBBLESTONE, Blocks.BOOKSHELF));
                }
            }
            s.set(a + 1, base + 2, a + 1, Blocks.COBWEB);
            if (r.nextInt(2) == 0) s.chest(a + 1, base, b - 2);
        }
        for (int x : new int[]{(a + b) / 2, (a + b) / 2 + 1}) for (int y = 0; y < 3; y++) s.set(x, y, a, Blocks.AIR);
        ladder(s, b - 1, b - 2, 0, floors * 4 - 1);
        s.ghoul(a + 3, 0, a + 3, 0, 1 + r.nextInt(3));
        s.ghoul(b - 3, 0, a + 3, 0, r.nextInt(3));
        if (floors > 2) {
            s.ghoul(a + 3, 8, a + 3, Gang.MEMBER + gang.ordinal(), 2 + r.nextInt(2));
            s.ghoul(a + 4, 8, a + 4, Gang.MEMBER + gang.ordinal(), 1 + r.nextInt(3));
        }
        if (floors > 3 && r.nextInt(100) < 35) s.ghoul(a + 3, (floors - 1) * 4, a + 3, Gang.BOSS + gang.ordinal(), 4 + r.nextInt(3));
    }

    private static void warehouse(Buildings.Site s, Random r) {
        Block wall = pick(r, Blocks.BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.GRAY_TERRACOTTA);
        Gang gang = Gang.byIndex(r.nextInt(Gang.values().length));
        for (int x = 1; x <= 14; x++) {
            for (int z = 1; z <= 14; z++) {
                boolean edge = x == 1 || x == 14 || z == 1 || z == 14;
                boolean pillar = edge && (x % 4 == 1 || z % 4 == 1);
                for (int y = 0; y < 6; y++) {
                    if (edge && (pillar || r.nextInt(14) != 0)) {
                        s.set(x, y, z, pillar ? Blocks.STRIPPED_DARK_OAK_LOG : y == 4 && x % 2 == 0 ? Blocks.IRON_BARS : wall);
                    }
                }
                if (r.nextInt(10) != 0) s.set(x, 6, z, x % 4 == 1 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_OAK_SLAB);
                s.set(x, -1, z, Blocks.SMOOTH_STONE);
            }
        }
        for (int x = 6; x <= 9; x++) for (int y = 0; y < 4; y++) s.set(x, y, 1, Blocks.AIR);
        for (int[] c : new int[][]{{3, 4}, {3, 9}, {11, 5}, {11, 10}}) {
            int h = 1 + r.nextInt(3);
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) for (int y = 0; y < h - (dx + dz) / 2; y++) {
                s.set(c[0] + dx, y, c[1] + dz, pick(r, Blocks.BARREL, Blocks.SPRUCE_PLANKS, Blocks.HAY_BLOCK));
            }
        }
        for (int x : new int[]{5, 10}) {
            s.set(x, 5, 7, Blocks.CHAIN);
            s.set(x, 4, 7, Blocks.CHAIN);
            s.set(x, 3, 7, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        s.chest(12, 0, 12);
        s.chest(2, 0, 12);
        for (int i = 0; i < 3; i++) s.ghoul(5 + i * 2, 0, 10, Gang.MEMBER + gang.ordinal(), 1 + r.nextInt(3));
        if (r.nextInt(100) < 40) s.ghoul(8, 0, 12, Gang.BOSS + gang.ordinal(), 4 + r.nextInt(2));
    }

    private static void subway(Buildings.Site s, Random r) {
        for (int x = 2; x <= 13; x++) {
            for (int z = 2; z <= 13; z++) {
                boolean edge = x == 2 || x == 13 || z == 2 || z == 13;
                for (int y = -6; y <= -2; y++) s.set(x, y, z, edge ? Blocks.STONE_BRICKS : Blocks.AIR);
                s.set(x, -7, z, z >= 8 ? Blocks.GRAVEL : Blocks.POLISHED_ANDESITE);
                s.set(x, -1, z, Blocks.STONE_BRICKS);
                if (!edge && (z == 9 || z == 11)) s.set(x, -6, z, Blocks.RAIL);
            }
        }
        // vagão abandonado
        for (int x = 4; x <= 10; x++) {
            for (int y = -5; y <= -3; y++) {
                s.set(x, y, 12, y == -4 && x % 2 == 0 ? Blocks.GLASS_PANE : Blocks.WAXED_EXPOSED_COPPER);
            }
            s.set(x, -2, 11, Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB);
        }
        for (int x = 4; x <= 11; x += 7) s.set(x, -3, 4, Blocks.SOUL_LANTERN);
        ladder(s, 4, 4, -6, -1);
        s.set(4, -1, 4, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        for (int x = 3; x <= 6; x++) {
            s.set(x, 2, 6, Blocks.DARK_OAK_SLAB);
            if (x == 3 || x == 6) for (int y = 0; y < 2; y++) s.set(x, y, 6, Blocks.IRON_BARS);
        }
        s.chest(12, -6, 3);
        for (int i = 0; i < 4; i++) s.ghoul(5 + i * 2, -6, 6, Gang.MEMBER + Gang.RATOS.ordinal(), r.nextInt(4));
        if (r.nextInt(100) < 30) s.ghoul(11, -6, 7, Gang.BOSS + Gang.RATOS.ordinal(), 4 + r.nextInt(2));
    }

    private static void lab(Buildings.Site s, Random r) {
        for (int x = 2; x <= 13; x++) {
            for (int z = 2; z <= 13; z++) {
                boolean edge = x == 2 || x == 13 || z == 2 || z == 13;
                if (edge) for (int y = 0; y < 5; y++) if (r.nextInt(9) > 0) s.set(x, y, z, y == 2 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
                if (r.nextInt(6) > 0) s.set(x, 5, z, Blocks.SMOOTH_STONE_SLAB);
                s.set(x, -1, z, r.nextInt(12) == 0 ? Blocks.RED_CONCRETE_POWDER : Blocks.WHITE_CONCRETE);
            }
        }
        for (int y = 0; y < 3; y++) s.set(7, y, 2, Blocks.AIR);
        // tubos de contenção, alguns quebrados
        for (int x : new int[]{4, 8, 11}) {
            s.set(x, 0, 11, Blocks.IRON_BLOCK);
            boolean broken = r.nextInt(2) == 0;
            if (!broken) {
                s.set(x, 1, 11, Blocks.LIME_STAINED_GLASS);
                s.set(x, 2, 11, Blocks.LIME_STAINED_GLASS);
            }
            s.set(x, 3, 11, Blocks.IRON_BLOCK);
        }
        s.set(4, 0, 4, Blocks.BREWING_STAND);
        s.set(5, 0, 4, Blocks.CAULDRON);
        s.set(10, 3, 6, Blocks.REDSTONE_LAMP);
        s.chest(12, 0, 12);
        s.chest(3, 0, 12);
        for (int i = 0; i < 3; i++) s.ghoul(5 + i * 3, 0, 8, 3, 2 + r.nextInt(3)); // cobaias quimera
    }

    private static void highway(Buildings.Site s, Random r) {
        for (int x = 0; x < City.PLOT; x++) {
            for (int z = 5; z <= 10; z++) {
                if (r.nextInt(8) == 0 && x > 2 && x < 13) continue; // buracos
                s.set(x, 7, z, z == 7 && x % 4 < 2 ? Blocks.YELLOW_CONCRETE : Blocks.GRAY_CONCRETE);
                if (z == 5 || z == 10) if (r.nextInt(4) > 0) s.set(x, 8, z, Blocks.STONE_BRICK_WALL);
            }
        }
        for (int x : new int[]{3, 12}) for (int y = 0; y < 7; y++) for (int z = 7; z <= 8; z++) s.set(x, y, z, Blocks.STONE_BRICKS);
        Block car = pick(r, Blocks.RED_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.BROWN_TERRACOTTA);
        for (int x = 5; x <= 8; x++) {
            s.set(x, 8, 6, car);
            s.set(x, 8, 8, car);
            if (x == 6 || x == 7) for (int z = 6; z <= 8; z++) s.set(x, 9, z, Blocks.BLACK_STAINED_GLASS);
        }
        s.ghoul(8, 0, 12, 0, r.nextInt(3));
    }

    /** Chefe de ruína derrotado: prêmio extra. */
    @SubscribeEvent
    public static void bossReward(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof GhoulEntity g) || g.level().isClientSide || g.role() < Gang.BOSS) return;
        for (Organ organ : new Organ[]{g.organ(), g.organ2()}) {
            if (organ == null) continue;
            var stack = OrganDropItem.of(Carmesim.FRAGMENT.get(), organ);
            stack.setCount(5);
            g.spawnAtLocation(stack);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer p) {
            PlayerData.addMoney(p, 600);
            p.sendSystemMessage(Component.literal("Chefe derrotado: " + Gang.byIndex(g.role() - Gang.BOSS).boss + "! +600 ienes"));
        }
    }
}
