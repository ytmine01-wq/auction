package io.github.ytmine01.auction.command;

import io.github.ytmine01.auction.AuctionPlugin;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

public final class AuctionCommand implements CommandExecutor, TabCompleter {
    private final AuctionPlugin plugin;

    public AuctionCommand(AuctionPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("auction.admin")) {
                sender.sendMessage(ChatColor.RED + "권한이 없습니다.");
                return true;
            }
            plugin.reloadPluginConfig();
            sender.sendMessage(ChatColor.GREEN + "경매장 설정을 다시 불러왔습니다.");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage("게임 내 플레이어만 사용할 수 있습니다.");
            return true;
        }
        if (!player.hasPermission("auction.use")) {
            player.sendMessage(ChatColor.RED + "경매장을 사용할 권한이 없습니다.");
            return true;
        }
        player.sendMessage(ChatColor.YELLOW + "경매장 GUI는 다음 개발 단계에서 연결됩니다.");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender.hasPermission("auction.admin")) {
            return List.of("reload").stream()
                    .filter(value -> value.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        return List.of();
    }
}
