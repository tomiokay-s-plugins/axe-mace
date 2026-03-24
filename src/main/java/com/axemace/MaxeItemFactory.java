package com.axemace;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class MaxeItemFactory {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final AxeMacePlugin plugin;
    private final NamespacedKey maxeKey;

    public MaxeItemFactory(AxeMacePlugin plugin) {
        this.plugin = plugin;
        this.maxeKey = new NamespacedKey(plugin, "is_maxe");
    }

    public ItemStack createMaxe() {
        ItemStack item = new ItemStack(Material.NETHERITE_AXE);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        String displayName = plugin.getConfig().getString("item.name", "&6&lMaxe");
        meta.displayName(LEGACY.deserialize(displayName));

        List<String> loreLines = plugin.getConfig().getStringList("item.lore");
        if (!loreLines.isEmpty()) {
            List<Component> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(LEGACY.deserialize(line));
            }
            meta.lore(lore);
        }

        int customModelData = plugin.getConfig().getInt("item.custom-model-data", 0);
        if (customModelData > 0) {
            meta.setCustomModelData(customModelData);
        }

        boolean unbreakable = plugin.getConfig().getBoolean("item.unbreakable", true);
        meta.setUnbreakable(unbreakable);

        meta.getPersistentDataContainer().set(maxeKey, PersistentDataType.BYTE, (byte) 1);

        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE);

        item.setItemMeta(meta);

        item.addUnsafeEnchantment(Enchantment.SHARPNESS, plugin.getConfig().getInt("item.enchants.sharpness", 5));
        item.addUnsafeEnchantment(Enchantment.EFFICIENCY, plugin.getConfig().getInt("item.enchants.efficiency", 5));
        item.addUnsafeEnchantment(Enchantment.SILK_TOUCH, plugin.getConfig().getInt("item.enchants.silk-touch", 1));

        Enchantment density = Enchantment.getByKey(NamespacedKey.minecraft("density"));
        if (density != null) {
            item.addUnsafeEnchantment(density, plugin.getConfig().getInt("item.enchants.density", 5));
        }

        return item;
    }

    public boolean isMaxe(ItemStack item) {
        if (item == null || item.getType() != Material.NETHERITE_AXE || !item.hasItemMeta()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        Byte marker = meta.getPersistentDataContainer().get(maxeKey, PersistentDataType.BYTE);
        return marker != null && marker == (byte) 1;
    }
}
