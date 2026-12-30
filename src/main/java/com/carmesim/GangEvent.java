package com.carmesim;

import com.carmesim.entity.CarmesimMob;
import com.carmesim.entity.CcgEntity;
import com.carmesim.entity.GhoulEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

/** Gangue dos Ternos Brancos (emboscada, cativeiro e fuga) e o Inspetor Veiga. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class GangEvent {
    private static final int NONE = 0, WAVE = 1, BOSS = 2, TORTURE = 3, OFFER = 4, FIGHT = 5, ESCAPE = 6,
            INVITE = 7, HUNT = 8, VEIGA = 9;
    private static final Map<UUID, List<CarmesimMob>> MOBS = new HashMap<>();

    private static CompoundTag tag(ServerPlayer p) { return PlayerData.tag(p); }
    private static int state(ServerPlayer p) { return tag(p).getInt("gang"); }

    private static void state(ServerPlayer p, int s) {
        tag(p).putInt("gang", s);
        tag(p).putInt("gangTime", 0);
    }

    private static List<CarmesimMob> mobs(ServerPlayer p) { return MOBS.computeIfAbsent(p.getUUID(), k -> new ArrayList<>()); }

    private static boolean ghoul(ServerPlayer p) { return PlayerData.race(p) == Race.VORAX; }

    private static boolean strongCcg(ServerPlayer p) {
        return PlayerData.ccg(p) == PlayerData.MEMBER && PlayerData.rank(p).ordinal() >= Rank.S.ordinal();
    }

    private static void say(ServerPlayer p, String text) { p.sendSystemMessage(Component.literal(text)); }

    private static void button(ServerPlayer p, String text, String command) {
        p.sendSystemMessage(Component.literal(text).withStyle(s -> s.withColor(ChatFormatting.GOLD)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))));
    }

    private static String name(int role) {
        if (role >= Gang.BOSS) return Gang.byIndex(role - Gang.BOSS).boss;
        if (role >= Gang.MEMBER) return Gang.byIndex(role - Gang.MEMBER).member;
        return role == 2 ? "Inspetor Veiga" : "Quimera";
    }

    private static Gang gang(ServerPlayer p) { return Gang.byIndex(tag(p).getInt("gangId")); }
    private static int member(ServerPlayer p) { return Gang.MEMBER + gang(p).ordinal(); }
    private static int boss(ServerPlayer p) { return Gang.BOSS + gang(p).ordinal(); }
    private static int ally(ServerPlayer p) { return tag(p).getBoolean("ternos") ? 1 : tag(p).getInt("ally"); }

    /** Cria um mob perto de um ponto; 2 = Veiga, 3 = quimera, ou papéis de Gang. */
    private static <T extends CarmesimMob> T spawn(ServerPlayer p, EntityType<T> type, BlockPos pos, int role, int rank) {
        ServerLevel level = p.serverLevel();
        T mob = type.create(level);
        if (mob == null) return null;
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0F, 0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        mob.forceRank(rank, name(role));
        mob.setRole(role);
        if (role >= Gang.BOSS || role == 3) {
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(role >= Gang.BOSS ? 140 + rank * 36 : 100 + rank * 28);
            mob.setHealth(mob.getMaxHealth());
        }
        if (role >= Gang.BOSS && mob instanceof GhoulEntity g) g.setKagune(Gang.byIndex(role - Gang.BOSS).first, Gang.byIndex(role - Gang.BOSS).second);
        if (role == 3 && mob instanceof GhoulEntity g) g.setKagune(Organ.CHICOTE, Organ.ESPINHOS);
        if (role == 2) {
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(120 + rank * 34);
            mob.setHealth(mob.getMaxHealth());
            mob.setItemSlot(EquipmentSlot.MAINHAND, QuinqueItem.create(Organ.LAMINA, null, 5));
            mob.setItemSlot(EquipmentSlot.OFFHAND, QuinqueItem.create(Organ.ESPINHOS, null, 5));
            mob.setDropChance(EquipmentSlot.MAINHAND, 0F);
            mob.setDropChance(EquipmentSlot.OFFHAND, 0F);
        }
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        mobs(p).add(mob);
        return mob;
    }

    private static <T extends CarmesimMob> void around(ServerPlayer p, EntityType<T> type, int role, int rank) {
        for (int i = 0; i < 20; i++) {
            T mob = Spawner.spawnAround(p.serverLevel(), p.blockPosition(), type, 6, 16, 6);
            if (mob != null) {
                mobs(p).add(mob);
                mob.forceRank(rank, name(role));
                mob.setRole(role);
                mob.setPersistenceRequired();
                if (role < Gang.MEMBER || role >= Gang.BOSS) {
                    // chefes: recria no mesmo lugar já equipado
                    BlockPos pos = mob.blockPosition();
                    mobs(p).remove(mob);
                    mob.discard();
                    spawn(p, type, pos, role, rank);
                }
                return;
            }
        }
        spawn(p, type, p.blockPosition().offset(3, 0, 0), role, rank);
    }

    private static void clear(ServerPlayer p) {
        mobs(p).forEach(m -> { if (m.isAlive()) m.discard(); });
        mobs(p).clear();
        state(p, NONE);
    }

    private static boolean busy(ServerPlayer p) {
        return state(p) != NONE || p.level().dimension() != Level.OVERWORLD || p.level().getDifficulty() == Difficulty.PEACEFUL;
    }

    public static int startGang(ServerPlayer p) {
        int pick = p.getRandom().nextInt(Gang.values().length);
        if (pick == ally(p) - 1) pick = (pick + 1) % Gang.values().length;
        return startGang(p, Gang.byIndex(pick));
    }

    public static int startGang(ServerPlayer p, Gang chosen) {
        if (busy(p) || PlayerData.race(p) == Race.NENHUMA || ally(p) == chosen.ordinal() + 1) return 0;
        tag(p).putInt("gangId", chosen.ordinal());
        int mine = PlayerData.rank(p).ordinal();
        for (int i = 0; i < 4; i++) {
            int rank = Math.max(0, Math.min(6, mine - 1 + p.getRandom().nextInt(3)));
            around(p, ModEntities.GHOUL.get(), member(p), rank);
        }
        state(p, WAVE);
        say(p, "A gangue " + gang(p).label + " cercou você!");
        return 1;
    }

    /** À noite, um trio de alguma gangue pode aparecer rondando. */
    private static void patrol(ServerPlayer p) {
        if (p.level().isDay() || p.getRandom().nextInt(8) != 0 || busy(p)) return;
        Gang gang = Gang.byIndex(p.getRandom().nextInt(Gang.values().length));
        int mine = PlayerData.rank(p).ordinal();
        for (int i = 0; i < 3; i++) {
            var mob = Spawner.spawnAround(p.serverLevel(), p.blockPosition(), ModEntities.GHOUL.get(), 24, 40, 6);
            if (mob == null) continue;
            mob.forceRank(Math.max(0, mine - p.getRandom().nextInt(2)), gang.member);
            mob.setRole(Gang.MEMBER + gang.ordinal());
        }
    }

    public static int startVeiga(ServerPlayer p) {
        if (busy(p)) return 0;
        if (ghoul(p)) {
            around(p, ModEntities.CCG.get(), 2, 5);
            state(p, HUNT);
            say(p, "<Inspetor Veiga> Encontrei você, ghoul.");
        } else if (PlayerData.ccg(p) == PlayerData.MEMBER) {
            around(p, ModEntities.CCG.get(), 2, 5);
            state(p, INVITE);
            say(p, "<Inspetor Veiga> Há um ghoul com duas kagunes à solta. Vem comigo eliminá-lo?");
            button(p, "[Aceitar a caçada]", "/carmesim veiga");
        } else return 0;
        return 1;
    }

    public static int accept(ServerPlayer p) {
        if (state(p) != INVITE) return 0;
        around(p, ModEntities.GHOUL.get(), 3, 5);
        state(p, VEIGA);
        say(p, "<Inspetor Veiga> Ali está. Não baixe a guarda.");
        return 1;
    }

    /** Resposta ao convite da gangue (só ghouls). */
    public static int answer(ServerPlayer p, boolean join) {
        if (state(p) != OFFER) return 0;
        if (join) {
            tag(p).putBoolean("ternos", false);
            tag(p).putInt("ally", gang(p).ordinal() + 1);
            goHome(p);
            PlayerData.addMoney(p, 500);
            say(p, "Você agora é dos " + gang(p).label + ". Eles não vão mais atacar você. +500 ienes");
        } else {
            fight(p);
        }
        return 1;
    }

    // ---------- base dos Ternos Brancos ----------
    private static BlockPos base(ServerPlayer p) { return BlockPos.of(tag(p).getLong("base")); }

    /** Prédio de 4 andares (13 x 13) no céu, para não estragar o mapa. */
    private static void buildBase(ServerLevel level, BlockPos o) {
        for (int y = 0; y <= 20; y++) {
            for (int x = 0; x <= 12; x++) {
                for (int z = 0; z <= 12; z++) {
                    boolean edge = x == 0 || x == 12 || z == 0 || z == 12;
                    var block = y % 5 == 0 ? Blocks.POLISHED_DEEPSLATE : edge ? Blocks.WHITE_CONCRETE : Blocks.AIR;
                    if (y % 5 == 3 && !edge && x % 4 == 2 && z % 4 == 2) block = Blocks.AIR;
                    level.setBlock(o.offset(x, y, z), block.defaultBlockState(), 2);
                }
            }
        }
        for (int floor = 0; floor < 4; floor++) {
            for (int x : new int[]{1, 11}) {
                level.setBlock(o.offset(x, floor * 5 + 1, 1), Blocks.LANTERN.defaultBlockState(), 2);
                level.setBlock(o.offset(x, floor * 5 + 1, 11), Blocks.LANTERN.defaultBlockState(), 2);
            }
        }
        // cela no último andar
        for (int y = 16; y <= 19; y++) {
            for (int i = 0; i <= 3; i++) {
                level.setBlock(o.offset(9 + i % 4, y, 8), Blocks.IRON_BARS.defaultBlockState(), 2);
                level.setBlock(o.offset(8, y, 8 + i), Blocks.IRON_BARS.defaultBlockState(), 2);
            }
        }
        // porta de saída no térreo
        for (int y = 1; y <= 2; y++) level.setBlock(o.offset(6, y, 0), Blocks.CRIMSON_PLANKS.defaultBlockState(), 2);
    }

    private static void capture(ServerPlayer p) {
        clear(p);
        BlockPos home = p.blockPosition();
        BlockPos o = new BlockPos(home.getX() - 6, 220, home.getZ() - 6);
        tag(p).putLong("home", home.asLong());
        tag(p).putLong("base", o.asLong());
        buildBase(p.serverLevel(), o);
        p.teleportTo(o.getX() + 10.5, o.getY() + 16, o.getZ() + 10.5);
        p.setHealth(Math.max(6F, p.getMaxHealth() / 2));
        PlayerData.tag(p).putBoolean("active", false);
        Kakuja.reset(p);
        state(p, TORTURE);
        say(p, "Você apagou... e acordou numa cela da gangue " + gang(p).label + ".");
    }

    private static void fight(ServerPlayer p) {
        BlockPos o = base(p);
        for (int y = 16; y <= 19; y++) {
            for (int i = 0; i <= 3; i++) {
                p.serverLevel().setBlock(o.offset(9 + i, y, 8), Blocks.AIR.defaultBlockState(), 2);
                p.serverLevel().setBlock(o.offset(8, y, 8 + i), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        p.removeAllEffects();
        p.setHealth(p.getMaxHealth());
        PlayerData.setEnergy(p, PlayerData.MAX_ENERGY);
        spawn(p, ModEntities.GHOUL.get(), o.offset(4, 16, 4), boss(p), Math.min(6, PlayerData.rank(p).ordinal() + 1));
        state(p, FIGHT);
        say(p, "<" + gang(p).boss + "> Quer sair? Vai ter que passar por mim.");
    }

    /** Carrasco caiu: abre as escadas e enche os andares. */
    private static void openStairs(ServerPlayer p) {
        BlockPos o = base(p);
        var ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, net.minecraft.core.Direction.EAST);
        for (int y = 1; y <= 15; y++) p.serverLevel().setBlock(o.offset(1, y, 6), ladder, 2);
        for (int y = 1; y <= 15; y++) p.serverLevel().setBlock(o.offset(0, y, 6), Blocks.WHITE_CONCRETE.defaultBlockState(), 2);
        for (int floor = 0; floor < 3; floor++) {
            for (int i = 0; i < 3; i++) {
                spawn(p, ModEntities.GHOUL.get(), o.offset(4 + i * 2, floor * 5 + 1, 4 + i), member(p),
                        Math.max(0, PlayerData.rank(p).ordinal() - 1));
            }
        }
        state(p, ESCAPE);
        say(p, "O caminho abriu. Desça e chegue à porta vermelha no térreo!");
    }

    private static void goHome(ServerPlayer p) {
        BlockPos home = BlockPos.of(tag(p).getLong("home"));
        clear(p);
        p.removeAllEffects();
        p.fallDistance = 0;
        p.teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)
                || p.tickCount % 20 != 0 || !p.isAlive() || PlayerData.race(p) == Race.NENHUMA) return;
        int state = state(p);
        if (state == NONE) {
            if (p.tickCount % 2400 == 0 && !p.isCreative() && !p.isSpectator()) patrol(p);
            // chance rara a cada minuto, com pausa de um dia entre eventos
            long now = p.level().getGameTime();
            if (p.tickCount % 1200 != 0 || p.isCreative() || p.isSpectator() || Math.abs(now - tag(p).getLong("lastGang")) < 24000) return;
            int roll = p.getRandom().nextInt(30);
            if (roll == 0 && startGang(p) == 1 || roll == 1 && startVeiga(p) == 1) tag(p).putLong("lastGang", now);
            return;
        }
        int time = tag(p).getInt("gangTime") + 1;
        tag(p).putInt("gangTime", time);
        List<CarmesimMob> list = mobs(p);
        boolean dead = list.stream().allMatch(m -> m.isDeadOrDying());
        // os inimigos não perdem o alvo
        if (state == WAVE || state == BOSS || state == FIGHT || state == HUNT) {
            list.stream().filter(m -> m.isAlive() && m.getTarget() == null && m.distanceTo(p) < 40).forEach(m -> m.setTarget(p));
        }
        switch (state) {
            case WAVE -> {
                if (dead) {
                    list.clear();
                    around(p, ModEntities.GHOUL.get(), boss(p), Math.min(6, PlayerData.rank(p).ordinal() + 1));
                    state(p, BOSS);
                    say(p, "<" + gang(p).boss + "> Acabou com meu pessoal? Agora é comigo.");
                } else if (time > 300) clear(p);
            }
            case BOSS, HUNT -> {
                if (dead) reward(p, state == BOSS ? 1200 : 900);
                else if (time > 300) clear(p);
            }
            case TORTURE -> {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
                PlayerData.setEnergy(p, PlayerData.energy(p) - 10);
                if (time % 3 == 0) {
                    p.setHealth(Math.max(4F, p.getHealth() - 1F));
                    say(p, "<" + gang(p).boss + "> Vamos ver quanto você aguenta.");
                }
                if (time >= 12) {
                    if (ghoul(p)) {
                        state(p, OFFER);
                        say(p, "<" + gang(p).boss + "> Você é um de nós. Entre para a gangue, ou fique aqui.");
                        button(p, "[Entrar para " + gang(p).label + "]", "/carmesim gangue entrar");
                        button(p, "[Recusar]", "/carmesim gangue recusar");
                    } else fight(p);
                }
            }
            case OFFER -> { if (time > 40) fight(p); }
            case FIGHT -> { if (dead) { list.clear(); openStairs(p); } }
            case ESCAPE -> {
                BlockPos o = base(p);
                if (p.blockPosition().distManhattan(o.offset(6, 1, 1)) <= 2) {
                    goHome(p);
                    reward(p, 1500);
                    say(p, "Você escapou!");
                }
            }
            case INVITE -> { if (time > 60) clear(p); }
            case VEIGA -> {
                CarmesimMob prey = list.stream().filter(m -> m instanceof GhoulEntity && m.isAlive()).findFirst().orElse(null);
                if (prey == null) {
                    reward(p, 1500);
                    say(p, "<Inspetor Veiga> Bom trabalho.");
                } else {
                    list.stream().filter(m -> m instanceof CcgEntity && m.getTarget() == null).forEach(m -> m.setTarget(prey));
                    if (time > 600) clear(p);
                }
            }
        }
    }

    private static void reward(ServerPlayer p, int money) {
        clear(p);
        PlayerData.addMoney(p, money);
        PlayerData.addXp(p, money / 5);
        say(p, "Evento vencido! +" + money + " ienes");
    }

    /** Derrotado pelos Ternos: capturado em vez de morrer (menos agentes fortes). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        int state = state(p);
        if ((state == WAVE || state == BOSS) && !strongCcg(p)
                && event.getSource().getEntity() instanceof CarmesimMob m && mobs(p).contains(m)) {
            event.setCanceled(true);
            p.setHealth(6F);
            capture(p);
        } else if (state != NONE) {
            clear(p);
        }
    }

    @SubscribeEvent
    public static void target(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof GhoulEntity g && g.role() >= Gang.MEMBER && event.getNewTarget() instanceof ServerPlayer p
                && ally(p) == g.role() % 10 + 1) event.setCanceled(true);
    }

    /** Sair no meio do evento devolve o jogador ao lugar de origem. */
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || state(p) == NONE) return;
        int state = state(p);
        if (state >= TORTURE && state <= ESCAPE) goHome(p);
        else clear(p);
    }

    @SubscribeEvent
    public static void protect(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p && !p.isCreative()
                && state(p) >= TORTURE && state(p) <= ESCAPE) event.setCanceled(true);
    }
}
