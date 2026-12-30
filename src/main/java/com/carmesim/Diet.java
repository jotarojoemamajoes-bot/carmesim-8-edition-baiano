package com.carmesim;

import com.carmesim.entity.CcgEntity;
import com.carmesim.entity.HumanEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ghoul só come carne humana e toma café. O resto faz mal. */
@Mod.EventBusSubscriber(modid = Carmesim.ID)
public final class Diet {
    private static boolean ghoul(ServerPlayer p) { return PlayerData.race(p) == Race.VORAX && !p.isCreative(); }

    private static boolean food(ItemStack stack) { return stack.isEdible() || stack.is(Items.MILK_BUCKET); }

    private static void sick(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 0));
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 300, 1));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0));
        p.sendSystemMessage(Component.literal("Que gosto horrível! Seu corpo de ghoul rejeita essa comida."));
    }

    @SubscribeEvent
    public static void start(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer p && food(event.getItem())) {
            PlayerData.tag(p).putInt("food", p.getFoodData().getFoodLevel());
            PlayerData.tag(p).putFloat("sat", p.getFoodData().getSaturationLevel());
        }
    }

    @SubscribeEvent
    public static void finish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        ItemStack stack = event.getItem();
        boolean meat = stack.is(Carmesim.HUMAN_MEAT.get());
        if (!food(stack) || stack.is(Carmesim.COFFEE.get())) return;
        if (meat) {
            // para um humano é o contrário
            if (PlayerData.race(p) == Race.HUMANO) sick(p);
            else if (ghoul(p)) p.heal(6F);
            return;
        }
        if (!ghoul(p)) return;
        // nada do que comeu alimenta
        var tag = PlayerData.tag(p);
        var saved = new net.minecraft.nbt.CompoundTag();
        p.getFoodData().addAdditionalSaveData(saved);
        saved.putInt("foodLevel", tag.getInt("food"));
        saved.putFloat("foodSaturationLevel", tag.getFloat("sat"));
        p.getFoodData().readAdditionalSaveData(saved);
        p.removeEffect(MobEffects.REGENERATION);
        p.removeEffect(MobEffects.ABSORPTION);
        sick(p);
    }

    /** Bolo é comido direto no bloco. */
    @SubscribeEvent
    public static void cake(PlayerInteractEvent.RightClickBlock event) {
        var block = event.getLevel().getBlockState(event.getPos()).getBlock();
        if (event.getEntity() instanceof ServerPlayer p && ghoul(p)
                && (block instanceof CakeBlock || block instanceof CandleCakeBlock)) {
            event.setCanceled(true);
            sick(p);
        }
    }

    @SubscribeEvent
    public static void meat(LivingDeathEvent event) {
        var victim = event.getEntity();
        if (victim.level().isClientSide || !(victim instanceof HumanEntity || victim instanceof CcgEntity)) return;
        victim.spawnAtLocation(new ItemStack(Carmesim.HUMAN_MEAT.get(), 1 + victim.getRandom().nextInt(2)));
    }
}
