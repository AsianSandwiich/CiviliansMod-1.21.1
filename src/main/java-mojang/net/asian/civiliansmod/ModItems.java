package net.asian.civiliansmod;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.function.Function;

public class ModItems {
    // Identifier for the NPC Totem item with enchant glint
    public static final Item NPC_TOTEM = registerItem("npctotem", settings -> new Item(settings.stacksTo(3)) { // Limit stack size to 3
        @Override
        public boolean isFoil(ItemStack stack) {
            return true; // Force the enchant glint effect
        }
    });

    // Define a custom item group
    public static final ResourceKey<CreativeModeTab> CIVILIANS_MOD_GROUP = ResourceKey.create(BuiltInRegistries.CREATIVE_MODE_TAB.key(),
            Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, "civilians_mod_group")); // Custom identifier for the item group

    private static Item registerItem(String id, Function<Item.Properties, Item> factory) {
        return Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, id), factory.apply(new Item.Properties().setId(keyOf(id))));
    }

    private static ResourceKey<Item> keyOf(String id) {
        return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CiviliansMod.MOD_ID, id));
    }

    public static void registerModItems() {
        // Register the custom creative tab (item group)
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, CIVILIANS_MOD_GROUP,
                FabricCreativeModeTab.builder()
                        .title(Component.literal("Civilians Mod")) // Name of the creative tab
                        .icon(() -> new ItemStack(NPC_TOTEM)) // Icon for the creative tab
                        .displayItems((enabledFeatures, entries) -> entries.accept(NPC_TOTEM)) // Add items here
                        .build()
        );

        // Log successful registration
        CiviliansMod.LOGGER.info("[CiviliansMod] Registered Mod Items and Item Group!");
    }
}