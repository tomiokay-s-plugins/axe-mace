package com.axemace;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AdminMaxePanel implements Listener, CommandExecutor {
    private static final String PANEL_TITLE = "Maxe Admin Panel";

    private static final double DEFAULT_MULTIPLIER_GROWTH = 1.0;
    private static final double MIN_MULTIPLIER = 1.0;
    private static final double MAX_MULTIPLIER = 5.0;
    private static final double MULTIPLIER_STEP = 0.25;

    private static final int DEFAULT_CRAFT_LIMIT = 1;
    private static final int DEFAULT_CRAFTED = 0;

    private static final int SLOT_GIVE_MAXE = 10;
    private static final int SLOT_MULTIPLIER = 12;
    private static final int SLOT_PARTICLES = 14;
    private static final int SLOT_CRAFT_LIMIT = 16;
    private static final int SLOT_CRAFTED_COUNT = 21;
    private static final int SLOT_RESET_CRAFTED = 22;
    private static final int SLOT_RESET_ALL = 23;

    private final AxeMacePlugin plugin;
    private final MaxeItemFactory itemFactory;

    public AdminMaxePanel(AxeMacePlugin plugin, MaxeItemFactory itemFactory) {
        this.plugin = plugin;
        this.itemFactory = itemFactory;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can open this panel.");
            return true;
        }

        if (!player.hasPermission("axemace.admin")) {
            player.sendMessage("You do not have permission.");
            return true;
        }

        player.openInventory(createPanel());
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPanelClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!event.getView().getTitle().equals(PANEL_TITLE)) {
            return;
        }

        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        event.setCancelled(true);

        int slot = event.getSlot();
        if (slot == SLOT_GIVE_MAXE) {
            player.getInventory().addItem(itemFactory.createMaxe());
            player.sendMessage("You grabbed a Maxe.");
            return;
        }

        if (slot == SLOT_MULTIPLIER) {
            double current = plugin.getConfig().getDouble("smash.chain-multiplier.growth", DEFAULT_MULTIPLIER_GROWTH);
            double next = event.isShiftClick()
                    ? Math.max(MIN_MULTIPLIER, current - MULTIPLIER_STEP)
                    : Math.min(MAX_MULTIPLIER, current + MULTIPLIER_STEP);
            plugin.getConfig().set("smash.chain-multiplier.growth", next);
            plugin.getConfig().set("smash.chain-multiplier.max", MAX_MULTIPLIER);
            plugin.saveConfig();
            player.openInventory(createPanel());
            return;
        }

        if (slot == SLOT_PARTICLES) {
            boolean enabled = plugin.getConfig().getBoolean("particles-enabled", true);
            plugin.getConfig().set("particles-enabled", !enabled);
            plugin.saveConfig();
            player.openInventory(createPanel());
            return;
        }

        if (slot == SLOT_CRAFT_LIMIT) {
            int current = plugin.getConfig().getInt("craft-limit.max", DEFAULT_CRAFT_LIMIT);
            int next = event.isShiftClick() ? Math.max(1, current - 1) : current + 1;
            plugin.getConfig().set("craft-limit.max", next);
            plugin.saveConfig();
            player.openInventory(createPanel());
            return;
        }

        if (slot == SLOT_RESET_CRAFTED) {
            plugin.getConfig().set("craft-limit.crafted", 0);
            plugin.saveConfig();
            player.openInventory(createPanel());
            player.sendMessage("Reset crafted Maxe count to 0.");
            return;
        }

        if (slot == SLOT_RESET_ALL) {
            plugin.getConfig().set("smash.chain-multiplier.growth", DEFAULT_MULTIPLIER_GROWTH);
            plugin.getConfig().set("smash.chain-multiplier.max", MAX_MULTIPLIER);
            plugin.getConfig().set("particles-enabled", true);
            plugin.getConfig().set("craft-limit.max", DEFAULT_CRAFT_LIMIT);
            plugin.getConfig().set("craft-limit.crafted", DEFAULT_CRAFTED);
            plugin.saveConfig();
            player.openInventory(createPanel());
            player.sendMessage("Maxe admin settings reset to defaults.");
        }
    }

    private Inventory createPanel() {
        Inventory inventory = Bukkit.createInventory(null, 27, Component.text(PANEL_TITLE));

        inventory.setItem(SLOT_GIVE_MAXE, createGiveItem());
        inventory.setItem(SLOT_MULTIPLIER, createMultiplierItem());
        inventory.setItem(SLOT_PARTICLES, createParticleToggleItem());
        inventory.setItem(SLOT_CRAFT_LIMIT, createCraftLimitItem());
        inventory.setItem(SLOT_CRAFTED_COUNT, createCraftedCountItem());
        inventory.setItem(SLOT_RESET_CRAFTED, createResetCraftedItem());
        inventory.setItem(SLOT_RESET_ALL, createResetAllItem());

        return inventory;
    }

    private ItemStack createGiveItem() {
        ItemStack item = new ItemStack(Material.NETHERITE_AXE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("Grab Maxe"));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Click to receive a Maxe."));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createMultiplierItem() {
        double multiplier = plugin.getConfig().getDouble("smash.chain-multiplier.growth", DEFAULT_MULTIPLIER_GROWTH);
        multiplier = Math.max(MIN_MULTIPLIER, Math.min(MAX_MULTIPLIER, multiplier));

        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String formatted = String.format(Locale.US, "%.2fx", multiplier);
            meta.displayName(Component.text("Multiplier " + formatted));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Click: +0.25x"));
            lore.add(Component.text("Shift-click: -0.25x (min 1.0x)"));
            lore.add(Component.text("Maximum: 5.0x"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createParticleToggleItem() {
        boolean particlesEnabled = plugin.getConfig().getBoolean("particles-enabled", true);

        ItemStack item = new ItemStack(particlesEnabled ? Material.LIME_DYE : Material.GRAY_DYE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("Particles " + (particlesEnabled ? "ON" : "OFF")));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Click to toggle all Maxe particles."));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createCraftLimitItem() {
        int limit = Math.max(1, plugin.getConfig().getInt("craft-limit.max", DEFAULT_CRAFT_LIMIT));

        ItemStack item = new ItemStack(Material.CRAFTING_TABLE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("Craft Limit: " + limit));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Click: +1"));
            lore.add(Component.text("Shift-click: -1 (min 1)"));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createCraftedCountItem() {
        int crafted = Math.max(0, plugin.getConfig().getInt("craft-limit.crafted", DEFAULT_CRAFTED));
        int limit = Math.max(1, plugin.getConfig().getInt("craft-limit.max", DEFAULT_CRAFT_LIMIT));

        ItemStack item = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("Crafted Maxes: " + crafted));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Limit: " + limit));
            lore.add(Component.text("This is view-only."));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createResetCraftedItem() {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("Reset Crafted Count"));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Click to set crafted amount to 0."));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createResetAllItem() {
        ItemStack item = new ItemStack(Material.REDSTONE_BLOCK);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text("Reset All Defaults"));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Reset multiplier, particles, and craft settings."));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }
}
