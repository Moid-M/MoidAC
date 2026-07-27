package io.moidac.commands;

import io.moidac.MoidACPlugin;
import io.moidac.detection.CheckHacksCommand;
import io.moidac.detection.CheckLangCommand;
import io.moidac.utils.MessageUtil;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MoidacCommand implements CommandExecutor, TabCompleter {

    private final MoidACPlugin plugin;
    private final CheckHacksCommand modDetect;
    private final CHReloadCommand reloader;
    private final AlertsCommand alerts;
    private final CheckLangCommand langCheck;

    public MoidacCommand(MoidACPlugin plugin) {
        this.plugin = plugin;
        this.modDetect = new CheckHacksCommand(plugin);
        this.reloader = new CHReloadCommand(plugin);
        this.alerts = new AlertsCommand(plugin);
        this.langCheck = new CheckLangCommand(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("moidac.use")) {
            sender.sendMessage(MessageUtil.parse(plugin, "no-permission", Map.of()));
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(MiniMessage.miniMessage().deserialize(
                    plugin.getConfigManager().getPrefix()
                            + "<red>Usage: /moidac <moddetect|antiesp|checklang|alerts|reload|version> [args...]"));
            return true;
        }

        String sub = args[0].toLowerCase();
        String[] subArgs = new String[args.length - 1];
        System.arraycopy(args, 1, subArgs, 0, subArgs.length);

        return switch (sub) {
            case "moddetect" -> modDetect.onCommand(sender, command, label, subArgs);
            case "antiesp" -> handleAntiesp(sender, subArgs);
            case "checklang" -> langCheck.onCommand(sender, command, label, subArgs);
            case "alerts" -> alerts.onCommand(sender, command, label, subArgs);
            case "reload" -> reloader.onCommand(sender, command, label, subArgs);
            case "version" -> {
                sender.sendMessage(MiniMessage.miniMessage().deserialize(
                        plugin.getConfigManager().getPrefix()
                                + "<aqua>MoidAC <white>v" + plugin.getDescription().getVersion()
                                + " <dark_gray>- <gray>by MoidAC Team"));
                yield true;
            }
            default -> {
                sender.sendMessage(MiniMessage.miniMessage().deserialize(
                        plugin.getConfigManager().getPrefix()
                                + "<red>Unknown subcommand: <white>" + sub
                                + "<red>. Use: moddetect, antiesp, checklang, alerts, reload, version"));
                yield true;
            }
        };
    }

    private boolean handleAntiesp(CommandSender sender, String[] args) {
        if (!sender.hasPermission("moidac.antiesp.reload")) {
            sender.sendMessage(MessageUtil.parse(plugin, "no-permission", Map.of()));
            return true;
        }
        if (args.length < 1 || !args[0].equalsIgnoreCase("reload")) {
            sender.sendMessage(MiniMessage.miniMessage().deserialize(
                    plugin.getConfigManager().getPrefix()
                            + "<red>Usage: /moidac antiesp reload"));
            return true;
        }
        plugin.getAntiESPManager().reload();
        sender.sendMessage(MiniMessage.miniMessage().deserialize(
                plugin.getConfigManager().getPrefix()
                        + "<green>Anti-ESP configuration reloaded."));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("moidac.use")) return List.of();

        if (args.length == 1) {
            String[] subs = {"moddetect", "antiesp", "checklang", "alerts", "reload", "version"};
            return List.of(subs).stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        String sub = args[0].toLowerCase();
        String[] subArgs = new String[args.length - 1];
        System.arraycopy(args, 1, subArgs, 0, subArgs.length);

        return switch (sub) {
            case "moddetect" -> modDetect.onTabComplete(sender, command, alias, subArgs);
            case "checklang" -> langCheck.onTabComplete(sender, command, alias, subArgs);
            default -> List.of();
        };
    }
}
