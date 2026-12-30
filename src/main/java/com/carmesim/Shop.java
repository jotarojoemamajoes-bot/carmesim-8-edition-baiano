package com.carmesim;

import com.carmesim.entity.NpcEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class Shop {
    public static final int PRICE = 150;

    public static void open(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("<Mascareiro> Cada máscara custa " + PRICE + " ienes. Clique:"));
        ChatFormatting[] colors = {ChatFormatting.WHITE, ChatFormatting.GRAY, ChatFormatting.RED};
        for (int d = 0; d < 9; d++) {
            var line = Component.literal("  ");
            for (int v = 0; v < 3; v++) {
                int model = d * 3 + v + 1;
                ChatFormatting color = colors[v];
                var name = new ItemStack(Carmesim.MASKS.get(model - 1).get()).getHoverName().getString();
                line.append(Component.literal("[" + name + "] ").withStyle(s -> s.withColor(color)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/carmesim comprar " + model))));
            }
            p.sendSystemMessage(line);
        }
    }

    private static final int[] TIER_PRICE = {60, 150, 350};

    public static void openCoffee(ServerPlayer p) {
        String[] items = {"[4 sementes de café - 20 ienes]", "[Xícara de café - 15 ienes]"};
        for (int i = 0; i < items.length; i++) {
            String command = "/carmesim cafe " + i;
            p.sendSystemMessage(Component.literal("  " + items[i]).withStyle(s -> s.withColor(ChatFormatting.GOLD)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))));
        }
    }

    public static int buyCoffee(ServerPlayer p, int item) {
        boolean near = !p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(6),
                n -> n.getType() == ModEntities.MERCHANT.get() || n.getType() == ModEntities.WAITER.get()).isEmpty();
        int price = item == 0 ? 20 : 15;
        if (!near || PlayerData.money(p) < price) {
            p.sendSystemMessage(Component.literal(!near ? "Chegue perto do Garçom ou do Mercante." : "Dinheiro insuficiente."));
            return 0;
        }
        PlayerData.addMoney(p, -price);
        PlayerData.give(p, item == 0 ? new ItemStack(Carmesim.COFFEE_SEEDS.get(), 4) : new ItemStack(Carmesim.COFFEE.get()));
        return 1;
    }

    public static int buyOutfit(ServerPlayer p, int i) {
        boolean near = !p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(6),
                n -> n.getType() == ModEntities.MERCHANT.get()).isEmpty();
        if (!near || PlayerData.money(p) < OutfitItem.PRICES[i]) {
            p.sendSystemMessage(Component.literal(!near ? "Chegue perto do Mercante." : "Dinheiro insuficiente."));
            return 0;
        }
        PlayerData.addMoney(p, -OutfitItem.PRICES[i]);
        PlayerData.give(p, new ItemStack(Carmesim.OUTFITS.get(i).get()));
        return 1;
    }

    public static void openClothes(ServerPlayer p) {
        openCoffee(p);
        for (int i = 0; i < OutfitItem.IDS.length; i++) {
            String command = "/carmesim vestir " + i;
            p.sendSystemMessage(Component.literal("  [" + OutfitItem.NAMES[i] + " - " + OutfitItem.PRICES[i] + " ienes]")
                    .withStyle(s -> s.withColor(ChatFormatting.AQUA)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))));
        }
        p.sendSystemMessage(Component.literal("<Mercante> Roupas com proteção. Clique para comprar:"));
        for (int i = 0; i < Carmesim.CLOTHES.size(); i++) {
            String command = "/carmesim loja " + i;
            var name = new ItemStack(Carmesim.CLOTHES.get(i).get()).getHoverName().copy();
            p.sendSystemMessage(Component.literal("  ").append(name).append(" - " + TIER_PRICE[i / 3] + " ienes")
                    .withStyle(s -> s.withColor(ChatFormatting.GREEN)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))));
        }
        if (PlayerData.race(p) == Race.VORAX) open(p);
    }

    public static int buyClothes(ServerPlayer p, int index) {
        boolean near = !p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(6),
                n -> n.getType() == ModEntities.MERCHANT.get()).isEmpty();
        int price = TIER_PRICE[index / 3];
        if (!near || PlayerData.money(p) < price) {
            p.sendSystemMessage(Component.literal(!near ? "Chegue perto do Mercante." : "Dinheiro insuficiente."));
            return 0;
        }
        PlayerData.addMoney(p, -price);
        PlayerData.give(p, new ItemStack(Carmesim.CLOTHES.get(index).get()));
        return 1;
    }

    public static int buy(ServerPlayer p, int model) {
        boolean near = !p.level().getEntitiesOfClass(NpcEntity.class, p.getBoundingBox().inflate(6),
                n -> n.getType() == ModEntities.MASKER.get() || n.getType() == ModEntities.MERCHANT.get()).isEmpty();
        String problem = !near ? "Chegue perto de um vendedor de máscaras."
                : PlayerData.race(p) != Race.VORAX ? "Só vendo para ghouls."
                : PlayerData.money(p) < PRICE ? "Dinheiro insuficiente." : null;
        if (problem != null) {
            p.sendSystemMessage(Component.literal(problem));
            return 0;
        }
        PlayerData.addMoney(p, -PRICE);
        PlayerData.give(p, new ItemStack(Carmesim.MASKS.get(model - 1).get()));
        return 1;
    }
}
