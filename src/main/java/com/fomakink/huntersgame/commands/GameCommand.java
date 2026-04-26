package com.fomakink.huntersgame.commands;

import com.fomakink.huntersgame.HuntersGame;
import com.fomakink.huntersgame.GameManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GameCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        GameManager gm = HuntersGame.getInstance().getGameManager();

        if (args.length == 0) {
            sender.sendMessage(Component.text("╔══════════════════════╗").color(NamedTextColor.GOLD));
            sender.sendMessage(Component.text("║  HuntersGame v1.0     ║").color(NamedTextColor.GOLD));
            sender.sendMessage(Component.text("╠══════════════════════╣").color(NamedTextColor.GOLD));
            sender.sendMessage(Component.text("║ /hunters setup        ║").color(NamedTextColor.YELLOW));
            sender.sendMessage(Component.text("║ /hunters stop         ║").color(NamedTextColor.YELLOW));
            sender.sendMessage(Component.text("║ /hunters choose <role>║").color(NamedTextColor.YELLOW));
            sender.sendMessage(Component.text("╚══════════════════════╝").color(NamedTextColor.GOLD));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "setup" -> {
                if (!sender.hasPermission("hunters.admin")) {
                    sender.sendMessage(Component.text("❌ Нет прав!").color(NamedTextColor.RED));
                    return true;
                }
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(Component.text("❌ Только игрок!"));
                    return true;
                }
                gm.setup(p);
            }
            case "stop" -> {
                if (!sender.hasPermission("hunters.admin")) {
                    sender.sendMessage(Component.text("❌ Нет прав!").color(NamedTextColor.RED));
                    return true;
                }
                gm.cleanup();
                sender.sendMessage(Component.text("🛑 Игра остановлена!").color(NamedTextColor.RED));
            }
            case "choose" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage(Component.text("❌ Только игрок!"));
                    return true;
                }
                if (args.length < 2) {
                    p.sendMessage(Component.text("❌ Укажи: hunter или survivor").color(NamedTextColor.RED));
                    return true;
                }
                switch (args[1].toLowerCase()) {
                    case "hunter" -> gm.chooseHunter(p);
                    case "survivor" -> gm.chooseSurvivor(p);
                    default -> p.sendMessage(Component.text("❌ hunter или survivor").color(NamedTextColor.RED));
                }
            }
            default -> sender.sendMessage(Component.text("❌ Неизвестная команда!").color(NamedTextColor.RED));
        }
        return true;
    }
}