package com.fomakink.huntersgame;

import com.fomakink.huntersgame.commands.GameCommand;
import com.fomakink.huntersgame.listeners.DamageListener;
import com.fomakink.huntersgame.listeners.DeathListener;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

public class HuntersGame extends JavaPlugin {

    private static HuntersGame instance;
    private GameManager gameManager;

    @Override
    public void onEnable() {
        instance = this;
        gameManager = new GameManager();

        getCommand("hunters").setExecutor(new GameCommand());
        getServer().getPluginManager().registerEvents(new DamageListener(), this);
        getServer().getPluginManager().registerEvents(new DeathListener(), this);

        // Водяная марка каждые 5 минут (6000 тиков)
        new BukkitRunnable() {
            @Override
            public void run() {
                Bukkit.broadcast(
                    Component.text()
                        .append(Component.text("✦ ").color(NamedTextColor.GOLD))
                        .append(Component.text("Создатель: ").color(NamedTextColor.WHITE))
                        .append(Component.text("Fomakink").color(NamedTextColor.YELLOW)
                            .decorate(TextDecoration.BOLD))
                        .append(Component.text(" ✦").color(NamedTextColor.GOLD))
                        .build()
                );
            }
        }.runTaskTimer(this, 6000L, 6000L);

        getLogger().info("HuntersGame v1.0 by Fomakink успешно включён!");
    }

    @Override
    public void onDisable() {
        if (gameManager != null) {
            gameManager.cleanup();
        }
        getLogger().info("HuntersGame выключен.");
    }

    public static HuntersGame getInstance() {
        return instance;
    }

    public GameManager getGameManager() {
        return gameManager;
    }
}