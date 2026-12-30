package com.carmesim;

import com.carmesim.entity.GhoulEntity;
import com.carmesim.entity.NpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import javax.annotation.Nullable;

/** Laboratório da CCG: fragmentos, forja de quinques e treino. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Lab {
    private static int count(ServerPlayer p, Organ organ) {
        int n = 0;
        for (ItemStack s : p.getInventory().items) {
            if (s.is(Carmesim.FRAGMENT.get()) && OrganDropItem.organ(s) == organ) n += s.getCount();
        }
        return n;
    }

    private static void take(ServerPlayer p, Organ organ, int amount) {
        for (ItemStack s : p.getInventory().items) {
            if (amount > 0 && s.is(Carmesim.FRAGMENT.get()) && OrganDropItem.organ(s) == organ) {
                int used = Math.min(amount, s.getCount());
                s.shrink(used);
                amount -= used;
            }
        }
    }

    private static int fragments(int tier, boolean chimera) { return chimera ? 3 + tier : 4 + tier; }

    private static int price(ServerPlayer p, int tier, boolean chimera) {
        int price = (chimera ? 500 : 200) * (tier + 1);
        return Skills.has(p, Skill.FORJADOR) ? price * 4 / 5 : price;
    }

    public static void open(ServerPlayer p) {
        if (PlayerData.race(p) != Race.HUMANO || PlayerData.ccg(p) != PlayerData.MEMBER) {
            say(p, "O laboratório é só para agentes da CCG.");
            return;
        }
        int tier = PlayerData.rank(p).ordinal();
        say(p, "Forjo no seu grau: " + PlayerData.rank(p).label + ". Simples: " + fragments(tier, false)
                + " fragmentos + " + price(p, tier, false) + " ienes. Quimera (classe A ou mais): "
                + fragments(tier, true) + " de cada + " + price(p, tier, true) + " ienes.");
        boolean any = false;
        for (Organ a : Organ.values()) {
            if (count(p, a) == 0) continue;
            any = true;
            link(p, "[" + a.label + " (" + a.category.label + ") - você tem " + count(p, a) + "]", a.ordinal(), -1);
            for (Organ b : Organ.values()) {
                if (tier >= Rank.A.ordinal() && b.ordinal() > a.ordinal() && b.category != a.category && count(p, b) > 0) {
                    link(p, "[Quimera: " + a.label + " + " + b.label + "]", a.ordinal(), b.ordinal());
                }
            }
        }
        say(p, "Exoesqueletos (fragmentos de qualquer tipo):");
        armor(p, "[Arata I - classe S, 32 fragmentos, 10000 ienes]", 1);
        armor(p, "[Arata II - classe S+, 64 fragmentos, 30000 ienes]", 2);
        if (!any) say(p, "Você não tem fragmentos. Derrote ghouls e recolha os pedaços das kagunes.");
    }

    public static int forge(ServerPlayer p, int first, int second) {
        boolean near = !p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(6),
                n -> n.getType() == ModEntities.SCIENTIST.get()).isEmpty();
        if (!near || PlayerData.race(p) != Race.HUMANO || PlayerData.ccg(p) != PlayerData.MEMBER) {
            say(p, "Só atendo agentes, aqui no laboratório.");
            return 0;
        }
        Organ a = Organ.byIndex(first);
        @Nullable Organ b = second < 0 ? null : Organ.byIndex(second);
        int tier = PlayerData.rank(p).ordinal();
        boolean chimera = b != null;
        int need = fragments(tier, chimera), price = price(p, tier, chimera);
        String problem = chimera && b.category == a.category ? "Uma quimera precisa de duas categorias diferentes."
                : chimera && tier < Rank.A.ordinal() ? "Quimeras só a partir da classe A."
                : count(p, a) < need || chimera && count(p, b) < need ? "Faltam fragmentos (" + need + ")."
                : PlayerData.money(p) < price ? "Custa " + price + " ienes." : null;
        if (problem != null) {
            say(p, problem);
            return 0;
        }
        take(p, a, need);
        if (chimera) take(p, b, need);
        PlayerData.addMoney(p, -price);
        PlayerData.give(p, CaseItem.of(QuinqueItem.create(a, b, tier)));
        say(p, "Pronta. Cuide bem dela.");
        return 1;
    }

    private static void armor(ServerPlayer p, String text, int grade) {
        p.sendSystemMessage(Component.literal("  " + text).withStyle(s -> s.withColor(ChatFormatting.GOLD)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/carmesim arata " + grade))));
    }

    public static int arata(ServerPlayer p, int grade) {
        boolean near = !p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(6),
                n -> n.getType() == ModEntities.SCIENTIST.get()).isEmpty();
        if (!near || PlayerData.race(p) != Race.HUMANO || PlayerData.ccg(p) != PlayerData.MEMBER) {
            say(p, "Só atendo agentes, aqui no laboratório.");
            return 0;
        }
        Rank min = grade == 1 ? Rank.S : Rank.S_PLUS;
        int need = grade * 32, price = grade == 1 ? 10000 : 30000;
        if (Skills.has(p, Skill.FORJADOR)) price = price * 4 / 5;
        int total = 0;
        for (Organ o : Organ.values()) total += count(p, o);
        String problem = PlayerData.rank(p).ordinal() < min.ordinal() ? "Você precisa ser classe " + min.label + "."
                : total < need ? "Faltam fragmentos (" + total + "/" + need + ")."
                : PlayerData.money(p) < price ? "Custa " + price + " ienes." : null;
        if (problem != null) {
            say(p, problem);
            return 0;
        }
        for (Organ o : Organ.values()) {
            int used = Math.min(need, count(p, o));
            take(p, o, used);
            need -= used;
        }
        PlayerData.addMoney(p, -price);
        PlayerData.give(p, CaseItem.of(new ItemStack((grade == 1 ? Carmesim.ARATA1 : Carmesim.ARATA2).get())));
        say(p, "Arata pronta. Ela cobra muito do corpo de quem veste, então volte vivo.");
        return 1;
    }

    /** Todo ghoul abatido solta pedaços da(s) kagune(s). */
    @SubscribeEvent
    public static void drops(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof GhoulEntity ghoul) || ghoul.level().isClientSide) return;
        drop(ghoul, ghoul.organ());
        if (ghoul.organ2() != null) drop(ghoul, ghoul.organ2());
    }

    private static void drop(GhoulEntity ghoul, Organ organ) {
        int amount = 1 + ghoul.getRandom().nextInt(2) + ghoul.rank().ordinal() / 2;
        ItemStack stack = OrganDropItem.of(Carmesim.FRAGMENT.get(), organ);
        stack.setCount(amount);
        ghoul.spawnAtLocation(stack);
    }

    /** Treino: golpear os bonecos de feno perto do Treinador. */
    @SubscribeEvent
    public static void train(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || PlayerData.ccg(p) != PlayerData.MEMBER) return;
        if (!p.level().getBlockState(event.getPos()).is(Blocks.HAY_BLOCK)) return;
        if (!(p.getMainHandItem().getItem() instanceof SwordItem)) return;
        if (p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(16),
                n -> n.getType() == ModEntities.TRAINER.get()).isEmpty()) return;
        event.setCanceled(true);
        var tag = PlayerData.tag(p);
        long now = p.level().getGameTime();
        if (Math.abs(now - tag.getLong("lastHit")) < 10) return;
        tag.putLong("lastHit", now);
        int hits = tag.getInt("hits") + 1;
        if (hits >= 30) {
            hits = 0;
            tag.putInt("treinos", tag.getInt("treinos") + 1);
            p.sendSystemMessage(Component.literal("Treino concluído! +1 ponto da CCG (K)."));
        }
        tag.putInt("hits", hits);
        p.displayClientMessage(Component.literal("Treino: " + hits + "/30"), true);
    }

    private static void say(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal("<Cientista> " + text));
    }

    private static void link(ServerPlayer p, String text, int a, int b) {
        p.sendSystemMessage(Component.literal("  " + text).withStyle(s -> s.withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/carmesim forjar " + a + " " + b))));
    }
}
