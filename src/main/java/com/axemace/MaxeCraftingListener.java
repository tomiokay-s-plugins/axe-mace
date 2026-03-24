package com.axemace;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

public final class MaxeCraftingListener implements Listener {
    private final AxeMacePlugin plugin;
    private final MaxeItemFactory itemFactory;

    public MaxeCraftingListener(AxeMacePlugin plugin, MaxeItemFactory itemFactory) {
        this.plugin = plugin;
        this.itemFactory = itemFactory;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        Recipe recipe = event.getRecipe();
        if (!isMaxeRecipe(recipe)) {
            return;
        }

        int crafted = getCraftedCount();
        int max = getMaxCrafts();
        if (crafted >= max) {
            CraftingInventory inventory = event.getInventory();
            inventory.setResult(new ItemStack(Material.AIR));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!isMaxeRecipe(event.getRecipe())) {
            return;
        }

        if (event.isShiftClick()) {
            event.setCancelled(true);
            player.sendMessage("Shift-crafting Maxe is disabled. Use normal click.");
            return;
        }

        int crafted = getCraftedCount();
        int max = getMaxCrafts();
        if (crafted >= max) {
            event.setCancelled(true);
            player.sendMessage("Maxe craft limit reached (" + crafted + "/" + max + ").");
            return;
        }

        plugin.getConfig().set("craft-limit.crafted", crafted + 1);
        plugin.saveConfig();
    }

    private boolean isMaxeRecipe(Recipe recipe) {
        if (recipe == null) {
            return false;
        }

        ItemStack result = recipe.getResult();
        return itemFactory.isMaxe(result);
    }

    private int getCraftedCount() {
        return Math.max(0, plugin.getConfig().getInt("craft-limit.crafted", 0));
    }

    private int getMaxCrafts() {
        return Math.max(1, plugin.getConfig().getInt("craft-limit.max", 1));
    }
}
