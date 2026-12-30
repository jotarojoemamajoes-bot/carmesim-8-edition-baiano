package com.carmesim;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** Exoesqueleto quinque Arata: necessário contra ghouls S+ ou mais. */
public class ArataItem extends Item {
    public final int grade;

    public ArataItem(int grade) {
        super(new Item.Properties().stacksTo(1).fireResistant());
        this.grade = grade;
    }

    public static int grade(net.minecraft.world.entity.LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArataItem a ? a.grade : 0;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.CHEST) return ImmutableMultimap.of();
        var add = AttributeModifier.Operation.ADDITION;
        return ImmutableMultimap.of(
                Attributes.ARMOR, mod(1, grade == 1 ? 10 : 16, add),
                Attributes.ARMOR_TOUGHNESS, mod(2, grade * 4, add),
                Attributes.KNOCKBACK_RESISTANCE, mod(4, grade * 0.3, add),
                Attributes.MOVEMENT_SPEED, mod(5, grade == 1 ? 0.10 : 0.16, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private static AttributeModifier mod(int n, double amount, AttributeModifier.Operation op) {
        return new AttributeModifier(new UUID(0x4152415441L, n), "arata", amount, op);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Exoesqueleto: +" + grade * 25 + "% de dano. Consome sua vida. Ative pela maleta (R)."));
    }
}
