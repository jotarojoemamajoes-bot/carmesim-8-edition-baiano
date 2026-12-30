package com.carmesim;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;

/** Roupas de peito, desenhadas pelo sistema de armadura do próprio jogo. */
public class OutfitItem extends ArmorItem {
    public static final String[] IDS = {"moletom_preto", "moletom_vermelho", "jaqueta_couro", "jaqueta_jeans", "capa_capuz", "colete_tatico"};
    public static final String[] NAMES = {"Moletom Preto", "Moletom Vermelho", "Jaqueta de Couro", "Jaqueta Jeans", "Capa com Capuz", "Colete Tático"};
    public static final int[] PRICES = {120, 120, 250, 200, 350, 500};
    public final int style;

    public OutfitItem(int style) {
        super(style == 5 ? ArmorMaterials.IRON : ArmorMaterials.LEATHER, ArmorItem.Type.CHESTPLATE, new Item.Properties());
        this.style = style;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return Carmesim.ID + ":textures/models/armor/" + IDS[style] + "_layer_1.png";
    }
}
