package com.carmesim;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** Ao escolher a raça, o jogador "nasce" na favela (ghoul) ou cidade (humano) mais próxima. */
public final class Birth {
    public static void start(ServerPlayer p, Race race) {
        boolean ghoul = race == Race.VORAX;
        if (ghoul) {
            PlayerData.give(p, new ItemStack(Carmesim.HUMAN_MEAT.get(), 6));
            PlayerData.give(p, new ItemStack(Carmesim.COFFEE.get(), 3));
            PlayerData.give(p, new ItemStack(Carmesim.COFFEE_SEEDS.get(), 6));
        }
        var level = p.serverLevel();
        if (level.dimension() != Level.OVERWORLD) return;
        p.sendSystemMessage(Component.literal(ghoul ? "Procurando a favela mais próxima..." : "Procurando a cidade mais próxima..."));
        var tag = TagKey.create(Registries.STRUCTURE, new ResourceLocation(Carmesim.ID, ghoul ? "favelas" : "cidades"));
        BlockPos found = level.findNearestMapStructure(tag, p.blockPosition(), 100, false);
        if (found == null) {
            p.sendSystemMessage(Component.literal("Nenhuma encontrada neste mundo (estruturas desligadas ou mundo plano)."));
            return;
        }
        int x = found.getX() + 8, z = found.getZ() + 1;
        level.getChunk(x >> 4, z >> 4); // gera o terreno antes de medir a altura
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        p.teleportTo(level, x + 0.5, y, z + 0.5, p.getYRot(), p.getXRot());
        p.setRespawnPosition(level.dimension(), new BlockPos(x, y, z), 0F, true, false);
    }
}
