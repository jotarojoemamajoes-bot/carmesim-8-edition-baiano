package com.carmesim;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** Xícara de café: a única bebida que um ghoul aguenta. */
public class CoffeeItem extends Item {
    public CoffeeItem() {
        super(new Item.Properties().stacksTo(16)
                .food(new FoodProperties.Builder().nutrition(4).saturationMod(0.6F).alwaysEat().build()));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        ItemStack rest = super.finishUsingItem(stack, level, user);
        if (user instanceof ServerPlayer p) {
            if (PlayerData.race(p) == Race.VORAX) {
                // acalma a mente do ghoul
                PlayerData.tag(p).putDouble("control", Math.min(100, Kakuja.control(p) + 30));
                PlayerData.sync(p);
            } else {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0));
            }
        }
        return rest;
    }
}
