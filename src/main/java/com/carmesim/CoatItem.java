package com.carmesim;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

/** Sobretudo do uniforme comum da CCG. */
public class CoatItem extends ArmorItem {
    public CoatItem() { super(ArmorMaterials.LEATHER, ArmorItem.Type.CHESTPLATE, new Item.Properties()); }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return Carmesim.ID + ":textures/models/armor/uniforme_layer_1.png";
    }
}
