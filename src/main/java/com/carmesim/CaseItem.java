package com.carmesim;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import javax.annotation.Nullable;
import java.util.List;

/** Maleta que carrega uma quinque ou uma Arata. */
public class CaseItem extends Item {
    public CaseItem() { super(new Item.Properties().stacksTo(1)); }

    public static ItemStack of(ItemStack content) {
        ItemStack box = new ItemStack(Carmesim.CASE.get());
        box.getOrCreateTag().put("content", content.save(new CompoundTag()));
        return box;
    }

    public static ItemStack content(ItemStack box) {
        return box.hasTag() ? ItemStack.of(box.getTag().getCompound("content")) : ItemStack.EMPTY;
    }

    @Override
    public Component getName(ItemStack stack) {
        ItemStack inside = content(stack);
        return Component.literal(inside.isEmpty() ? "Maleta vazia" : "Maleta: " + inside.getHoverName().getString());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("R: abrir. R de novo: guardar."));
    }
}
