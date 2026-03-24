package com.axemace;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MaxeCommand implements CommandExecutor, TabCompleter {
    private final AxeMacePlugin plugin;
    private final MaxeItemFactory itemFactory;

    public MaxeCommand(AxeMacePlugin plugin, MaxeItemFactory itemFactory) {
        this.plugin = plugin;
        this.itemFactory = itemFactory;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage("Usage: /maxe <give|reload> [player]");
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "give" -> {
                Player target;
                if (args.length >= 2) {
                    target = Bukkit.getPlayerExact(args[1]);
                    if (target == null) {
                        sender.sendMessage("Player not found.");
                        return true;
                    }
                } else {
                    if (!(sender instanceof Player self)) {
                        sender.sendMessage("Console must specify a player: /maxe give <player>");
                        return true;
                    }
                    target = self;
                }

                target.getInventory().addItem(itemFactory.createMaxe());
                sender.sendMessage("Gave Maxe to " + target.getName() + ".");
                if (!sender.equals(target)) {
                    target.sendMessage("You received the Maxe.");
                }
                return true;
            }
            case "reload" -> {
                plugin.reloadPluginConfig();
                sender.sendMessage("AxeMace config reloaded.");
                return true;
            }
            default -> {
                sender.sendMessage("Usage: /maxe <give|reload> [player]");
                return true;
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> options = List.of("give", "reload");
            return filterPrefix(options, args[0]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            List<String> names = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                names.add(player.getName());
            }
            return filterPrefix(names, args[1]);
        }

        return Collections.emptyList();
    }

    private List<String> filterPrefix(List<String> source, String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return source;
        }

        List<String> matches = new ArrayList<>();
        for (String s : source) {
            if (s.toLowerCase().startsWith(prefix.toLowerCase())) {
                matches.add(s);
            }
        }
        return matches;
    }
}
