package com.carmesim;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;
import java.util.List;

/** Quinque forjada de fragmentos: guarda o(s) órgão(s) e o grau. */
public class QuinqueItem extends SwordItem {
    public QuinqueItem() {
        super(Tiers.IRON, 3, -2.6F, new Item.Properties());
    }

    /** second == null para quinque simples. */
    public static ItemStack create(Organ first, @Nullable Organ second, int tier) {
        ItemStack stack = new ItemStack(Carmesim.QUINQUE.get());
        var tag = stack.getOrCreateTag();
        tag.putInt("organ", first.ordinal());
        tag.putInt("organ2", second == null ? 0 : second.ordinal() + 1);
        tag.putInt("tier", tier);
        tag.putInt("CustomModelData", first.ordinal() * 10 + (second == null ? 0 : second.ordinal() + 1) + 1);
        return stack;
    }

    public static Organ first(ItemStack s) {
        return Organ.byIndex(s.hasTag() ? s.getTag().getInt("organ") : 0);
    }

    @Nullable
    public static Organ second(ItemStack s) {
        int i = s.hasTag() ? s.getTag().getInt("organ2") : 0;
        return i == 0 ? null : Organ.byIndex(i - 1);
    }

    public static int tier(ItemStack s) { return s.hasTag() ? s.getTag().getInt("tier") : 0; }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND) return ImmutableMultimap.of();
        double damage = 5 + tier(stack) * 2 + (second(stack) != null ? 2 : 0);
        return ImmutableMultimap.of(
                Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "quinque", damage, AttributeModifier.Operation.ADDITION),
                Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "quinque", -2.6, AttributeModifier.Operation.ADDITION));
    }

    @Override
    public boolean isDamageable(ItemStack stack) { return false; }

    @Override
    public Component getName(ItemStack stack) {
        Organ b = second(stack);
        String name = b == null ? "Quinque " + first(stack).label : "Quinque Quimera " + first(stack).label + " + " + b.label;
        return Component.literal(name + " [" + Rank.byIndex(tier(stack)).label + "]");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Organ b = second(stack);
        tooltip.add(Component.literal("G: atacar | V: trocar de ataque | R: guardar"));
    }
}
