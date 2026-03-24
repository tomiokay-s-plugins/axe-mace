package com.axemace;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;

public final class AxeMacePlugin extends JavaPlugin {
    private MaxeItemFactory itemFactory;
    private NamespacedKey maxeRecipeKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.itemFactory = new MaxeItemFactory(this);
        this.maxeRecipeKey = new NamespacedKey(this, "maxe_recipe");

        registerMaxeRecipe();

        getServer().getPluginManager().registerEvents(new MaxeCombatListener(this, itemFactory), this);
        getServer().getPluginManager().registerEvents(new MaxeCraftingListener(this, itemFactory), this);
        AdminMaxePanel adminPanel = new AdminMaxePanel(this, itemFactory);
        getServer().getPluginManager().registerEvents(adminPanel, this);

        PluginCommand maxeCommand = getCommand("maxe");
        if (maxeCommand != null) {
            MaxeCommand executor = new MaxeCommand(this, itemFactory);
            maxeCommand.setExecutor(executor);
            maxeCommand.setTabCompleter(executor);
        }

        PluginCommand adminCommand = getCommand("adminmaxe");
        if (adminCommand != null) {
            adminCommand.setExecutor(adminPanel);
        }
    }

    private void registerMaxeRecipe() {
        getServer().removeRecipe(maxeRecipeKey);

        ShapedRecipe recipe = new ShapedRecipe(maxeRecipeKey, itemFactory.createMaxe());
        recipe.shape(" M ", " A ", "   ");
        recipe.setIngredient('M', Material.MACE);
        recipe.setIngredient('A', Material.NETHERITE_AXE);
        getServer().addRecipe(recipe);
    }

    public void reloadPluginConfig() {
        reloadConfig();
        registerMaxeRecipe();
    }

    public MaxeItemFactory getItemFactory() {
        return itemFactory;
    }
}
