package io.moidac.commands;

import io.moidac.MoidACPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.Map;

public class CHReloadCommand implements CommandExecutor {

    private final MoidACPlugin plugin;

    public CHReloadCommand(MoidACPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("moidac.reload")) {
            sender.sendMessage(plugin.getMessageManager().get("no-permission"));
            return true;
        }
        plugin.getConfigManager().reload();
        plugin.getMessageManager().load();
        plugin.getAntiESPManager().reload();
        plugin.reloadFakeLag();
        sender.sendMessage(plugin.getMessageManager().get("reload-done"));
        return true;
    }
}