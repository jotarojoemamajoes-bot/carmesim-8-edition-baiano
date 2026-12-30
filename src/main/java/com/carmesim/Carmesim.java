package com.carmesim;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import java.util.List;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

@Mod(Carmesim.ID)
public class Carmesim {
    public static final String ID = "carmesim";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<Item> LANCA = quinque("lanca", 4, -2.4F);
    public static final RegistryObject<Item> MARTELO = quinque("martelo", 7, -3.1F);
    public static final RegistryObject<Item> CANHAO = quinque("canhao", 3, -2.8F);
    public static final RegistryObject<Item> ESCUDO = quinque("escudo", 2, -2.4F);
    public static final RegistryObject<Item> FOICE = ITEMS.register("foice_cacador",
            () -> new SwordItem(Tiers.IRON, 5, -2.6F, new Item.Properties()));
    public static final RegistryObject<Item> SORO_VORAX = ITEMS.register("soro_vorax",
            () -> new SerumItem(Race.VORAX));
    public static final RegistryObject<Item> SORO_HUMANO = ITEMS.register("soro_humano",
            () -> new SerumItem(Race.HUMANO));

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final RegistryObject<Block> COFFEE_CROP = BLOCKS.register("pe_de_cafe", CoffeeCrop::new);
    public static final RegistryObject<Item> COFFEE_SEEDS = ITEMS.register("semente_cafe",
            () -> new net.minecraft.world.item.ItemNameBlockItem(COFFEE_CROP.get(), new Item.Properties()));
    public static final RegistryObject<Item> COFFEE_BEAN = ITEMS.register("grao_cafe", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> COFFEE = ITEMS.register("cafe", CoffeeItem::new);
    public static final RegistryObject<Item> HUMAN_MEAT = ITEMS.register("carne_humana", () -> new Item(new Item.Properties()
            .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationMod(0.8F).meat().build())));
    public static final RegistryObject<Block> CAFE_BOARD = board("quadro_cafe", false);
    public static final RegistryObject<Block> CCG_BOARD = board("quadro_ccg", true);
    public static final List<RegistryObject<Item>> MASKS = java.util.stream.IntStream.rangeClosed(1, 27).mapToObj(Carmesim::mask).toList();

    private static RegistryObject<Block> board(String name, boolean ccg) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new BoardBlock(ccg));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<Item> mask(int model) {
        return ITEMS.register("mascara_" + model, MaskItem::new);
    }

    public static final RegistryObject<Item> QUINQUE = ITEMS.register("quinque", QuinqueItem::new);
    public static final RegistryObject<Item> FRAGMENT = ITEMS.register("fragmento_kagune", () -> new OrganDropItem(64));
    public static final RegistryObject<Item> FX = ITEMS.register("efeito", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ARATA1 = ITEMS.register("arata_1", () -> new ArataItem(1));
    public static final RegistryObject<Item> ARATA2 = ITEMS.register("arata_2", () -> new ArataItem(2));
    public static final RegistryObject<Item> COAT = ITEMS.register("uniforme_ccg", CoatItem::new);
    public static final java.util.List<RegistryObject<Item>> OUTFITS = java.util.stream.IntStream.range(0, OutfitItem.IDS.length)
            .mapToObj(i -> ITEMS.register(OutfitItem.IDS[i], () -> (Item) new OutfitItem(i))).toList();
    public static final RegistryObject<Item> CASE = ITEMS.register("maleta", CaseItem::new);
    public static final RegistryObject<Item> KAKUHOU = ITEMS.register("kakuhou", OrganDropItem::new);
    public static final RegistryObject<Item> KAGUNE_ITEM = ITEMS.register("kagune_extraida", OrganDropItem::new);

    /** Ordem: casual, reforçada, blindada; cada uma com casaco, calça e botas. */
    public static final List<RegistryObject<Item>> CLOTHES = new java.util.ArrayList<>();

    static {
        String[] tiers = {"casual", "reforcada", "blindada"};
        ArmorMaterial[] materials = {ArmorMaterials.LEATHER, ArmorMaterials.CHAIN, ArmorMaterials.IRON};
        String[] names = {"casaco", "calca", "botas"};
        ArmorItem.Type[] types = {ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        for (int t = 0; t < 3; t++) {
            for (int k = 0; k < 3; k++) {
                String tier = tiers[t];
                ArmorMaterial material = materials[t];
                ArmorItem.Type type = types[k];
                CLOTHES.add(ITEMS.register(names[k] + "_" + tier, () -> new ClothingItem(material, type, tier)));
            }
        }
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.carmesim"))
            .icon(() -> new ItemStack(SORO_VORAX.get()))
            .displayItems((params, out) -> {
                out.accept(SORO_VORAX.get());
                out.accept(SORO_HUMANO.get());
                for (Weapon w : Weapon.values()) out.accept(CaseItem.of(new net.minecraft.world.item.ItemStack(w.item())));
                MASKS.forEach(m -> out.accept(m.get()));
                for (Organ o : Organ.values()) out.accept(OrganDropItem.of(FRAGMENT.get(), o));
                for (Organ o : Organ.values()) out.accept(CaseItem.of(QuinqueItem.create(o, null, 0)));
                out.accept(COFFEE_SEEDS.get());
                out.accept(COFFEE_BEAN.get());
                out.accept(COFFEE.get());
                out.accept(HUMAN_MEAT.get());
                OUTFITS.forEach(o -> out.accept(o.get()));
                out.accept(COAT.get());
                out.accept(CaseItem.of(new net.minecraft.world.item.ItemStack(ARATA1.get())));
                out.accept(CaseItem.of(new net.minecraft.world.item.ItemStack(ARATA2.get())));
                out.accept(CAFE_BOARD.get());
                out.accept(CCG_BOARD.get());
                out.accept(KAKUHOU.get());
                out.accept(KAGUNE_ITEM.get());
                CLOTHES.forEach(c -> out.accept(c.get()));
                ModEntities.EGGS.forEach(egg -> out.accept(egg.get()));
            })
            .build());

    private static RegistryObject<Item> quinque(String name, int damage, float speed) {
        return ITEMS.register(name, () -> new SwordItem(Tiers.IRON, damage, speed, new Item.Properties()));
    }

    public Carmesim() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TABS.register(bus);
        ModEntities.register(bus);
        ModStructures.register(bus);
        ModSounds.SOUNDS.register(bus);
        Net.register();
    }
}
